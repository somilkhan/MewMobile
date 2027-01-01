package com.nuvio.app.features.details.components

import com.nuvio.app.core.ui.mewPreviewImageModel
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import com.nuvio.app.core.ui.heroStretchZoom
import com.nuvio.app.features.details.MetaDetails
import com.nuvio.app.core.ui.MewMetaFacts
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import com.nuvio.app.features.details.MewDetailsLook
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.player.MiniPlayerController
import com.nuvio.app.features.home.MewDisplayTitle
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.detail_logo_content_description
import org.jetbrains.compose.resources.stringResource

/**
 * Everything a Mew details hero needs from `MetaDetailsScreen`. Built once per composition of the hero
 * item; scroll/stretch are lambdas so heroes read them in graphicsLayer (draw phase), never in composition.
 */
@Immutable
internal class MewDetailHeroArgs(
    val meta: MetaDetails,
    val look: MewDetailsLook,
    val isTablet: Boolean,
    val contentMaxWidth: Dp,
    val horizontalPadding: Dp,
    val viewportHeight: Dp,
    val scrollOffsetPx: () -> Float,
    val stretchPx: () -> Float,
    val onHeightChanged: (Int) -> Unit,
    val onBackdropLoaded: (Painter, ImageBitmap?) -> Unit,
    val showOverallRatings: Boolean,
    val isMdbListActive: Boolean,
    val trailerSourceUrl: String?,
    val trailerSourceAudioUrl: String?,
    val trailerReady: Boolean,
    val trailerPlayWhenReady: () -> Boolean,
    val trailerMuted: Boolean,
    val onTrailerMuteToggle: () -> Unit,
    val onTrailerReady: () -> Unit,
    val onTrailerFinished: () -> Unit,
    /** Shared-element modifier for the poster (M7 Poster morph); `Modifier` when the morph is off. */
    val posterModifier: Modifier = Modifier,
    val backgroundColor: Color,
)

/** Hero dispatcher used by the details screen hook. Classic never reaches here. */
@Composable
internal fun MewDetailHero(style: MewDetailsHeroStyle, args: MewDetailHeroArgs) {
    when (style) {
        MewDetailsHeroStyle.Classic, MewDetailsHeroStyle.Cinematic -> Unit
        MewDetailsHeroStyle.PosterSplit -> MewDetailHeroPosterSplit(args)
        MewDetailsHeroStyle.ImmersiveSheet -> MewDetailHeroImmersive(args)
        MewDetailsHeroStyle.CompactBanner -> MewDetailHeroCompact(args)
        MewDetailsHeroStyle.CentredLogo -> MewDetailHeroCentered(args)
        MewDetailsHeroStyle.Gallery -> MewDetailHeroGallery(args)
        MewDetailsHeroStyle.FixedBackdrop -> MewDetailHeroFixedBackdrop(args)
        // Removed in review cycle 1: Poster split owns the colour field as its no-backdrop band.
        MewDetailsHeroStyle.ColorField -> MewDetailHeroPosterSplit(args)
        MewDetailsHeroStyle.Magazine -> MewDetailHeroMagazine(args)
    }
}

/** Height reserved for the floating details header (status bar + 56 dp row). */
@Composable
internal fun mewHeroChromeTop(): Dp = WindowInsets.statusBars.asPaddingValues().calculateTopPadding() + 56.dp

/** Meta style used inside heroes: the picked layout, or Dot line when metadata layout is Classic. */
internal fun MewDetailsLook.heroMetaStyle(): MewMetaLayout =
    if (meta == MewMetaLayout.Classic) MewMetaLayout.DotLine else meta

/**
 * Backdrop image + optional hero trailer, shared by the image-band heroes. Tapping toggles trailer mute
 * like the Classic hero. [parallax] is applied in graphicsLayer from the scroll lambda.
 */
@Composable
internal fun BoxScope.MewHeroBackdrop(
    args: MewDetailHeroArgs,
    parallax: Float,
    modifier: Modifier = Modifier,
    imageUrl: String? = args.meta.background ?: args.meta.poster,
    reportBackdrop: Boolean = true,
) {
    val trailerAlpha by animateFloatAsState(
        targetValue = if (args.trailerReady) 1f else 0f,
        animationSpec = tween(durationMillis = if (args.look.reducedMotion) 0 else 300),
        label = "mew_hero_trailer_alpha",
    )
    val layer = Modifier
        .fillMaxSize()
        // The 1.04 over-scale and parallax must never paint past the band: an unclipped sliver of image
        // showed as a bright edge under the cover lines (Magazine, v4 screenshots).
        .clipToBounds()
        .heroStretchZoom(args.stretchPx)
        .graphicsLayer {
            translationY = args.scrollOffsetPx() * parallax
            scaleX = 1.04f
            scaleY = 1.04f
        }
    if (!imageUrl.isNullOrBlank()) {
        AsyncImage(
            model = mewPreviewImageModel(imageUrl),
            contentDescription = null,
            modifier = modifier.then(layer),
            contentScale = ContentScale.Crop,
            onSuccess = { state ->
                if (reportBackdrop) args.onBackdropLoaded(state.painter, loadedBackdropImageBitmap(state.result))
            },
        )
    } else {
        Box(modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
    }
    val trailerUrl = args.trailerSourceUrl
    if (trailerUrl != null && !MiniPlayerController.isActive) {
        HeroTrailerPlayerSurface(
            sourceUrl = trailerUrl,
            sourceAudioUrl = args.trailerSourceAudioUrl,
            playWhenReady = args.trailerPlayWhenReady(),
            muted = args.trailerMuted,
            modifier = modifier.then(layer).graphicsLayer { alpha = trailerAlpha },
            onReady = args.onTrailerReady,
            onEnded = args.onTrailerFinished,
            onError = args.onTrailerFinished,
        )
        Box(
            Modifier
                .matchParentSize()
                .clickable(
                    enabled = args.trailerReady,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = args.onTrailerMuteToggle,
                ),
        )
    }
}

/** Logo (DK-05 "Logo when available") or text title. Falls back to text when the logo fails to load. */
@Composable
internal fun MewHeroTitle(
    meta: MetaDetails,
    preferLogo: Boolean,
    color: Color,
    textStyle: TextStyle,
    modifier: Modifier = Modifier,
    maxLogoHeight: Dp = 72.dp,
    logoWidthFraction: Float = 0.7f,
    centered: Boolean = false,
    maxLogoWidth: Dp = 420.dp,
    fontWeight: FontWeight = FontWeight.Bold,
) {
    val logoUrl = meta.logo?.takeIf { preferLogo && it.isNotBlank() }
    // Never print raw provider release names ("King (2026) Hindi 480p | 720p").
    val title = remember(meta.name) { MewDisplayTitle.clean(meta.name) }
    var logoFailed by remember(meta.id, logoUrl) { mutableStateOf(false) }
    if (logoUrl != null && !logoFailed) {
        AsyncImage(
            model = mewPreviewImageModel(logoUrl),
            contentDescription = stringResource(Res.string.detail_logo_content_description, title),
            modifier = modifier
                .fillMaxWidth(logoWidthFraction)
                .widthIn(max = maxLogoWidth)
                .heightIn(max = maxLogoHeight),
            alignment = if (centered) Alignment.Center else Alignment.BottomStart,
            contentScale = ContentScale.Fit,
            onError = { logoFailed = true },
        )
    } else {
        Text(
            text = title,
            modifier = modifier,
            style = textStyle,
            fontWeight = fontWeight,
            color = color,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            textAlign = if (centered) TextAlign.Center else TextAlign.Start,
        )
    }
}

/** Facts for hero meta lines, remembered per meta + ratings settings. */
@Composable
internal fun rememberMewHeroFacts(args: MewDetailHeroArgs): MewMetaFacts =
    remember(args.meta, args.showOverallRatings, args.isMdbListActive, args.look.metaMaxGenres) {
        mewMetaFacts(args.meta, args.showOverallRatings, args.isMdbListActive, args.look.metaMaxGenres)
    }

/** Height (px) reporter that keeps the screen's collapse threshold right for every Mew hero. */
internal fun Modifier.mewReportHeight(onHeightChanged: (Int) -> Unit): Modifier =
    onSizeChanged { onHeightChanged(it.height) }

/** Readable copy colour on a known background, clamped to ≥4.5:1 by picking light or dark. */
internal fun mewReadableOn(background: Color): Color = readableDetailContentColor(background)
