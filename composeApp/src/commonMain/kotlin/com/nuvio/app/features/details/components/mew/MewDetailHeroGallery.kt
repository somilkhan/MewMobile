package com.nuvio.app.features.details.components

import com.nuvio.app.core.ui.mewPreviewImageModel
import com.nuvio.app.core.ui.mewPagerBeyondCount
import org.jetbrains.compose.resources.stringResource
import nuvio.composeapp.generated.resources.mew_details_gallery_counter_a11y
import nuvio.composeapp.generated.resources.mew_details_gallery_counter
import nuvio.composeapp.generated.resources.Res
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.heroStretchHeight
import com.nuvio.app.core.ui.heroStretchZoom
import com.nuvio.app.features.details.mewGalleryImages
import com.nuvio.app.features.details.factor

/**
 * DH-06 Gallery: swipe through the backdrop and episode stills (real artwork only; the resolver drops to
 * Classic with a note when fewer than two images exist), with an page counter.
 */
@Composable
internal fun MewDetailHeroGallery(args: MewDetailHeroArgs) {
    val images = remember(args.meta) { args.meta.mewGalleryImages() }
    val pagerState = rememberPagerState(pageCount = { images.size })
    val background = args.backgroundColor
    val onBackground = MaterialTheme.colorScheme.onBackground
    val page = pagerState.currentPage + 1
    val counter = stringResource(Res.string.mew_details_gallery_counter, page, images.size)
    val counterA11y = stringResource(Res.string.mew_details_gallery_counter_a11y, page, images.size)
    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .mewReportHeight(args.onHeightChanged),
    ) {
        val height = ((maxWidth * 1.05f).coerceIn(380.dp, 640.dp)) * args.look.heroHeight.factor
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .heroStretchHeight(height, args.stretchPx)
                .graphicsLayer { clip = true },
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                beyondViewportPageCount = mewPagerBeyondCount(1),
            ) { page ->
                AsyncImage(
                    model = mewPreviewImageModel(images[page]),
                    contentDescription = null,
                    modifier = Modifier
                        .fillMaxSize()
                        .heroStretchZoom(args.stretchPx)
                        .graphicsLayer { translationY = args.scrollOffsetPx() * 0.4f },
                    contentScale = ContentScale.Crop,
                    onSuccess = { state ->
                        if (page == 0) args.onBackdropLoaded(state.painter, loadedBackdropImageBitmap(state.result))
                    },
                )
            }
            Box(
                Modifier
                    .matchParentSize()
                    .background(
                        Brush.verticalGradient(
                            0f to Color.Black.copy(alpha = 0.32f),
                            0.30f to Color.Transparent,
                            0.62f to background.copy(alpha = 0.30f),
                            1f to background,
                        ),
                    ),
            )
            Text(
                text = counter,
                modifier = Modifier
                    .semantics { contentDescription = counterA11y }
                    .align(Alignment.TopEnd)
                    .padding(top = mewHeroChromeTop() + 4.dp, end = args.horizontalPadding)
                    .background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(50))
                    .padding(horizontal = 10.dp, vertical = 4.dp),
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
            )
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .padding(horizontal = args.horizontalPadding)
                    .padding(bottom = 10.dp)
                    .widthIn(max = args.contentMaxWidth),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MewHeroTitle(
                    meta = args.meta,
                    preferLogo = args.look.heroPreferLogo,
                    color = onBackground,
                    textStyle = MaterialTheme.typography.headlineLarge,
                    maxLogoHeight = 76.dp,
                    logoWidthFraction = 0.62f,
                    centered = true,
                )
                if (args.look.heroShowGenres) {
                    MewGenreLine(rememberMewHeroFacts(args).genres, MaterialTheme.colorScheme.onSurfaceVariant, centered = true)
                }
            }
        }
    }
}
