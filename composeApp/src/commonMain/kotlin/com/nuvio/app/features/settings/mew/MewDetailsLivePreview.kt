package com.nuvio.app.features.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioTypeScale
import com.nuvio.app.features.details.MetaEpisodeCardStyle

@Composable
internal fun MewDetailsLivePreview(
    state: MewLivePreviewState,
    modifier: Modifier = Modifier,
) {
    val tokens = MaterialTheme.nuvio
    val colorScheme = MaterialTheme.colorScheme
    val enhanced = state.enhanced
    val details = state.details

    Column(modifier = modifier.fillMaxWidth()) {
        AnimatedContent(
            targetState = enhanced.cinematicDetailHeaderEnabled,
            label = "mew_details_header_preview",
        ) { cinematic ->
            if (!cinematic) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp)
                        .background(
                            Brush.verticalGradient(
                                listOf(
                                    colorScheme.primary.copy(alpha = 0.24f),
                                    tokens.colors.surfaceCard,
                                    tokens.colors.background,
                                ),
                            ),
                        )
                        .padding(12.dp),
                ) {
                    Column(
                        modifier = Modifier.align(Alignment.BottomCenter),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .width(78.dp)
                                .height(16.dp)
                                .clip(RoundedCornerShape(4.dp))
                                .background(tokens.colors.textPrimary.copy(alpha = 0.85f)),
                        )
                        Text(
                            text = "Sci-Fi \u2022 Drama \u2022 Mystery",
                            style = MaterialTheme.nuvioTypeScale.labelXs,
                            color = tokens.colors.textMuted,
                        )
                    }
                }
            } else {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(14.dp)
                            .background(tokens.colors.backgroundAmoled),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(74.dp)
                            .background(
                                Brush.linearGradient(
                                    listOf(colorScheme.primary.copy(alpha = 0.30f), tokens.colors.surfaceCard),
                                ),
                            ),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp)
                                .align(Alignment.BottomCenter)
                                .background(Brush.verticalGradient(listOf(Color.Transparent, tokens.colors.overlayScrim.copy(alpha = 0.3f)))),
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 8.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(end = 22.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            when (enhanced.cinematicHeaderContentMode) {
                                CinematicHeaderContentMode.Productions -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        repeat(2) {
                                            Box(
                                                modifier = Modifier
                                                    .size(width = 40.dp, height = 13.dp)
                                                    .clip(RoundedCornerShape(4.dp))
                                                    .background(tokens.colors.textPrimary.copy(alpha = 0.18f)),
                                            )
                                        }
                                    }
                                }
                                CinematicHeaderContentMode.WhereToWatch -> {
                                    Row(
                                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        repeat(3) {
                                            Box(
                                                modifier = Modifier
                                                    .size(14.dp)
                                                    .clip(RoundedCornerShape(3.dp))
                                                    .background(colorScheme.primary.copy(alpha = 0.45f)),
                                            )
                                        }
                                        Text(
                                            text = "JustWatch",
                                            style = MaterialTheme.nuvioTypeScale.labelXs,
                                            color = tokens.colors.textMuted,
                                        )
                                    }
                                }
                                CinematicHeaderContentMode.Hidden -> Unit
                            }
                            Text(
                                text = "Severance",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                color = tokens.colors.textPrimary,
                            )
                            Text(
                                text = "2022 \u2022 2 Seasons \u2022 TV-MA \u2022 8.7",
                                style = MaterialTheme.nuvioTypeScale.labelXs,
                                color = tokens.colors.textSecondary,
                            )
                        }
                        if (enhanced.cinematicHeaderContentMode != CinematicHeaderContentMode.Hidden) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = null,
                                tint = tokens.colors.textMuted,
                                modifier = Modifier.align(Alignment.TopEnd).size(15.dp),
                            )
                        }
                    }
                }
            }
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (enhanced.nuvioReadEnabled && !enhanced.cinematicDetailHeaderEnabled) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(tokens.colors.surfaceCard.copy(alpha = 0.85f))
                        .border(tokens.borders.hairline, colorScheme.primary.copy(alpha = 0.35f), RoundedCornerShape(10.dp))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "OVERVIEW",
                            style = MaterialTheme.nuvioTypeScale.labelXs,
                            fontWeight = FontWeight.Bold,
                            color = colorScheme.primary,
                        )
                        Text(
                            text = "IMDb 8.7 • 2 Seasons",
                            style = MaterialTheme.nuvioTypeScale.labelXs,
                            color = tokens.colors.textMuted,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.92f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.colors.textPrimary.copy(alpha = 0.5f)),
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(0.68f)
                            .height(5.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.colors.textMuted.copy(alpha = 0.45f)),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Episodes",
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    fontWeight = FontWeight.Bold,
                    color = tokens.colors.textPrimary,
                )
                if (details.iconActionRow) {
                    Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = null,
                        tint = tokens.colors.textMuted,
                        modifier = Modifier.size(13.dp),
                    )
                }
            }

            AnimatedContent(
                targetState = details.episodeCardStyle,
                label = "mew_details_episode_style",
            ) { style ->
                when (style) {
                    MetaEpisodeCardStyle.Horizontal -> {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            repeat(2) { index ->
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(64.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.colors.surfaceCard)
                                        .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(8.dp)),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(listOf(Color.Transparent, tokens.colors.overlayScrim.copy(alpha = 0.8f)))),
                                    )
                                    Text(
                                        text = "S1 E${index + 1}",
                                        style = MaterialTheme.nuvioTypeScale.labelXs,
                                        color = tokens.colors.playerControlsForeground,
                                        modifier = Modifier
                                            .align(Alignment.TopStart)
                                            .padding(5.dp)
                                            .clip(RoundedCornerShape(4.dp))
                                            .background(tokens.colors.overlayScrim.copy(alpha = 0.7f))
                                            .padding(horizontal = 4.dp, vertical = 1.dp),
                                    )
                                    if (details.episodeRatingsVisibility.showRatings) {
                                        Text(
                                            text = "★ ${if (index == 0) "8.8" else "9.1"}",
                                            style = MaterialTheme.nuvioTypeScale.labelXs,
                                            color = colorScheme.primary,
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(5.dp)
                                                .clip(RoundedCornerShape(4.dp))
                                                .background(tokens.colors.overlayScrim.copy(alpha = 0.72f))
                                                .padding(horizontal = 4.dp, vertical = 1.dp),
                                        )
                                    }
                                    if (index == 0) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.BottomStart)
                                                .fillMaxWidth(0.55f)
                                                .height(2.5.dp)
                                                .background(colorScheme.primary),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    MetaEpisodeCardStyle.List -> {
                        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            repeat(2) { index ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(38.dp)
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(tokens.colors.surfaceCard)
                                        .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(8.dp)),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(64.dp)
                                            .fillMaxHeight()
                                            .background(tokens.colors.surface),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "E${index + 1}",
                                            style = MaterialTheme.nuvioTypeScale.labelXs,
                                            color = tokens.colors.textPrimary,
                                        )
                                    }
                                    Column(
                                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                                        verticalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.58f)
                                                .height(6.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(tokens.colors.textPrimary.copy(alpha = 0.7f)),
                                        )
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(0.38f)
                                                .height(4.dp)
                                                .clip(RoundedCornerShape(3.dp))
                                                .background(tokens.colors.textMuted.copy(alpha = 0.5f)),
                                        )
                                    }
                                    if (details.episodeRatingsVisibility.showRatings) {
                                        Text(
                                            text = "★ ${if (index == 0) "8.8" else "9.1"}",
                                            style = MaterialTheme.nuvioTypeScale.labelXs,
                                            color = colorScheme.primary,
                                            modifier = Modifier.padding(end = 8.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
