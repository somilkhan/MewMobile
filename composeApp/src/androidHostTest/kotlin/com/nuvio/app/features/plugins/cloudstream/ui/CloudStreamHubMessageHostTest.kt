package com.nuvio.app.features.plugins.cloudstream.ui

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.NuvioTheme
import com.nuvio.app.features.settings.AppLanguage
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertTrue

/**
 * Regression: the Settings host used a `propagateMinConstraints` Box for both the page
 * and the message bar, so the translucent bar was stretched over the whole screen and
 * looked like a scrim dimming everything while "Home now shows all extensions" showed.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class, qualifiers = "w390dp-h844dp")
class CloudStreamHubMessageHostTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun messageBarIsMeasuredAtItsOwnHeightAndPinnedToTheBottom() {
        val controller = CloudStreamHubController(CloudStreamHubSurface.Settings)
        val copy = CloudStreamHubCopy.forLanguage(AppLanguage.ENGLISH)
        controller.onHostVisible()
        compose.setContent {
            NuvioTheme {
                CloudStreamHubMessageHost(controller = controller, copy = copy, bottomPadding = 96.dp) {
                    Box(Modifier.fillMaxSize().testTag("page"))
                }
            }
        }
        compose.runOnIdle { controller.notify("Home now shows all extensions") }
        compose.waitForIdle()

        val root = compose.onRoot().getBoundsInRoot()
        val page = compose.onNodeWithTag("page").getBoundsInRoot()
        val bar = compose.onNodeWithTag("cloudstream_hub_message").getBoundsInRoot()
        val barHeight = bar.bottom - bar.top
        assertTrue(page.bottom - page.top == root.bottom - root.top, "page keeps the full height")
        assertTrue(barHeight < 120.dp, "message bar must not cover the screen (was $barHeight)")
        assertTrue(bar.bottom <= root.bottom - 96.dp + 1.dp, "message bar sits above the bottom padding")
        controller.onHostHidden()
    }
}
