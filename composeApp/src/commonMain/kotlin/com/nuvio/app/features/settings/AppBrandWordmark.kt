package com.nuvio.app.features.settings

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import coil3.SingletonImageLoader
import coil3.compose.AsyncImage
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import nuvio.composeapp.generated.resources.Res
import org.jetbrains.compose.resources.ExperimentalResourceApi

/**
 * Renders the Mew wordmark through Coil instead of Compose Resources' painterResource.
 *
 * Compose Multiplatform's SVG painter is not supported on Android. The wordmark is
 * intentionally kept as the real Mew SVG asset, while Coil's SVG decoder handles
 * the file on Android and the other supported targets.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun AppBrandWordmark(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    icon: AppIconOption? = null,
) {
    AsyncImage(
        model = Res.getUri("drawable/mew_brand_logo.svg"),
        contentDescription = contentDescription,
        modifier = modifier,
        contentScale = ContentScale.Fit,
    )
}

/**
 * Warms the Coil cache for the Mew wordmark shown on the loading screen, so the
 * first frame already has the artwork instead of a blank slot.
 */
@OptIn(ExperimentalResourceApi::class)
@Composable
internal fun PreloadAppBrandWordmark() {
    val platformContext = LocalPlatformContext.current
    LaunchedEffect(platformContext) {
        SingletonImageLoader.get(platformContext).enqueue(
            ImageRequest.Builder(platformContext)
                .data(Res.getUri("drawable/mew_brand_logo.svg"))
                .build(),
        )
    }
}
