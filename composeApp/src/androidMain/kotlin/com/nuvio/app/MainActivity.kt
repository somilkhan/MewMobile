package com.nuvio.app

import android.content.Intent
import android.content.res.Configuration
import android.net.Uri
import com.nuvio.app.features.autosync.AutoSyncPreferencesAndroid
import android.os.Bundle
import android.provider.OpenableColumns
import android.view.KeyEvent
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent

import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.runtime.remember
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.nuvio.app.core.auth.AuthStorage
import com.nuvio.app.core.diagnostics.CrashDiagnostics
import com.nuvio.app.core.network.ServerConfigurationStorage
import com.nuvio.app.core.diagnostics.SentryInitializer
import com.nuvio.app.core.deeplink.handleAppUrl
import com.nuvio.app.core.network.DnsOverHttpsSettingsStorage
import com.nuvio.app.core.poster.CustomPosterUrlStorage
import com.nuvio.app.core.storage.PlatformLocalAccountDataCleaner
import com.nuvio.app.core.startup.StartupPreloader
import com.nuvio.app.core.sync.SyncClientIdentityStorage
import com.nuvio.app.core.ui.AppSystemUiController
import com.nuvio.app.core.ui.CardDepthStyleStorage
import com.nuvio.app.core.ui.NuvioSheetBackdrop
import com.nuvio.app.core.ui.NuvioSheetBackdropHost
import com.nuvio.app.core.ui.PosterCardStyleStorage
import com.nuvio.app.core.ui.glass.rememberNuvioBackdrop
import com.nuvio.app.features.addons.AddonHttpClientProvider
import com.nuvio.app.features.addons.AddonStorage
import com.nuvio.app.features.ai.AiAssistantSettingsStorage
import com.nuvio.app.features.collection.CollectionMobileSettingsStorage
import com.nuvio.app.features.collection.CollectionStorage
import com.nuvio.app.features.cloudstream.CloudStreamPlatformStorage
import com.nuvio.app.features.cloudstream.CloudStreamPlatformRuntime
import com.nuvio.app.features.calendar.CalendarStorage
import com.nuvio.app.features.debrid.DebridSettingsStorage
import com.nuvio.app.features.discord.DiscordRpcStorage
import com.nuvio.app.features.downloads.DownloadNetworkGuard
import com.nuvio.app.features.downloads.DownloadsLiveStatusPlatform
import com.nuvio.app.features.downloads.DownloadsExternalFolderPlatform
import com.nuvio.app.features.downloads.DownloadsPlatformDownloader
import com.nuvio.app.features.downloads.DownloadsRepository
import com.nuvio.app.features.downloads.DownloadsStorage
import com.nuvio.app.features.downloads.PendingDownloadSourceSearchPlatform
import com.nuvio.app.features.library.LibraryDisplaySettingsStorage
import com.nuvio.app.features.library.LibraryReleaseScheduleStorage
import com.nuvio.app.features.library.LibraryStorage
import com.nuvio.app.core.storage.AppFileCache
import com.nuvio.app.features.livetv.LiveTvIncomingSourceRepository
import com.nuvio.app.features.livetv.LiveTvStorage
import com.nuvio.app.features.details.MetaScreenSettingsStorage
import com.nuvio.app.features.details.FavoritePeopleStorage
import com.nuvio.app.features.details.OmdbEpisodeRatingsStorage
import com.nuvio.app.features.details.OmdbSettingsStorage
import com.nuvio.app.features.details.SeasonViewModeStorage
import com.nuvio.app.features.ratings.UserRatingsStorage
import com.nuvio.app.features.home.HomeCatalogSettingsStorage
import com.nuvio.app.features.mdblist.MdbListSettingsStorage
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationPlatform
import com.nuvio.app.features.notifications.EpisodeReleaseNotificationsStorage
import com.nuvio.app.features.player.PlayerSettingsStorage
import com.nuvio.app.features.player.PlayerTrackPreferenceStorage
import com.nuvio.app.features.player.ExternalPlayerPlatform
import com.nuvio.app.features.player.SubtitleFileCache
import com.nuvio.app.features.player.SubtitleFontFileBridge
import com.nuvio.app.features.player.PlayerPictureInPictureManager
import com.nuvio.app.features.p2p.P2pSettingsStorage
import com.nuvio.app.features.p2p.P2pStreamingEngine
import com.nuvio.app.features.plugins.PluginStorage
import com.nuvio.app.features.profiles.AvatarStorage
import com.nuvio.app.features.profiles.ProfileBiometricAuth
import com.nuvio.app.features.profiles.ProfilePinCacheStorage
import com.nuvio.app.features.profiles.ProfileStorage
import com.nuvio.app.features.search.DiscoverSelectionStorage
import com.nuvio.app.features.search.SearchHistoryStorage
import com.nuvio.app.features.servers.ServerStorage
import com.nuvio.app.features.settings.ProfileTitleFactsStorage
import com.nuvio.app.features.settings.SentrySettingsStorage
import com.nuvio.app.features.settings.AppIconPlatform
import com.nuvio.app.features.settings.ThemeSettingsStorage
import com.nuvio.app.features.settings.NuvioEnhancedBackupFileBridge
import com.nuvio.app.features.settings.NuvioEnhancedSettingsStorage
import com.nuvio.app.features.simkl.SimklAuthStorage
import com.nuvio.app.features.anime.AnimeTrackingAuthStorage
import com.nuvio.app.features.simkl.SimklSyncStorage
import com.nuvio.app.features.trakt.TraktAuthStorage
import com.nuvio.app.features.trakt.TraktCommentsStorage
import com.nuvio.app.features.trakt.TraktLibraryStorage
import com.nuvio.app.features.trakt.TraktSettingsStorage
import com.nuvio.app.features.anilist.PlatformAniListAuthPersistence
import com.nuvio.app.features.anilist.PlatformAniListSyncStorage
import com.nuvio.app.features.mdblist.PlatformMdbListAuthPersistence
import com.nuvio.app.features.mdblist.PlatformMdbListSyncStorage
import com.nuvio.app.features.publicmetadb.PlatformPublicMetaDbAuthPersistence
import com.nuvio.app.features.publicmetadb.PlatformPublicMetaDbSyncStorage
import com.nuvio.app.features.tmdb.TmdbEpisodeEnrichmentStorage
import com.nuvio.app.features.tmdb.TmdbPreviewArtworkStorage
import com.nuvio.app.features.wetrakr.PlatformWeTrakrAuthPersistence
import com.nuvio.app.features.wetrakr.PlatformWeTrakrSyncStorage
import com.nuvio.app.features.tmdb.TmdbSettingsStorage
import com.nuvio.app.features.updater.AndroidAppUpdaterPlatform
import com.nuvio.app.features.watched.WatchedStorage
import com.nuvio.app.features.streams.SmartStreamSettingsStorage
import com.nuvio.app.features.watching.domain.WatchedThresholdStorage
import com.nuvio.app.features.streams.StreamLinkCacheStorage
import com.nuvio.app.features.streams.StreamBadgeSettingsStorage
import com.nuvio.app.features.streams.StreamSourcePreferencesStorage
import com.nuvio.app.features.streams.BingeGroupCacheStorage
import com.nuvio.app.features.watchprogress.ContinueWatchingEnrichmentStorage
import com.nuvio.app.features.watchprogress.ContinueWatchingPreferencesStorage
import com.nuvio.app.features.watchprogress.ResumePromptStorage
import com.nuvio.app.features.watchprogress.WatchProgressStorage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

open class MainActivity : AppCompatActivity() {
    private val startupScope = MainScope()
    private var contentReady = false

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen().setKeepOnScreenCondition { !contentReady }
        CrashDiagnostics.initialize(applicationContext)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(
                scrim = android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.dark(
                scrim = 0xFF020404.toInt(),
            ),
        )
        ThemeSettingsStorage.initialize(applicationContext)
        com.nuvio.app.core.ui.background.AppBackgroundStorage.initialize(applicationContext)
        AppIconPlatform.initialize(applicationContext)
        NuvioEnhancedSettingsStorage.initialize(applicationContext)
        SentrySettingsStorage.initialize(applicationContext)
        SentryInitializer.start(application)
        super.onCreate(savedInstanceState)
        ProfileBiometricAuth.initialize(this)
        AutoSyncPreferencesAndroid.initialize(applicationContext) // AutoSync hook
        window.setBackgroundDrawableResource(R.color.nuvio_background)
        SyncClientIdentityStorage.initialize(applicationContext)
        // luq: on-disk HTTP cache for addon manifests/catalogs so cold starts reuse responses.
        AddonHttpClientProvider.initialize(applicationContext)
        AddonStorage.initialize(applicationContext)
        CloudStreamPlatformStorage.initialize(this)
        CloudStreamPlatformRuntime.initialize(applicationContext)
        AiAssistantSettingsStorage.initialize(applicationContext)
        AuthStorage.initialize(applicationContext)
        DnsOverHttpsSettingsStorage.initialize(applicationContext)
        ServerConfigurationStorage.initialize(applicationContext)
        LibraryStorage.initialize(applicationContext)
        FavoritePeopleStorage.initialize(applicationContext)
        LiveTvStorage.initialize(applicationContext)
        AppFileCache.initialize(applicationContext)
        WatchedStorage.initialize(applicationContext)
        MetaScreenSettingsStorage.initialize(applicationContext)
        com.nuvio.app.features.shuffle.EpisodeShuffleStorage.initialize(applicationContext)
        HomeCatalogSettingsStorage.initialize(applicationContext)
        PlayerSettingsStorage.initialize(applicationContext)
        com.nuvio.app.features.player.seekpreview.SeekPreviewAndroid.initialize(applicationContext)
        PlayerTrackPreferenceStorage.initialize(applicationContext)
        P2pSettingsStorage.initialize(applicationContext)
        P2pStreamingEngine.initialize(applicationContext)
        ExternalPlayerPlatform.initialize(applicationContext)
        SubtitleFileCache.initialize(applicationContext)
        ProfileStorage.initialize(applicationContext)
        AvatarStorage.initialize(applicationContext)
        ProfilePinCacheStorage.initialize(applicationContext)
        DiscoverSelectionStorage.initialize(applicationContext)
        SearchHistoryStorage.initialize(applicationContext)
        SeasonViewModeStorage.initialize(applicationContext)
        PosterCardStyleStorage.initialize(applicationContext)
        CustomPosterUrlStorage.initialize(applicationContext)
        CardDepthStyleStorage.initialize(applicationContext)
        DebridSettingsStorage.initialize(applicationContext)
        TmdbSettingsStorage.initialize(applicationContext)
        TmdbPreviewArtworkStorage.initialize(applicationContext)
        TmdbEpisodeEnrichmentStorage.initialize(applicationContext)
        OmdbEpisodeRatingsStorage.initialize(applicationContext)
        OmdbSettingsStorage.initialize(applicationContext)
        UserRatingsStorage.initialize(applicationContext)
        MdbListSettingsStorage.initialize(applicationContext)
        TraktAuthStorage.initialize(applicationContext)
        TraktCommentsStorage.initialize(applicationContext)
        TraktLibraryStorage.initialize(applicationContext)
        TraktSettingsStorage.initialize(applicationContext)
        PlatformMdbListAuthPersistence.initialize(applicationContext)
        ServerStorage.initialize(applicationContext)
        PlatformMdbListSyncStorage.initialize(applicationContext)
        PlatformAniListAuthPersistence.initialize(applicationContext)
        PlatformAniListSyncStorage.initialize(applicationContext)
        PlatformWeTrakrAuthPersistence.initialize(applicationContext)
        PlatformWeTrakrSyncStorage.initialize(applicationContext)
        PlatformPublicMetaDbAuthPersistence.initialize(applicationContext)
        PlatformPublicMetaDbSyncStorage.initialize(applicationContext)
        SimklAuthStorage.initialize(applicationContext)
        AnimeTrackingAuthStorage.initialize(applicationContext)
        SimklSyncStorage.initialize(applicationContext)
        LibraryDisplaySettingsStorage.initialize(applicationContext)
        DiscordRpcStorage.initialize(applicationContext)
        CalendarStorage.initialize(applicationContext)
        LibraryReleaseScheduleStorage.initialize(applicationContext)
        ContinueWatchingPreferencesStorage.initialize(applicationContext)
        ResumePromptStorage.initialize(applicationContext)
        ContinueWatchingEnrichmentStorage.initialize(applicationContext)
        EpisodeReleaseNotificationsStorage.initialize(applicationContext)
        WatchProgressStorage.initialize(applicationContext)
        StreamLinkCacheStorage.initialize(applicationContext)
        SmartStreamSettingsStorage.initialize(applicationContext)
        WatchedThresholdStorage.initialize(applicationContext)
        StreamBadgeSettingsStorage.initialize(applicationContext)
        StreamSourcePreferencesStorage.initialize(applicationContext)
        BingeGroupCacheStorage.initialize(applicationContext)
        ProfileTitleFactsStorage.initialize(applicationContext)
        PluginStorage.initialize(applicationContext)
        CollectionMobileSettingsStorage.initialize(applicationContext)
        CollectionStorage.initialize(applicationContext)
        DownloadsStorage.initialize(applicationContext)
        DownloadsExternalFolderPlatform.initialize(applicationContext)
        DownloadsPlatformDownloader.initialize(applicationContext)
        DownloadsLiveStatusPlatform.initialize(applicationContext)
        DownloadNetworkGuard.initialize(applicationContext)
        PendingDownloadSourceSearchPlatform.initialize(applicationContext)
        DownloadsLiveStatusPlatform.bindActivity(this)
        DownloadsExternalFolderPlatform.bindActivity(this)
        AndroidAppUpdaterPlatform.initialize(applicationContext)
        PlatformLocalAccountDataCleaner.initialize(applicationContext)
        EpisodeReleaseNotificationPlatform.initialize(applicationContext)
        EpisodeReleaseNotificationPlatform.bindActivity(this)
        NuvioEnhancedBackupFileBridge.bindActivity(this)
        SubtitleFontFileBridge.bindActivity(this)
        AppSystemUiController.bind(this)

        if (StartupPreloader.isComplete) {
            showContent()
        } else {
            startupScope.launch {
                StartupPreloader.awaitReady()
                if (!isFinishing && !isDestroyed) showContent()
            }
        }
    }

    private fun showContent() {
        handleIncomingAppIntent(intent)
        setContent {
            val sheetBackdropSource = rememberNuvioBackdrop()
            val sheetBackdrop = remember(sheetBackdropSource) { NuvioSheetBackdrop(sheetBackdropSource) }
            NuvioSheetBackdropHost(sheetBackdrop = sheetBackdrop) {
                App()
            }
        }
        contentReady = true
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (contentReady) handleIncomingAppIntent(intent)
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        val isDeleteKey = event.keyCode == KeyEvent.KEYCODE_DEL ||
            event.keyCode == KeyEvent.KEYCODE_FORWARD_DEL
        if (isDeleteKey && currentFocus?.onCheckIsTextEditor() != true) {
            if (event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0) {
                onBackPressedDispatcher.onBackPressed()
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }

    override fun onResume() {
        super.onResume()
        // File/content-URI existence checks can block on filesystem or provider I/O.
        // Keep resume responsive by running the cleanup off the main thread.
        lifecycleScope.launch(Dispatchers.IO) {
            DownloadsRepository.removeMissingCompletedDownloads()
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        PlayerPictureInPictureManager.onUserLeaveHint(this)
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        PlayerPictureInPictureManager.onPictureInPictureModeChanged(this, isInPictureInPictureMode)
    }

    override fun onDestroy() {
        startupScope.cancel()
        EpisodeReleaseNotificationPlatform.unbindActivity(this)
        DownloadsLiveStatusPlatform.unbindActivity(this)
        DownloadsExternalFolderPlatform.unbindActivity(this)
        NuvioEnhancedBackupFileBridge.unbindActivity(this)
        SubtitleFontFileBridge.unbindActivity(this)
        AppSystemUiController.unbind(this)
        super.onDestroy()
    }

    @Deprecated("Deprecated in Android platform APIs, still used for Storage Access Framework callbacks here.")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (NuvioEnhancedBackupFileBridge.handleActivityResult(requestCode, resultCode, data)) {
            return
        }
        if (DownloadsExternalFolderPlatform.handleActivityResult(requestCode, resultCode, data)) {
            return
        }
        if (SubtitleFontFileBridge.handleActivityResult(requestCode, resultCode, data)) {
            return
        }
        super.onActivityResult(requestCode, resultCode, data)
    }

    override fun onRequestPermissionsResult(
        requestCode: Int,
        permissions: Array<String>,
        grantResults: IntArray,
    ) {
        if (EpisodeReleaseNotificationPlatform.handlePermissionRequestResult(requestCode, grantResults)) {
            return
        }
        if (DownloadsLiveStatusPlatform.handlePermissionRequestResult(requestCode)) {
            return
        }
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
    }

    private fun handleIncomingAppIntent(intent: Intent?) {
        if (intent == null) return
        if (handleSharedStreamIntent(intent)) {
            return
        }
        val appUrl = (intent.dataString ?: intent.getStringExtra(LinkActivity.EXTRA_LINK))?.trim().orEmpty()
        if (appUrl.isBlank()) return
        handleAppUrl(appUrl)
    }

    private fun handleSharedStreamIntent(intent: Intent): Boolean {
        when (intent.action) {
            Intent.ACTION_SEND -> {
                val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)?.trim()
                if (!sharedText.isNullOrBlank()) {
                    LiveTvIncomingSourceRepository.submitText(sharedText)
                    return true
                }
                val uri = intent.getParcelableExtra(Intent.EXTRA_STREAM, Uri::class.java)
                if (uri != null && submitPlaylistUri(uri)) {
                    return true
                }
            }

            Intent.ACTION_VIEW -> {
                val dataString = intent.dataString?.trim().orEmpty()
                if (dataString.startsWith("magnet:", ignoreCase = true)) {
                    LiveTvIncomingSourceRepository.submitText(dataString)
                    return true
                }
                if (dataString.startsWith("http://", ignoreCase = true) ||
                    dataString.startsWith("https://", ignoreCase = true)
                ) {
                    val loweredPath = dataString.substringBefore('?').substringBefore('#').lowercase()
                    if (
                        loweredPath.endsWith(".m3u") ||
                        loweredPath.endsWith(".m3u8") ||
                        loweredPath.endsWith(".mp4") ||
                        loweredPath.endsWith(".mkv") ||
                        loweredPath.endsWith(".webm") ||
                        loweredPath.endsWith(".mov") ||
                        loweredPath.endsWith(".ts")
                    ) {
                        LiveTvIncomingSourceRepository.submitText(dataString)
                        return true
                    }
                }
                val data = intent.data
                if (data != null && submitPlaylistUri(data)) {
                    return true
                }
            }
        }
        return false
    }

    private fun submitPlaylistUri(uri: Uri): Boolean {
        val text = runCatching {
            contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader().use { reader -> reader.readText() }
            }
        }.getOrNull()?.trim().orEmpty()
        if (text.isBlank()) return false
        val fileName = displayNameFor(uri)
        LiveTvIncomingSourceRepository.submitPlaylistData(fileName = fileName, data = text)
        return true
    }

    private fun displayNameFor(uri: Uri): String {
        if (uri.scheme == "file") {
            return uri.lastPathSegment?.substringAfterLast('/').orEmpty().ifBlank { "Shared M3U playlist" }
        }
        return runCatching {
            contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                if (index >= 0 && cursor.moveToFirst()) cursor.getString(index) else null
            }
        }.getOrNull().orEmpty().ifBlank { "Shared M3U playlist" }
    }
}
