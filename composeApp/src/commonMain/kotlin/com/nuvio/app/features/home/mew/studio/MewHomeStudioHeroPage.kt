package com.nuvio.app.features.home

import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.MewPickerItem
import com.nuvio.app.core.ui.MewPickerTileShape
import com.nuvio.app.core.ui.MewStudioPreviewViewport
import com.nuvio.app.core.ui.MewStylePicker
import com.nuvio.app.features.settings.MewEnumKnob
import com.nuvio.app.features.settings.MewHeroAutoAdvance
import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroItemsCount
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewHeroLivePreview
import com.nuvio.app.features.settings.MewKnobColumn
import com.nuvio.app.features.settings.MewMetaScope
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewSettingsSection
import com.nuvio.app.features.settings.MewStudioCategoryPage
import com.nuvio.app.features.settings.MewStudioOption
import com.nuvio.app.features.settings.MewStudioPageScope
import com.nuvio.app.features.settings.MewStudioResolved
import com.nuvio.app.features.settings.MewStudioSettings
import com.nuvio.app.features.settings.MewTitleDisplay
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import com.nuvio.app.features.settings.NuvioEnhancedSettingsUiState
import com.nuvio.app.features.settings.SettingsGroup
import com.nuvio.app.features.settings.SettingsPage
import com.nuvio.app.features.settings.mewSummary
import com.nuvio.app.features.settings.nuvioEnhancedSettingsContent
import com.nuvio.app.features.settings.rememberMewLivePreviewState
import nuvio.composeapp.generated.resources.*
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

// Mew Studio › Home hero (OPTION_MATRIX §2, HH-00..12 + HK-05..09, HK-11).
// HH-01..04 stay on their legacy fields (originalNuvioHeroBanner / posterArt / showcase); the Mew banner with
// all legacy flags off is today's look, so that tile carries the Classic badge.

internal val MewHeroStyle.studioLabel: StringResource
    get() = when (this) {
        MewHeroStyle.Classic, MewHeroStyle.MewBanner -> Res.string.mew_studio_hh_mew_banner
        MewHeroStyle.OriginalBanner -> Res.string.mew_studio_hh_original
        MewHeroStyle.PosterArt -> Res.string.mew_studio_hh_poster_art
        MewHeroStyle.Showcase -> Res.string.mew_studio_hh_showcase
        MewHeroStyle.PeekCarousel -> Res.string.mew_studio_hh_peek
        MewHeroStyle.SplitSpotlight -> Res.string.mew_studio_hh_split
        MewHeroStyle.LogoStage -> Res.string.mew_studio_hh_logo_stage
        MewHeroStyle.Filmstrip -> Res.string.mew_studio_hh_filmstrip
        MewHeroStyle.Mosaic -> Res.string.mew_studio_hh_mosaic
        MewHeroStyle.Marquee -> Res.string.mew_studio_hh_marquee
        MewHeroStyle.Editorial -> Res.string.mew_studio_hh_editorial
        MewHeroStyle.LogoCollapse -> Res.string.mew_studio_hh_logo_collapse
    }

private val MewHeroStyle.studioDescription: StringResource
    get() = when (this) {
        MewHeroStyle.Classic, MewHeroStyle.MewBanner -> Res.string.mew_studio_hh_mew_banner_desc
        MewHeroStyle.OriginalBanner -> Res.string.mew_studio_hh_original_desc
        MewHeroStyle.PosterArt -> Res.string.mew_studio_hh_poster_art_desc
        MewHeroStyle.Showcase -> Res.string.mew_studio_hh_showcase_desc
        MewHeroStyle.PeekCarousel -> Res.string.mew_studio_hh_peek_desc
        MewHeroStyle.SplitSpotlight -> Res.string.mew_studio_hh_split_desc
        MewHeroStyle.LogoStage -> Res.string.mew_studio_hh_logo_stage_desc
        MewHeroStyle.Filmstrip -> Res.string.mew_studio_hh_filmstrip_desc
        MewHeroStyle.Mosaic -> Res.string.mew_studio_hh_mosaic_desc
        MewHeroStyle.Marquee -> Res.string.mew_studio_hh_marquee_desc
        MewHeroStyle.Editorial -> Res.string.mew_studio_hh_editorial_desc
        MewHeroStyle.LogoCollapse -> Res.string.mew_studio_hh_logo_collapse_desc
    }

/** Picker tiles in matrix order; Classic is represented by the legacy-derived tile (Mew banner by default). */
internal val MEW_HERO_PICKER_STYLES: List<MewHeroStyle> = listOf(
    MewHeroStyle.MewBanner,
    MewHeroStyle.OriginalBanner,
    MewHeroStyle.PosterArt,
    MewHeroStyle.Showcase,
) + MEW_STUDIO_HERO_STYLES

/** What the user sees today: a Studio hero, or the legacy hero chosen by the legacy flags. */
internal fun mewEffectiveHeroStyle(stored: MewHeroStyle, legacy: NuvioEnhancedSettingsUiState): MewHeroStyle = when {
    stored.isStudioHero -> stored
    legacy.originalNuvioHeroBannerEnabled -> MewHeroStyle.OriginalBanner
    legacy.streamingShowcaseHeroEnabled -> MewHeroStyle.Showcase
    legacy.posterArtHeroEnabled -> MewHeroStyle.PosterArt
    else -> MewHeroStyle.MewBanner
}

/** Writes a hero pick: Studio heroes go to `studio.hero.style`, legacy tiles to their legacy fields. */
internal fun mewSelectHeroStyle(style: MewHeroStyle, update: ((MewStudioSettings) -> MewStudioSettings) -> Unit) {
    if (style.isStudioHero) {
        update { it.copy(hero = it.hero.copy(style = style)) }
        return
    }
    update { it.copy(hero = it.hero.copy(style = MewHeroStyle.Classic)) }
    val repo = NuvioEnhancedSettingsRepository
    when (style) {
        MewHeroStyle.OriginalBanner -> repo.setOriginalNuvioHeroBannerEnabled(true)
        MewHeroStyle.PosterArt -> {
            repo.setOriginalNuvioHeroBannerEnabled(false)
            repo.setPosterArtHeroEnabled(true)
        }
        MewHeroStyle.Showcase -> {
            repo.setOriginalNuvioHeroBannerEnabled(false)
            repo.setStreamingShowcaseHeroEnabled(true)
        }
        else -> mewResetLegacyHero()
    }
}

internal fun mewResetLegacyHero() {
    val repo = NuvioEnhancedSettingsRepository
    repo.setOriginalNuvioHeroBannerEnabled(false)
    repo.setPosterArtHeroEnabled(false)
    repo.setStreamingShowcaseHeroEnabled(false)
}

/** Knobs for a Studio hero from the resolved look (same mapping as the Home hook). */
internal fun MewStudioResolved.mewHeroKnobs(): MewHomeHeroKnobs = MewHomeHeroKnobs(
    height = hero.height,
    indicator = hero.pageIndicator,
    cta = hero.cta,
    title = hero.titleDisplay,
    autoAdvance = hero.autoAdvance,
    itemCount = hero.itemsCount,
    meta = if (meta.scope == MewMetaScope.DetailsOnly) MewMetaLayout.Classic else meta.layout,
)

private val MewPreviewHeroActions = MewHomeHeroActions(onItemClick = null, onPlayClick = null, onSaveClick = null, isSaved = { false })

/** Real Home items for previews (hero items first, then the first catalog row). Empty until Home loads. */
@Composable
internal fun rememberMewStudioPreviewItems(): List<MetaPreview> {
    val state by HomeRepository.uiState.collectAsState()
    return remember(state.heroItems, state.sections) {
        state.heroItems.ifEmpty { state.sections.firstOrNull()?.items.orEmpty() }.take(8)
    }
}

/** Real Studio hero inside the virtual 360×640 screen; falls back to a skeleton while Home loads. */
@Composable
internal fun BoxScope.MewStudioHeroTile(style: MewHeroStyle, knobs: MewHomeHeroKnobs, items: List<MetaPreview>) {
    if (style.isStudioHero && items.isNotEmpty()) {
        MewHomeStudioHero(
            variant = style,
            knobs = knobs,
            items = items,
            viewportHeight = 640.dp,
            actions = MewPreviewHeroActions,
            autoScrollEnabled = false,
        )
    } else {
        val url = items.firstOrNull()?.let { if (style == MewHeroStyle.PosterArt) it.mewPosterUrl() else it.mewBackdropUrl() }
        MewHeroArtwork(url = url, modifier = Modifier.fillMaxSize())
    }
}

internal object MewHomeStudioHeroPage : MewStudioCategoryPage {
    override val page: SettingsPage = SettingsPage.MewHero
    override val titleRes: StringResource = Res.string.mew_studio_page_hero
    override val descriptionRes: StringResource = Res.string.mew_studio_page_hero_desc
    override val icon: ImageVector get() = Icons.Rounded.Movie
    override val lookKeys: List<String> = listOf("hero")

    private val d = MewStudioSettings().hero

    override val options: List<MewStudioOption> = listOf(
        MewStudioOption("HH-00", Res.string.mew_studio_hh_style, isChanged = { it.hero.style != d.style }),
        MewStudioOption("HK-05", Res.string.mew_studio_hk_height, isChanged = { it.hero.height != d.height }),
        MewStudioOption("HK-06", Res.string.mew_studio_hk_indicator, isChanged = { it.hero.pageIndicator != d.pageIndicator }),
        MewStudioOption("HK-07", Res.string.mew_studio_hk_cta, isChanged = { it.hero.cta != d.cta }),
        MewStudioOption("HK-08", Res.string.mew_studio_hk_title, isChanged = { it.hero.titleDisplay != d.titleDisplay }),
        MewStudioOption("HK-09", Res.string.mew_studio_hk_auto, Res.string.mew_studio_hk_auto_desc, isChanged = { it.hero.autoAdvance != d.autoAdvance }),
        MewStudioOption("HK-11", Res.string.mew_studio_hk_items, isChanged = { it.hero.itemsCount != d.itemsCount }),
    )

    @Composable
    override fun summary(resolved: MewStudioResolved): String? {
        val effective = mewEffectiveHeroStyle(resolved.stored.hero.style, resolved.legacy)
        val h = resolved.stored.hero
        val parts = buildList {
            if (effective != MewHeroStyle.MewBanner) add(stringResource(effective.studioLabel))
            if (h.height != d.height) add(stringResource(h.height.label))
            if (h.pageIndicator != d.pageIndicator) add(stringResource(h.pageIndicator.label))
            if (h.cta != d.cta) add(stringResource(h.cta.label))
            if (h.titleDisplay != d.titleDisplay) add(stringResource(h.titleDisplay.heroLabel))
            if (h.autoAdvance != d.autoAdvance) add(stringResource(h.autoAdvance.label))
            if (h.itemsCount != d.itemsCount) add(stringResource(h.itemsCount.label))
        }
        return mewSummary(parts)
    }

    @Composable
    override fun Preview(resolved: MewStudioResolved, modifier: Modifier) {
        val items = rememberMewStudioPreviewItems()
        val style = resolved.hero.style
        if (style.isStudioHero && items.isNotEmpty() && !resolved.context.upstreamHeroActive) {
            MewStudioPreviewViewport(modifier) { MewStudioHeroTile(style, resolved.mewHeroKnobs(), items) }
        } else {
            MewHeroLivePreview(state = rememberMewLivePreviewState(), modifier = modifier)
        }
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        val items = rememberMewStudioPreviewItems()
        val selected = mewEffectiveHeroStyle(scope.stored.hero.style, scope.legacy)
        val knobs = scope.resolved.mewHeroKnobs()
        val upstreamNeeds = if (scope.resolved.context.upstreamHeroActive) stringResource(Res.string.mew_studio_hh_needs) else null
        val pickerItems = MEW_HERO_PICKER_STYLES.map { style ->
            MewPickerItem(
                value = style,
                label = stringResource(style.studioLabel),
                description = stringResource(style.studioDescription),
                isClassic = style == MewHeroStyle.MewBanner,
                needs = if (style.isStudioHero) upstreamNeeds else null,
            )
        }
        SettingsGroup(isTablet = scope.isTablet) {
            MewStylePicker(
                items = pickerItems,
                selected = selected,
                onSelect = { mewSelectHeroStyle(it, scope::update) },
                shape = MewPickerTileShape.Portrait,
                asList = scope.pickerAsList,
                tile = { style -> MewStudioHeroTile(style, knobs, items) },
            )
        }
        if (!selected.isStudioHero) return
        val h = scope.stored.hero
        SettingsGroup(isTablet = scope.isTablet) {
            MewKnobColumn {
                MewEnumKnob(
                    scope, "HK-05", stringResource(Res.string.mew_studio_hk_height), stringResource(Res.string.mew_studio_hk_studio_only),
                    MewHeroHeight.entries, { it.label }, h.height, d.height,
                    { v -> scope.update { it.copy(hero = it.hero.copy(height = v)) } },
                )
                if (selected.pages) {
                    MewEnumKnob(
                        scope, "HK-06", stringResource(Res.string.mew_studio_hk_indicator), null,
                        MewHeroPageIndicator.entries, { it.label }, h.pageIndicator, d.pageIndicator,
                        { v -> scope.update { it.copy(hero = it.hero.copy(pageIndicator = v)) } },
                    )
                }
                MewEnumKnob(
                    scope, "HK-07", stringResource(Res.string.mew_studio_hk_cta), null,
                    MewHeroCta.entries, { it.label }, h.cta, d.cta,
                    { v -> scope.update { it.copy(hero = it.hero.copy(cta = v)) } },
                )
                MewEnumKnob(
                    scope, "HK-08", stringResource(Res.string.mew_studio_hk_title), null,
                    MewTitleDisplay.entries, { it.heroLabel }, h.titleDisplay, d.titleDisplay,
                    { v -> scope.update { it.copy(hero = it.hero.copy(titleDisplay = v)) } },
                )
                if (selected.pages && selected != MewHeroStyle.Editorial) {
                    MewEnumKnob(
                        scope, "HK-09", stringResource(Res.string.mew_studio_hk_auto), stringResource(Res.string.mew_studio_hk_auto_desc),
                        MewHeroAutoAdvance.entries, { it.label }, h.autoAdvance, d.autoAdvance,
                        { v -> scope.update { it.copy(hero = it.hero.copy(autoAdvance = v)) } },
                    )
                }
                MewEnumKnob(
                    scope, "HK-11", stringResource(Res.string.mew_studio_hk_items), null,
                    MewHeroItemsCount.entries, { it.label }, h.itemsCount, d.itemsCount,
                    { v -> scope.update { it.copy(hero = it.hero.copy(itemsCount = v)) } },
                )
            }
        }
    }

    override fun resetLegacy(): (() -> Unit) = ::mewResetLegacyHero

    override fun LazyListScope.extraContent(isTablet: Boolean, onPageChange: (SettingsPage) -> Unit) {
        nuvioEnhancedSettingsContent(isTablet = isTablet, section = MewSettingsSection.Hero, onPageChange = onPageChange)
    }
}

private val MewHeroHeight.label: StringResource
    get() = when (this) {
        MewHeroHeight.VariantDefault -> Res.string.mew_studio_v_style_default
        MewHeroHeight.Short -> Res.string.mew_studio_v_short
        MewHeroHeight.Tall -> Res.string.mew_studio_v_tall
    }

private val MewHeroPageIndicator.label: StringResource
    get() = when (this) {
        MewHeroPageIndicator.VariantDefault -> Res.string.mew_studio_v_style_default
        MewHeroPageIndicator.Dots -> Res.string.mew_studio_hk_dots
        MewHeroPageIndicator.Bars -> Res.string.mew_studio_hk_bars
        MewHeroPageIndicator.Counter -> Res.string.mew_studio_hk_counter
        MewHeroPageIndicator.None -> Res.string.mew_studio_hk_none
    }

private val MewHeroCta.label: StringResource
    get() = when (this) {
        MewHeroCta.VariantDefault -> Res.string.mew_studio_v_style_default
        MewHeroCta.PlayAndInfo -> Res.string.mew_studio_hk_play_info
        MewHeroCta.PlayOnly -> Res.string.mew_studio_hk_play_only
        MewHeroCta.IconButtons -> Res.string.mew_studio_hk_icons
    }

internal val MewTitleDisplay.heroLabel: StringResource
    get() = when (this) {
        MewTitleDisplay.LogoWhenAvailable -> Res.string.mew_studio_v_logo
        MewTitleDisplay.Text -> Res.string.mew_studio_v_always_text
    }

private val MewHeroAutoAdvance.label: StringResource
    get() = when (this) {
        MewHeroAutoAdvance.Classic -> Res.string.mew_studio_hk_auto_classic
        MewHeroAutoAdvance.Seconds8 -> Res.string.mew_studio_hk_8s
        MewHeroAutoAdvance.Seconds12 -> Res.string.mew_studio_hk_12s
    }

private val MewHeroItemsCount.label: StringResource
    get() = when (this) {
        MewHeroItemsCount.All -> Res.string.mew_studio_v_all
        MewHeroItemsCount.Five -> Res.string.mew_studio_v_5
        MewHeroItemsCount.Three -> Res.string.mew_studio_v_3
    }
