package com.nuvio.app.features.settings

// Mew-only settings pages and host callbacks.
//
// The upstream (Luqman) SettingsScreen stays as close to upstream as possible. Everything
// Mew needs inside it is reached through:
//   * `LocalMewSettingsHost` – callbacks/state supplied by Mew's App shell, read once per screen.
//   * `mewSettingsPageContent(...)` – renders the Mew-only SettingsPage entries, one `when` branch.
//   * `mewSettingsHeaderTitleStyle(page)` – Mew header styling overrides.
// Keep new Mew pages here so upstream merges only ever touch the single hook lines.

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.ai.AiAssistantSettings
import com.nuvio.app.features.ai.AiAssistantSettingsRepository
import com.nuvio.app.features.cloudstream.CloudStreamRepository
import com.nuvio.app.features.streams.StreamSourcePreferencesRepository
import com.nuvio.app.features.details.FavoritePerson
import com.nuvio.app.features.watchprogress.ContinueWatchingItem

/**
 * CloudStream page selection, shared for the process lifetime.
 *
 * On phones every settings page is its own navigation entry, so a rememberSaveable
 * holder inside one entry is gone by the time the detail entry composes: the hub row
 * tap sets the selection in the hub entry, the detail entry reads null and shows
 * "Repository not available". CloudStreamRepository's state is process-wide too, so
 * the selection that points into it lives at the same scope. In-memory only: a detail
 * page restored after process death has no selection and falls back to its
 * not-available card.
 */
internal object CloudStreamSettingsSelection {
    val repositoryUrl = mutableStateOf<String?>(null)
    val pluginId = mutableStateOf<String?>(null)
}

@Immutable
internal data class MewSettingsHost(
    val onDownloadsClick: (() -> Unit)? = null,
    val onContinueWatchingItemClick: ((ContinueWatchingItem) -> Unit)? = null,
    val onFavoritePersonClick: ((FavoritePerson) -> Unit)? = null,
    val homescreenHideCatalogUnderline: Boolean = false,
    val aiAssistantSettings: AiAssistantSettings = AiAssistantSettings(),
    val cloudStreamSettings: CloudStreamSettingsContentParams? = null,
)

internal val LocalMewSettingsHost = staticCompositionLocalOf { MewSettingsHost() }

@Composable
internal fun ProvideMewSettingsHost(
    onDownloadsClick: (() -> Unit)?,
    onContinueWatchingItemClick: ((ContinueWatchingItem) -> Unit)?,
    onFavoritePersonClick: ((FavoritePerson) -> Unit)?,
    content: @Composable () -> Unit,
) {
    val aiAssistantSettings by remember {
        AiAssistantSettingsRepository.ensureLoaded()
        AiAssistantSettingsRepository.uiState
    }.collectAsStateWithLifecycle() // Mew hook
    val cloudStreamUiState by CloudStreamRepository.uiState.collectAsState()
    val cloudStreamAppLanguage by remember {
        ThemeSettingsRepository.ensureLoaded()
        ThemeSettingsRepository.selectedAppLanguage
    }.collectAsState()
    val cloudStreamSourcePreferences by remember {
        StreamSourcePreferencesRepository.ensureLoaded()
        StreamSourcePreferencesRepository.uiState
    }.collectAsState()
    val cloudStreamRepositoryUrl = rememberSaveable { mutableStateOf("") }
    val cloudStreamEditingRepositoryUrl = rememberSaveable { mutableStateOf<String?>(null) }
    val cloudStreamQuery = rememberSaveable { mutableStateOf("") }
    val cloudStreamSelectedLanguage = rememberSaveable { mutableStateOf<String?>(null) }
    val cloudStreamSelectedType = rememberSaveable { mutableStateOf<String?>(null) }
    val cloudStreamMessage = rememberSaveable { mutableStateOf<String?>(null) }
    val cloudStreamBulkInstallMessage = rememberSaveable { mutableStateOf<String?>(null) }
    val cloudStreamIsAddingRepository = remember { mutableStateOf(false) }
    val cloudStreamIsBulkInstalling = remember { mutableStateOf(false) }
    val cloudStreamSelectedRepositoryUrl = CloudStreamSettingsSelection.repositoryUrl
    val cloudStreamSelectedPluginId = CloudStreamSettingsSelection.pluginId
    // Subscribe this composition to the form/filter holders so changing them
    // (e.g. typing in the plugin search field) rebuilds the settings item list.
    cloudStreamRepositoryUrl.value
    cloudStreamEditingRepositoryUrl.value
    cloudStreamQuery.value
    cloudStreamSelectedLanguage.value
    cloudStreamSelectedType.value
    cloudStreamMessage.value
    cloudStreamBulkInstallMessage.value
    cloudStreamIsAddingRepository.value
    cloudStreamIsBulkInstalling.value
    cloudStreamSelectedRepositoryUrl.value
    cloudStreamSelectedPluginId.value
    val cloudStreamSettings = CloudStreamSettingsContentParams(
        uiState = cloudStreamUiState,
        selectedAppLanguage = cloudStreamAppLanguage,
        sourcePreferences = cloudStreamSourcePreferences,
        repositoryUrl = cloudStreamRepositoryUrl,
        editingRepositoryUrl = cloudStreamEditingRepositoryUrl,
        isAddingRepository = cloudStreamIsAddingRepository,
        query = cloudStreamQuery,
        selectedLanguage = cloudStreamSelectedLanguage,
        selectedType = cloudStreamSelectedType,
        message = cloudStreamMessage,
        bulkInstallMessage = cloudStreamBulkInstallMessage,
        isBulkInstalling = cloudStreamIsBulkInstalling,
        selectedRepositoryUrl = cloudStreamSelectedRepositoryUrl,
        selectedPluginId = cloudStreamSelectedPluginId,
    )
    val host = MewSettingsHost(
        onDownloadsClick = onDownloadsClick,
        onContinueWatchingItemClick = onContinueWatchingItemClick,
        onFavoritePersonClick = onFavoritePersonClick,
        aiAssistantSettings = aiAssistantSettings,
        cloudStreamSettings = cloudStreamSettings,
    )
    CompositionLocalProvider(LocalMewSettingsHost provides host, content = content)
}

/** Mew pages rendered by [mewSettingsPageContent] outside the section-driven content. */
internal val mewExplicitSettingsPages: Set<SettingsPage> = setOf(
    SettingsPage.FavoriteActors,
    SettingsPage.CloudStream,
    SettingsPage.BuiltInSources,
    SettingsPage.CloudStreamRepositoryDetail,
    SettingsPage.CloudStreamProviderDetail,
    SettingsPage.AiAssistant,
)

internal val SettingsPage.isMewPage: Boolean
    get() = this in mewExplicitSettingsPages ||
        MewSettingsSection.forPage(this) != null

/** Renders the Mew-only settings pages. Called from one `when` branch per layout. */
internal fun LazyListScope.mewSettingsPageContent(
    page: SettingsPage,
    isTablet: Boolean,
    host: MewSettingsHost,
    onPageChange: (SettingsPage) -> Unit,
) {
    MewSettingsSection.forPage(page)?.let { section ->
        nuvioEnhancedSettingsContent(isTablet = isTablet, section = section, onPageChange = onPageChange)
        return
    }
    when (page) {
        SettingsPage.FavoriteActors -> favoritePeopleContent(
            isTablet = isTablet,
            onFavoritePersonClick = host.onFavoritePersonClick,
        )
        // Store flavors never reach this page (isEnabledByPolicy falls back to Root);
        // hide rather than render Addons content under the CloudStream title.
        SettingsPage.CloudStream -> if (AppFeaturePolicy.pluginsEnabled) {
            cloudStreamSettingsContent(host.cloudStreamSettings, page, onPageChange)
        }
        SettingsPage.CloudStreamRepositoryDetail -> if (AppFeaturePolicy.pluginsEnabled) {
            cloudStreamSettingsContent(host.cloudStreamSettings, page, onPageChange)
        }
        SettingsPage.CloudStreamProviderDetail -> if (AppFeaturePolicy.pluginsEnabled) {
            cloudStreamSettingsContent(host.cloudStreamSettings, page, onPageChange)
        }
        SettingsPage.BuiltInSources -> builtInSourcesSettingsContent(isTablet = isTablet)
        SettingsPage.AiAssistant -> aiAssistantSettingsContent(
            isTablet = isTablet,
            settings = host.aiAssistantSettings,
        )
        else -> Unit
    }
}

