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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LiveTv
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.core.ui.nuvioTypeScale

@Composable
internal fun MewAppLivePreview(
    state: MewLivePreviewState,
    modifier: Modifier = Modifier,
) {
    val enhanced = state.enhanced
    val tokens = MaterialTheme.nuvio
    val primary = MaterialTheme.colorScheme.primary

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // System Status Bar representation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(22.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(tokens.colors.surface)
                .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(6.dp))
                .padding(horizontal = 10.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (enhanced.statusBarVisible) {
                Text("10:42", style = MaterialTheme.nuvioTypeScale.labelXs, color = tokens.colors.textPrimary)
                Text("5G  88%", style = MaterialTheme.nuvioTypeScale.labelXs, color = tokens.colors.textSecondary)
            } else {
                Text(
                    text = "Edge-to-edge (Status bar hidden)",
                    style = MaterialTheme.nuvioTypeScale.labelXs,
                    color = tokens.colors.textMuted,
                )
            }
        }

        // Bottom Navigation Bar representation
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(tokens.colors.surfaceCard)
                .border(tokens.borders.hairline, tokens.colors.borderSubtle, RoundedCornerShape(12.dp))
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(Icons.Rounded.Home, null, tint = primary, modifier = Modifier.size(18.dp))
            Icon(Icons.Rounded.Search, null, tint = tokens.colors.textMuted, modifier = Modifier.size(18.dp))
            Icon(Icons.Rounded.VideoLibrary, null, tint = tokens.colors.textMuted, modifier = Modifier.size(18.dp))
            if (state.liveTvNavigationEnabled) {
                Icon(Icons.Rounded.LiveTv, null, tint = tokens.colors.textMuted, modifier = Modifier.size(18.dp))
            }
            Box {
                Icon(Icons.Rounded.Settings, null, tint = tokens.colors.textMuted, modifier = Modifier.size(18.dp))
                if (enhanced.featureHighlightsEnabled) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(primary),
                    )
                }
            }
        }
    }
}
