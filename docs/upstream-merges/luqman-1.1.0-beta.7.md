# luq `1.1.0-beta.7` merge ledger

Merge commit `277962d1c` on `trial/merge-cs-into-luqman` (pushed as
`integrate/merge-cs-luq-b7`), second parent `1.1.0-beta.7` (`02378b6ff`).
147 unmerged paths were resolved.

## Taken from upstream (1.1.0-beta.7)
- 65 locale `composeResources/values-XX/strings*.xml` files (all locales except
  `values/` and `values-tr/`). `values-id` and `values-in`
  `strings_downloads_legacy.xml` were deleted upstream, so they are deleted here
  too. Text nodes were rebranded `Nuvio` -> `Mew` in every locale so
  `scripts/check_no_nuvio_branding.py` passes (Mew's English base is already Mew).
- 53 upstream-only Kotlin/KTS files (usenet, calendar, iOS player, tests, ...).
- `native/usenet/{android.gradle.kts,engine-source.json,prebuilt/manifest.json}`
  (new engine pin; neither side had Mew-specific config).
- iOS: `iosApp/Configuration/Version.xcconfig`, `DownloadsLiveActivityWidget.swift`,
  `ContentView.swift`, `Player/MPVPlayerBridge.swift` (no Mew customisation).
- `composeApp/libs/lib-extractor-release.aar`.
- `androidPlaystore/.../HeroTrailerPlayerSurface.android.kt` deletion (moved to
  `androidMain` upstream).

## Hybrid files (hunk by hunk)
- `values/strings.xml`: key-level 3-way merge; upstream keys adopted, all Mew
  keys kept, English stays Mew.
- `values-tr/strings.xml`: key-level 3-way merge (3082 Mew keys + upstream keys,
  Mew wording preferred where both changed; upstream-only keys added).
- `AddonPlatform.android.kt`: kept Mew DoH imports.
- `HomeScreen.kt`: took upstream `showPremieresInCw` gating.
- `PlayerScreenRuntimeUi.kt`: took upstream night-mode API (button gating moved
  upstream); Mew cloudstream work unaffected.
- `PlayerStreamsRepository.kt`, `StreamsRepository.kt`: kept every `mewExtras`
  hook (empty-state gates, loading groups, search targets).
- `PlayerSettingsRepository.kt`, `PlayerSettingsStorage.{kt,android.kt,ios.kt}`:
  kept the Mew brightness / addon-subtitle-startup settings (Mew-only callers).
- `SettingsScreen.kt`: kept Mew settings fallback page and added upstream WebDAV.
- `SettingsModels.kt`: kept both icon imports (Tune, FolderShared).
- `SettingsSearch.kt`: kept Mew's unique `exo-chapters-alt` row id (upstream has a
  duplicate `exo-chapters` id).
- `StreamSearchSessions.kt`: kept `mewExtras.taskCount`.
- `PlaybackAvailability.kt`: kept Mew CloudStream gating (upstream's embedded /
  server / usenet checks are already in Mew's `canStreamWithContext`).
- `AppIconResources.kt`: Mew branding kept (`mew_brand_logo`), upstream per-icon
  wordmarks not used (upstream Nuvio artwork).

## Other
- `README.md`: Mew README kept, upstream version reference bumped to beta.7.
- `AndroidManifest.xml`: kept Mew `video/* http` query intent, took upstream
  `uiMode` in `configChanges`.
- `composeApp/build.gradle.kts`: kept Mew `okhttp-dnsoverhttps` / `xz` deps.
- `values/{profile_insights,autosync_toast_strings,strings_downloads_background,
  strings_playback_memory,strings_usenet}.xml` and `values-tr/autosync_toast_strings.xml`:
  key-level merges keeping both sides' keys where needed.
- `values/strings_downloads_legacy.xml`: deleted (upstream removed it, keys unused).

## Cleanup after the merge
- Removed stale `androidMain` usenet copies (`UsenetSourceStats.kt`,
  `NewznabIndexerState.kt`, `UnplayableReleases.kt`): upstream moved them to
  `commonMain` + dedicated platform files, so they were duplicate declarations.
- Removed upstream `ic_splash_logo_gold.webp` and the duplicate
  `Theme.Nuvio.Splash.Gold` style; Mew splash icon kept.

## Gates
- No conflict markers (`git grep -E '^(<<<<<<< |>>>>>>> )'`).
- `scripts/check_no_nuvio_branding.py`: OK.
- All changed XML parses (`xml.dom.minidom`).
- Brace/paren balance on every hand-edited Kotlin file matches both parents.
- No Mew `// Mew hook` lost (77 hooks in 38 files before and after).
- No same-source-set duplicate top-level declarations.
