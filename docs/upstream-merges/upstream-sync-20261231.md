# Upstream sync merge: luqmanfadlli/NuvioMobile-Enhanced `enhanced` @ `0df8c3320` (1.1.0)

Branch: `upstream/sync-20261231` (from MewMobile `enhanced` @ `b1434f66e`). Draft PR into `enhanced`.
Previous baseline: `54630d1a7` (2026-12-22). Upstream tip merged: `0df8c3320`
("chore(store): publish 1.1.0", 2026-12-30). Real merge (`git merge --no-ff`), never rebase
([ADR 0002](../adr/0002-upstream-merge-not-rebase.md)). `docs/upstream/BASELINE` moved to `0df8c3320`.
Upstream tooling (`docs/upstream/*`, `scripts/upstream/*`, `.agents/skills/upstream-sync`, `docs/adr`)
was checked out from `origin/cs3` @ `b8bbb0535`, so this branch can be reconciled when cs3 merges.

## Divergence at merge time

- Upstream: 182 commits not in Mew (121 non-merge on the first fetch, plus 1.1.0 release commits),
  389 files, +25690/−6208 from the merge-base.
- Mew `enhanced`: 1347 commits not in upstream.
- Whole merge: 28 conflicted paths (as predicted by AUDIT.md: 26 + 2 store/version files).
  No upstream commit touches CloudStream paths; `composeApp/build.gradle.kts`, ProGuard files,
  `gradle/libs.versions.toml` and `.github/` are unchanged by the merge.

## Supersedes

- `upstream/sync-20261230` (18 fix picks, 5 reverted) and the upstream part of
  `upstream/sync-20261230-812ba940f` (`812ba940f`, iOS launch animation #554). Every commit on
  those branches that came from upstream is an ancestor of `0df8c3320`, so both can be closed
  without merging. The Mew-only commits on `upstream/sync-20261230-812ba940f` (CloudStream fixes,
  AGENTS/ADR docs) belong to cs3 and are not included here.

## Adopted (everything upstream, through the merge)

SportsHub / Live TV redesign, player change-source and match-details panels, sleep timer,
reached-position tracking for streams that end early, addon pending-edit sync
(`AddonSync`, replaces the known-version/pending-remote-sync storage), Usenet indexer chips,
filters and sort, embedded subtitle autosync with cut recovery, trailer descriptions, iOS
in-app update download and iOS fixes, Trakt/Simkl/profile/debrid/plugin fixes, Slovenian and
other translations, centralised User-Agent (`appUserAgent`, still `NuvioMobile/<version>` as Mew
already sent before; a Mew UA is a separate product decision).

Discord Rich Presence removal (`f9e29bad4`) adopted as the consolidation AUDIT.md proposed:
Mew's dead copy (`DiscordRpcConfig.kt`, `strings_discord.xml` in five locales, the hidden
`SettingsPage.DiscordRpc`) is deleted; upstream's `RetiredDiscordLogin` wipes the old token.

## Skipped / kept Mew (conflict resolutions)

| Path | Resolution |
| --- | --- |
| `README.md`, `store.json`, `store-beta.json`, `iosApp/Configuration/Version.xcconfig` | Ours: Mew README, Mew store identity with empty `versions`, Mew version 1.2.0 (168). |
| `files/splash*.json` (7) | Ours: Mew ghost/wordmark launch animation (upstream "Enhanced" wordmark skipped). |
| `SettingsModels.kt` | Ours (Mew, CloudStream, AI, MyAnimeList pages) minus `DiscordRpc`. |
| `AddonPlatform{,.android,.ios}.kt` | Both API sets; Mew's known-version helpers are now unused. |
| `SupabaseProvider.kt` | Union of imports (upstream `appUserAgent`, Mew `PlatformSessionSettings`). |
| `values-es/strings.xml` | Upstream rewatch/calendar strings plus Mew wording of the tracking consent. |
| `PlayerScreenRuntimePlaybackActions.kt` `guardAbruptEnd` | Upstream reached-position logic and SportsHub fallback; Mew's null-safe `attachedScope?.launch`. |
| `PlayerScreenRuntimeUi.kt` | Mew quality-manifest detection with upstream `isLiveSource`; Mew track-quality effect plus upstream match panel. |
| `ProviderFilterRow.kt`, `StreamModels.kt`, `StreamsScreen.kt` | Upstream `chipGroups()` and `displayName`, Mew error chips, `isCloudStreamGroup` and the `· CS3` suffix. |

Post-merge fixes on the branch:

- Branding: new upstream strings (Slovenian, Usenet, Plex sign-in) said "Nuvio"; rebranded to Mew
  in text nodes only, same convention as earlier merges. `check_no_nuvio_branding.py` and
  `postmerge_check.py` pass (Mew hooks 91 → 91).
- `CloudLibrarySessionTest` (upstream `fd31661ee`) did not compile upstream either (ambiguous
  `listItems` overload, suspend `wipe()` in `@AfterTest`); fixed, and Mew tracker storages it wipes
  (AniList, WeTrakr, PublicMetaDb, anime tracking) and the profile PIN cache are initialised in its setup.

## Upstream tests that failed on Mew: resolved (no skips left)

Probe branch `upstream/probe-surface-tests` ran the tests on pristine upstream `0df8c3320`
(only test files that compile upstream kept; workflow `Probe upstream surface tests`):

| Run | Tree | Result |
| --- | --- | --- |
| [52867575060](https://github.com/somilkhan/MewMobile/actions/runs/52867575060) | pristine `0df8c3320` | 6 surface test classes fail with `UninitializedPropertyAccessException` (`ExoPlayerSurfaceTestBase.controller` never set); Trakt test fails |
| [52868868912](https://github.com/somilkhan/MewMobile/actions/runs/52868868912) | `0df8c3320` + bridge fix (`1a9ad3651`) | 34 tests, only the Trakt test fails |

So both failures are upstream-side (upstream CI does not run host tests), and both are real bugs, fixed here instead of skipped:

- `PlayerCastBridge`: the surface reported its controller before `bind()` installed the
  screen's sink, so it went to the no-op sink and the screen never got a controller. The bridge
  now delivers the controller on first bind. Un-ignored `AssRebuildAudioTrackTest`,
  `AssRebuildPositionTest`, `SameNameAudioTrackTest`, `AddonAssSubtitleSelectionTest`,
  `AudioPickWhileReloadingTest`, `DecoderFallbackSubtitleTest` (upstream `be2759667`,
  `5d745f6f3`, `2d17d3d66`, `525d390b6`, `e4de1114a`, `975b73fc1`).
- Trakt Retry-After (`6c3f08969`): `retryAfterDelayMillis` clamps to 30 s (meant for in-line
  retries), so a 420 "900 s" account limit deferred the next activity check by only 60 s.
  `retryAfterDelayMillis` takes `maxDelayMs`; Trakt activity checks (deferred, not slept on)
  use 24 h. Un-ignored `TraktApiSyncRemoteTest`; `BackendRateLimitTest` covers both caps.

The probe branch is deleted after this record; its commits are referenced above.

## Review follow-ups

- Dead code: `AddonStorage` known-version / pending-version / pending-remote-sync helpers
  (Mew, replaced by upstream `AddonSync` pending edits) removed on Android, iOS and common;
  the API now matches upstream.
- User-Agent: upstream `e290eabb6` centralises `appUserAgent = "NuvioMobile/<version>"`.
  Before the merge Mew sent `Nuvio/<version>` to add-ons (Android OkHttp interceptor, iOS Ktor
  default) and `NuvioMobile/<version>` to Supabase; now both send `NuvioMobile/<version>`. It is
  still Nuvio-prefixed (add-ons that key stream variants on it keep working) and only applies when
  the caller sets no User-Agent (`d950baa6d` on iOS). Player, CloudStream, updater (`Mew`),
  Simkl and WeTrakr keep their own agents. A Mew-branded UA is a separate product decision.
- decisions.tsv: one row per upstream non-merge commit `54630d1a7..0df8c3320` (131: 100 adopted,
  16 adapted, 15 skipped).
- Newer upstream: `enhanced` tip is still `0df8c3320` (checked 2026-12-31). `stable-release`
  has only merges of `enhanced` plus release bookkeeping (`1b07f0d01` bump version,
  `5b8c6dc2a` release tag naming, upstream CI): skipped. `feat/sports-hub` is superseded by
  its merge into `enhanced`; `feature/smart-streams` (Nov 2026) is unmerged upstream: not taken.

Known unrelated failure: `CloudStreamMatchTest.doesNotSelectPrefixOnlyMovieForShortTitle` (red on
`enhanced`, fixed on cs3).

## Device E2E needed

1. Player: ASS subtitle rebuild keeps audio track and position; same-name audio tracks; audio pick
   while loading; decoder fallback keeps subtitles (tests ignored above).
2. Player: early stream end keeps progress (new `guardAbruptEnd`), HLS quality chooser and the
   track-quality panel, change-source panel, sleep timer.
3. Live TV / SportsHub end to end, including the new SportsHub tab and hiding it.
4. Streams screen with CloudStream groups (`· CS3` suffix, error chips) next to Usenet chips.
5. Addons: install/remove/reorder while offline, then sync (new pending-edit model).
6. Sign-out wipes debrid keys, cloud library and the retired Discord token.

## CI

See the PR for run IDs (Mew CloudStream Build, `workflow_dispatch` with `build_apk=true`).
