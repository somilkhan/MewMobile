package com.nuvio.app.features.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.Audiotrack
import androidx.compose.material.icons.rounded.BatteryFull
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.Subtitles
import androidx.compose.material.icons.rounded.Wifi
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioTypeScale

@Composable
internal fun MewPlayerLivePreview(
    state: MewLivePreviewState,
    modifier: Modifier = Modifier,
) {
    val enhanced = state.enhanced
    val player = state.player
    val tokens = MaterialTheme.nuvio
    val primary = MaterialTheme.colorScheme.primary

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .background(
                Brush.verticalGradient(
                    listOf(tokens.colors.backgroundAmoled, tokens.colors.surface, tokens.colors.background),
                ),
            )
            .padding(10.dp),
    ) {
        // Top-center status overlay pill
        AnimatedVisibility(
            visible = enhanced.playerStatusOverlayEnabled,
            modifier = Modifier.align(Alignment.TopCenter),
        ) {
            Row(
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .background(tokens.colors.playerControlsBackground.copy(alpha = 0.45f))
                    .border(0.5.dp, tokens.colors.borderSubtle, RoundedCornerShape(999.dp))
                    .padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(Icons.Rounded.Wifi, null, tint = tokens.colors.playerControlsForeground, modifier = Modifier.size(11.dp))
                Text("10:42", style = MaterialTheme.nuvioTypeScale.labelXs, color = tokens.colors.playerControlsForeground)
                Icon(Icons.Rounded.BatteryFull, null, tint = tokens.colors.playerControlsForeground, modifier = Modifier.size(11.dp))
                if (player.showEndTime) {
                    Icon(Icons.Rounded.AccessTime, null, tint = tokens.colors.playerControlsForeground.copy(alpha = 0.8f), modifier = Modifier.size(11.dp))
                    Text("Ends 11:24", style = MaterialTheme.nuvioTypeScale.labelXs, color = tokens.colors.playerControlsForeground.copy(alpha = 0.85f))
                }
            }
        }

        // Center-right style preview card showing Subtitle & Audio modal style
        Row(
            modifier = Modifier
                .align(Alignment.Center)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            SelectorStyleMiniCard(
                icon = Icons.Rounded.Subtitles,
                title = "Subtitles",
                styleLabel = enhanced.subtitleSelectorStyle.name,
                isEnhanced = enhanced.subtitleSelectorStyle == NuvioSubtitleSelectorStyle.Enhanced,
            )
            SelectorStyleMiniCard(
                icon = Icons.Rounded.Audiotrack,
                title = "Audio",
                styleLabel = enhanced.audioSelectorStyle.name,
                isEnhanced = enhanced.audioSelectorStyle == NuvioAudioSelectorStyle.Enhanced,
            )
        }

        // Bottom OSD bar + optional Next Episode button
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(3.dp)
                    .clip(RoundedCornerShape(999.dp))
                    .background(tokens.colors.playerControlsForeground.copy(alpha = 0.22f)),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.42f)
                        .height(3.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(primary),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.PlayArrow, null, tint = tokens.colors.playerControlsForeground, modifier = Modifier.size(16.dp))
                    Text(
                        text = if (player.showEndTime && !enhanced.playerStatusOverlayEnabled) {
                            "18:24 / 42:10 • Ends 11:24"
                        } else {
                            "18:24 / 42:10"
                        },
                        style = MaterialTheme.nuvioTypeScale.labelXs,
                        color = tokens.colors.playerControlsForeground.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    if (enhanced.nextEpisodeButtonEnabled) {
                        Row(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(primary.copy(alpha = 0.24f))
                                .border(0.5.dp, primary.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                                .padding(horizontal = 6.dp, vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Icon(Icons.Rounded.SkipNext, null, tint = tokens.colors.playerControlsForeground, modifier = Modifier.size(12.dp))
                            Text("Next", style = MaterialTheme.nuvioTypeScale.labelXs, color = tokens.colors.playerControlsForeground)
                        }
                    }

                }
            }
        }
    }
}

@Composable
private fun SelectorStyleMiniCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    styleLabel: String,
    isEnhanced: Boolean,
) {
    val tokens = MaterialTheme.nuvio
    val primary = MaterialTheme.colorScheme.primary
    Column(
        modifier = Modifier
            .width(122.dp)
            .clip(RoundedCornerShape(if (isEnhanced) 12.dp else 8.dp))
            .background(if (isEnhanced) tokens.colors.surface.copy(alpha = 0.92f) else tokens.colors.playerControlsBackground.copy(alpha = 0.65f))
            .border(0.5.dp, if (isEnhanced) primary.copy(alpha = 0.45f) else tokens.colors.borderSubtle, RoundedCornerShape(if (isEnhanced) 12.dp else 8.dp))
            .padding(8.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(icon, null, tint = primary, modifier = Modifier.size(12.dp))
            Text(
                text = "$title \u00B7 $styleLabel",
                style = MaterialTheme.nuvioTypeScale.labelXs,
                fontWeight = FontWeight.SemiBold,
                color = tokens.colors.playerControlsForeground,
                maxLines = 1,
            )
        }
        if (isEnhanced) {
            Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(6.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(if (idx == 0) primary else tokens.colors.playerControlsForeground.copy(alpha = 0.18f)),
                    )
                }
            }
        } else {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(10.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(tokens.colors.playerControlsForeground.copy(alpha = 0.14f)),
                    )
                }
            }
        }
    }
}
