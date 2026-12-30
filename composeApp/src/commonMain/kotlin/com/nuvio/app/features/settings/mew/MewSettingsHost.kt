package com.nuvio.app.features.settings

// Mew-only settings pages and host callbacks.
//
// The upstream (Luqman) SettingsScreen stays as close to upstream as possible. Everything
// Mew needs inside it is reached through:
//   * `LocalMewSettingsHost` – callbacks/state supplied by Mew's App shell, read once per screen.
//   * `mewSettingsPageContent(...)` – renders the Mew-only SettingsPage entries, one `when` branch.
//   * `mewSettingsHeaderTitleStyle(page)` – Mew header styling overrides.
// Keep new Mew pages here so upstream merges only ever touch the single hook lines.

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.nuvio.app.core.ui.nuvioSafeBottomPadding
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubController
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubMessageSlot
import com.nuvio.app.features.plugins.cloudstream.ui.CloudStreamHubOverlays
import com.nuvio.app.features.plugins.cloudstream.ui.rememberCloudStreamHubModel
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import com.nuvio.app.core.build.AppFeaturePolicy
import com.nuvio.app.features.ai.AiAssistantSettings
import com.nuvio.app.features.ai.AiAssistantSettingsRepository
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
    // Mew: the shared CloudStream hub (also behind the Home FAB). Store flavors ship
    // without CloudStream, so they never build its model.
    val cloudStreamController = CloudStreamHubController.settings
    val cloudStreamModel = if (AppFeaturePolicy.pluginsEnabled) {
        rememberCloudStreamHubModel(cloudStreamController)
    } else {
        null
    }
    val cloudStreamSettings = cloudStreamModel?.let { model ->
        CloudStreamSettingsContentParams(
            model = model,
            controller = cloudStreamController,
            selectedRepositoryUrl = CloudStreamSettingsSelection.repositoryUrl.value,
            selectedPluginId = CloudStreamSettingsSelection.pluginId.value,
        )
    }
    val host = MewSettingsHost(
        onDownloadsClick = onDownloadsClick,
        onContinueWatchingItemClick = onContinueWatchingItemClick,
        onFavoritePersonClick = onFavoritePersonClick,
        aiAssistantSettings = aiAssistantSettings,
        cloudStreamSettings = cloudStreamSettings,
    )
    CompositionLocalProvider(LocalMewSettingsHost provides host) {
        if (cloudStreamModel == null) {
            content()
        } else {
            DisposableEffect(cloudStreamController) {
                cloudStreamController.onHostVisible()
                onDispose { cloudStreamController.onHostHidden() }
            }
            Box(modifier = Modifier.fillMaxSize(), propagateMinConstraints = true) {
                content()
                CloudStreamHubMessageSlot(
                    controller = cloudStreamController,
                    copy = cloudStreamModel.copy,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = nuvioSafeBottomPadding(8.dp)),
                )
            }
            CloudStreamHubOverlays(cloudStreamModel, cloudStreamController)
        }
    }
}

/** Mew pages rendered by [mewSettingsPageContent] outside the section-driven content. */
internal val mewExplicitSettingsPages: Set<SettingsPage> = setOf(
    SettingsPage.FavoriteActors,
    SettingsPage.CloudStream,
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
        SettingsPage.AiAssistant -> aiAssistantSettingsContent(
            isTablet = isTablet,
            settings = host.aiAssistantSettings,
        )
        else -> Unit
    }
}

