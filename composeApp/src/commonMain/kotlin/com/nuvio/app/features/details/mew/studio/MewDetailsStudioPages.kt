package com.nuvio.app.features.details

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Notes
import androidx.compose.material.icons.rounded.Tv
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.vector.ImageVector
import com.nuvio.app.core.ui.MewPickerItem
import com.nuvio.app.core.ui.MewStylePicker
import com.nuvio.app.features.settings.MewAgeBadge
import com.nuvio.app.features.settings.MewBandHeight
import com.nuvio.app.features.settings.MewBottomFade
import com.nuvio.app.features.settings.MewCinematicLayout
import com.nuvio.app.features.settings.MewDetailsActions
import com.nuvio.app.features.settings.MewDetailsBodyStyle
import com.nuvio.app.features.settings.MewDetailsHeroHeight
import com.nuvio.app.features.settings.MewDetailsHeroStyle
import com.nuvio.app.features.settings.MEW_STUDIO_DETAILS_HEROES
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.MewEnumKnob
import com.nuvio.app.features.settings.MewKnobColumn
import com.nuvio.app.features.settings.MewLogoSize
import com.nuvio.app.features.settings.MewMaxGenres
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewMetaScope
import com.nuvio.app.features.settings.MewMetaSeparator
import com.nuvio.app.features.settings.MewOverviewLength
import com.nuvio.app.features.settings.MewSectionHeaders
import com.nuvio.app.features.settings.MewSectionSpacing
import com.nuvio.app.features.settings.MewSettingsSection
import com.nuvio.app.features.settings.MewStudioCategoryPage
import com.nuvio.app.features.settings.MewStudioOption
import com.nuvio.app.features.settings.MewStudioPageScope
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewStudioSettings
import com.nuvio.app.features.settings.MewSwitchKnob
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.settings.NuvioEnhancedSettingsUiState
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsPage
import com.nuvio.app.features.settings.SettingsSection
import com.nuvio.app.features.settings.mewSummary
import com.nuvio.app.features.settings.nuvioEnhancedSettingsContent
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Mew Studio › Metadata line (OPTION_MATRIX §5 MT-00..06, MK-01, MK-03..05) and
// Details look (§3 CH-00..05 + CK-02..04, §4 DH-00..08 + DK-01..05, §6 DB-00..05 + BK-01..04).
// DH-01 Cinematic stays the legacy `cinematicDetailHeaderEnabled` switch (source of truth).

// ---------------------------------------------------------------- labels

internal val MewMetaLayout.studioLabel: StringResource
    get() = when (this) {
        MewMetaLayout.Classic -> Res.string.mew_studio_classic
        MewMetaLayout.DotLine -> Res.string.mew_studio_mt_dot
        MewMetaLayout.ChipRow -> Res.string.mew_studio_mt_chips
        MewMetaLayout.TwoTier -> Res.string.mew_studio_mt_two_tier
        MewMetaLayout.IconRail -> Res.string.mew_studio_mt_icons
        MewMetaLayout.ScoreFirst -> Res.string.mew_studio_mt_score
        MewMetaLayout.Minimal -> Res.string.mew_studio_mt_minimal
    }

private val MewMetaLayout.studioDescription: StringResource
    get() = when (this) {
        MewMetaLayout.Classic -> Res.string.mew_studio_classic_desc
        MewMetaLayout.DotLine -> Res.string.mew_studio_mt_dot_desc
        MewMetaLayout.ChipRow -> Res.string.mew_studio_mt_chips_desc
        MewMetaLayout.TwoTier -> Res.string.mew_studio_mt_two_tier_desc
        MewMetaLayout.IconRail -> Res.string.mew_studio_mt_icons_desc
        MewMetaLayout.ScoreFirst -> Res.string.mew_studio_mt_score_desc
        MewMetaLayout.Minimal -> Res.string.mew_studio_mt_minimal_desc
    }

private val MewMetaScope.label: StringResource
    get() = when (this) {
        MewMetaScope.Both -> Res.string.mew_studio_mk_both
        MewMetaScope.HomeOnly -> Res.string.mew_studio_mk_home
        MewMetaScope.DetailsOnly -> Res.string.mew_studio_mk_details
    }

private val MewMetaSeparator.label: StringResource
    get() = when (this) {
        MewMetaSeparator.Dot -> Res.string.mew_studio_mk_dot
        MewMetaSeparator.Slash -> Res.string.mew_studio_mk_slash
        MewMetaSeparator.Bar -> Res.string.mew_studio_mk_bar
    }

private val MewMaxGenres.label: StringResource
    get() = when (this) {
        MewMaxGenres.One -> Res.string.mew_studio_v_1
        MewMaxGenres.Two -> Res.string.mew_studio_v_2
        MewMaxGenres.Three -> Res.string.mew_studio_v_3
    }

private val MewAgeBadge.label: StringResource
    get() = if (this == MewAgeBadge.Text) Res.string.mew_studio_v_text else Res.string.mew_studio_mk_outlined

internal val MewDetailsHeroStyle.studioLabel: StringResource
    get() = when (this) {
        MewDetailsHeroStyle.Classic -> Res.string.mew_studio_classic
        MewDetailsHeroStyle.Cinematic -> Res.string.mew_studio_dh_cinematic
        MewDetailsHeroStyle.PosterSplit -> Res.string.mew_studio_dh_poster_split
        MewDetailsHeroStyle.ImmersiveSheet -> Res.string.mew_studio_dh_immersive
        MewDetailsHeroStyle.CompactBanner -> Res.string.mew_studio_dh_compact
        MewDetailsHeroStyle.CentredLogo -> Res.string.mew_studio_dh_centred
        MewDetailsHeroStyle.Gallery -> Res.string.mew_studio_dh_gallery
        MewDetailsHeroStyle.FixedBackdrop -> Res.string.mew_studio_dh_fixed
        MewDetailsHeroStyle.ColorField -> Res.string.mew_studio_dh_color
        MewDetailsHeroStyle.Magazine -> Res.string.mew_v2_dh_magazine
    }

private val MewDetailsHeroStyle.studioDescription: StringResource
    get() = when (this) {
        MewDetailsHeroStyle.Classic -> Res.string.mew_studio_classic_desc
        MewDetailsHeroStyle.Cinematic -> Res.string.mew_studio_dh_cinematic_desc
        MewDetailsHeroStyle.PosterSplit -> Res.string.mew_studio_dh_poster_split_desc
        MewDetailsHeroStyle.ImmersiveSheet -> Res.string.mew_studio_dh_immersive_desc
        MewDetailsHeroStyle.CompactBanner -> Res.string.mew_studio_dh_compact_desc
        MewDetailsHeroStyle.CentredLogo -> Res.string.mew_studio_dh_centred_desc
        MewDetailsHeroStyle.Gallery -> Res.string.mew_studio_dh_gallery_desc
        MewDetailsHeroStyle.FixedBackdrop -> Res.string.mew_studio_dh_fixed_desc
        MewDetailsHeroStyle.ColorField -> Res.string.mew_studio_dh_color_desc
        MewDetailsHeroStyle.Magazine -> Res.string.mew_v2_dh_magazine_desc
    }

private val MewDetailsActions.label: StringResource
    get() = when (this) {
        MewDetailsActions.Classic -> Res.string.mew_studio_classic
        MewDetailsActions.IconRow -> Res.string.mew_studio_dk_icon_row
        MewDetailsActions.Stacked -> Res.string.mew_studio_dk_stacked
        MewDetailsActions.FloatingPlay -> Res.string.mew_studio_dk_floating
    }

private val MewDetailsHeroHeight.label: StringResource
    get() = when (this) {
        MewDetailsHeroHeight.Default -> Res.string.mew_studio_v_default
        MewDetailsHeroHeight.Short -> Res.string.mew_studio_v_short
        MewDetailsHeroHeight.Tall -> Res.string.mew_studio_v_tall
    }

private val MewOverviewLength.label: StringResource
    get() = when (this) {
        MewOverviewLength.Three -> Res.string.mew_studio_v_3
        MewOverviewLength.Five -> Res.string.mew_studio_v_5
        MewOverviewLength.Full -> Res.string.mew_studio_dk_full
    }

private val MewTitleDisplay.label: StringResource
    get() = if (this == MewTitleDisplay.LogoWhenAvailable) Res.string.mew_studio_v_logo else Res.string.mew_studio_v_always_text

internal val MewCinematicLayout.studioLabel: StringResource
    get() = when (this) {
        MewCinematicLayout.Classic -> Res.string.mew_studio_classic
        MewCinematicLayout.Letterbox -> Res.string.mew_studio_ch_letterbox
        MewCinematicLayout.Theatre -> Res.string.mew_studio_ch_theatre
        MewCinematicLayout.LogoSpotlight -> Res.string.mew_studio_ch_spotlight
        MewCinematicLayout.Credits -> Res.string.mew_studio_ch_credits
        MewCinematicLayout.PosterInset -> Res.string.mew_studio_ch_poster_inset
    }

private val MewCinematicLayout.studioDescription: StringResource
    get() = when (this) {
        MewCinematicLayout.Classic -> Res.string.mew_studio_classic_desc
        MewCinematicLayout.Letterbox -> Res.string.mew_studio_ch_letterbox_desc
        MewCinematicLayout.Theatre -> Res.string.mew_studio_ch_theatre_desc
        MewCinematicLayout.LogoSpotlight -> Res.string.mew_studio_ch_spotlight_desc
        MewCinematicLayout.Credits -> Res.string.mew_studio_ch_credits_desc
        MewCinematicLayout.PosterInset -> Res.string.mew_studio_ch_poster_inset_desc
    }

private val MewBandHeight.label: StringResource
    get() = when (this) {
        MewBandHeight.Default -> Res.string.mew_studio_v_default
        MewBandHeight.Short -> Res.string.mew_studio_v_short
        MewBandHeight.Tall -> Res.string.mew_studio_v_tall
    }

private val MewBottomFade.label: StringResource
    get() = when (this) {
        MewBottomFade.Default -> Res.string.mew_studio_v_default
        MewBottomFade.Soft -> Res.string.mew_studio_ck_soft
        MewBottomFade.Hard -> Res.string.mew_studio_ck_hard
    }

private val MewLogoSize.label: StringResource
    get() = if (this == MewLogoSize.Auto) Res.string.mew_studio_v_auto else Res.string.mew_studio_v_large

internal val MewDetailsBodyStyle.studioLabel: StringResource
    get() = when (this) {
        MewDetailsBodyStyle.Classic -> Res.string.mew_studio_classic
        MewDetailsBodyStyle.GroupedCards -> Res.string.mew_studio_db_grouped
        MewDetailsBodyStyle.Magazine -> Res.string.mew_studio_db_magazine
        MewDetailsBodyStyle.Accordion -> Res.string.mew_studio_db_accordion
        MewDetailsBodyStyle.TwoPane -> Res.string.mew_studio_db_two_pane
        MewDetailsBodyStyle.EpisodesFirst -> Res.string.mew_studio_db_episodes
    }

private val MewDetailsBodyStyle.studioDescription: StringResource
    get() = when (this) {
        MewDetailsBodyStyle.Classic -> Res.string.mew_studio_classic_desc
        MewDetailsBodyStyle.GroupedCards -> Res.string.mew_studio_db_grouped_desc
        MewDetailsBodyStyle.Magazine -> Res.string.mew_studio_db_magazine_desc
        MewDetailsBodyStyle.Accordion -> Res.string.mew_studio_db_accordion_desc
        MewDetailsBodyStyle.TwoPane -> Res.string.mew_studio_db_two_pane_desc
        MewDetailsBodyStyle.EpisodesFirst -> Res.string.mew_studio_db_episodes_desc
    }

private val MewSectionSpacing.label: StringResource
    get() = when (this) {
        MewSectionSpacing.Default -> Res.string.mew_studio_v_default
        MewSectionSpacing.Tight -> Res.string.mew_studio_v_tight
        MewSectionSpacing.Airy -> Res.string.mew_studio_v_airy
    }

private val MewSectionHeaders.label: StringResource
    get() = when (this) {
        MewSectionHeaders.Default -> Res.string.mew_studio_v_default
        MewSectionHeaders.Large -> Res.string.mew_studio_v_large
        MewSectionHeaders.SmallCaps -> Res.string.mew_studio_type_header_small_caps
    }

// ---------------------------------------------------------------- Metadata page

internal object MewDetailsStudioMetaPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewStudioMeta
    override val titleRes: StringResource = Res.string.mew_studio_page_meta
    override val descriptionRes: StringResource = Res.string.mew_studio_page_meta_desc
    override val icon: ImageVector get() = Icons.Rounded.Notes
    override val lookKeys: List<String> = listOf("meta")

    private val d = MewStudioSettings().meta

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption("MT-00", Res.string.mew_studio_mt_style, isChanged = { it.meta.layout != d.layout }),
        MewStudioOption("MK-01", Res.string.mew_studio_mk_scope, isChanged = { it.meta.scope != d.scope }),
        MewStudioOption("MK-03", Res.string.mew_studio_mk_separator, isChanged = { it.meta.separator != d.separator }),
        MewStudioOption("MK-04", Res.string.mew_studio_mk_genres, isChanged = { it.meta.maxGenres != d.maxGenres }),
        MewStudioOption("MK-05", Res.string.mew_studio_mk_age, isChanged = { it.meta.ageBadge != d.ageBadge }),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val m = resolved.stored.meta
        return mewSummary(
            buildList {
                if (m.layout != d.layout) add(stringResource(m.layout.studioLabel))
                if (m.scope != d.scope) add(stringResource(m.scope.label))
                if (m.separator != d.separator) add(stringResource(m.separator.label))
                if (m.maxGenres != d.maxGenres) add(stringResource(m.maxGenres.label))
                if (m.ageBadge != d.ageBadge) add(stringResource(m.ageBadge.label))
            },
        )
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) = MewStudioMetaPreview(resolved, modifier)

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        val m = scope.stored.meta
        SettingsGroup(isTablet = scope.isTablet) {
            MewStylePicker(
                items = MewMetaLayout.entries.map {
                    MewPickerItem(it, stringResource(it.studioLabel), stringResource(it.studioDescription), isClassic = it == MewMetaLayout.Classic)
                },
                selected = m.layout,
                onSelect = { v -> scope.update { it.copy(meta = it.meta.copy(layout = v)) } },
                asList = true,
            )
        }
        // Classic Home hero ignores this page by design (it has its own metadata switches): say so.
        com.nuvio.app.features.home.MewStudioMetaClassicNote(
            stored = scope.stored.hero.style,
            legacy = scope.legacy,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp),
        )
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewEnumKnob(
                    scope, "MK-01", stringResource(Res.string.mew_studio_mk_scope), null,
                    MewMetaScope.entries, { it.label }, m.scope, d.scope,
                    { v -> scope.update { it.copy(meta = it.meta.copy(scope = v)) } },
                )
                if (m.layout == MewMetaLayout.DotLine || m.layout == MewMetaLayout.TwoTier) {
                    MewEnumKnob(
                        scope, "MK-03", stringResource(Res.string.mew_studio_mk_separator), null,
                        MewMetaSeparator.entries, { it.label }, m.separator, d.separator,
                        { v -> scope.update { it.copy(meta = it.meta.copy(separator = v)) } },
                    )
                }
                if (m.layout != MewMetaLayout.Classic && m.layout != MewMetaLayout.Minimal) {
                    MewEnumKnob(
                        scope, "MK-04", stringResource(Res.string.mew_studio_mk_genres), null,
                        listOf(MewMaxGenres.One, MewMaxGenres.Two, MewMaxGenres.Three), { it.label }, m.maxGenres, d.maxGenres,
                        { v -> scope.update { it.copy(meta = it.meta.copy(maxGenres = v)) } },
                    )
                }
                if (m.layout != MewMetaLayout.Classic) {
                    MewEnumKnob(
                        scope, "MK-05", stringResource(Res.string.mew_studio_mk_age), null,
                        MewAgeBadge.entries, { it.label }, m.ageBadge, d.ageBadge,
                        { v -> scope.update { it.copy(meta = it.meta.copy(ageBadge = v)) } },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------- Details page

/** What the details screen shows: legacy Cinematic wins (it is the source of truth for DH-01). */
internal fun mewEffectiveDetailsHero(stored: MewDetailsHeroStyle, legacy: NuvioEnhancedSettingsUiState): MewDetailsHeroStyle = when {
    legacy.cinematicDetailHeaderEnabled -> MewDetailsHeroStyle.Cinematic
    stored == MewDetailsHeroStyle.Cinematic -> MewDetailsHeroStyle.Classic
    else -> stored.canonical()
}

internal fun mewSelectDetailsHero(style: MewDetailsHeroStyle, update: ((MewStudioSettings) -> MewStudioSettings) -> Unit) {
    val cinematic = style == MewDetailsHeroStyle.Cinematic
    update { it.copy(details = it.details.copy(hero = if (cinematic) MewDetailsHeroStyle.Classic else style)) }
    NuvioEnhancedSettingsRepository.setCinematicDetailHeaderEnabled(cinematic)
}

internal object MewDetailsStudioLookPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewDetails
    override val titleRes: StringResource = Res.string.mew_studio_page_details
    override val descriptionRes: StringResource = Res.string.mew_studio_page_details_desc
    override val icon: ImageVector get() = Icons.Rounded.Tv
    override val lookKeys: List<String> = listOf("details")

    private val d = MewStudioSettings().details

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption("DH-00", Res.string.mew_studio_dh_style, isChanged = { it.details.hero != d.hero }),
        MewStudioOption("DK-01", Res.string.mew_studio_dk_actions, isChanged = { it.details.heroKnobs.actions != d.heroKnobs.actions }),
        MewStudioOption("DK-02", Res.string.mew_studio_dk_height, isChanged = { it.details.heroKnobs.height != d.heroKnobs.height }),
        MewStudioOption("DK-03", Res.string.mew_studio_dk_overview, isChanged = { it.details.heroKnobs.overviewLength != d.heroKnobs.overviewLength }),
        MewStudioOption("DK-04", Res.string.mew_studio_dk_genres, isChanged = { it.details.heroKnobs.showGenres != d.heroKnobs.showGenres }),
        MewStudioOption("DK-05", Res.string.mew_studio_dk_title, isChanged = { it.details.heroKnobs.titleDisplay != d.heroKnobs.titleDisplay }),
        MewStudioOption("CH-00", Res.string.mew_studio_ch_style, isChanged = { it.details.cinematicLayout != d.cinematicLayout }),
        MewStudioOption("CK-02", Res.string.mew_studio_ck_band, isChanged = { it.details.cinematicKnobs.bandHeight != d.cinematicKnobs.bandHeight }),
        MewStudioOption("CK-03", Res.string.mew_studio_ck_fade, isChanged = { it.details.cinematicKnobs.bottomFade != d.cinematicKnobs.bottomFade }),
        MewStudioOption("CK-04", Res.string.mew_studio_ck_logo, isChanged = { it.details.cinematicKnobs.logoSize != d.cinematicKnobs.logoSize }),
        MewStudioOption("DB-00", Res.string.mew_studio_db_style, isChanged = { it.details.body != d.body }),
        MewStudioOption("BK-01", Res.string.mew_studio_bk_spacing, isChanged = { it.details.bodyKnobs.spacing != d.bodyKnobs.spacing }),
        MewStudioOption("BK-02", Res.string.mew_studio_bk_headers, isChanged = { it.details.bodyKnobs.headers != d.bodyKnobs.headers }),
        MewStudioOption("BK-03", Res.string.mew_studio_bk_dividers, isChanged = { it.details.bodyKnobs.dividers != d.bodyKnobs.dividers }),
        MewStudioOption("BK-04", Res.string.mew_studio_bk_remember, advanced = true, isChanged = { it.details.bodyKnobs.rememberExpanded != d.bodyKnobs.rememberExpanded }),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val s = resolved.stored.details
        val hero = mewEffectiveDetailsHero(s.hero, resolved.legacy)
        return mewSummary(
            buildList {
                if (hero != MewDetailsHeroStyle.Classic) add(stringResource(hero.studioLabel))
                if (hero == MewDetailsHeroStyle.Cinematic && s.cinematicLayout != d.cinematicLayout) add(stringResource(s.cinematicLayout.studioLabel))
                if (s.body != d.body) add(stringResource(s.body.studioLabel))
            },
        )
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        val heroIsMew = resolved.details.hero.let { it != MewDetailsHeroStyle.Classic && it != MewDetailsHeroStyle.Cinematic }
        // Body-only changes preview the framed sections; any hero choice previews the hero.
        MewStudioDetailsPreview(resolved, modifier, showBody = !heroIsMew && resolved.details.body != d.body)
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        val s = scope.stored.details
        val hero = mewEffectiveDetailsHero(s.hero, scope.legacy)
        val previewItem = rememberMewStudioPreviewItem()
        val heroTile: (@Composable androidx.compose.foundation.layout.BoxScope.(MewDetailsHeroStyle) -> Unit)? =
            if (previewItem == null) null else { style -> MewDetailsHeroPreview(style, previewItem) }
        SettingsSection(title = stringResource(Res.string.mew_studio_dh_style), isTablet = scope.isTablet) {
            SettingsGroup(isTablet = scope.isTablet) {
                MewStylePicker(
                    items = MEW_STUDIO_DETAILS_HEROES.map {
                        MewPickerItem(it, stringResource(it.studioLabel), stringResource(it.studioDescription), isClassic = it == MewDetailsHeroStyle.Classic)
                    },
                    selected = hero,
                    onSelect = { mewSelectDetailsHero(it, scope::update) },
                    // Tiles render the real hero composable on a real Home title (list when no title yet
                    // or TalkBack / "list pickers" is on).
                    asList = scope.pickerAsList || previewItem == null,
                    tile = heroTile,
                )
            }
        }
        if (hero == MewDetailsHeroStyle.Cinematic) {
            SettingsSection(title = stringResource(Res.string.mew_studio_ch_style), isTablet = scope.isTablet) {
                SettingsGroup(isTablet = scope.isTablet) {
                    MewStylePicker(
                        items = MewCinematicLayout.entries.map {
                            MewPickerItem(it, stringResource(it.studioLabel), stringResource(it.studioDescription), isClassic = it == MewCinematicLayout.Classic)
                        },
                        selected = s.cinematicLayout,
                        onSelect = { v -> scope.update { it.copy(details = it.details.copy(cinematicLayout = v)) } },
                        asList = true,
                    )
                }
                SettingsGroup(isTablet = scope.isTablet) {
                    MewKnobColumn {
                        val k = s.cinematicKnobs
                        MewEnumKnob(
                            scope, "CK-02", stringResource(Res.string.mew_studio_ck_band), null,
                            MewBandHeight.entries, { it.label }, k.bandHeight, d.cinematicKnobs.bandHeight,
                            { v -> scope.update { it.copy(details = it.details.copy(cinematicKnobs = it.details.cinematicKnobs.copy(bandHeight = v))) } },
                        )
                        MewEnumKnob(
                            scope, "CK-03", stringResource(Res.string.mew_studio_ck_fade), null,
                            MewBottomFade.entries, { it.label }, k.bottomFade, d.cinematicKnobs.bottomFade,
                            { v -> scope.update { it.copy(details = it.details.copy(cinematicKnobs = it.details.cinematicKnobs.copy(bottomFade = v))) } },
                        )
                        MewEnumKnob(
                            scope, "CK-04", stringResource(Res.string.mew_studio_ck_logo), null,
                            MewLogoSize.entries, { it.label }, k.logoSize, d.cinematicKnobs.logoSize,
                            { v -> scope.update { it.copy(details = it.details.copy(cinematicKnobs = it.details.cinematicKnobs.copy(logoSize = v))) } },
                        )
                    }
                }
            }
        } else if (hero != MewDetailsHeroStyle.Classic) {
            SettingsGroup(isTablet = scope.isTablet) {
                MewKnobColumn {
                    val k = s.heroKnobs
                    val dk = d.heroKnobs
                    MewEnumKnob(
                        scope, "DK-01", stringResource(Res.string.mew_studio_dk_actions), null,
                        MewDetailsActions.entries, { it.label }, k.actions, dk.actions,
                        { v -> scope.update { it.copy(details = it.details.copy(heroKnobs = it.details.heroKnobs.copy(actions = v))) } },
                    )
                    MewEnumKnob(
                        scope, "DK-02", stringResource(Res.string.mew_studio_dk_height), null,
                        MewDetailsHeroHeight.entries, { it.label }, k.height, dk.height,
                        { v -> scope.update { it.copy(details = it.details.copy(heroKnobs = it.details.heroKnobs.copy(height = v))) } },
                    )
                    MewEnumKnob(
                        scope, "DK-03", stringResource(Res.string.mew_studio_dk_overview), null,
                        MewOverviewLength.entries, { it.label }, k.overviewLength, dk.overviewLength,
                        { v -> scope.update { it.copy(details = it.details.copy(heroKnobs = it.details.heroKnobs.copy(overviewLength = v))) } },
                    )
                    MewSwitchKnob(
                        scope, "DK-04", stringResource(Res.string.mew_studio_dk_genres), null,
                        checked = k.showGenres, default = dk.showGenres,
                        onCheckedChange = { on -> scope.update { it.copy(details = it.details.copy(heroKnobs = it.details.heroKnobs.copy(showGenres = on))) } },
                    )
                    MewEnumKnob(
                        scope, "DK-05", stringResource(Res.string.mew_studio_dk_title), null,
                        MewTitleDisplay.entries, { it.label }, k.titleDisplay, dk.titleDisplay,
                        { v -> scope.update { it.copy(details = it.details.copy(heroKnobs = it.details.heroKnobs.copy(titleDisplay = v))) } },
                    )
                }
            }
        }
        SettingsSection(title = stringResource(Res.string.mew_studio_db_style), isTablet = scope.isTablet) {
            SettingsGroup(isTablet = scope.isTablet) {
                MewStylePicker(
                    items = MewDetailsBodyStyle.entries.map {
                        MewPickerItem(it, stringResource(it.studioLabel), stringResource(it.studioDescription), isClassic = it == MewDetailsBodyStyle.Classic)
                    },
                    selected = s.body,
                    onSelect = { v -> scope.update { it.copy(details = it.details.copy(body = v)) } },
                    asList = true,
                )
            }
            SettingsGroup(isTablet = scope.isTablet) {
                MewKnobColumn {
                    val k = s.bodyKnobs
                    val dk = d.bodyKnobs
                    MewEnumKnob(
                        scope, "BK-01", stringResource(Res.string.mew_studio_bk_spacing), null,
                        MewSectionSpacing.entries, { it.label }, k.spacing, dk.spacing,
                        { v -> scope.update { it.copy(details = it.details.copy(bodyKnobs = it.details.bodyKnobs.copy(spacing = v))) } },
                    )
                    if (s.body != MewDetailsBodyStyle.Classic && s.body != MewDetailsBodyStyle.EpisodesFirst) {
                        MewEnumKnob(
                            scope, "BK-02", stringResource(Res.string.mew_studio_bk_headers), null,
                            MewSectionHeaders.entries, { it.label }, k.headers, dk.headers,
                            { v -> scope.update { it.copy(details = it.details.copy(bodyKnobs = it.details.bodyKnobs.copy(headers = v))) } },
                        )
                    }
                    MewSwitchKnob(
                        scope, "BK-03", stringResource(Res.string.mew_studio_bk_dividers), null,
                        checked = k.dividers, default = dk.dividers,
                        onCheckedChange = { on -> scope.update { it.copy(details = it.details.copy(bodyKnobs = it.details.bodyKnobs.copy(dividers = on))) } },
                    )
                    if (s.body == MewDetailsBodyStyle.Accordion) {
                        MewSwitchKnob(
                            scope, "BK-04", stringResource(Res.string.mew_studio_bk_remember), null,
                            checked = k.rememberExpanded, default = dk.rememberExpanded,
                            onCheckedChange = { on -> scope.update { it.copy(details = it.details.copy(bodyKnobs = it.details.bodyKnobs.copy(rememberExpanded = on))) } },
                        )
                    }
                }
            }
        }
    }

    override fun resetLegacy(): (() -> Unit) = { NuvioEnhancedSettingsRepository.setCinematicDetailHeaderEnabled(false) }

    override fun LazyListScope.extraContent(isTablet: Boolean, onPageChange: (SettingsPage) -> Unit) {
        nuvioEnhancedSettingsContent(isTablet = isTablet, section = MewSettingsSection.Details, onPageChange = onPageChange)
    }
}
