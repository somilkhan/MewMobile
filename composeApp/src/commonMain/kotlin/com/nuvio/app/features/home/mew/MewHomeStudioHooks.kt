package com.nuvio.app.features.home

// Mew Studio (home): entry points for the one-line `// Mew hook` call sites in upstream Home files.
// Every entry point is inert (false / no-op) for default users so the upstream code path runs.

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.core.ui.LocalMewStudio
import com.nuvio.app.features.library.LibraryRepository
import com.nuvio.app.features.library.toLibraryItem
import com.nuvio.app.features.settings.NuvioEnhancedSettingsRepository
import kotlinx.coroutines.launch

/** True when the user picked one of the Studio heroes (HH-05..12) and Home isn't forced upstream. */
@Composable
internal fun mewHomeStudioHeroActive(): Boolean {
    val studio = LocalMewStudio.current
    return !studio.context.upstreamHeroActive && studio.hero.style.isStudioHero
}

/** Home hero slot for the Studio heroes; actions mirror the Mew hero (play = open, save = library). */
@Composable
internal fun MewHomeStudioHeroSlot(
    items: List<MetaPreview>,
    viewportHeight: Dp,
    listState: LazyListState,
    autoScrollEnabled: Boolean,
    onPosterClick: ((MetaPreview) -> Unit)?,
) {
    val studio = LocalMewStudio.current
    val hero = studio.hero
    val meta = studio.meta
    val scope = rememberCoroutineScope()
    val knobs = remember(hero, meta) {
        MewHomeHeroKnobs(
            height = hero.height,
            indicator = hero.pageIndicator,
            cta = hero.cta,
            title = hero.titleDisplay,
            autoAdvance = hero.autoAdvance,
            itemCount = hero.itemsCount,
            // MK-01 scope: a details-only metadata layout leaves the home hero on its variant default.
            meta = if (meta.scope == com.nuvio.app.features.settings.MewMetaScope.DetailsOnly) {
                com.nuvio.app.features.settings.MewMetaLayout.Classic
            } else {
                meta.layout
            },
        )
    }
    val actions = remember(onPosterClick) {
        MewHomeHeroActions(
            onItemClick = onPosterClick,
            onPlayClick = onPosterClick,
            onSaveClick = { item -> scope.launch { LibraryRepository.toggleSaved(item.toLibraryItem(savedAtEpochMs = 0L)) } },
            isSaved = { item -> LibraryRepository.isSaved(item.id, item.type) },
        )
    }
    MewHomeStudioHero(
        variant = hero.style,
        knobs = knobs,
        items = items,
        viewportHeight = viewportHeight,
        actions = actions,
        listState = listState,
        autoScrollEnabled = autoScrollEnabled,
    )
}

/** Home overlay for the quick button (FB-01/02); nothing is composed when it's Off. */
@Composable
internal fun MewHomeStudioQuickButtonSlot(
    listState: LazyListState,
    sections: List<HomeCatalogSection>,
    onPosterClick: ((MetaPreview) -> Unit)?,
) {
    if (LocalMewStudio.current.home.quickButton !in MEW_STUDIO_QUICK_BUTTONS) return
    Box(Modifier.fillMaxSize().navigationBarsPadding().padding(end = 16.dp, bottom = 96.dp), contentAlignment = Alignment.BottomEnd) {
        MewHomeStudioFab(
            listState = listState,
            shuffleCandidates = { sections.flatMap { it.items } },
            onPosterClick = onPosterClick,
        )
    }
}

/** "Show Ready Badge" (Continue Watching) controls the CW ready / up-next badge it describes. */
@Composable
internal fun mewReadyBadgeEnabled(): Boolean =
    NuvioEnhancedSettingsRepository.uiState.collectAsStateWithLifecycle().value.showContinueWatchingReadyBadge
