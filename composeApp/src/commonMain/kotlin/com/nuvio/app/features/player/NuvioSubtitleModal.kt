package com.nuvio.app.features.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvio
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.addon_title
import nuvio.composeapp.generated.resources.compose_player_built_in
import nuvio.composeapp.generated.resources.compose_player_no_subtitles_found
import nuvio.composeapp.generated.resources.compose_player_none
import nuvio.composeapp.generated.resources.compose_player_style
import nuvio.composeapp.generated.resources.compose_player_subtitles
import org.jetbrains.compose.resources.stringResource

private enum class MewSubtitleRailTab {
    BuiltIn,
    Addons,
    Style,
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun NuvioSubtitleModal(
    visible: Boolean,
    subtitleTracks: List<SubtitleTrack>,
    selectedSubtitleIndex: Int,
    addonSubtitles: List<AddonSubtitle>,
    selectedAddonSubtitleId: String?,
    isLoadingAddonSubtitles: Boolean,
    subtitleStyle: SubtitleStyleState,
    supportsAssStyleCustomization: Boolean,
    subtitleDelayMs: Int,
    selectedAddonSubtitle: AddonSubtitle?,
    subtitleAutoSyncState: SubtitleAutoSyncUiState,
    onBuiltInTrackSelected: (Int) -> Unit,
    onAddonSubtitleSelected: (AddonSubtitle) -> Unit,
    onStyleChanged: (SubtitleStyleState) -> Unit,
    onSubtitleDelayChanged: (Int) -> Unit,
    onSubtitleDelayReset: () -> Unit,
    onSyncByEarClick: () -> Unit,
    onAutoSyncCapture: () -> Unit,
    onAutoSyncCueSelected: (SubtitleSyncCue) -> Unit,
    onAutoSyncReload: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var activeTab by remember { mutableStateOf(MewSubtitleRailTab.BuiltIn) }

    PlayerOverlayScaffold(
        visible = visible,
        onDismiss = onDismiss,
        modifier = modifier,
        contentPadding = PaddingValues(start = 44.dp, end = 44.dp, top = 28.dp, bottom = 64.dp),
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val railWidth = minOf(maxWidth, 444.dp)
            val railMaxHeight = (maxHeight - 108.dp).coerceAtLeast(120.dp).coerceAtMost(560.dp)

            Column(
                modifier = Modifier
                    .width(railWidth)
                    .fillMaxHeight()
                    .align(Alignment.BottomStart),
                verticalArrangement = Arrangement.Bottom,
            ) {
                Text(
                    text = stringResource(Res.string.compose_player_subtitles),
                    color = Color.White,
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(bottom = 8.dp),
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(bottom = 10.dp),
                ) {
                    val tokens = MaterialTheme.nuvio
                    listOf(
                        MewSubtitleRailTab.BuiltIn to stringResource(Res.string.compose_player_built_in),
                        MewSubtitleRailTab.Addons to stringResource(Res.string.addon_title),
                        MewSubtitleRailTab.Style to stringResource(Res.string.compose_player_style),
                    ).forEach { (tab, label) ->
                        val selected = activeTab == tab
                        Box(
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(999.dp))
                                .background(
                                    if (selected) MaterialTheme.colorScheme.primary
                                    else tokens.colors.playerControlsForeground.copy(alpha = 0.14f),
                                )
                                .selectable(
                                    selected = selected,
                                    role = Role.Tab,
                                    onClick = { activeTab = tab },
                                )
                                .padding(horizontal = 16.dp, vertical = 10.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = label,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = if (selected) MaterialTheme.colorScheme.onPrimary else Color.White,
                            )
                        }
                    }
                }

                when (activeTab) {
                    MewSubtitleRailTab.BuiltIn -> {
                        LazyColumn(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = railMaxHeight),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                            contentPadding = PaddingValues(vertical = 4.dp),
                        ) {
                            item(key = "subtitle_none", contentType = "subtitle_row") {
                                NuvioSubtitleRow(
                                    title = stringResource(Res.string.compose_player_none),
                                    subtitle = null,
                                    isSelected = selectedSubtitleIndex < 0 && selectedAddonSubtitleId == null,
                                    onClick = { onBuiltInTrackSelected(-1) },
                                )
                            }
                            items(subtitleTracks, key = { "${it.index}:${it.id}" }, contentType = { "subtitle_row" }) { track ->
                                NuvioSubtitleRow(
                                    title = track.label.takeIf { it.isNotBlank() }
                                        ?: track.language?.uppercase()
                                        ?: "Track ${track.index + 1}",
                                    subtitle = track.language?.uppercase(),
                                    isSelected = track.index == selectedSubtitleIndex && selectedAddonSubtitleId == null,
                                    onClick = { onBuiltInTrackSelected(track.index) },
                                )
                            }
                        }
                    }
                    MewSubtitleRailTab.Addons -> {
                        if (isLoadingAddonSubtitles && addonSubtitles.isEmpty()) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 24.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(24.dp),
                                    color = MaterialTheme.colorScheme.primary,
                                    strokeWidth = 2.dp,
                                )
                            }
                        } else if (addonSubtitles.isEmpty()) {
                            Text(
                                text = stringResource(Res.string.compose_player_no_subtitles_found),
                                color = Color.White.copy(alpha = 0.7f),
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(top = 8.dp, bottom = 16.dp),
                            )
                        } else {
                            LazyColumn(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = railMaxHeight),
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                contentPadding = PaddingValues(vertical = 4.dp),
                            ) {
                                items(addonSubtitles, key = { it.id }, contentType = { "subtitle_row" }) { sub ->
                                    NuvioSubtitleRow(
                                        title = sub.addonName ?: sub.display,
                                        subtitle = listOfNotNull(
                                            sub.language.uppercase(),
                                            sub.label?.takeIf { it.isNotBlank() },
                                        ).joinToString(" · "),
                                        isSelected = sub.id == selectedAddonSubtitleId,
                                        onClick = { onAddonSubtitleSelected(sub) },
                                    )
                                }
                            }
                        }
                    }
                    MewSubtitleRailTab.Style -> {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = railMaxHeight)
                                .verticalScroll(rememberScrollState()),
                        ) {
                            SubtitleStylePanel(
                                style = subtitleStyle,
                                subtitleDelayMs = subtitleDelayMs,
                                selectedAddonSubtitle = selectedAddonSubtitle,
                                subtitleAutoSyncState = subtitleAutoSyncState,
                                isCompact = true,
                                showHeader = false,
                                onStyleChanged = onStyleChanged,
                                onSubtitleDelayChanged = onSubtitleDelayChanged,
                                onSubtitleDelayReset = onSubtitleDelayReset,
                                onSyncByEarClick = onSyncByEarClick,
                                onAutoSyncCapture = onAutoSyncCapture,
                                onAutoSyncCueSelected = onAutoSyncCueSelected,
                                onAutoSyncReload = onAutoSyncReload,
                                supportsAssStyleCustomization = supportsAssStyleCustomization,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun NuvioSubtitleRow(
    title: String,
    subtitle: String?,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val tokens = MaterialTheme.nuvio
    val shape = RoundedCornerShape(10.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .heightIn(min = 48.dp)
            .background(
                if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.24f)
                else tokens.colors.playerControlsForeground.copy(alpha = 0.08f),
            )
            .selectable(
                selected = isSelected,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = tokens.colors.playerControlsForeground,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = tokens.colors.playerControlsForeground.copy(alpha = 0.72f),
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (isSelected) {
            Icon(
                imageVector = Icons.Rounded.Check,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}
