# Upstream sync merge: luqmanfadlli/NuvioMobile-Enhanced `enhanced` @ `a79847046`

Branch: `integrate/upstream-sync-manual-20261221` (base MewMobile `enhanced` @ `0ccb8451f`).
Merge base: `02378b6ff`. Upstream tip merged: `a79847046` ("Merge remote-tracking branch 'upstream/cmp-rewrite' into enhanced").
The earlier CI attempt (run 50921906560) aborted with 20 text conflicts; the local merge also produced
7 binary modify/delete conflicts and a `values-v31/themes.xml` modify/delete conflict.

## Textual conflicts

- `README.md` — **ours** for structure/identity (Mew's README is a full rewrite). Folded in upstream's
  new feature facts as short bullets (WebDAV servers, Continue Watching card options + Last used badge,
  notch-safe controls / external player / ended-early guard, Smart Downloads + release details,
  custom interface font).
- `values-pt-rBR/strings.xml`, `values-ru/strings.xml`, `values-ru/strings_pip.xml`, `values-vi/strings.xml`
  — **union** at key level (3-way per key). Upstream-only keys taken; Mew-only and upstream-deleted keys kept;
  for keys both changed, Mew's wording kept (all were Mew's Nuvio→Mew rebrands, e.g. `action_support_nuvio`,
  `p2p_consent_body`, `settings_licenses_attributions_nuvio_title`, `player_picture_in_picture`).
- `AppShellComponents.kt` / `HomeScreen.kt` — **both**: kept Mew's `onCloudStreamSettingsClick` hook and took
  upstream's `onFirstCatalogRendered` → `onInitialContentRendered` rename (body already used the new name).
  Home empty-state keeps Mew's CloudStream-aware condition, expressed via upstream's new `showNoSources`.
- `DetailMetaInfo.kt` — **both**: Mew `showNuvioRead`/`descriptionOnly` + upstream `ratingOrder` (both used in body).
- `EpisodeWatchedActionSheet.kt` — **both**: Mew `onDownload` + upstream rewatch params/callbacks.
- `LibraryRepository.kt` — **ours**: kept Mew's rebranded local library tab block (upstream deleted it).
- `PlayerControls.kt` — **both**: Mew `MewPlayerControlsOverlays` hook + upstream scrub-fade state;
  Mew `onSubtitleSyncClick` hook + upstream `onSubtitleLongClick` (both exist in `PlayerControlActions`).
- `AppBrandWordmark.kt` — **ours**: Mew's always-Mew-SVG wordmark rewrite (branding invariant); upstream's
  new `rememberPreloadedWordmark` has no other caller.
- `ContentDiscoverySettingsPage.kt` / `SettingsScreen.kt` — **both**: Mew CloudStream entry params + upstream
  catalogs/collections params and imports (all used in the bodies).
- `SmartStreamControls.kt` / `StreamCard.kt` — **both**: Mew `attributionLabel` + upstream `showLastUsedWhenCurrent`.
- `StreamFetchSupport.kt` — **both**: Mew's `sourceName` provider hook + upstream `addonLogo`.
- `LibraryRepositoryTest.kt` — **theirs**: `libraryTabsWithLocal` now calls upstream's `localLibraryStatusTabs()`
  (Mew never changed that line), so the test asserts the status tabs; `library_status_plan_to_watch` exists.

## Non-textual conflicts

- `androidMain/res/values-v31/themes.xml` (deleted upstream, modified by Mew) — **ours**: Mew's splash icon
  overrides (`mew_splash_icon`). Also restored Mew's `values/themes.xml` splash block, because upstream moved
  the splash styles there pointing at `ic_splash_logo*`, which Mew no longer ships (would not compile).
- `drawable-nodpi/ic_splash_logo*.webp` (7 files, deleted by Mew, modified upstream) — **ours (deleted)**:
  branding invariant, Mew splash icon stays.

## Identity files

- `iosApp/Configuration/Version.xcconfig` — **ours**: `MARKETING_VERSION=1.1.1`, `CURRENT_PROJECT_VERSION=167`
  (upstream had 1.1.0-beta.10 / 168 on its own line).
- `store-beta.json` — **ours** entirely: upstream changed nothing outside its Nuvio IPA `versions` list
  (all Nuvio builds, not Mew builds), so `versions` stays empty and Mew identity/privacy wording is kept.

## Post-merge branding

- `scripts/check_no_nuvio_branding.py`: 19 Nuvio leaks arrived from upstream translation files
  (`values-ru/strings*.xml`, `values-sk/strings.xml`, `values-b+zh+Hant/strings_*.xml`); all were
  rebranded (`NuvioTV`→`MewTV` like Mew's English strings, otherwise `Nuvio`→`Mew`). Gate is OK.
