package com.nuvio.app.features.home

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.settings.MewHeroSelection
import com.nuvio.app.features.settings.canonical
import com.nuvio.app.features.settings.resolveMewHeroSelection
import com.nuvio.app.features.settings.toWrite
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
        MewHeroStyle.PeekCarousel -> Res.string.mew_v2_hh_carousel3d
        MewHeroStyle.SplitSpotlight -> Res.string.mew_v2_hh_poster_card
        MewHeroStyle.LogoStage -> Res.string.mew_v2_hh_billboard
        MewHeroStyle.Filmstrip -> Res.string.mew_studio_hh_filmstrip
        MewHeroStyle.Mosaic -> Res.string.mew_studio_hh_mosaic
        MewHeroStyle.Marquee, MewHeroStyle.LogoCollapse -> Res.string.mew_v2_hh_cinematic
        MewHeroStyle.Editorial -> Res.string.mew_v2_hh_spotlight
        MewHeroStyle.BannerStrip -> Res.string.mew_v2_hh_banner_strip
    }

/** Picker label: the Classic slot doubles as the "Off" tile of the v2 selector. */
private val MewHeroStyle.pickerLabel: StringResource
    get() = if (this == MewHeroStyle.Classic) Res.string.mew_v2_hh_off else studioLabel

private val MewHeroStyle.studioDescription: StringResource
    get() = when (this) {
        MewHeroStyle.Classic, MewHeroStyle.MewBanner -> Res.string.mew_studio_hh_mew_banner_desc
        MewHeroStyle.OriginalBanner -> Res.string.mew_studio_hh_original_desc
        MewHeroStyle.PosterArt -> Res.string.mew_studio_hh_poster_art_desc
        MewHeroStyle.Showcase -> Res.string.mew_studio_hh_showcase_desc
        MewHeroStyle.PeekCarousel -> Res.string.mew_v2_hh_carousel3d_desc
        MewHeroStyle.SplitSpotlight -> Res.string.mew_v2_hh_poster_card_desc
        MewHeroStyle.LogoStage -> Res.string.mew_v2_hh_billboard_desc
        MewHeroStyle.Filmstrip -> Res.string.mew_studio_hh_filmstrip_desc
        MewHeroStyle.Mosaic -> Res.string.mew_studio_hh_mosaic_desc
        MewHeroStyle.Marquee, MewHeroStyle.LogoCollapse -> Res.string.mew_v2_hh_cinematic_desc
        MewHeroStyle.Editorial -> Res.string.mew_v2_hh_spotlight_desc
        MewHeroStyle.BannerStrip -> Res.string.mew_v2_hh_banner_strip_desc
    }

private val MewHeroStyle.pickerDescription: StringResource
    get() = if (this == MewHeroStyle.Classic) Res.string.mew_v2_hh_off_desc else studioDescription

/**
 * v2 selector in one picker: **Off** (the Classic slot), the **Default** upstream heroes (Mew banner =
 * today's look, then the legacy tiles), then the Mew styles. Mew styles work regardless of the upstream
 * "Show hero" switch.
 */
internal val MEW_HERO_PICKER_STYLES: List<MewHeroStyle> = listOf(
    MewHeroStyle.Classic,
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

/** Picker value for the current state: Classic = Off, legacy tile = Default look, else the Mew style. */
internal fun mewHeroPickerValue(stored: MewHeroStyle, legacy: NuvioEnhancedSettingsUiState, upstreamHeroEnabled: Boolean): MewHeroStyle =
    when (resolveMewHeroSelection(stored, upstreamHeroEnabled)) {
        MewHeroSelection.Off -> MewHeroStyle.Classic
        MewHeroSelection.Default -> mewEffectiveHeroStyle(MewHeroStyle.Classic, legacy)
        is MewHeroSelection.Mew -> stored.canonical()
    }

/**
 * Applies a v2 selection: Off / Default write the upstream switch, a Mew style only writes
 * `studio.hero.style` (and leaves the upstream switch alone). [legacyTile] picks which upstream look
 * Default uses (Mew banner / Original / Poster art / Showcase); null keeps the current one.
 */
internal fun mewSelectHero(
    selection: MewHeroSelection,
    update: ((MewStudioSettings) -> MewStudioSettings) -> Unit,
    legacyTile: MewHeroStyle? = null,
) {
    val write = selection.toWrite()
    if (selection is MewHeroSelection.Mew) {
        update { it.copy(hero = it.hero.copy(style = write.style)) }
    } else {
        if (legacyTile != null) mewSelectHeroStyle(legacyTile, update) else update { it.copy(hero = it.hero.copy(style = write.style)) }
    }
    write.upstreamHeroEnabled?.let { enabled ->
        if (HomeCatalogSettingsRepository.uiState.value.heroEnabled != enabled) HomeCatalogSettingsRepository.setHeroEnabled(enabled)
    }
}

/** Maps a picker tile to its selection (see [MEW_HERO_PICKER_STYLES]). */
internal fun mewSelectHeroTile(tile: MewHeroStyle, update: ((MewStudioSettings) -> MewStudioSettings) -> Unit) = when {
    tile == MewHeroStyle.Classic -> mewSelectHero(MewHeroSelection.Off, update)
    tile.isStudioHero -> mewSelectHero(MewHeroSelection.Mew(tile), update)
    else -> mewSelectHero(MewHeroSelection.Default, update, legacyTile = tile)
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
    if (style == MewHeroStyle.Classic) {
        MewHeroOffTile()
    } else if (style.isStudioHero && items.isNotEmpty()) {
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

/** "Off" tile: an empty home top with the first rows pulled up (no hero). */
@Composable
private fun BoxScope.MewHeroOffTile() {
    val c = MaterialTheme.nuvio.colors
    Column(
        Modifier.fillMaxSize().background(c.background).padding(top = 48.dp, start = 16.dp, end = 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        repeat(3) {
            Box(Modifier.width(120.dp).height(14.dp).clip(RoundedCornerShape(7.dp)).background(c.textPrimary.copy(alpha = 0.18f)))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(3) { Box(Modifier.width(96.dp).aspectRatio(2f / 3f).clip(RoundedCornerShape(12.dp)).background(c.textPrimary.copy(alpha = 0.10f))) }
            }
        }
    }
    Icon(
        Icons.Rounded.VisibilityOff,
        contentDescription = null,
        tint = c.textSecondary,
        modifier = Modifier.align(Alignment.TopEnd).padding(14.dp).size(28.dp),
    )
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
        val effective = mewHeroPickerValue(resolved.stored.hero.style, resolved.legacy, HomeCatalogSettingsRepository.uiState.collectAsState().value.heroEnabled)
        val h = resolved.stored.hero
        val parts = buildList {
            if (effective != MewHeroStyle.MewBanner) add(stringResource(effective.pickerLabel))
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
        val homeSettings by HomeCatalogSettingsRepository.uiState.collectAsState()
        // Same rendering as the picker tiles (legacy/Default tiles included); Off = the "no hero" frame.
        val tile = mewHeroPickerValue(resolved.stored.hero.style, resolved.legacy, homeSettings.heroEnabled)
        if (tile == MewHeroStyle.Classic || items.isNotEmpty()) {
            MewStudioPreviewViewport(modifier) { MewStudioHeroTile(tile, resolved.mewHeroKnobs(), items) }
        } else {
            MewHeroLivePreview(state = rememberMewLivePreviewState(), modifier = modifier)
        }
    }

    @Composable
    override fun Content(scope: MewStudioPageScope) {
        val items = rememberMewStudioPreviewItems()
        val homeSettings by HomeCatalogSettingsRepository.uiState.collectAsState()
        val selected = mewHeroPickerValue(scope.stored.hero.style, scope.legacy, homeSettings.heroEnabled)
        val knobs = scope.resolved.mewHeroKnobs()
        val pickerItems = MEW_HERO_PICKER_STYLES.map { style ->
            MewPickerItem(
                value = style,
                label = stringResource(style.pickerLabel),
                description = stringResource(style.pickerDescription),
                isClassic = style == MewHeroStyle.MewBanner,
            )
        }
        SettingsGroup(isTablet = scope.isTablet) {
            MewStylePicker(
                items = pickerItems,
                selected = selected,
                onSelect = { mewSelectHeroTile(it, scope::update) },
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
                if (selected.pages) {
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
