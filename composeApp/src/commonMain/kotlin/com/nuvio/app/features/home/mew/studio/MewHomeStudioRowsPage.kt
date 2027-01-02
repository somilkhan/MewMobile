package com.nuvio.app.features.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.core.ui.MewPickerItem
import com.nuvio.app.core.ui.MewPickerTileShape
import com.nuvio.app.core.ui.MewStudioPreviewViewport
import com.nuvio.app.core.ui.MewStylePicker
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.MewCardStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.MewCardTitleLines
import com.nuvio.app.features.settings.MewEnumKnob
import com.nuvio.app.features.settings.MewKnobColumn
import com.nuvio.app.features.settings.MewQuickButtonStyle
import com.nuvio.app.features.settings.MewRowHeaderStyle
import com.nuvio.app.features.settings.MewRowItemCap
import com.nuvio.app.features.settings.MewRowOverride
import com.nuvio.app.features.settings.MewRowSpacing
import com.nuvio.app.features.settings.MewRowStyle
import com.nuvio.app.features.settings.MewSkeletonTint
import com.nuvio.app.features.settings.MewStudioCategoryPage
import com.nuvio.app.features.settings.MewStudioOption
import com.nuvio.app.features.settings.MewStudioPageScope
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewStudioSettings
import com.nuvio.app.features.settings.MewSwitchKnob
import com.nuvio.app.features.settings.MewTopTen
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsPage
import com.nuvio.app.features.settings.SettingsSection
import com.nuvio.app.features.home.components.HomePosterCard
import com.nuvio.app.features.settings.mewSummary
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Mew Studio › Rows & cards (OPTION_MATRIX §7 HC-00..06, HR-00..05, RK-01..09 except RK-10; §11 FB, SL-01).

internal val MewCardStyle.studioLabel: StringResource
    get() = when (this) {
        MewCardStyle.Classic -> Res.string.mew_studio_classic
        MewCardStyle.CaptionOverlay -> Res.string.mew_studio_hc_overlay
        MewCardStyle.CaptionStrip, MewCardStyle.MetaLine -> Res.string.mew_v2_hc_title_under
        MewCardStyle.ArtOnly -> Res.string.mew_studio_hc_art_only
        MewCardStyle.InfoCard -> Res.string.mew_studio_hc_info
        MewCardStyle.Ambient -> Res.string.mew_v2_hc_glass
        MewCardStyle.BackdropTitle -> Res.string.mew_v2_hc_backdrop
        MewCardStyle.Progress -> Res.string.mew_v2_hc_progress
    }

private val MewCardStyle.studioDescription: StringResource
    get() = when (this) {
        MewCardStyle.Classic -> Res.string.mew_studio_classic_desc
        MewCardStyle.CaptionOverlay -> Res.string.mew_studio_hc_overlay_desc
        MewCardStyle.CaptionStrip, MewCardStyle.MetaLine -> Res.string.mew_v2_hc_title_under_desc
        MewCardStyle.ArtOnly -> Res.string.mew_studio_hc_art_only_desc
        MewCardStyle.InfoCard -> Res.string.mew_studio_hc_info_desc
        MewCardStyle.Ambient -> Res.string.mew_v2_hc_glass_desc
        MewCardStyle.BackdropTitle -> Res.string.mew_v2_hc_backdrop_desc
        MewCardStyle.Progress -> Res.string.mew_v2_hc_progress_desc
    }

internal val MewRowStyle.studioLabel: StringResource
    get() = when (this) {
        MewRowStyle.Classic -> Res.string.mew_studio_classic
        MewRowStyle.SpotlightFirst -> Res.string.mew_studio_hr_spotlight
        MewRowStyle.CentrePeek -> Res.string.mew_studio_hr_peek
        MewRowStyle.TwoRowGrid -> Res.string.mew_studio_hr_grid
        MewRowStyle.ExpandOnTap -> Res.string.mew_studio_hr_expand
        MewRowStyle.Wall -> Res.string.mew_studio_hr_wall
    }

private val MewRowStyle.studioDescription: StringResource
    get() = when (this) {
        MewRowStyle.Classic -> Res.string.mew_studio_classic_desc
        MewRowStyle.SpotlightFirst -> Res.string.mew_studio_hr_spotlight_desc
        MewRowStyle.CentrePeek -> Res.string.mew_studio_hr_peek_desc
        MewRowStyle.TwoRowGrid -> Res.string.mew_studio_hr_grid_desc
        MewRowStyle.ExpandOnTap -> Res.string.mew_studio_hr_expand_desc
        MewRowStyle.Wall -> Res.string.mew_studio_hr_wall_desc
    }

private val MewTopTen.label: StringResource
    get() = when (this) {
        MewTopTen.Off -> Res.string.mew_studio_v_off
        MewTopTen.FirstRow -> Res.string.mew_studio_rk_top10_first
        MewTopTen.ChosenRows -> Res.string.mew_studio_rk_top10_chosen
    }

private val MewCardTitleLines.label: StringResource
    get() = if (this == MewCardTitleLines.One) Res.string.mew_studio_v_1 else Res.string.mew_studio_v_2

private val MewRowHeaderStyle.label: StringResource
    get() = when (this) {
        MewRowHeaderStyle.Classic -> Res.string.mew_studio_classic
        MewRowHeaderStyle.Large -> Res.string.mew_studio_v_large
        MewRowHeaderStyle.CompactWithCount -> Res.string.mew_studio_rk_header_compact
    }

private val MewRowItemCap.label: StringResource
    get() = when (this) {
        MewRowItemCap.All -> Res.string.mew_studio_v_all
        MewRowItemCap.Ten -> Res.string.mew_studio_v_10
        MewRowItemCap.Twenty -> Res.string.mew_studio_v_20
    }

private val MewRowSpacing.label: StringResource
    get() = when (this) {
        MewRowSpacing.Classic -> Res.string.mew_studio_classic
        MewRowSpacing.Tight -> Res.string.mew_studio_v_tight
        MewRowSpacing.Airy -> Res.string.mew_studio_v_airy
    }

/** Quick-button looks (FB-00..04), all with a Home consumer. */
internal val MEW_QUICK_BUTTON_STYLES = listOf(MewQuickButtonStyle.Off) + MEW_STUDIO_QUICK_BUTTONS

private val MewQuickButtonStyle.label: StringResource
    get() = when (this) {
        MewQuickButtonStyle.BackToTop -> Res.string.mew_studio_fb_back_top
        MewQuickButtonStyle.ShufflePick -> Res.string.mew_studio_fb_shuffle
        MewQuickButtonStyle.SearchShortcut -> Res.string.mew_studio_fb_search
        MewQuickButtonStyle.EdgeTab -> Res.string.mew_studio_fb_edge
        MewQuickButtonStyle.Off -> Res.string.mew_studio_v_off
    }

private val MewSkeletonTint.label: StringResource
    get() = if (this == MewSkeletonTint.Classic) Res.string.mew_studio_classic else Res.string.mew_studio_hx_tinted

/** First real Home catalog row, or null while Home loads. */
@Composable
internal fun rememberMewStudioPreviewSection(): HomeCatalogSection? {
    val state by HomeRepository.uiState.collectAsState()
    return state.sections.firstOrNull { it.items.isNotEmpty() }
}

/** The real Home row for [section] under the current `LocalMewStudio`; Classic falls back to the upstream cards. */
@Composable
internal fun MewStudioRowPreview(section: HomeCatalogSection, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth().padding(top = 12.dp)) {
        val handled = MewHomeStudioCatalogRow(
            section = section,
            entries = section.items,
            watchedKeys = emptySet(),
            fullyWatchedSeriesKeys = emptySet(),
            modifier = Modifier.fillMaxWidth(),
            sectionPadding = 16.dp,
            onViewAllClick = null,
            onPosterClick = null,
            onPosterLongClick = null,
        )
        if (!handled) {
            Text(
                text = section.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.nuvio.colors.textPrimary,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            )
            LazyRow(
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                userScrollEnabled = false,
            ) {
                items(section.items.take(6), key = { it.stableKey() }) { item -> HomePosterCard(item = item) }
            }
        }
    }
}

@Composable
private fun MewStudioEmptyPreview(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.mew_studio_mt_preview_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.nuvio.colors.textMuted,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/** Renders [content] with a modified effective look (picker tiles show one value each). */
@Composable
private fun WithLook(transform: (MewStudioSettings) -> MewStudioSettings, content: @Composable () -> Unit) {
    val current = LocalMewStudio.current
    CompositionLocalProvider(LocalMewStudio provides current.copy(settings = transform(current.settings))) { content() }
}

internal object MewHomeStudioRowsPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewStudioRows
    override val titleRes: StringResource = Res.string.mew_studio_page_rows
    override val descriptionRes: StringResource = Res.string.mew_studio_page_rows_desc
    override val icon: ImageVector get() = Icons.Rounded.ViewCarousel
    override val lookKeys: List<String> = listOf("cards", "rows", "home")

    private val d = MewStudioSettings()

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption("HC-00", Res.string.mew_studio_hc_style, isChanged = { it.cards.style != d.cards.style }),
        MewStudioOption("HR-00", Res.string.mew_studio_hr_style, isChanged = { it.rows.style != d.rows.style }),
        MewStudioOption("RK-01", Res.string.mew_studio_rk_top10, isChanged = { it.rows.topTen != d.rows.topTen }),
        MewStudioOption("RK-02", Res.string.mew_studio_rk_per_row, Res.string.mew_studio_rk_per_row_desc, advanced = true, isChanged = { it.rows.perRow.isNotEmpty() }),
        MewStudioOption("RK-03", Res.string.mew_studio_rk_title_lines, isChanged = { it.rows.titleLines != d.rows.titleLines }),
        MewStudioOption("RK-04", Res.string.mew_studio_rk_year, isChanged = { it.rows.showYear != d.rows.showYear }),
        MewStudioOption("RK-05", Res.string.mew_studio_rk_progress, Res.string.mew_studio_rk_progress_desc, isChanged = { it.rows.showProgress != d.rows.showProgress }),
        MewStudioOption("RK-06", Res.string.mew_studio_rk_see_all, isChanged = { it.rows.seeAllEndCard != d.rows.seeAllEndCard }),
        MewStudioOption("RK-07", Res.string.mew_studio_rk_header, isChanged = { it.rows.headerStyle != d.rows.headerStyle }),
        MewStudioOption("RK-08", Res.string.mew_studio_rk_cap, advanced = true, isChanged = { it.rows.itemCap != d.rows.itemCap }),
        MewStudioOption("RK-09", Res.string.mew_studio_rk_spacing, isChanged = { it.rows.spacing != d.rows.spacing }),
        MewStudioOption("FB-00", Res.string.mew_studio_fb_quick, isChanged = { it.home.quickButton != d.home.quickButton }),
        MewStudioOption("SL-01", Res.string.mew_studio_hx_skeleton_tint, advanced = true, isChanged = { it.home.skeletonTint != d.home.skeletonTint }),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val s = resolved.stored
        val parts = buildList {
            if (s.cards.style != d.cards.style) add(stringResource(s.cards.style.studioLabel))
            if (s.rows.style != d.rows.style) add(stringResource(s.rows.style.studioLabel))
            if (s.rows.topTen != d.rows.topTen) add(stringResource(Res.string.mew_studio_rk_top10))
            if (s.rows.headerStyle != d.rows.headerStyle) add(stringResource(s.rows.headerStyle.label))
            if (s.rows.spacing != d.rows.spacing) add(stringResource(s.rows.spacing.label))
            if (s.home.quickButton != d.home.quickButton) add(stringResource(s.home.quickButton.label))
        }
        return mewSummary(parts)
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        val section = rememberMewStudioPreviewSection()
        if (section == null) {
            MewStudioEmptyPreview(modifier)
            return
        }
        MewStudioPreviewViewport(modifier, virtualHeight = 420.dp) { MewStudioRowPreview(section) }
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        val section = rememberMewStudioPreviewSection()
        val s = scope.stored
        SettingsGroup(isTablet = scope.isTablet) {
            MewStylePicker(
                items = (listOf(MewCardStyle.Classic) + MEW_STUDIO_CARD_STYLES).map {
                    MewPickerItem(it, stringResource(it.studioLabel), stringResource(it.studioDescription), isClassic = it == MewCardStyle.Classic)
                },
                selected = s.cards.style.canonical(),
                onSelect = { v -> scope.update { it.copy(cards = it.cards.copy(style = v)) } },
                shape = MewPickerTileShape.Landscape,
                asList = scope.pickerAsList || section == null,
                tile = if (section == null) null else { style ->
                    WithLook({ it.copy(cards = it.cards.copy(style = style)) }) { MewStudioRowPreview(section) }
                },
            )
        }
        SettingsGroup(isTablet = scope.isTablet) {
            MewStylePicker(
                items = MewRowStyle.entries.map {
                    MewPickerItem(it, stringResource(it.studioLabel), stringResource(it.studioDescription), isClassic = it == MewRowStyle.Classic)
                },
                selected = s.rows.style,
                onSelect = { v -> scope.update { it.copy(rows = it.rows.copy(style = v)) } },
                shape = MewPickerTileShape.Landscape,
                asList = scope.pickerAsList || section == null,
                tile = if (section == null) null else { style ->
                    WithLook({ it.copy(rows = it.rows.copy(style = style)) }) { MewStudioRowPreview(section) }
                },
            )
        }
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewEnumKnob(
                    scope, "RK-01", stringResource(Res.string.mew_studio_rk_top10), null,
                    MewTopTen.entries, { it.label }, s.rows.topTen, d.rows.topTen,
                    { v -> scope.update { it.copy(rows = it.rows.copy(topTen = v)) } },
                )
                MewEnumKnob(
                    scope, "RK-03", stringResource(Res.string.mew_studio_rk_title_lines), null,
                    MewCardTitleLines.entries, { it.label }, s.rows.titleLines, d.rows.titleLines,
                    { v -> scope.update { it.copy(rows = it.rows.copy(titleLines = v)) } },
                )
                MewSwitchKnob(
                    scope, "RK-04", stringResource(Res.string.mew_studio_rk_year), null,
                    checked = s.rows.showYear ?: true, default = true,
                    onCheckedChange = { on -> scope.update { it.copy(rows = it.rows.copy(showYear = if (on) null else false)) } },
                )
                if (s.cards.style != MewCardStyle.Classic) {
                    MewSwitchKnob(
                        scope, "RK-05", stringResource(Res.string.mew_studio_rk_progress), stringResource(Res.string.mew_studio_rk_progress_desc),
                        checked = s.rows.showProgress, default = d.rows.showProgress,
                        onCheckedChange = { on -> scope.update { it.copy(rows = it.rows.copy(showProgress = on)) } },
                    )
                }
                MewSwitchKnob(
                    scope, "RK-06", stringResource(Res.string.mew_studio_rk_see_all), null,
                    checked = s.rows.seeAllEndCard, default = d.rows.seeAllEndCard,
                    onCheckedChange = { on -> scope.update { it.copy(rows = it.rows.copy(seeAllEndCard = on)) } },
                )
                MewEnumKnob(
                    scope, "RK-07", stringResource(Res.string.mew_studio_rk_header), null,
                    MewRowHeaderStyle.entries, { it.label }, s.rows.headerStyle, d.rows.headerStyle,
                    { v -> scope.update { it.copy(rows = it.rows.copy(headerStyle = v)) } },
                )
                MewEnumKnob(
                    scope, "RK-09", stringResource(Res.string.mew_studio_rk_spacing), null,
                    MewRowSpacing.entries, { it.label }, s.rows.spacing, d.rows.spacing,
                    { v -> scope.update { it.copy(rows = it.rows.copy(spacing = v)) } },
                )
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope, "RK-08", stringResource(Res.string.mew_studio_rk_cap), null,
                        MewRowItemCap.entries, { it.label }, s.rows.itemCap, d.rows.itemCap,
                        { v -> scope.update { it.copy(rows = it.rows.copy(itemCap = v)) } },
                    )
                }
                MewEnumKnob(
                    scope, "FB-00", stringResource(Res.string.mew_studio_fb_quick), null,
                    MEW_QUICK_BUTTON_STYLES, { it.label },
                    s.home.quickButton.takeIf { it in MEW_QUICK_BUTTON_STYLES } ?: MewQuickButtonStyle.Off, d.home.quickButton,
                    { v -> scope.update { it.copy(home = it.home.copy(quickButton = v)) } },
                )
                if (scope.showAdvanced) {
                    MewEnumKnob(
                        scope, "SL-01", stringResource(Res.string.mew_studio_hx_skeleton_tint), null,
                        MewSkeletonTint.entries, { it.label }, s.home.skeletonTint, d.home.skeletonTint,
                        { v -> scope.update { it.copy(home = it.home.copy(skeletonTint = v)) } },
                    )
                }
            }
        }
        if (scope.showAdvanced || s.rows.topTen == MewTopTen.ChosenRows) MewPerRowOverrides(scope)
    }
}

/** RK-02: per-row layout and numerals, keyed by the Home row key (never written into upstream row placement). */
@Composable
private fun MewPerRowOverrides(scope: MewStudioPageScope) {
    val state by HomeRepository.uiState.collectAsState()
    val rows = scope.stored.rows
    SettingsSection(title = stringResource(Res.string.mew_studio_rk_per_row), isTablet = scope.isTablet) {
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                if (state.sections.isEmpty()) {
                    Text(
                        text = stringResource(Res.string.mew_studio_rk_per_row_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.nuvio.colors.textMuted,
                        modifier = Modifier.padding(16.dp),
                    )
                }
                state.sections.forEach { section ->
                    val override = rows.perRow[section.key] ?: MewRowOverride()
                    val write: (MewRowOverride) -> Unit = { next ->
                        scope.update { settings ->
                            val map = settings.rows.perRow.toMutableMap()
                            if (next == MewRowOverride()) map.remove(section.key) else map[section.key] = next
                            settings.copy(rows = settings.rows.copy(perRow = map))
                        }
                    }
                    MewEnumKnob(
                        scope, "RK-02", section.title, null,
                        MewRowStyle.entries, { it.studioLabel }, override.style ?: rows.style, rows.style,
                        { v -> write(override.copy(style = v.takeIf { it != rows.style })) },
                    )
                    if (rows.topTen != MewTopTen.Off) {
                        MewSwitchKnob(
                            scope, "RK-02", stringResource(Res.string.mew_studio_rk_per_row_numerals), section.title,
                            checked = rows.topTenFor(section.key, isFirstRow = state.sections.firstOrNull()?.key == section.key),
                            default = false,
                            onCheckedChange = { on -> write(override.copy(topTen = on)) },
                        )
                    }
                }
            }
        }
    }
}
