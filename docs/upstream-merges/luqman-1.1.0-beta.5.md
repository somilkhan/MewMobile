# Nuvio 1.1.0-beta.5 integration ledger

Upstream: `luqmanfadlli/NuvioMobile-Enhanced` `1.1.0-beta.5` (build 163).
Strategy: Selective integration preserving `MewMobile` (`com.mew.mobile`), `MewSettingsHub`, `CloudStream3`, AI Assistant, Anime Tracking, DoH DNS, and Mew branding.

## Ported

### Dependencies & Manifest
- `gradle/libs.versions.toml`: bumped `composeMultiplatform` and `material3` to `1.13.0`, and `mpv-android-lib` to `0.2.2` (kept Mew's `navigation-compose`, `compottie`, `conscrypt-android`, and `jitpack.io`).
- `composeApp/src/androidMain/AndroidManifest.xml`: added `<queries>` for `video/*` (`https` and `content`) so Android 11+ external player discovery works.

### Player, Subtitles & Playback
- `9f17b072d`: pick any installed Android video player as external player (`ExternalPlayerPlatform.android.kt`).
- `#2813`: retry playback requests with non-browser UA on HTTP 428/403 (`PlayerPlaybackNetworking.kt`, preserving Mew's `ConfiguredDnsOverHttps`).
- `#2867`: restore immersive system bars after closing Android player dialogs (`PlayerPlatformEffects.android.kt`, preserving Mew's `MiniPlayerController` orientation logic).
- `488ab5eaf`: keep app background out of player control glass (`LocalAppGlass provides null` in `PlayerScreenContent.kt`).
- `56822a42f`: opt-in display cutout / notch avoidance (`avoidDisplayCutout` in `PlayerLayout.kt`, `PlayerControls.kt`, `PlayerScreenContent.kt`, `PlayerSettingsRepository.kt`, `PlayerSettingsStorage*`, `PlaybackInterfaceSettings.kt`).
- `#2206`: "Are you still watching?" auto-play prompt (`PlayerStillWatching.kt`, `PlaybackUpNextSettings.kt`, `PlayerScreenRuntimeState.kt`, `PlayerScreenRuntimeEffects.kt`, `PlayerScreenRuntimeSourceActions.kt`, `PlayerScreenRuntimeUi.kt`, `PlayerPlaybackOverlays.kt`, `NextEpisodeCard.kt`, `PlayerSettingsRepository.kt`, `PlayerSettingsStorage*`).
- `#2802`: ClearKey DRM support (`PlaybackDrm.kt`, `PlaybackDrm.android.kt`, `ClearKeyDrmSessionManager.kt`, `ClearKeyLavfOptions.kt`, `StreamClearKeys.kt`, plus Live TV Kodi DRM parsing).
- `#440`: `resolveMpvAssForceMargins` & `computeFitVideoBoundsFraction` zoom-bounds helpers (`PlayerEngine.android.kt`).
- `#2849`: fix "show only preferred languages" hiding all subtitles when no preferred language is set (`NuvioSubtitleModal.kt`).
- `#2825`: auto-play `nuvio://` stream links (`StreamAutoPlaySelector.kt`).

### Home, Navigation, Live TV & Sync
- `69ee550a0`: options to hide title and status badge on Continue Watching cards (`ContinueWatchingCardDisplayRepository.kt`, `ContinueWatchingPreferencesStorage*`, `ContinueWatchingSettingsPage.kt`, `HomeContinueWatchingSection.kt`, `ProfileRepository.kt`).
- `802a45810`: Live TV refresh progress and result toasts + Kodi DRM (`LiveTvCache.kt`, `LiveTvModels.kt`, `LiveTvRepository.kt`, `LiveTvScreen.kt`).
- `ef0569cfa`: AniList—keep caught-up airing anime as next-up seeds (`AniListProjection.kt`).
- `d1a9f2af0`, `911903d91`, `461c370c3`, `#2480`: Nuvio Sync eligibility (`NuvioSyncEligibility.kt`), watched-history sync across tracking sources (`WatchedRepository.kt`), and 0/0 completion guard (`WatchProgressRepository.kt`).
- `#476`: prevent opening the same `DetailRoute` twice on a quick double tap (`NuvioNavigator.kt`).

### New Subsystems Ported
- **Discord RPC** (`features/discord/*`, `PlayerScreenRuntimeDiscord.kt`, `DiscordRpcSettingsPage.kt`, wired into `MainActivity.kt`, `SettingsModels.kt`, `IntegrationsSettingsPage.kt`, `SettingsScreen.kt`, `PlayerScreenRuntimeEffects.kt`).
- **Calendar** (`features/calendar/*`, `CalendarStorage.android.kt`, `CalendarStorage.ios.kt`, `DateSkeletonDisplay*`, `IsoDateFormat.kt`, wired into `MainActivity.kt`).
- **MDBList**: kept Mew's existing `features/mdblist/` (already includes TMDB-to-IMDb fallback and API key timestamp tracking).

## Intentionally Skipped
- Built-in Usenet (`native/usenet`), ASR AudioSync (`silero_vad` + Sherpa ONNX), Smart Downloads (`DownloadsTransferWorker` rewrite), and Supporter Membership/Navigation3 rewrite (preserved Mew's `DownloadsForegroundService`, `MewSettingsHub`, and `CloudStream3`).
