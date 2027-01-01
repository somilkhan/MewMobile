package com.nuvio.app.core.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil3.request.ImageRequest
import coil3.size.Dimension
import kotlinx.coroutines.runBlocking
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue

/**
 * Regression for the Studio "Hero banner" crash (design_20270102): inside a Studio preview, pagers compose
 * no off-screen pages, images are requested at the preview's on-screen size, and picker tiles below the
 * fold compose nothing. Real screens (outside a preview) are unchanged.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w400dp-h800dp-mdpi")
class MewStudioPreviewRenderBudgetTest {
    @get:Rule
    val compose = createComposeRule()

    private val artwork = "https://image.tmdb.org/t/p/original/backdrop.jpg"

    private fun ImageRequest.pixels(): IntSize = runBlocking {
        val size = sizeResolver.size()
        IntSize((size.width as Dimension.Pixels).px, (size.height as Dimension.Pixels).px)
    }

    @Test
    fun outsidePreviewImageModelIsUntouched() {
        var model: Any? = null
        compose.setContent { model = mewPreviewImageModel(artwork) }
        compose.waitForIdle()
        assertEquals(artwork, model)
    }

    @Test
    fun viewportBoundsImageRequestsToItsOnScreenSize() {
        var model: Any? = null
        compose.setContent {
            // 120×213 dp box showing a 360×640 dp virtual screen (scale 1/3) at mdpi.
            Box(Modifier.size(120.dp, 213.dp)) {
                MewStudioPreviewViewport { model = mewPreviewImageModel(artwork) }
            }
        }
        compose.waitForIdle()
        val request = assertIs<ImageRequest>(model)
        assertEquals(artwork, request.data)
        val px = request.pixels()
        assertTrue(px.width in 118..121 && px.height in 211..215, "bounded to the box, was $px")
    }

    @Test
    fun nestedTileScaleMultiplies() {
        var model: Any? = null
        compose.setContent {
            // A picker tile (scale 0.5) around a page preview viewport that fills the 360×640 virtual tile.
            CompositionLocalProvider(LocalMewStudioPreviewScale provides 0.5f) {
                Box(Modifier.size(360.dp, 640.dp)) {
                    MewStudioPreviewViewport { model = mewPreviewImageModel(artwork) }
                }
            }
        }
        compose.waitForIdle()
        assertEquals(IntSize(180, 320), assertIs<ImageRequest>(model).pixels())
    }

    @Composable
    private fun CountingPager(composed: MutableSet<Int>) {
        val state = rememberPagerState(pageCount = { 6 })
        HorizontalPager(state = state, beyondViewportPageCount = mewPagerBeyondCount(2), modifier = Modifier.fillMaxSize()) { page ->
            SideEffect { composed += page }
            Box(Modifier.fillMaxSize())
        }
    }

    @Test
    fun previewPagerComposesOnlyTheVisiblePage() {
        val real = mutableSetOf<Int>()
        val preview = mutableSetOf<Int>()
        compose.setContent {
            Column {
                Box(Modifier.size(360.dp, 200.dp)) { CountingPager(real) }
                Box(Modifier.size(120.dp, 213.dp)) { MewStudioPreviewViewport { CountingPager(preview) } }
            }
        }
        compose.waitForIdle()
        assertEquals(setOf(0, 1, 2), real)
        assertEquals(setOf(0), preview)
    }

    @Test
    fun pickerTilesBelowTheFoldComposeNoPreview() {
        val composedTiles = mutableSetOf<Int>()
        val spacer = mutableStateOf(1600.dp)
        compose.setContent {
            NuvioTheme {
                Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                    Spacer(Modifier.height(spacer.value))
                    MewStylePicker(
                        items = (0 until 9).map { MewPickerItem(it, "Style $it") },
                        selected = 0,
                        onSelect = {},
                        tile = { value -> SideEffect { composedTiles += value } },
                    )
                }
            }
        }
        compose.waitForIdle()
        assertEquals(emptySet(), composedTiles, "off-screen tiles must not compose a preview")
        compose.runOnIdle { spacer.value = 0.dp }
        compose.waitForIdle()
        assertTrue(composedTiles.isNotEmpty(), "visible tiles compose their preview")
        assertTrue(composedTiles.size <= 4, "only visible tiles compose (was $composedTiles)")
    }
}
