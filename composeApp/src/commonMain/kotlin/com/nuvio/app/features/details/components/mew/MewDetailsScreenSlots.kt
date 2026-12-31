package com.nuvio.app.features.details.components

import com.nuvio.app.features.details.mewDetailsEntrance
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.Dp
import com.nuvio.app.core.ui.HeroStretchState
import com.nuvio.app.features.details.currentMewDetailsLook
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.features.details.MetaScreenBackgroundMode
import com.nuvio.app.features.details.MetaScreenSettingsUiState
import com.nuvio.app.features.details.MewDetailsContext
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import com.nuvio.app.features.details.MewDetailsRender
import com.nuvio.app.features.details.mewGalleryImages
import com.nuvio.app.features.details.mewHasScore
import com.nuvio.app.features.details.mewIsSeriesLike
import com.nuvio.app.features.details.mewOrderDetailSections
import com.nuvio.app.features.details.resolveMewDetailsRender
import com.nuvio.app.features.details.HeroTrailerAudioState
import com.nuvio.app.features.details.HeroTrailerSurface

/*
 * Everything the details screen needs from Mew Studio, so `MetaDetailsScreen` only carries one-line hooks.
 * Classic look → [MewDetailsScreenState.Classic]: no resolver work, no hero args, every slot returns false.
 */

@Immutable
internal class MewDetailsScreenState(
    val render: MewDetailsRender,
    val heroArgs: MewDetailHeroArgs?,
) {
    val hero: MewDetailsHeroStyle? get() = render.hero

    /** DB-05 ordering applied to the section settings (identity for every other body). */
    fun ordered(settings: MetaScreenSettingsUiState): MetaScreenSettingsUiState {
        val items = mewOrderDetailSections(settings.items, render.body)
        return if (items === settings.items) settings else settings.copy(items = items)
    }

    /**
     * The upstream screen treats a Mew hero like the cinematic header (no tablet split hero, no
     * backdrop blend, centred max width). Returns the upstream flag when no Mew hero renders.
     */
    fun cinematicOr(upstreamCinematic: Boolean): Boolean =
        upstreamCinematic || (hero != null && heroArgs != null)

    companion object {
        val Classic = MewDetailsScreenState(MewDetailsRender.Classic, null)
    }
}

@Composable
internal fun rememberMewDetails(
    meta: MetaDetails,
    settings: MetaScreenSettingsUiState,
    cinematicHeaderEnabled: Boolean,
    isMdbListActive: Boolean,
    useTabletLayout: Boolean,
    isLandscape: Boolean,
    isTablet: Boolean,
    contentMaxWidth: Dp,
    horizontalPadding: Dp,
    viewportHeight: Dp,
    scrollOffsetPx: () -> Float,
    stretch: HeroStretchState,
    heroHeightPx: MutableIntState,
    onBackdropLoaded: (Painter, ImageBitmap?) -> Unit,
    trailerSourceUrl: String?,
    trailerSourceAudioUrl: String?,
    trailerReady: Boolean,
    trailerPlayWhenReady: () -> Boolean,
    trailerMuted: Boolean,
    onTrailerReady: () -> Unit,
    onTrailerFinished: () -> Unit,
    backgroundColor: Color,
): MewDetailsScreenState {
    val look = currentMewDetailsLook()
    if (look.isClassic) return MewDetailsScreenState.Classic
    val render = remember(look, meta, useTabletLayout, isLandscape, settings.tabLayout, settings.backgroundMode, cinematicHeaderEnabled, settings.showOverallRatings, isMdbListActive) {
        resolveMewDetailsRender(
            look,
            MewDetailsContext(
                isTabletLayout = useTabletLayout,
                isLandscape = isLandscape,
                tabLayout = settings.tabLayout,
                cinematicHeaderEnabled = cinematicHeaderEnabled,
                isSeries = meta.mewIsSeriesLike(),
                hasBackdrop = !(meta.background ?: meta.poster).isNullOrBlank(),
                galleryImageCount = meta.mewGalleryImages().size,
                ratingsAvailable = meta.mewHasScore(settings.showOverallRatings, isMdbListActive),
                cinematicBackground = settings.backgroundMode == MetaScreenBackgroundMode.Cinematic,
            ),
        )
    }
    val args = render.hero?.let {
        MewDetailHeroArgs(
            meta = meta, look = render.look, isTablet = isTablet, contentMaxWidth = contentMaxWidth,
            horizontalPadding = horizontalPadding, viewportHeight = viewportHeight,
            scrollOffsetPx = scrollOffsetPx, stretchPx = { stretch.stretchPx },
            onHeightChanged = { heroHeightPx.intValue = it }, onBackdropLoaded = onBackdropLoaded,
            showOverallRatings = settings.showOverallRatings, isMdbListActive = isMdbListActive,
            trailerSourceUrl = trailerSourceUrl, trailerSourceAudioUrl = trailerSourceAudioUrl,
            trailerReady = trailerReady, trailerPlayWhenReady = trailerPlayWhenReady, trailerMuted = trailerMuted,
            onTrailerMuteToggle = { HeroTrailerAudioState.toggleMuted(HeroTrailerSurface.Details) },
            onTrailerReady = onTrailerReady, onTrailerFinished = onTrailerFinished,
            backgroundColor = backgroundColor,
        )
    }
    return MewDetailsScreenState(render, args)
}

/** Hook in the hero list item: renders the Mew hero and returns true, or false for the upstream hero. */
@Composable
internal fun MewDetailHeroSlot(state: MewDetailsScreenState): Boolean {
    val hero = state.hero ?: return false
    val args = state.heroArgs ?: return false
    androidx.compose.foundation.layout.Box(androidx.compose.ui.Modifier.mewDetailsEntrance(args.meta.id, 0)) {
        MewDetailHero(hero, args)
    }
    return true
}

/** Hook before the details list: the DH-07 fixed backdrop layer. No-op for every other hero. */
@Composable
internal fun MewFixedBackdropSlot(state: MewDetailsScreenState) {
    val args = state.heroArgs ?: return
    if (state.hero == MewDetailsHeroStyle.FixedBackdrop) MewFixedBackdropLayer(args)
}
