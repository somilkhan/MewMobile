package com.nuvio.app.features.home

// Mew: wires the existing "Smart Shelf Composer" option (NuvioEnhanced `smartShelvesEnabled`) to Home.
// Before this file the option was persisted but had no consumer (UX AUDIT H8).

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nuvio.app.features.home.components.HomeSmartShelfComposerSection
import com.nuvio.app.features.library.LibraryRepository
import com.nuvio.app.features.settings.NuvioEnhancedSettingsUiState
import com.nuvio.app.features.watchprogress.ContinueWatchingItem

internal const val MEW_HOME_SMART_SHELVES_KEY = "mew_home_smart_shelves"

/** Smart shelves render only when the user opted in and Quiet Home mode is off. */
internal fun NuvioEnhancedSettingsUiState.mewSmartShelvesVisible(): Boolean =
    enhancedHomeFeaturesEnabled && smartShelvesEnabled && !quietHomeModeEnabled

@Composable
internal fun rememberMewHomeSmartShelves(
    settings: NuvioEnhancedSettingsUiState,
    continueWatchingItems: List<ContinueWatchingItem>,
    catalogSections: List<HomeCatalogSection>,
): List<HomeSmartShelf> {
    if (!settings.mewSmartShelvesVisible()) return emptyList()
    val libraryState by remember {
        LibraryRepository.ensureLoaded()
        LibraryRepository.uiState
    }.collectAsStateWithLifecycle()
    val libraryItems = libraryState.items
    return remember(continueWatchingItems, libraryItems, catalogSections) {
        runCatching {
            buildHomeSmartShelves(
                continueWatchingItems = continueWatchingItems,
                libraryItems = libraryItems,
                catalogSections = catalogSections,
            )
        }.getOrDefault(emptyList())
    }
}

internal fun LazyListScope.mewHomeSmartShelves(
    shelves: List<HomeSmartShelf>,
    sectionPadding: Dp,
    onPosterClick: ((MetaPreview) -> Unit)?,
) {
    if (shelves.isEmpty()) return
    item(key = MEW_HOME_SMART_SHELVES_KEY, contentType = MEW_HOME_SMART_SHELVES_KEY) {
        HomeSmartShelfComposerSection(
            shelves = shelves,
            modifier = Modifier.padding(bottom = 12.dp),
            sectionPadding = sectionPadding,
            onPosterClick = onPosterClick,
        )
    }
}
