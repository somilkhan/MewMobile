package com.nuvio.app.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.BookmarkBorder
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioTypeScale
import com.nuvio.app.core.ui.rememberActionAccentStyle

private enum class HeroPreviewMode {
    UpstreamFallback,
    Default,
    PosterArt,
    StreamingShowcase,
}

@Composable
internal fun MewHeroLivePreview(
    state: MewLivePreviewState,
    modifier: Modifier = Modifier,
) {
    val enhanced = state.enhanced
    val mode = when {
        state.upstreamHeroActive -> HeroPreviewMode.UpstreamFallback
        enhanced.originalNuvioHeroBannerEnabled -> HeroPreviewMode.Default
        enhanced.streamingShowcaseHeroEnabled -> HeroPreviewMode.StreamingShowcase
        enhanced.posterArtHeroEnabled -> HeroPreviewMode.PosterArt
        else -> HeroPreviewMode.Default
    }
    val effectiveDisplayMode = if (enhanced.originalNuvioHeroBannerEnabled) {
        NuvioHeroDisplayMode.Balanced
    } else {
        enhanced.heroDisplayMode
    }
    val effectiveCompact = if (enhanced.originalNuvioHeroBannerEnabled) true else enhanced.compactHeroMetadata
    val effectiveOverview = enhanced.showHeroOverview && !enhanced.quietHomeModeEnabled
    val usePosterFraming = mode == HeroPreviewMode.Default &&
        !enhanced.originalNuvioHeroBannerEnabled &&
        enhanced.heroArtworkSource == NuvioHeroArtworkSource.Poster

    val targetHeight = when (mode) {
        HeroPreviewMode.StreamingShowcase -> 196.dp
        HeroPreviewMode.PosterArt -> 224.dp
        HeroPreviewMode.UpstreamFallback -> 188.dp
        HeroPreviewMode.Default -> if (usePosterFraming) 216.dp else 196.dp
    }
    val tokens = MaterialTheme.nuvio
    val height by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = tween(durationMillis = tokens.motion.normalMillis, easing = tokens.motion.standard),
        label = "mew_hero_preview_height",
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .background(MaterialTheme.nuvio.colors.background),
    ) {
        HeroPreviewArtwork(usePosterFraming = usePosterFraming)

        when (mode) {
            HeroPreviewMode.UpstreamFallback -> UpstreamHeroFallbackPreview()
            HeroPreviewMode.StreamingShowcase -> StreamingShowcaseHeroPreview(
                showOverview = enhanced.showHeroOverview,
                showRatings = enhanced.showHeroRatings,
                videoPreviewEnabled = enhanced.streamingShowcaseVideoPreviewEnabled,
                soundEnabled = enhanced.streamingShowcaseVideoPreviewSoundEnabled,
            )
            HeroPreviewMode.PosterArt -> PosterArtHeroPreview(
                showOverview = effectiveOverview,
                showRatings = enhanced.showHeroRatings,
            )
            HeroPreviewMode.Default -> DefaultHeroPreview(
                displayMode = effectiveDisplayMode,
                compact = effectiveCompact,
                showRatings = enhanced.showHeroRatings,
                ratingsAboveMetadata = enhanced.ratingsAboveMetadata && !enhanced.originalNuvioHeroBannerEnabled,
                showOverview = effectiveOverview,
                showDetailsButton = enhanced.showHeroDetailsButton && !enhanced.originalNuvioHeroBannerEnabled,
                originalBanner = enhanced.originalNuvioHeroBannerEnabled,
            )
        }
    }
}

@Composable
private fun HeroPreviewArtwork(usePosterFraming: Boolean) {
    val surfaceCard = MaterialTheme.nuvio.colors.surfaceCard
    val bg = MaterialTheme.nuvio.colors.background
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        surfaceCard,
                        primary.copy(alpha = 0.18f),
                        bg,
                    ),
                ),
            ),
    ) {
        if (usePosterFraming) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(top = 12.dp)
                    .width(84.dp)
                    .height(118.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(primary.copy(alpha = 0.16f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(8.dp)),
            )
        }
    }
}

@Composable
private fun UpstreamHeroFallbackPreview() {
    val tokens = MaterialTheme.nuvio
    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(0.76f)
                .clip(RoundedCornerShape(14.dp))
                .background(tokens.colors.surface.copy(alpha = 0.92f))
                .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(14.dp))
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = "Upstream Card Hero Active",
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.textPrimary,
            )
            Text(
                text = "Mew hero styling is paused while Home Card Hero or Trailer Playback is enabled.",
                style = MaterialTheme.nuvioTypeScale.labelXs,
                color = tokens.colors.textMuted,
            )
        }
    }
}

@Composable
private fun DefaultHeroPreview(
    displayMode: NuvioHeroDisplayMode,
    compact: Boolean,
    showRatings: Boolean,
    ratingsAboveMetadata: Boolean,
    showOverview: Boolean,
    showDetailsButton: Boolean,
    originalBanner: Boolean,
) {
    val bg = MaterialTheme.nuvio.colors.background
    val mainAlpha = when (displayMode) {
        NuvioHeroDisplayMode.Cinematic -> 0.65f
        NuvioHeroDisplayMode.Balanced -> 0.74f
        NuvioHeroDisplayMode.InfoRich -> 0.84f
    }
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.45f to bg.copy(alpha = 0.25f),
                        1f to bg.copy(alpha = mainAlpha),
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = "DUNE: PART TWO",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Black,
                color = MaterialTheme.nuvio.colors.textPrimary,
                maxLines = 1,
            )
            if (ratingsAboveMetadata && showRatings) {
                Spacer(Modifier.height(4.dp))
                PreviewHeroRatingsRow()
            }
            Spacer(Modifier.height(5.dp))
            if (originalBanner) {
                val meta = if (showRatings) "Movie \u2022 Sci-Fi \u2022 2024" else "Movie \u2022 Sci-Fi \u2022 2024 \u2022 IMDb 8.5"
                Text(
                    text = meta,
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 1,
                )
            } else {
                val chips = buildList {
                    add("Movie")
                    add("Sci-Fi")
                    if (!compact && displayMode != NuvioHeroDisplayMode.Cinematic) add("Adventure")
                    add("2024")
                    if (!showRatings && displayMode != NuvioHeroDisplayMode.Cinematic) add("IMDb 8.5")
                }.take(
                    when (displayMode) {
                        NuvioHeroDisplayMode.Cinematic -> 3
                        NuvioHeroDisplayMode.Balanced -> if (compact) 4 else 5
                        NuvioHeroDisplayMode.InfoRich -> 5
                    },
                )
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(Color.Black.copy(alpha = if (displayMode == NuvioHeroDisplayMode.InfoRich) 0.42f else 0.28f))
                        .border(0.5.dp, Color.White.copy(alpha = 0.14f), RoundedCornerShape(999.dp))
                        .padding(horizontal = if (compact) 7.dp else 9.dp, vertical = if (compact) 3.dp else 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    chips.forEach { label ->
                        Text(
                            text = label,
                            style = MaterialTheme.nuvioTypeScale.labelXs,
                            color = Color.White.copy(alpha = 0.9f),
                            maxLines = 1,
                        )
                    }
                }
            }
            if (!ratingsAboveMetadata && showRatings) {
                Spacer(Modifier.height(4.dp))
                PreviewHeroRatingsRow()
            }
            if (showOverview) {
                Spacer(Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth(0.9f)
                        .clip(RoundedCornerShape(if (compact) 10.dp else 14.dp))
                        .background(Color.Black.copy(alpha = 0.36f))
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .width(2.5.dp)
                            .height(18.dp)
                            .clip(RoundedCornerShape(2.dp))
                            .background(MaterialTheme.colorScheme.primary),
                    )
                    Text(
                        text = "Paul Atreides unites with the Fremen on a warpath of revenge.",
                        style = MaterialTheme.nuvioTypeScale.labelXs,
                        color = Color.White.copy(alpha = 0.84f),
                        maxLines = if (displayMode == NuvioHeroDisplayMode.Cinematic) 1 else 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            if (showDetailsButton) {
                Spacer(Modifier.height(7.dp))
                val actionAccent = rememberActionAccentStyle(enabled = true)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(40.dp))
                        .background(actionAccent.brush)
                        .padding(horizontal = 14.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "View Details",
                        style = MaterialTheme.nuvioTypeScale.labelXs,
                        fontWeight = FontWeight.Bold,
                        color = actionAccent.contentColor,
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .width(18.dp)
                        .height(4.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(MaterialTheme.colorScheme.primary),
                )
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.35f)),
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterArtHeroPreview(
    showOverview: Boolean,
    showRatings: Boolean,
) {
    val bg = MaterialTheme.nuvio.colors.background
    val actionAccent = rememberActionAccentStyle(enabled = true)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.16f),
                        0.6f to Color.Black.copy(alpha = 0.24f),
                        1f to bg,
                    ),
                ),
        )
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth()
                .padding(start = 12.dp, end = 12.dp, bottom = 46.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "Dune: Part Two",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color.White.copy(alpha = 0.94f),
                maxLines = 1,
            )
            Text(
                text = "Sci-Fi \u2022 2024 \u2022 2h 46m \u2022 PG-13",
                style = MaterialTheme.nuvioTypeScale.labelXs,
                color = MaterialTheme.nuvio.colors.textSecondary,
                maxLines = 1,
            )
            if (showOverview) {
                Text(
                    text = "Paul Atreides unites with the Fremen on Arrakis.",
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    color = Color.White.copy(alpha = 0.82f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showRatings) {
                PreviewHeroRatingsRow()
            }
        }
        Row(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .clip(RoundedCornerShape(999.dp))
                .background(Color.Black.copy(alpha = 0.28f))
                .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
                .padding(horizontal = 6.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(actionAccent.brush),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.PlayArrow, null, tint = actionAccent.contentColor, modifier = Modifier.size(16.dp))
            }
            Box(
                modifier = Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Icons.Rounded.BookmarkBorder, null, tint = Color.White, modifier = Modifier.size(13.dp))
            }
        }
    }
}

@Composable
private fun StreamingShowcaseHeroPreview(
    showOverview: Boolean,
    showRatings: Boolean,
    videoPreviewEnabled: Boolean,
    soundEnabled: Boolean,
) {
    val bg = MaterialTheme.nuvio.colors.background
    val actionAccent = rememberActionAccentStyle(enabled = true)
    Box(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        0f to Color.Black.copy(alpha = 0.86f),
                        0.55f to Color.Black.copy(alpha = 0.35f),
                        1f to Color.Black.copy(alpha = 0.08f),
                    ),
                ),
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Transparent,
                        0.65f to Color.Transparent,
                        1f to bg,
                    ),
                ),
        )
        if (videoPreviewEnabled) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(10.dp)
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.38f))
                    .border(0.5.dp, Color.White.copy(alpha = 0.22f), CircleShape),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.VolumeDown,
                    contentDescription = null,
                    tint = if (soundEnabled) Color.White else Color.White.copy(alpha = 0.45f),
                    modifier = Modifier.size(14.dp),
                )
            }
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomStart)
                .fillMaxWidth(0.78f)
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.24f))
                    .padding(horizontal = 6.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "SERIES",
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text(
                text = "SEVERANCE",
                fontFamily = FontFamily.Serif,
                fontWeight = FontWeight.Black,
                fontSize = 18.sp,
                color = Color.White,
                maxLines = 1,
            )
            if (showOverview) {
                Text(
                    text = "Employees surgically divide work and personal memories.",
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    color = MaterialTheme.nuvio.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showRatings) {
                PreviewHeroRatingsRow()
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(actionAccent.brush)
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "View Details",
                        style = MaterialTheme.nuvioTypeScale.labelXs,
                        fontWeight = FontWeight.Bold,
                        color = actionAccent.contentColor,
                    )
                }
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.nuvio.colors.surfaceCard.copy(alpha = 0.85f))
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(Icons.Rounded.Add, null, tint = Color.White, modifier = Modifier.size(12.dp))
                    Text("My List", style = MaterialTheme.nuvioTypeScale.labelXs, color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun PreviewHeroRatingsRow() {
    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        PreviewRatingPill("IMDb", "8.5", Color(0xFFF5C518))
        PreviewRatingPill("RT", "92%", Color(0xFFFA320A))
        PreviewRatingPill("TMDB", "8.2", Color(0xFF01B4E4))
    }
}

@Composable
private fun PreviewRatingPill(label: String, value: String, tint: Color) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .background(Color.Black.copy(alpha = 0.34f))
            .border(0.5.dp, Color.White.copy(alpha = 0.16f), RoundedCornerShape(999.dp))
            .padding(horizontal = 6.dp, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = label, style = MaterialTheme.nuvioTypeScale.labelXs, fontWeight = FontWeight.Bold, color = tint)
        Text(text = value, style = MaterialTheme.nuvioTypeScale.labelXs, color = Color.White.copy(alpha = 0.92f))
    }
}
