package com.nuvio.app.features.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Notifications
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

@Composable
internal fun MewHomeLivePreview(
    state: MewLivePreviewState,
    modifier: Modifier = Modifier,
) {
    val enhanced = state.enhanced
    val tokens = MaterialTheme.nuvio
    val primary = MaterialTheme.colorScheme.primary
    val showEnhanced = enhanced.enhancedHomeFeaturesEnabled

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (showEnhanced && enhanced.profileStatsEnabled) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                HomeStatMiniPill("12h Watched", Modifier.weight(1f))
                HomeStatMiniPill("4 Active", Modifier.weight(1f))
                if (enhanced.libraryHealthEnabled) {
                    HomeStatMiniPill("Health 98%", Modifier.weight(1f))
                }
            }
        }

        // Continue Watching row wireframe
        Column(verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(
                text = "Continue Watching",
                style = MaterialTheme.nuvioTypeScale.labelXs,
                fontWeight = FontWeight.Bold,
                color = tokens.colors.textPrimary,
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                repeat(2) { index ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(62.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(tokens.colors.surfaceCard)
                            .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(8.dp))
                            .padding(6.dp),
                    ) {
                        if (enhanced.showContinueWatchingReadyBadge) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .clip(RoundedCornerShape(4.dp))
                                    .background(if (index == 0) Color(0xFF1D4ED8) else tokens.colors.background.copy(alpha = 0.85f))
                                    .padding(horizontal = 4.dp, vertical = 1.dp),
                            ) {
                                Text(
                                    text = if (index == 0) "New Episode" else "Up Next",
                                    style = MaterialTheme.nuvioTypeScale.labelXs,
                                    color = Color.White,
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth(if (index == 0) 0.68f else 0.35f)
                                .height(3.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(primary),
                        )
                    }
                }
            }
        }

        if (showEnhanced && enhanced.nuvioConciergeEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(tokens.colors.surface)
                    .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, tint = primary, modifier = Modifier.size(14.dp))
                    Text(
                        text = if (enhanced.smartResumeEnabled) "Smart Resume Ready" else "Mew Concierge",
                        style = MaterialTheme.nuvioTypeScale.labelXs,
                        fontWeight = FontWeight.SemiBold,
                        color = tokens.colors.textPrimary,
                    )
                }
                if (enhanced.releaseRadarHomeSignalsEnabled) {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(999.dp))
                            .background(primary.copy(alpha = 0.16f))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Icon(Icons.Rounded.Notifications, null, tint = primary, modifier = Modifier.size(11.dp))
                        Text(
                            text = if (enhanced.releaseRadarDigestEnabled) "Digest" else "2 Tonight",
                            style = MaterialTheme.nuvioTypeScale.labelXs,
                            color = primary,
                        )
                    }
                }
            }
        }

        if (showEnhanced && enhanced.smartShelvesEnabled && !enhanced.quietHomeModeEnabled) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        Brush.horizontalGradient(
                            listOf(tokens.colors.surfaceCard, primary.copy(alpha = 0.16f)),
                        ),
                    )
                    .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(12.dp))
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "Smart Shelf Composer",
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    fontWeight = FontWeight.SemiBold,
                    color = tokens.colors.textPrimary,
                )
                Box(
                    modifier = Modifier
                        .width(42.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(primary.copy(alpha = 0.25f)),
                )
            }
        }
    }
}

@Composable
private fun HomeStatMiniPill(label: String, modifier: Modifier = Modifier) {
    val tokens = MaterialTheme.nuvio
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(8.dp))
            .background(tokens.colors.surface)
            .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(8.dp))
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            style = MaterialTheme.nuvioTypeScale.labelXs,
            color = tokens.colors.textSecondary,
            maxLines = 1,
        )
    }
}
