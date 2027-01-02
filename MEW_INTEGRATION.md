# Mew ⇄ luqman upstream integration guide

Mew Mobile tracks **luqmanfadlli/NuvioMobile-Enhanced** ("luq") as its upstream.
This file explains how the codebase is laid out so future luq releases can be merged
with small, predictable conflicts.

Last full upstream merge: luq `enhanced` @ `54630d1a7` (1.1.0-beta.10-2, PR #95,
[record](docs/upstream-merges/upstream-54630d1a7.md)); later upstream commits are tracked one by
one in [docs/upstream/decisions.tsv](docs/upstream/decisions.tsv). The process, tooling and
scheduled workflow are in [docs/upstream/README.md](docs/upstream/README.md); this file keeps the
code-layout and branding rules that every merge must respect.

## Feature rule

| Situation | What we do |
|---|---|
| Feature exists only in Mew | Keep it (moved into a `mew/` file where possible) |
| Feature exists only in luq | Adopt it |
| Both have it, luq's version is newer/better | Take luq's version, keep Mew-only bits as hooks |
| Both have it, Mew's is the product identity (app shell, theme, updater, downloads, CloudStream, MyAnimeList, cinematic hero, details screen, profiles) | Keep Mew's, adapt luq callers through compat files |

## The `mew/` convention

1. **Mew-only code lives in `…/features/<feature>/mew/*.kt`**, using the *same package*
   as the upstream feature (`package com.nuvio.app.features.<feature>`). Because the
   package is the same, upstream files can call Mew code without new imports.
2. **Upstream (luq) files only get one-line hooks**, marked with a `// Mew hook` comment.
   When a luq file changes in the next release you can usually take luq's file whole
   and re-apply the few `// Mew hook` lines (`rg -n "Mew hook" <file>` lists them).
3. **Compat shims** (`Mew*Compat.kt`) provide luq APIs on top of Mew implementations,
   so luq screens compile against Mew modules (e.g. What's New on Mew's updater).
4. Private top-level names are file-scoped but class names are not: never declare the
   same top-level class/object name in an upstream file and a `mew/` file.

### Current `mew/` files

| File | Purpose |
|---|---|
| `settings/mew/MewSettingsRoot.kt`, `MewSettingsHost.kt`, `MewSettingsSearch.kt` | Mew-only settings pages inserted into luq's redesigned settings categories |
| `settings/mew/MewPlaybackSettingsExtras.kt` | Mew-only playback options shown inside luq playback sub-pages |
| `settings/mew/MewProfileInsights.kt` | Favorite people, concierge, profile background in luq profile page |
| `settings/mew/MewTrackingProviderCards.kt` | MyAnimeList (and legacy Mew AniList) tracking cards |
| `streams/mew/MewStreamSearchExtras.kt`, `MewStreamsScreenExtras.kt` | CloudStream search title, episode synopsis on the streams screen |
| `home/components/mew/MewHomeHeroSection.kt` | Mew cinematic home hero (luq `HomeHeroSection.kt` kept verbatim) |
| `downloads/mew/MewDownloadBadgeSupport.kt`, `MewDownloadSubtitles.kt` | luq download badges / subtitle lookups on Mew downloads |
| `library/mew/MewLibraryReleaseSchedule.kt` | luq release-schedule API (Upcoming, clear cache) on the Mew library |
| `player/mew/MewPlayerControlsExtras.kt`, `MewPlayerNextEpisode.kt` | device-status overlay, random-episode, prepared next episode |
| `androidMain/.../player/mew/MewPlayerEngineHelpers.android.kt` | Mew engine test helpers |
| `livetv/mew/MewLiveTvIncomingSource.kt` | Shared-link / M3U intake into luq Live TV |
| `updater/mew/MewSemanticVersion.kt`, `MewWhatsNewUpdaterCompat.kt` | luq What's New on the Mew updater (Mew release repo) |
| `com/nuvio/app/mew/MewAppShellCompat.kt` | luq app-shell helpers (`AppLoadingProfileAvatar`) for luq settings on Mew's shell |
| `streams/mew/MewCloudStreamFetchSupport.kt` | CloudStream stream resolution, title matching and episode mapping (from `StreamFetchSupport.kt`) |
| `home/mew/MewCloudStreamHomeSupport.kt` | CloudStream home shelves: provider gating, MainPage scan, section building and keys (from `HomeRepository.kt`, `HomeModels.kt`) |
| `home/mew/MewCloudStreamHomeScreenSupport.kt` | CloudStream "CS3" Home provider picker (from `HomeScreen.kt`) |
| `search/mew/MewCloudStreamSearchSupport.kt` | CloudStream search sections, Discover providers and main pages, `CLOUDSTREAM_SEARCH_*` (from `SearchRepository.kt`) |
| `catalog/mew/MewCloudStreamCatalogSupport.kt` | `CatalogTarget.CloudStream` paging and `selectCloudStreamCategoryItems` (from `CatalogRepository.kt`) |
| `details/mew/MewCloudStreamDetailsSupport.kt` | CloudStream detail gate, timeout and provider load (from `MetaDetailsRepository.kt`) |
| `details/mew/MewCloudStreamAddonMetadata.kt`, `MewCloudStreamAddonMetadataStorage.kt` (+ android/ios actuals) | Opt-in "Use add-on metadata for CloudStream titles": id resolution, confident TMDB match, add-on/TMDB fetch, merge, "Metadata: <add-on>" line, persisted toggle |
| `home/mew/MewCloudStreamHeroMetadata.kt` | Same toggle for the Home hero: enriches CloudStream hero items in the data layer (memory + 12 h disk cache, 2 concurrent lookups) |

CloudStream code lives in the `MewCloudStream*Support.kt` files above. The upstream
files they came from (`StreamFetchSupport.kt`, `HomeRepository.kt`, `HomeModels.kt`,
`HomeScreen.kt`, `SearchRepository.kt`, `CatalogRepository.kt`,
`MetaDetailsRepository.kt`) only call into them from `// Mew hook` lines. CloudStream
state that is owned by an upstream object (for example the selected Home provider in
`HomeRepository`, `loadCloudStream` in `MetaDetailsRepository`, and the stored
`cloudStreamProviderId` in `HomeCatalogSettingsRepository`) still lives in that file.

### CloudStream add-on metadata (opt-in)

Settings > CloudStream > "Use add-on metadata for CloudStream titles" (default **OFF**;
with it off every code path returns the CloudStream data unchanged). When ON:

1. **Id**: LoadResponse `imdbId`/`tmdbId`; otherwise a TMDB search by the cleaned title
   (`cloud/CloudTitleParser.kt` cleaner) + year, accepted only for exactly one candidate
   with an exact normalized title and the same year. No confident id = CloudStream data.
2. **Meta**: enabled add-ons that support `meta` for that id, in add-on order (5 s each),
   then TMDB (`TmdbMetadataService.fetchStandaloneMeta`, 5 s); 15 s total.
3. **Merge** (`mergeCloudStreamMetaWithAddon`): add-on name, logo, poster, background,
   description, year, genres, cast, rating, runtime, trailers. CloudStream keeps the
   route id, type, videos (ids/playback data, so playback, failover, watch progress and
   Continue Watching are unchanged), `imdbId` and links. Series episode titles/thumbnails
   are overlaid only on an exact season+episode match.
4. **Details**: waits up to 3.5 s, then paints CloudStream data and swaps the presentation
   in when it arrives (`awaitLateCloudStreamAddonMeta`, one hook in the CloudStream branch
   of `MetaDetailsRepository.load`). The overview shows "Metadata: <add-on>"
   (`MewCloudStreamMetadataSourceLine`, one hook in `MetaDetailsScreen.kt`).
5. **Home hero**: `HomeRepository.publishCurrentState` publishes hero items through
   `mewCloudStreamHeroItems` (cached presentations only, synchronous) and then
   `mewRequestCloudStreamHeroMetadata` resolves the rest in the background and swaps them
   in. Hero composables are not touched; they already prefer `logo` when set.

### Hybrid files (expect conflicts here)

These were merged by hand and mix both sides; review them carefully on every merge:
`App.kt`, `HomeScreen.kt`, `HomeRepository.kt`, `TmdbMetadataService.kt`,
`MetaDetailsRepository.kt`, `details/MetaDetailsScreen.kt` (Mew), `SearchRepository.kt`,
`MainActivity.kt`, `PlayerScreenRuntimeUi.kt`, `PlayerScreenRuntimeEffects.kt`,
`PlayerControls.kt`, `AddonRepository.kt`.

## Merging the next luq release

```bash
git fetch luq --tags
git switch -c integrate/luqman-<tag> origin/enhanced
git merge --no-commit <tag>          # resolve file by file
export UPSTREAM_REF=<tag>
```

Resolve conflicts with the feature rule. For files that only carry `// Mew hook` lines,
take luq's file (`git checkout <tag> -- <file>`) and re-apply the hooks.
Then run the static checks from the repo root (no JDK needed):

```bash
python3 scripts/upstream/postmerge_check.py --against origin/enhanced   # conflict markers, Mew hook count, branding, inert stubs
python3 scripts/check_no_nuvio_branding.py                             # user-visible Nuvio text
```

Kotlin-level problems (unresolved imports, missing `actual`s, duplicate declarations) are caught
by `:composeApp:compileAndroidMain` and the host tests in `mew-cloudstream-build.yml`; push the
integration branch and read the CI result. (Earlier versions of this guide listed
`tools/upstream-merge/*.py` helpers; they were never committed to the repository.) Strings:
merge `strings.xml` per key (keep Mew keys, add new upstream keys, rebrand new text to Mew).

Branding rules: user-visible text says **Mew**, except "upstream Nuvio", "Nuvio Supporter",
"Supporting Nuvio", "Nuvio tier" and the "Nuvio web panel". The Mew settings page is titled
**Mew Enhanced** (#65). CI rejects `Discord`, `Ko-fi` and `Nuvio Enhanced` in
`composeResources/*/strings.xml`.

### Branding assets that must stay Mew (binary/visual - string greps cannot catch these)

Text checks (`check_no_nuvio_branding.py`, the CI string lint) only see text. Upstream also
ships **image** assets whose "Nuvio" text is baked into pixels, and a rebase can silently
restore them (this happened in the 1.1.0-beta.5 rebase: the startup loading screen showed
the Nuvio wordmark again). On every merge/rebase, check these by eye on a real screen:

| Asset group | Paths | Mew state |
|---|---|---|
| Brand wordmark (startup, profile picker, auth) | `composeResources/drawable/app_logo_wordmark*.png` via `AppIconResources.wordmarkResource` | **Mew wordmark** - mapping pinned to `mew_brand_logo.svg` (`AppIconOptionTest.wordmarkIsAlwaysTheMewBrandLogo`). Never take upstream's per-icon wordmark PNGs. |
| Splash icon | `composeApp/src/androidMain/res/drawable-nodpi/mew_splash_icon.webp` + `values*/themes.xml` `windowSplashScreenAnimatedIcon` | Mew ghost |
| Launcher / alternate icons, notification icon | `mipmap-*/ic_launcher*`, `ic_mew_launcher_*`, notification drawables | Mew |
| Brand SVGs | `composeResources/drawable/mew_brand_logo.svg`, `mew_logo.svg`, `mew_mascot_*.svg`, `profile_background_mew.svg` | Mew |

Verification rule after any rebase/merge: install the CI APK and look at **(a) cold-start loading screen,
(b) profile picker, (c) launcher icon + splash** before signing off. A green branding script is
necessary, not sufficient.

### Why conflicts repeat

Both sides keep editing the same upstream files (the hybrid list above, `MewSettingsHost.kt`,
`MewSettingsSearch.kt`, `strings.xml`), and binary resources conflict invisibly. A **rebase**
replays every Mew commit onto the new upstream, so the same conflict reappears per commit;
a **merge** resolves each file once. For release integration, prefer
`git merge --no-commit <tag>` on a fresh `integrate/luqman-<tag>` branch, resolve with the
feature rule, and record decisions per file in `docs/upstream-merges/luqman-<tag>.md`.

Record each file decision in `docs/upstream-merges/luqman-<tag>.md`, commit the merge with
the luq tag as second parent, and let `mew-cloudstream-build.yml` compile it.

## Not adopted from luq (as of 1.1.0-beta.3; current list in [docs/upstream/AUDIT.md](docs/upstream/AUDIT.md))

- Discord Rich Presence, luq membership / profile backgrounds, luq update channels.
- luq downloads module (Mew downloads kept), luq offline download metadata.
- luq library list management, genre/year filters and release-calendar cache UI.
- luq `MetaDetailsScreen` / `DetailsDestinations` (Mew details screen kept with adapters).
- Mew in-player Live TV channels panel was replaced by luq live channels.
