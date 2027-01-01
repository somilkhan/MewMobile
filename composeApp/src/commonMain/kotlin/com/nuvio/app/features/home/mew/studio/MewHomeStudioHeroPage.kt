package com.nuvio.app.features.home

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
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
import androidx.compose.material3.Text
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
import androidx.compose.ui.unit.sp
import com.nuvio.app.core.ui.MewPickerItem
import com.nuvio.app.core.ui.MewPickerTileShape
import com.nuvio.app.core.ui.MewStudioPreviewViewport
import com.nuvio.app.core.ui.MewStylePicker
import com.nuvio.app.core.ui.LocalMewStudio
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.fillMaxWidth
import com.nuvio.app.features.settings.MewEnumKnob
import com.nuvio.app.features.settings.MewHeroAutoAdvance
import com.nuvio.app.features.settings.MewHeroCta
import com.nuvio.app.features.settings.MewHeroHeight
import com.nuvio.app.features.settings.MewHeroItemsCount
import com.nuvio.app.features.settings.MewHeroPageIndicator
import com.nuvio.app.features.settings.MewHeroStyle
import com.nuvio.app.features.settings.MewMetaLayout
import com.nuvio.app.features.settings.MewHeroLivePreview
import com.nuvio.app.features.settings.MewKnobColumn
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
internal fun MewStudioResolved.mewHeroKnobs(): MewHomeHeroKnobs = mewHomeHeroKnobsOf(hero, meta)

private val MewPreviewHeroActions = MewHomeHeroActions(onItemClick = null, onPlayClick = null, onSaveClick = null, isSaved = { false })

/** Real Home items for previews (hero items first, then the first catalog row). Empty until Home loads. */
@Composable
internal fun rememberMewStudioPreviewItems(): List<MetaPreview> {
    val state by HomeRepository.uiState.collectAsState()
    return remember(state.heroItems, state.sections) {
        state.heroItems.ifEmpty { state.sections.firstOrNull()?.items.orEmpty() }.take(8)
    }
}

/**
 * Sample titles for hero previews before Home has loaded. Only used so a Studio hero preview always
 * runs the real hero (and so follows the metadata layout / scope / separator settings) instead of the
 * Classic sample card; real Home items replace them as soon as they exist.
 */
internal fun mewStudioSampleHeroItems(title: String, overview: String): List<MetaPreview> = listOf(
    MetaPreview(
        id = "mew-preview-sample-1", type = "movie", name = title, description = overview,
        releaseInfo = "2024", runtime = "2h 46m", imdbRating = "8.5", ageRating = "PG-13",
        genres = listOf("Sci-Fi", "Adventure", "Drama"),
    ),
    MetaPreview(
        id = "mew-preview-sample-2", type = "series", name = title, description = overview,
        releaseInfo = "2023", imdbRating = "8.1", ageRating = "TV-14", genres = listOf("Drama", "Thriller"),
    ),
)

@Composable
private fun rememberMewStudioHeroPreviewItems(): List<MetaPreview> {
    val items = rememberMewStudioPreviewItems()
    val title = stringResource(Res.string.mew_studio_preview_sample_title)
    val overview = stringResource(Res.string.mew_studio_preview_sample_overview)
    return remember(items, title, overview) { items.ifEmpty { mewStudioSampleHeroItems(title, overview) } }
}

/**
 * Settings › Hero banner live preview hook: when a Studio hero is the active Home hero, the legacy
 * stage shows that real hero (same knobs and metadata mapping as Home) instead of the Classic sample.
 * Returns false for the Classic / legacy heroes, which keep their own preview (they don't use
 * Studio metadata settings).
 */
@Composable
internal fun MewStudioHeroStagePreview(modifier: Modifier): Boolean {
    val resolved = LocalMewStudio.current
    val homeSettings by HomeCatalogSettingsRepository.uiState.collectAsState()
    val tile = mewHeroPickerValue(resolved.stored.hero.style, resolved.legacy, homeSettings.heroEnabled)
    if (!tile.isStudioHero) return false
    val items = rememberMewStudioHeroPreviewItems()
    val shown = remember(resolved) { resolved.forStaticPreview() }
    CompositionLocalProvider(LocalMewStudio provides shown) {
        MewStudioPreviewViewport(modifier.fillMaxWidth().height(MewStudioHeroStageHeight)) {
            MewStudioHeroTile(tile, shown.mewHeroKnobs(), items)
        }
    }
    return true
}

private val MewStudioHeroStageHeight = 320.dp

/** Note on the Metadata page while a Classic / legacy Home hero is active (they ignore Studio metadata). */
@Composable
internal fun MewStudioMetaClassicNote(stored: MewHeroStyle, legacy: NuvioEnhancedSettingsUiState, modifier: Modifier = Modifier) {
    val homeSettings by HomeCatalogSettingsRepository.uiState.collectAsState()
    val tile = mewHeroPickerValue(stored, legacy, homeSettings.heroEnabled)
    if (tile.isStudioHero || tile == MewHeroStyle.Classic) return // Studio hero, or hero Off
    Text(
        text = stringResource(Res.string.mew_studio_meta_classic_note),
        style = MaterialTheme.typography.bodySmall,
        color = MaterialTheme.nuvio.colors.textMuted,
        modifier = modifier,
    )
}

/**
 * Metadata page preview, Home half: the metadata line exactly as the active Studio hero draws it
 * (scope, layout, separator, genres, age badge). Classic / legacy heroes keep their own metadata
 * style, so they get a note instead of a line they would never show.
 */
@Composable
internal fun MewStudioMetaHomePreview(resolved: MewStudioResolved, modifier: Modifier = Modifier) {
    val tokens = MaterialTheme.nuvio
    val homeSettings by HomeCatalogSettingsRepository.uiState.collectAsState()
    val tile = mewHeroPickerValue(resolved.stored.hero.style, resolved.legacy, homeSettings.heroEnabled)
    val item = rememberMewStudioHeroPreviewItems().first()
    if (tile == MewHeroStyle.Classic) return // hero Off: Home shows no metadata line
    Column(modifier, verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(
            text = stringResource(Res.string.mew_studio_meta_preview_home),
            style = MaterialTheme.typography.labelMedium,
            color = tokens.colors.textMuted,
        )
        if (tile.isStudioHero) {
            val knobs = resolved.mewHeroKnobs()
            if (knobs.meta == MewMetaLayout.Classic) {
                // Same fact row the Studio hero draws when the layout is left on Classic.
                MewHeroFactRow(item)
            } else {
                MewHeroMetadata(item, knobs.resolvedMetaLayout(tile), color = tokens.colors.textSecondary)
            }
        } else {
            Text(
                text = stringResource(Res.string.mew_studio_meta_classic_note),
                style = MaterialTheme.typography.bodySmall,
                color = tokens.colors.textSecondary,
            )
        }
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
    } else if (items.isNotEmpty()) {
        // Default / legacy tiles render the real Default hero (same composable Home uses), so the
        // picker and the compare overlay show exactly what Home shows for that look.
        MewDefaultHeroTile(style, items)
    } else {
        MewHeroArtwork(url = null, modifier = Modifier.fillMaxSize())
    }
}

/** The Default (upstream Mew banner) hero for a legacy tile, static: no auto-scroll, no video, no actions. */
@Composable
private fun MewDefaultHeroTile(style: MewHeroStyle, items: List<MetaPreview>) {
    com.nuvio.app.features.home.components.MewHomeHeroSection(
        items = items,
        modifier = Modifier.fillMaxWidth(),
        viewportHeight = 640.dp,
        autoScrollEnabled = false,
        motionPreviewEnabled = false,
        posterArtHeroEnabled = style == MewHeroStyle.PosterArt,
        streamingShowcaseHeroEnabled = style == MewHeroStyle.Showcase,
        streamingShowcaseVideoPreviewEnabled = false,
        streamingShowcaseVideoPreviewSoundEnabled = false,
        originalNuvioHeroBannerEnabled = style == MewHeroStyle.OriginalBanner,
    )
}

/**
 * Press-and-hold compare: while the finger rests on the live preview (after a short hold, so taps and
 * swipes never flash), the user's Default hero crossfades in over the Mew hero. Release to return.
 * The Default layer is composed only while a hold shows it (and during its fade out); artwork stays in
 * Coil's memory cache, so later holds are still instant.
 */
@Composable
private fun MewHeroCompareOverlay(
    enabled: Boolean,
    defaultTile: MewHeroStyle,
    defaultItems: List<MetaPreview>,
    modifier: Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    if (!enabled) {
        Box(modifier) { content() }
        return
    }
    val motion = com.nuvio.app.features.home.currentMewHomeMotion()
    val scope = rememberCoroutineScope()
    var comparing by remember { mutableStateOf(false) }
    var armed by remember { mutableStateOf(false) }
    // The pinned frame's hold (its touch shields sit above this overlay's own detector) counts too.
    val frameHeld by com.nuvio.app.core.ui.LocalMewStudioPreviewHeld.current
    val showDefault = comparing || frameHeld
    val defaultAlpha by animateFloatAsState(
        targetValue = if (showDefault) 1f else 0f,
        // Review cycle 1: crossfade ≤ 150ms.
        animationSpec = motion.tweenMs(150),
        label = "mewHeroCompare",
    )
    val compareHint = stringResource(Res.string.mew_studio_hero_compare_hint)
    Box(
        modifier
            .semantics { contentDescription = compareHint }
            .pointerInput(Unit) {
                // Initial pass: the hero inside the preview is clickable and would consume the press
                // before a normal tap detector saw it. A drag before the hold threshold cancels (pager
                // swipes never flash Default); once comparing, the gesture is ours until release.
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    val hold = scope.launch {
                        delay(MewHeroCompareHoldMs)
                        armed = true
                        comparing = true
                    }
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (comparing) {
                            event.changes.forEach { it.consume() }
                        } else if ((change.position - down.position).getDistance() > viewConfiguration.touchSlop) {
                            break
                        }
                    }
                    hold.cancel()
                    comparing = false
                }
            },
    ) {
        content()
        // Compose the Default layer only while it is (becoming) visible: an alpha-0 hero would still
        // hold its artwork and pager pages (Studio preview render budget).
        if ((armed || frameHeld) && (showDefault || defaultAlpha > 0f)) {
            Box(Modifier.matchParentSize().graphicsLayer { alpha = defaultAlpha }) {
                MewStudioPreviewViewport(Modifier.matchParentSize()) { MewDefaultHeroTile(defaultTile, defaultItems) }
            }
        }
        // While held, a 12sp "Default" badge sits top-start over the Default hero; released, the hint returns.
        MewComparePill(
            text = if (showDefault) stringResource(Res.string.mew_studio_hero_compare_default) else compareHint,
            modifier = Modifier.align(if (showDefault) Alignment.TopStart else Alignment.BottomCenter).padding(10.dp),
        )
    }
}

private const val MewHeroCompareHoldMs = 220L

@Composable
private fun MewComparePill(text: String, modifier: Modifier) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp, lineHeight = 16.sp),
        color = Color.White,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .background(Color.Black.copy(alpha = 0.58f))
            .padding(horizontal = 12.dp, vertical = 6.dp),
    )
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
        val homeItems = rememberMewStudioPreviewItems()
        val sampleItems = rememberMewStudioHeroPreviewItems()
        val homeSettings by HomeCatalogSettingsRepository.uiState.collectAsState()
        // Same rendering as the picker tiles (legacy/Default tiles included); Off = the "no hero" frame.
        val tile = mewHeroPickerValue(resolved.stored.hero.style, resolved.legacy, homeSettings.heroEnabled)
        // Studio heroes always render the real hero (sample titles until Home loads) so the preview
        // follows the metadata settings exactly like Home; legacy tiles keep the Classic preview.
        val items = if (tile.isStudioHero) sampleItems else homeItems
        if (tile == MewHeroStyle.Classic || items.isNotEmpty()) {
            // Hold the live preview to compare with the user's Default hero (same composable as Home).
            val defaultTile = mewEffectiveHeroStyle(MewHeroStyle.Classic, resolved.legacy)
            MewHeroCompareOverlay(
                enabled = tile.isStudioHero && homeItems.isNotEmpty(),
                defaultTile = defaultTile,
                defaultItems = homeItems,
                modifier = modifier,
            ) {
                MewStudioPreviewViewport(Modifier.matchParentSize()) { MewStudioHeroTile(tile, resolved.mewHeroKnobs(), items) }
            }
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
