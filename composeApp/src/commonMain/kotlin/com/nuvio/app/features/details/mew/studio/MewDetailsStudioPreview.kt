package com.nuvio.app.features.details

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.MewStudioPreviewViewport
import com.nuvio.app.core.ui.nuvio
import com.nuvio.app.features.details.components.MewDetailHero
import com.nuvio.app.features.details.components.MewDetailHeroArgs
import com.nuvio.app.features.home.HomeRepository
import com.nuvio.app.features.home.MetaPreview
import com.nuvio.app.features.settings.MewStudioResolved
import nuvio.composeapp.generated.resources.Res
import nuvio.composeapp.generated.resources.action_play
import nuvio.composeapp.generated.resources.mew_studio_details_preview_empty
import nuvio.composeapp.generated.resources.mew_studio_meta_preview_details
import org.jetbrains.compose.resources.stringResource

// Live previews for the details Studio pages: real Home titles rendered through the real details composables.

/** A real loaded Home title as [MetaDetails] (no network; only the fields Home already has). */
internal fun MetaPreview.mewStudioPreviewMeta(): MetaDetails = MetaDetails(
    id = id,
    type = type,
    name = name,
    poster = poster,
    background = banner ?: landscapePoster ?: poster,
    logo = logo,
    description = description,
    releaseInfo = releaseInfo,
    status = status,
    imdbRating = imdbRating,
    ageRating = ageRating,
    runtime = runtime,
    genres = genres,
    language = language,
)

@Composable
internal fun rememberMewStudioPreviewMeta(): MetaDetails? {
    val item = rememberMewStudioPreviewItem()
    return remember(item) { item?.mewStudioPreviewMeta() }
}

/** The real Home title every details preview and picker tile renders (banner art preferred). */
@Composable
internal fun rememberMewStudioPreviewItem(): MetaPreview? {
    val state by HomeRepository.uiState.collectAsState()
    return remember(state.heroItems, state.sections) {
        state.heroItems.firstOrNull { !it.banner.isNullOrBlank() }
            ?: state.sections.firstNotNullOfOrNull { section -> section.items.firstOrNull { !it.banner.isNullOrBlank() } }
            ?: state.heroItems.firstOrNull()
    }
}

@Composable
internal fun MewStudioDetailsEmptyPreview(modifier: Modifier) {
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(
            text = stringResource(Res.string.mew_studio_details_preview_empty),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.nuvio.colors.textMuted,
            modifier = Modifier.padding(16.dp),
        )
    }
}

/** Resolves the render the details screen would use for [meta] under [resolved]. */
@Composable
internal fun rememberMewStudioDetailsRender(resolved: MewStudioResolved, meta: MetaDetails): MewDetailsRender {
    val screen by remember {
        MetaScreenSettingsRepository.ensureLoaded()
        MetaScreenSettingsRepository.uiState
    }.collectAsState()
    val look = remember(resolved) { mewDetailsLookFrom(resolved) }
    return remember(look, meta, screen.tabLayout, resolved.legacy.cinematicDetailHeaderEnabled) {
        resolveMewDetailsRender(
            look,
            MewDetailsContext(
                isTabletLayout = false,
                isLandscape = false,
                tabLayout = screen.tabLayout,
                cinematicHeaderEnabled = resolved.legacy.cinematicDetailHeaderEnabled,
                isSeries = meta.mewIsSeriesLike(),
                hasBackdrop = !(meta.background ?: meta.poster).isNullOrBlank(),
                galleryImageCount = meta.mewGalleryImages().size,
                ratingsAvailable = !meta.imdbRating.isNullOrBlank(),
            ),
        )
    }
}

/**
 * Pinned preview for the details pages. Mew heroes render through [MewDetailHero] in a 360×640 screen;
 * Classic / Cinematic render the real upstream hero ([MewStudioUpstreamDetailsFrame]).
 */
@Composable
internal fun MewStudioDetailsPreview(resolved: MewStudioResolved, modifier: Modifier, showBody: Boolean) {
    val meta = rememberMewStudioPreviewMeta()
    if (meta == null) {
        MewStudioDetailsEmptyPreview(modifier)
        return
    }
    val render = rememberMewStudioDetailsRender(resolved, meta)
    val hero = render.hero
    if (hero == null && !showBody) {
        // Classic / Cinematic: the real upstream hero + action row (device pass 622d462d1 showed the old
        // approximation frame unchanged after picking Cinematic, so preview != real screen).
        MewStudioPreviewViewport(modifier) { MewStudioUpstreamDetailsFrame(meta, resolved.legacy.cinematicDetailHeaderEnabled) }
        return
    }
    val background = MaterialTheme.colorScheme.background
    MewStudioPreviewViewport(modifier) {
        CompositionLocalProvider(LocalMewDetailsRender provides render) {
            Column(Modifier.fillMaxSize().background(background)) {
                if (hero != null && !showBody) {
                    MewDetailHero(
                        hero,
                        MewDetailHeroArgs(
                            meta = meta, look = render.look, isTablet = false, contentMaxWidth = 360.dp,
                            horizontalPadding = 16.dp, viewportHeight = 640.dp,
                            scrollOffsetPx = { 0f }, stretchPx = { 0f }, onHeightChanged = {},
                            onBackdropLoaded = { _, _ -> }, showOverallRatings = true, isMdbListActive = false,
                            trailerSourceUrl = null, trailerSourceAudioUrl = null, trailerReady = false,
                            trailerPlayWhenReady = { false }, trailerMuted = true, onTrailerMuteToggle = {},
                            onTrailerReady = {}, onTrailerFinished = {}, backgroundColor = background,
                        ),
                    )
                    MewPreviewDetailActions(meta)
                } else {
                    MewStudioDetailsBodySample(meta, render)
                }
            }
        }
    }
}

/**
 * Classic / Cinematic details hero exactly as MetaDetailsScreen renders it on a phone: upstream DetailHero or
 * CinematicDetailHeader, then upstream DetailActions with the user's icon-row setting. Static: no trailer, no scroll.
 */
@Composable
private fun MewStudioUpstreamDetailsFrame(meta: MetaDetails, cinematic: Boolean) {
    val screen by MetaScreenSettingsRepository.uiState.collectAsState()
    val background = MaterialTheme.colorScheme.background
    Column(Modifier.fillMaxSize().background(background)) {
        if (cinematic) {
            com.nuvio.app.features.details.components.CinematicDetailHeader(
                meta = meta, isTablet = false, contentMaxWidth = 360.dp,
                scrollOffsetProvider = { 0f }, stretchPx = { 0f }, onHeightChanged = {},
                onBackdropLoaded = { _, _ -> }, onCompanyClick = null,
            )
        } else {
            com.nuvio.app.features.details.components.DetailHero(meta = meta, contentMaxWidth = 360.dp)
        }
        Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
            com.nuvio.app.features.details.components.DetailActions(
                playLabel = stringResource(Res.string.action_play), playEnabled = true,
                isSaved = false, isWatched = false, isTablet = false, shuffleEnabled = false,
                onPlayClick = {}, onPlayLongClick = null, onShuffleClick = null,
                onWatchedClick = {}, onSaveClick = {}, onSaveLongClick = null, onDownloadClick = {},
                iconActionRow = screen.iconActionRow,
            )
        }
    }
}

/** Two real sections (Overview + Details) framed by the chosen body layout. */
@Composable
private fun MewStudioDetailsBodySample(meta: MetaDetails, render: MewDetailsRender) {
    val screen by MetaScreenSettingsRepository.uiState.collectAsState()
    val sections = remember(screen.items) {
        listOf(MetaScreenSectionKey.OVERVIEW, MetaScreenSectionKey.DETAILS).mapNotNull { key -> screen.items.firstOrNull { it.key == key } }
    }
    Column(Modifier.fillMaxWidth().padding(top = 24.dp)) {
        Text(
            text = meta.name,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
        )
        sections.forEach { section ->
            MewDetailSectionContainer(
                sections = listOf(section),
                titleId = meta.id,
                horizontalPadding = 16.dp,
                contentMaxWidth = 360.dp,
            ) {
                if (section.key == MetaScreenSectionKey.OVERVIEW) {
                    CompositionLocalProvider(LocalMewDetailsRender provides render.copy(heroOwnsMeta = false)) {
                        com.nuvio.app.features.details.components.DetailMetaInfo(meta = meta)
                    }
                } else {
                    Text(
                        text = (meta.genres + listOfNotNull(meta.language, meta.status)).joinToString(" · "),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onBackground,
                    )
                }
            }
        }
    }
}

/** Metadata-line preview: the real overview block (upstream meta row + `// Mew hook`) for a real title. */
@Composable
internal fun MewStudioMetaPreview(resolved: MewStudioResolved, modifier: Modifier) {
    val meta = rememberMewStudioPreviewMeta()
    if (meta == null) {
        // Home not loaded yet: the Home half still previews (sample title); Details waits for a real title.
        Column(
            modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
        ) {
            com.nuvio.app.features.home.MewStudioMetaHomePreview(resolved)
            Text(
                text = stringResource(Res.string.mew_studio_details_preview_empty),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.nuvio.colors.textMuted,
            )
        }
        return
    }
    val render = rememberMewStudioDetailsRender(resolved, meta)
    Column(
        modifier.fillMaxSize().background(MaterialTheme.colorScheme.background).padding(16.dp),
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
    ) {
        // Home and Details side by side so the scope switch (Both / Home only / Details only) is visible.
        com.nuvio.app.features.home.MewStudioMetaHomePreview(resolved, Modifier.padding(bottom = 16.dp))
        Text(
            text = stringResource(Res.string.mew_studio_meta_preview_details),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.nuvio.colors.textMuted,
            modifier = Modifier.padding(bottom = 6.dp),
        )
        Text(
            text = meta.name,
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(bottom = 8.dp),
        )
        CompositionLocalProvider(LocalMewDetailsRender provides render.copy(heroOwnsMeta = false)) {
            com.nuvio.app.features.details.components.DetailMetaInfo(meta = meta)
        }
    }
}

/**
 * v2 picker-thumbnail entry point: the real details hero for [style] and [item] at the caller's fixed
 * viewport, with motion frozen and no trailer. Classic / Cinematic render the real upstream hero.
 */
@Composable
internal fun androidx.compose.foundation.layout.BoxScope.MewDetailsHeroPreview(
    style: com.nuvio.app.features.settings.MewDetailsHeroStyle,
    item: MetaPreview,
    modifier: Modifier = Modifier,
) {
    val current = com.nuvio.app.core.ui.LocalMewStudio.current
    val resolved = current.copy(
        settings = current.settings.copy(details = current.settings.details.copy(hero = style)),
        motion = current.motion.forStaticPreview(),
    )
    val meta = remember(item) { item.mewStudioPreviewMeta() }
    val render = rememberMewStudioDetailsRender(resolved, meta)
    val hero = render.hero
    val background = MaterialTheme.colorScheme.background
    CompositionLocalProvider(com.nuvio.app.core.ui.LocalMewStudio provides resolved) {
        Box(modifier.matchParentSize().background(background)) {
            if (hero == null) {
                MewStudioUpstreamDetailsFrame(meta, cinematic = style == com.nuvio.app.features.settings.MewDetailsHeroStyle.Cinematic)
            } else {
                CompositionLocalProvider(LocalMewDetailsRender provides render) {
                    Column(Modifier.fillMaxSize()) {
                    MewDetailHero(
                        hero,
                        MewDetailHeroArgs(
                            meta = meta, look = render.look, isTablet = false, contentMaxWidth = 360.dp,
                            horizontalPadding = 16.dp, viewportHeight = 640.dp,
                            scrollOffsetPx = { 0f }, stretchPx = { 0f }, onHeightChanged = {},
                            onBackdropLoaded = { _, _ -> }, showOverallRatings = true, isMdbListActive = false,
                            trailerSourceUrl = null, trailerSourceAudioUrl = null, trailerReady = false,
                            trailerPlayWhenReady = { false }, trailerMuted = true, onTrailerMuteToggle = {},
                            onTrailerReady = {}, onTrailerFinished = {}, backgroundColor = background,
                        ),
                    )
                    MewPreviewDetailActions(meta)
                    }
                }
            }
        }
    }
}

/** The same action block the real page renders under every Mew hero, so preview == real. */
@Composable
private fun MewPreviewDetailActions(meta: MetaDetails) {
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
        com.nuvio.app.features.details.components.MewDetailActionsSlot(
            metaId = meta.id, playLabel = stringResource(Res.string.action_play), playEnabled = true,
            isSaved = false, isWatched = false, shuffleEnabled = false,
            onPlayClick = {}, onPlayLongClick = null, onShuffleClick = null,
            onWatchedClick = {}, onSaveClick = {}, onSaveLongClick = null,
            onDownloadClick = {}, onPlayFromStartClick = null,
            onPlayExternallyClick = null, onRateClick = null,
        )
    }
}
