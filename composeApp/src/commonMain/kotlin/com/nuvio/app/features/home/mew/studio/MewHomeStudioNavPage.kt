package com.nuvio.app.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Navigation
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.MewPickerItem
import com.nuvio.app.core.ui.MewPickerTileShape
import com.nuvio.app.core.ui.MewStudioPreviewViewport
import com.nuvio.app.core.ui.MewStylePicker
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.MewEnumKnob
import com.nuvio.app.features.settings.MewKnobColumn
import com.nuvio.app.features.settings.MewNavSearchSide
import com.nuvio.app.features.settings.MewNavStyle
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.MewStudioCategoryPage
import com.nuvio.app.features.settings.MewStudioOption
import com.nuvio.app.features.settings.MewStudioPageScope
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewStudioSettings
import com.nuvio.app.features.settings.NavBarPosition
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsPage
import com.nuvio.app.features.settings.ThemeSettingsRepository
import com.nuvio.app.features.settings.mewSummary
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Mew Studio › Navigation (OPTION_MATRIX §8 NV-00..05, NK-01). Scroll behaviour (MO-02) lives on the Motion page.

internal val MewNavStyle.studioLabel: StringResource
    get() = when (this) {
        MewNavStyle.Classic -> Res.string.mew_studio_classic
        MewNavStyle.SplitSearch, MewNavStyle.ProfileEnd -> Res.string.mew_studio_nv_split
        MewNavStyle.IconDock -> Res.string.mew_studio_nv_dock
        MewNavStyle.MinimalUnderline -> Res.string.mew_v2_nv_docked
        MewNavStyle.Orb -> Res.string.mew_studio_nv_orb
        MewNavStyle.ExpandingLabel -> Res.string.mew_v2_nv_expanding
        MewNavStyle.SideRail -> Res.string.mew_v2_nv_rail
    }

private val MewNavStyle.studioDescription: StringResource
    get() = when (this) {
        MewNavStyle.Classic -> Res.string.mew_studio_nv_classic_preview
        MewNavStyle.SplitSearch, MewNavStyle.ProfileEnd -> Res.string.mew_studio_nv_split_desc
        MewNavStyle.IconDock -> Res.string.mew_v2_nv_dock_desc
        MewNavStyle.MinimalUnderline -> Res.string.mew_v2_nv_docked_desc
        MewNavStyle.Orb -> Res.string.mew_studio_nv_orb_desc
        MewNavStyle.ExpandingLabel -> Res.string.mew_v2_nv_expanding_desc
        MewNavStyle.SideRail -> Res.string.mew_v2_nv_rail_desc
    }

private val MewNavSearchSide.label: StringResource
    get() = if (this == MewNavSearchSide.Start) Res.string.mew_studio_v_start else Res.string.mew_studio_v_end

@Composable
private fun MewStudioNavStage(style: MewNavStyle, side: MewNavSearchSide, modifier: Modifier = Modifier) {
    Box(
        modifier.fillMaxSize().background(MaterialTheme.nuvio.colors.background),
        contentAlignment = Alignment.BottomCenter,
    ) {
        if (style == MewNavStyle.Classic) {
            Text(
                text = stringResource(Res.string.mew_studio_nv_classic_preview),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.nuvio.colors.textMuted,
                textAlign = TextAlign.Center,
                modifier = Modifier.align(Alignment.Center).padding(24.dp),
            )
        } else {
            MewHomeStudioNavPreview(style, side, Modifier.padding(bottom = 16.dp))
        }
    }
}

internal object MewHomeStudioNavPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewStudioNav
    override val titleRes: StringResource = Res.string.mew_studio_page_nav
    override val descriptionRes: StringResource = Res.string.mew_studio_page_nav_desc
    override val icon: ImageVector get() = Icons.Rounded.Navigation
    override val lookKeys: List<String> = listOf("nav")

    private val d = MewStudioSettings().nav

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption("NV-00", Res.string.mew_studio_nv_style, isChanged = { it.nav.style != d.style }),
        MewStudioOption("NK-01", Res.string.mew_studio_nk_search_side, isChanged = { it.nav.searchSide != d.searchSide }),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val n = resolved.stored.nav
        return mewSummary(
            buildList {
                if (n.style != d.style) add(stringResource(n.style.studioLabel))
                if (n.searchSide != d.searchSide) add(stringResource(n.searchSide.label))
            },
        )
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        MewStudioPreviewViewport(modifier, virtualHeight = 420.dp, anchor = Alignment.BottomCenter) {
            MewStudioNavStage(resolved.nav.style, resolved.nav.searchSide)
        }
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        val position by ThemeSettingsRepository.navBarPosition.collectAsState()
        val needs = if (position == NavBarPosition.TOP) stringResource(Res.string.mew_studio_nv_needs) else null
        val n = scope.stored.nav
        SettingsGroup(isTablet = scope.isTablet) {
            MewStylePicker(
                items = (listOf(MewNavStyle.Classic) + MEW_STUDIO_NAV_STYLES).map {
                    MewPickerItem(
                        value = it,
                        label = stringResource(it.studioLabel),
                        description = stringResource(it.studioDescription),
                        isClassic = it == MewNavStyle.Classic,
                        needs = if (it == MewNavStyle.Classic) null else needs,
                    )
                },
                selected = n.style.canonical(),
                onSelect = { v -> scope.update { it.copy(nav = it.nav.copy(style = v)) } },
                shape = MewPickerTileShape.Landscape,
                asList = scope.pickerAsList,
                tile = { style -> MewStudioNavStage(style, n.searchSide) },
            )
        }
        if (n.style.canonical() in setOf(MewNavStyle.SplitSearch, MewNavStyle.Orb, MewNavStyle.SideRail)) {
            SettingsGroup(isTablet = scope.isTablet) {
                MewKnobColumn {
                    MewEnumKnob(
                        scope, "NK-01", stringResource(Res.string.mew_studio_nk_search_side), null,
                        MewNavSearchSide.entries, { it.label }, n.searchSide, d.searchSide,
                        { v -> scope.update { it.copy(nav = it.nav.copy(searchSide = v)) } },
                    )
                }
            }
        }
    }
}
