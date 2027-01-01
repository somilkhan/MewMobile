package com.nuvio.app.core.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.unit.IntSize
import coil3.PlatformContext
import coil3.compose.LocalPlatformContext
import coil3.request.ImageRequest
import kotlin.math.roundToInt

// Studio preview render budget (crash fix for the Studio "Hero banner" page, design_20270102).
//
// A Studio page can show a pinned live hero plus a carousel of picker tiles, and every tile is the *real*
// screen composable at a 360×640 virtual size, scaled down with a graphicsLayer. Without a budget each
// tile composed its pagers' off-screen pages and decoded full-resolution artwork (TMDB `original`
// backdrops are 3840×2160, ~33 MB each) for an on-screen box of ~300×530 px. A dozen of those at once
// crashed the CI emulator's GPU process. Previews now:
//  - compose no off-screen pager pages ([mewPagerBeyondCount]);
//  - compose only the visible art layer of cross-fading stacks (see mewHeroArtLayers);
//  - bound every image request to the preview's on-screen pixel size ([mewPreviewImageModel]).
// Nothing visible changes: previews never swipe, so off-screen pages and neighbour layers are never drawn,
// and the decoded bitmap is still at least as large as the pixels it covers on screen.

/**
 * Cumulative draw scale of the Studio preview being composed (virtual size → on-screen size); 1 outside
 * previews. Nested scalers (picker tile → page preview viewport) multiply.
 */
internal val LocalMewStudioPreviewScale = staticCompositionLocalOf { 1f }

/** On-screen pixel size of the current preview canvas; [IntSize.Zero] outside previews (no bound). */
internal val LocalMewStudioPreviewBound = staticCompositionLocalOf { IntSize.Zero }

/** On-screen pixel size of a [virtualWidthPx]×[virtualHeightPx] canvas drawn at [scale]. */
internal fun mewPreviewBound(virtualWidthPx: Float, virtualHeightPx: Float, scale: Float): IntSize {
    val s = scale.coerceIn(0.01f, 1f)
    return IntSize(
        (virtualWidthPx * s).roundToInt().coerceAtLeast(1),
        (virtualHeightPx * s).roundToInt().coerceAtLeast(1),
    )
}

/** Off-screen pages a pager keeps composed: none inside a Studio preview (it never swipes). */
internal fun mewPreviewBeyondCount(preview: Boolean, count: Int): Int = if (preview) 0 else count

@Composable
internal fun mewPagerBeyondCount(count: Int): Int = mewPreviewBeyondCount(LocalMewStudioPreview.current, count)

/**
 * Image model for an AsyncImage that may be drawn inside a Studio preview. Outside previews [data] is
 * returned unchanged (real screens are untouched). Inside, the request is bounded to the preview's
 * on-screen size so a tile decodes a thumbnail, not a full-resolution backdrop. Requests that already
 * carry an explicit size are left alone.
 */
@Composable
internal fun mewPreviewImageModel(data: Any?): Any? {
    val bound = LocalMewStudioPreviewBound.current
    if (data == null || !LocalMewStudioPreview.current || bound == IntSize.Zero) return data
    val context = LocalPlatformContext.current
    return remember(data, bound, context) { mewBoundedImageModel(context, data, bound) }
}

internal fun mewBoundedImageModel(context: PlatformContext, data: Any, bound: IntSize): Any {
    if (bound == IntSize.Zero) return data
    if (data is ImageRequest) {
        return if (data.defined.sizeResolver != null) data else data.newBuilder().size(bound.width, bound.height).build()
    }
    if (data is String && data.isBlank()) return data
    return ImageRequest.Builder(context).data(data).size(bound.width, bound.height).build()
}
