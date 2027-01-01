package com.nuvio.app.features.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BookmarkAdd
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.nuvio
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.pluralStringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Top of the single Mew Studio entry: a stable live thumbnail of the current Home hero, what the look is
 * right now (Default / preset / saved look / N areas changed) and one-tap presets. Fixed height so nothing
 * below it jumps when the look changes; the thumbnail cross-fades only when its look actually changes.
 */
/** Hub hero tile: the Home hero region of the 360×640 preview (360×420dp). */
internal const val MewHubHeroTileAspect: Float = 360f / 420f

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MewHubLookCard(isTablet: Boolean, onPageChange: (SettingsPage) -> Unit) {
    LaunchedEffect(Unit) {
        MewHubReturn.sourcePage = null
        mewRunStudioMigrations()
    }
    val tokens = MaterialTheme.nuvio
    val resolved = LocalMewStudio.current
    val hero = remember { MewStudioCategories.all.firstOrNull { it.page == SettingsPage.MewHero && it.hasPreview } }
    val stored = resolved.stored
    val preset = MewStudioLooks.appliedPreset(stored, resolved.legacy)
    val saved = if (preset == null) MewStudioLooks.appliedSavedLook(stored) else null
    val changed = MewStudioLookOps.changedCount(stored)
    val status = when {
        preset == MewStudioPreset.Classic -> stringResource(Res.string.mew_hub_look_default)
        preset != null -> stringResource(Res.string.mew_hub_look_preset, stringResource(preset.titleRes))
        saved != null -> saved.name
        else -> pluralStringResource(Res.plurals.mew_hub_look_changed, changed, changed)
    }
    val appliedFormat = stringResource(Res.string.mew_hub_preset_applied, "%s")
    val nextName = stringResource(Res.string.mew_hub_user_look_name, MewStudioLooks.nextUserLookNumber(stored))
    val savedMessage = stringResource(Res.string.mew_hub_preset_saved, nextName)
    val presetTitles = MewStudioPreset.entries.associateWith { stringResource(it.titleRes) }
    val horizontal = if (isTablet) 20.dp else 16.dp

    // Review cycle 1: every changed area by name, not just "N areas changed".
    val changedAreas = remember(stored) {
        MewStudioCategories.all.filter { it.lookKeys.isNotEmpty() && MewStudioLookOps.changedKeys(stored, it.lookKeys).isNotEmpty() }
    }
    val changedNames = changedAreas.map { stringResource(it.titleRes) }.distinct()

    com.nuvio.app.features.settings.MewHubSection(title = stringResource(Res.string.mew_hub_your_look), isTablet = isTablet) {
        SettingsGroup(isTablet = isTablet) {
            Column(Modifier.fillMaxWidth().padding(vertical = 16.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isTablet) 200.dp else 160.dp)
                        .padding(horizontal = horizontal),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (hero != null) {
                        // Review cycle 1: the tile shows the hero only (its own aspect), cropped from the top
                        // of the 9:16 Home preview instead of a shrunken full screen.
                        Box(
                            Modifier
                                .fillMaxHeight()
                                .aspectRatio(MewHubHeroTileAspect)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClickLabel = stringResource(hero.titleRes)) { onPageChange(hero.page) },
                        ) {
                            MewStudioPreviewFrame(
                                category = hero,
                                shown = resolved,
                                label = null,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .wrapContentHeight(Alignment.Top, unbounded = true)
                                    .aspectRatio(9f / 16f),
                                corner = 0.dp,
                            )
                        }
                        Spacer(Modifier.width(16.dp))
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = status,
                            style = MaterialTheme.typography.titleMedium,
                            color = tokens.colors.textPrimary,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (preset == null && saved == null && changedNames.isNotEmpty()) {
                            Text(
                                text = changedNames.joinToString(" · "),
                                style = MaterialTheme.typography.bodyMedium,
                                color = tokens.colors.textPrimary.copy(alpha = 0.86f),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        if (hero != null) {
                            // ec5b577f5 hub_1: the generic description line made this card read as four unrelated
                            // lines and the hero link was a text-height target. Status, changed areas, then one
                            // >=48dp action that opens the hero page.
                            Box(
                                modifier = Modifier
                                    .heightIn(min = 48.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onPageChange(hero.page) },
                                contentAlignment = Alignment.CenterStart,
                            ) {
                                Text(
                                    text = stringResource(hero.titleRes) + "  ›",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = tokens.colors.accent,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    text = stringResource(Res.string.mew_hub_presets_label),
                    style = MaterialTheme.typography.labelLarge,
                    color = tokens.colors.textMuted,
                    modifier = Modifier.padding(horizontal = horizontal),
                )
                LazyRow(
                    modifier = Modifier.fillMaxWidth().height(56.dp),
                    contentPadding = PaddingValues(horizontal = horizontal),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    items(MewStudioPreset.entries, key = { it.name }) { option ->
                        val title = presetTitles.getValue(option)
                        FilterChip(
                            selected = option == preset,
                            onClick = {
                                if (option != preset) {
                                    mewApplyStudioPresetWithUndo(option, appliedFormat.replace("%s", title))
                                }
                            },
                            label = { Text(title, maxLines = 1) },
                        )
                    }
                    item(key = "save_current") {
                        AssistChip(
                            onClick = { mewSaveCurrentLook(nextName, savedMessage) },
                            enabled = stored.presets.size < MewStudioSettings.MAX_PRESETS,
                            label = { Text(stringResource(Res.string.mew_hub_preset_save), maxLines = 1) },
                            leadingIcon = {
                                Icon(
                                    Icons.Rounded.BookmarkAdd,
                                    contentDescription = null,
                                    modifier = Modifier.width(AssistChipDefaults.IconSize),
                                )
                            },
                        )
                    }
                }
                Box(Modifier.padding(horizontal = horizontal)) { MewStudioUndoBar() }
            }
        }
    }
}
