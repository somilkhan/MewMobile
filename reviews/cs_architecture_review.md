# CloudStream integration — architecture review (MewMobile `integrate/cloudstream-repair`)

Scope: read-only review of the CloudStream (CS3) extension runtime embedded in MewMobile. Paths are relative to `composeApp/src/`. Upstream comparison: `/tmp/cs` (recloudstream/cloudstream). Extension source: `/tmp/CSX`.

Abbreviations: **Repo** = `fullCommonMain/kotlin/com/nuvio/app/features/cloudstream/CloudStreamRepository.kt`, **Runtime** = `androidFull/kotlin/com/nuvio/app/features/cloudstream/CloudStreamPlatformRuntime.android.kt`, **UI** = `fullCommonMain/kotlin/com/nuvio/app/features/plugins/CloudStreamSettingsSection.kt`, **Models** = `commonMain/kotlin/com/nuvio/app/features/cloudstream/CloudStreamModels.kt`, **Fetch** = `commonMain/kotlin/com/nuvio/app/features/streams/mew/MewCloudStreamFetchSupport.kt`, **HomeSup** = `commonMain/kotlin/com/nuvio/app/features/home/mew/MewCloudStreamHomeSupport.kt`. "MUI" = touches the management UI (the part being redesigned).

---

## 0. TL;DR — top 10 in priority order

| # | Severity | Finding | MUI |
|---|---|---|---|
| P0-1 | Bug (shipped regression) | Repository-detail and provider-detail pages are unreachable: `cloudStreamSettingsItems` ignores `page`; tapping a repository/plugin card re-renders the hub. The tutorial hook was dropped too. | yes |
| P0-2 | Bug | `CloudStreamRepository.onProfileChanged()` / `clearLocalState()` are never called. Switching profiles leaves the old profile's DEX plugins loaded and caches warm; signing out keeps all CS3 state. | no |
| P0-3 | Bug (likely) | The native `RepositoryManager` registry is process-global (`REPOSITORIES_KEY`, not scoped to a profile). After any plugin load, `syncNativeRepositories` imports every repository from every profile into the active profile. | no |
| P0-4 | ANR risk | Lock nesting: the install commit holds `profileMutationLock` and calls `Runtime.unload()`, which waits on `pluginLoadLock`, which a plugin `load()` can hold for seconds. Meanwhile `setPluginEnabled` (main thread, switch click) and `initialize()` also take `profileMutationLock`. | indirectly |
| P1-5 | Data loss / leak | A repository refresh drops installed plugins that disappeared from the remote list, without unloading them or deleting their package. Upstream keeps them. | yes |
| P1-6 | Semantics | `enabled` mixes "the user wants this on" with "it can run right now". A temporary `Down` status or an incompatible refresh permanently clears the user's choice. | yes |
| P1-7 | Parity | `version = -1` (upstream `PLUGIN_VERSION_ALWAYS_UPDATE`) is coerced to 0, so those plugins never update. `Down` plugins are not unloaded during the update pass. | no |
| P1-8 | Perf | Whole-state JSON in SharedPreferences, encoded synchronously on the caller (often main) thread on every toggle or install. `restoreState` does file IO and package migration under a lock, from `HomeRepository.refresh()`. | yes |
| P1-9 | Perf | Main-page cache is capped at 16 entries but Home scans every runnable provider, so it thrashes with more than 16. Picking a provider force-refreshes all of Home, add-on catalogs included. | FAB |
| P1-10 | Architecture | No ViewModel. The UI calls the singleton directly, keeps modal state in global `object`s (`CloudStreamModalStore`, `RepositoryDetailActionsState`), and "usable provider" is computed five different ways. | yes |

---

## 1. State management

### 1.1 Who owns what today

| State | Owner | Persistence | Notes |
|---|---|---|---|
| repositories, plugins, `securityWarningAccepted`, `autoUpdatesEnabled`, `registryRevision`, `isRestored`, `discoveredRepositories` | `CloudStreamRepository._uiState` (Repo:45) | SharedPreferences JSON per profile (`CloudStreamPlatformStorage.android.kt:31-33`) | One flat `CloudStreamUiState` (Models file `commonMain/.../cloudstream/CloudStreamRepository.kt:31-44`) mixes persisted, transient (`isInstalling`, `isRefreshing`, `errorMessage`) and session (`discoveredRepositories`) data. |
| Loaded DEX plugins, load failures and backoff | `CloudStreamPlatformRuntime.loaded` / `pluginLoadFailures` (Runtime:101-103) | none | **Not in any StateFlow.** The UI only sees a failure if `setPluginLoadError` happens to copy it into `CloudStreamPluginItem.errorMessage` (Repo:1358, 1528). |
| Home selected provider | `HomeRepository._selectedCloudStreamProviderId` (`HomeRepository.kt:54`) | **none** (in memory only) | Lost on every app restart. Upstream persists `HOMEPAGE_API`. Also read by `SearchRepository.kt:337` as the "preferred provider". |
| CloudStream-on-Home mode (Always/Auto/Off) | `NuvioEnhancedSettingsRepository.cloudStreamOnHome` (`NuvioEnhancedSettingsRepository.kt:42,424`) | yes | Edited on a separate settings page (`NuvioEnhancedSettingsPage.kt:233-241`). |
| Pinned CS sources | `StreamSourcePreferencesRepository` (pin via `cloudStreamAddonId(pluginId)`, UI:1068-1090) | yes | A second, separate "preferred provider" concept. |
| Hub filter, query, bulk state, selected repository/plugin | `MewSettingsHost` `MutableState`s passed through `CloudStreamSettingsContentParams` (`commonMain/.../settings/CloudStreamSettingsPage.kt:15-26`) | rememberSaveable | Fine, but the repository-detail filter state lives in a global `object` (see 1.3). |

### 1.2 Problems

- **S1. Transient and persisted fields share one model.** `CloudStreamPluginItem.errorMessage` (Models `CloudStreamRepository.kt:18`) is written by install failures (`markInstalling`, Repo:1372), load failures (`setPluginLoadError`, Repo:1358) and cleared by `setPluginEnabled` (Repo:796) and `applyRepositoryRefresh` (Repo:1322). A refresh silently erases a load error that is still memoized in Runtime. **Change:** split it into `installError: String?` and a `runtimeStatus` derived from a new Runtime StateFlow (§2.4). Risk: low.
- **S2. Every per-plugin mutation copies the entire list** (`plugins.map { … }` in `markInstalling`, `setPluginLoadError`, `clearPluginLoadErrorIfUnchanged`, `setPluginEnabled`). With MegaRepo (hundreds or thousands of plugins), each install step allocates N items. Every collector re-runs its filters: `HomeScreen.kt:1163` filters runnable plugins, the hub re-sorts languages and types twice per recomposition (UI:125-126 **unused**, UI:1274-1275). **Change:** keep `pluginsById: Map<String, CloudStreamPluginItem>` plus an ordered key list. Put transient flags (`installingIds: Set<String>`, `refreshingRepos: Set<String>`) in a separate small StateFlow and combine them in the ViewModel. Risk: medium (many readers use `.plugins`).
- **S3. `registryRevision` is overloaded.** It bumps on install/remove/enable/refresh (Repo:230, 337, 799, 1236, 1331) and is used as a cache key for search and Home (`HomeSup:381-392`) but **not** for main-page, load or loadLinks caches (Repo:903, keyed `profile+providerId+page`). After an update, Home shows the old plugin's catalog for up to 3 minutes. **Change:** key provider caches by `providerId + installedAtEpochMs` (the same fingerprint Runtime uses at :322) and evict per plugin on install/unload. Risk: low.
- **S4. `isRestored` races.** `initialize()` runs synchronously from `HomeRepository.refresh()` (`HomeRepository.kt:116`), `SearchRepository.kt:112/296`, `DownloadSourceResolver.kt:218/560`, `PlaybackAvailability.kt:163` and `Fetch:120`. `initializeInBackground()` runs from composition (`HomeScreen.kt:1161/1165`, UI:361/599/691/758). Both contend on `profileMutationLock`, so the main-thread caller blocks while IO restores. **Change:** one `suspend fun ensureRestored()` backed by a `Deferred` started at app start (`MainActivity.kt:153` already initializes storage). Synchronous readers `await` it off-main. Risk: medium.

### 1.3 Global mutable UI singletons (MUI)

- `CloudStreamModalStore` (UI:638-640) holds a `MutableState` assigned **during composition** of one lazy item (UI:319) and read by other lazy items (UI:402, 414, 442). If item 0 is recycled or not yet composed (for example, the list is scrolled), `modal?.value` is null or stale and the Details, ⋮ and Add buttons silently do nothing.
- `RepositoryDetailActionsState` (UI:1007-1010) is worse. `filteredPlugins` is written inside an item's composition (UI:951) and read while the **LazyListScope is being built** (UI:954), so the plugin list always lags one frame behind the filter. `removeInstalledConfirm` is a global lambda that captures a stale `remember` state.
- **Change:** delete both objects. Modal state and filters belong in the ViewModel (`CloudStreamHubUiState.sheet`, `filters`) (§8).

---

## 2. Extension lifecycle

### 2.1 Current lifecycle (actual behaviour)

| Operation | Entry | Behaviour | Gaps |
|---|---|---|---|
| Add repository | `addRepository` Repo:207 | Resolves short links, fetches the manifest (master↔main fallback, Repo:1293) and all plugin lists (it fails only if **all** lists fail, Repo:1287), then `registerNativeRepository` | No ETag/caching; a partial list failure is silent. |
| Replace (edit URL) | `replaceRepository` Repo:249 | Migrates installed packages by `internalName`, with rollback | Good. It is the only path that unloads old plugins. |
| Discover | `discoverRepositories` Repo:370 | Hardcoded `repos-db.json` URL, triggered by the magic strings "MegaProvider/MegaRepo" (Repo:378-383, duplicated at UI:1236-1241, prefilled at UI:154, placeholder UI:1481) | Magic strings are duplicated in 3 places. |
| Refresh | `refreshRepository` Repo:429 / `refreshAll` Repo:502 | Per-repository job map, generation guard | **Drops installed plugins missing from the new list** (Repo:1327-1328) with no unload or delete, which orphans the `.cs3` file. Upstream keeps installed plugins (`getPluginsOnline()` is local data). |
| Update check | `checkForUpdates` Repo:507 | Throttled to 6h; refresh, then **busy-poll `delay(100)` up to 45s** (Repo:534-537), then sequential `installOrUpdate` | Busy wait: `refreshRepository` should return its `Job` so the check can `joinAll`. No "update available" state is exposed, so the UI derives `hasUpdate` per item. |
| Install / update | `installOrUpdate` Repo:1163 | Global `Mutex` serialization, size + SHA-256 + zip header checks, atomic save, `Runtime.unload` **inside** `synchronized(profileMutationLock)` (Repo:1225-1226) | See P0-4. Updating clears `enabled` when `latestPlugin.enabled` was false. The UI compensates at UI:1185-1192, which is duplicated business logic. |
| Enable / disable | `setPluginEnabled` Repo:785 | Silently refuses enabling if not installed/verified/compatible/up; eager load on enable | Returns `Unit`, so the UI guesses the outcome (UI:1098-1106 shows "enabled" even when it was refused, except for the first blocker reason). |
| Remove plugin | `removePlugin` Repo:829 | State first, then async unload + delete package | OK. |
| Remove repo's installed plugins | `removePluginsInRepository` Repo:857 | OK | Its hub modal (`CloudStreamModal.RemoveInstalledPlugins`, UI:110, 270-282) is **never opened**, so it was only reachable from the dead repository-detail page. |
| Remove repository | `removeRepository` Repo:622 | Invalidates installs, removes native repo, unloads | OK. |
| Load (runtime) | `Runtime.provider()` Runtime:173 | **Lazy, on the first provider request**; backoff memo on failure (30s→5min) | No eager "load enabled plugins at startup" step (upstream does `loadAllOnlinePlugins` first). The first Home or Search after a cold start pays every DEX load serially under one global `pluginLoadLock`. Load status is not observable. |
| Reload | none | — | Upstream has `manuallyReloadAndUpdatePlugins` / hot reload. Here the only "reload" is disable→enable (which clears the memo, Repo:806). |

### 2.2 P0-4 — lock nesting / ANR (Repo:1211-1246, Runtime:173-219, Repo:785-800)

Chain: a coroutine in `installOrUpdateSerialized` enters `synchronized(profileMutationLock)` → calls `CloudStreamPlatformRuntime.unload(pluginId)` → `synchronized(pluginLoadLock)` (Runtime:354) → that lock is held by `provider()` while it runs `loadPlugin` → `instance.load(context)`. CineStream registers 39 APIs/extractors (`/tmp/CSX/CineStream/.../CineStream.kt`), so this can take seconds. During that time, a main-thread `setPluginEnabled` click or `initialize()` from `HomeRepository.refresh` blocks on `profileMutationLock`.
**Change:** (a) never call Runtime or disk IO inside `profileMutationLock`. Do the generation check under the lock, release it, `unload` + `savePackageAtomically` on `Dispatchers.IO`, then re-take the lock for the state commit and recheck the generation. (b) Replace JVM monitors in suspend paths with `Mutex`. (c) Make all public mutators `suspend` or have them launch into `scope` so the UI never blocks. Risk: medium; covered by `CloudStreamRepositoryManagementTest`.

### 2.3 P0-2 — profile and sign-out hooks are not wired

`rg "CloudStreamRepository.(onProfileChanged|clearLocalState)"` → only declarations (Repo:118, 159). `ProfileRepository.selectProfile` (`ProfileRepository.kt:215-260`) and `LocalAccountDataCleaner.kt:94-130` call every other repository but not this one. Profile switching only works by accident: `initialize()` notices the id change (Repo:103). But Runtime keeps the previous profile's plugins loaded (APIHolder/extractors stay registered), refresh and update jobs keep running, and caches survive. Sign-out leaves repositories, packages and the security-warning acceptance on disk.
**Change:** add `CloudStreamRepository.onProfileChanged(profileIndex)` next to `PluginRepository.onProfileChanged` (`ProfileRepository.kt:232`), and `CloudStreamRepository.clearLocalState()` next to `PluginRepository.clearLocalState()` (`LocalAccountDataCleaner.kt:~108`). Then remove the profile-diff branch from `initialize()`. Risk: low.

### 2.4 P0-3 — cross-profile repository import (Runtime:578-652, `androidFull/.../plugins/RepositoryManager.kt:31-72`)

`RepositoryManager` stores `REPOSITORIES_KEY` through `CloudStreamApp.setKey` (global prefs). `registerNativeRepository` is called for every profile's repositories (Repo:233, 337). `syncNativeRepositoriesLocked` compares against **the current profile's** `uiState.repositories` (Runtime:622-625) and imports anything else via `CloudStreamRepository.addRepository` (Runtime:660). After a profile switch, the first plugin load imports profile A's repositories into profile B.
**Change:** only import native repositories registered **after** this load: diff the registry before and after `instance.load()` and during the poll window. Alternatively, record Mew-registered URLs in a set and skip them. Also scope `REPOSITORIES_KEY` by profile in the shim. Risk: low. Add a test with two profiles.

### 2.5 Native repository sync implementation (Runtime:236-312, 545-712)

- `RepositoryManager` is **our own shim** (`androidFull/kotlin/com/lagradost/cloudstream3/plugins/RepositoryManager.kt`), yet it is called through `Class.forName` + `kotlin-reflect` `memberFunctions` + `callSuspend` (Runtime:245-283, 291-308, 598-611). `memberFunctions` builds full KClass metadata, which is slow on first use and runs on each of the 16 poll passes after **every** plugin load (Runtime:739-740). **Change:** call `RepositoryManager.addRepository(...)`, `getRepositories()` and `removeRepository(...)` directly. Delete the reflection helpers and `CLOUDSTREAM_REPOSITORY_MANAGER_CLASS`/`DATA_CLASS`. Better still, have the shim expose a `StateFlow<Array<RepositoryData>>` or a callback so the 15×500ms poll can be removed. Risk: low.
- The comment at Runtime:555 says "15 x 500ms" but `NATIVE_REPOSITORY_SYNC_ATTEMPTS = 16`. The code is correct (one immediate pass plus 15 delayed), but the comment is ambiguous.

### 2.6 Version and update semantics vs upstream `PluginManager`

| Upstream (`/tmp/cs/.../plugins/PluginManager.kt`) | Mew | Action |
|---|---|---|
| `isOutdated = online.version > saved.version \|\| online.version == PLUGIN_VERSION_ALWAYS_UPDATE (-1)` (:229-230) | `hasUpdate = metadata.version > installedVersion` (Models `CloudStreamRepository.kt:24-25`). The parser coerces negative versions to 0 (`CloudStreamRepositoryParser.kt:100`). | Keep `-1` in `CloudStreamPluginMetadata.version` (or add an `alwaysUpdate` flag) and include it in `hasUpdate`. |
| `isDisabled = status == PROVIDER_STATUS_DOWN` → `unloadPlugin` during update (:306-308) | Refresh sets `enabled=false` and **persists it** (Repo:1316-1320, `shouldKeepCloudStreamPluginEnabled` Models:469). No unload. | Separate `userEnabled` from the effective state (P1-6). Unload while Down and restore automatically when the status returns to OK. |
| Startup: `loadAllOnlinePlugins` then update (:274-279) | Lazy load on first request | Add `warmUpEnabledPlugins()` launched after restore on IO, with bounded concurrency (but see the single `pluginLoadLock`; loading is serialized by design because of `PluginManager.currentlyLoading`). |
| Auto-download new plugins in a repository (`downloadNotExistingPluginsAndLoad`, :352) | not supported | Optional per-repository "auto-install new extensions" flag; specify it in the VM API for later. |
| Matching by `internalName` across repositories (:289-297) | Plugin id = `normalizedRepoUrl#internalName` | Fine (stricter). Keep. |
| Load failure → toast (:85-90) | Memoized backoff, invisible unless copied into `errorMessage` | Expose `runtimeStatus` (§8). |
| Safe mode (:571-590) | none | Optional: "disable all extensions" kill switch if the app crashes during plugin load. Worth adding because DEX `load()` runs in-process. |

### 2.7 P1-5 / P1-6 — refresh data loss (Repo:1303-1336)

1. An installed plugin no longer listed is dropped from state. Its `.cs3` stays in `profile-N/`, its `loaded` Runtime entry stays registered until the profile is cleared, and the user loses it with no message. **Change:** keep installed-but-delisted plugins with `metadata.status = Unlisted` (a new enum value) so the UI can show "removed from repository — keep / remove".
2. **Change:** persist `userEnabled` and compute `isRunnable = installed && userEnabled && verified && compatible && status.canInstall && runtimeStatus != PermanentFailure`. Then `setPluginEnabled` no longer silently ignores requests, `applyRepositoryRefresh` stops rewriting `enabled`, and the install commit's `enabled = latestPlugin.enabled && …` (Repo:1231) together with the UI workaround (UI:1185-1192) can be deleted. Risk: medium (needs a stored-state migration: `enabled` becomes `userEnabled`, defaulting to the old value).

---

## 3. Provider management

- **Granularity.** "Provider" in Mew means **plugin** (`CloudStreamPluginItem`, id = `repo#internalName`). One plugin can register several `MainAPI`s: VegaMovies has 2, Moviesmod 2, and CineStream 3 (CineStream, CineSimkl, CineTmdb; `/tmp/CSX/*/src/main/kotlin/com/megix/*.kt`). `AndroidDexCloudStreamProvider` fans out over all of them (Runtime:821-860), so users cannot hide CineSimkl from Home or pick a single MainAPI as the Home source. Upstream lets you pick an individual `MainAPI` for Home. **Change (phase 2):** expose `LoadedPluginInfo.apis: List<ApiInfo(name, className, hasMainPage, supportedTypes, lang)>` from Runtime, and add `disabledApis: Set<className>` per plugin, persisted. Home selection becomes `CloudStreamHomeSource(pluginId, apiClassName?)`. Route encoding already carries the class name (`encodeAndroidDexRoute`, Runtime:1360). Risk: medium.
- **Ordering.** `orderCloudStreamProviders` (Fetch:648-675) sorts by route provider, then type priority, then **hardcoded `language != "tr"`** (Fetch:670, a KickTR-era leftover), then name. There is no user ordering. Pinned sources (`StreamSourcePreferencesRepository`) only affect the Streams UI. **Change:** replace the `tr` rule with persisted `providerOrder: List<pluginId>` (drag-to-reorder in the hub) and fall back to name. Risk: low.
- **Preferred / Home provider.** It is in memory only (`HomeRepository.kt:54`), so it resets to "All extensions" on every launch. `setSelectedCloudStreamProvider` (`HomeRepository.kt:65-70`) calls `refresh(..., force = true)` for **all** Home sections, add-on catalogs included. **Change:** persist it per profile (in `NuvioEnhancedSettingsRepository` or a CS settings store) and refresh only the CloudStream sections (keep `cachedSections` for add-on definitions). Risk: low.
- **Inconsistent "usable provider" predicate (five copies).** Search filters out permanent load failures (`search/mew/MewCloudStreamSearchSupport.kt:43-49`) and so does Fetch (Fetch:654-659). Home (`HomeSup:125`, `HomeScreen.kt:1163`), Discover (`MewCloudStreamSearchSupport.kt:56`, `:78`) and Repo (`runnableProviderIds`, Repo:1501) do not. **Change:** add `CloudStreamRepository.usableProviders: StateFlow<List<CloudStreamPluginItem>>` (runnable and not permanently failed) and use it everywhere. Risk: low.
- **Dead TMDB gate.** `isCloudStreamDiscoveryAllowed(tmdbEnabled) = true` (`CloudStreamCompatibility.kt:7-8`) and its wrapper `shouldUseCloudStreamExtensions` (`MewCloudStreamSearchSupport.kt:28`) are threaded through about 10 call sites. `HomeScreen.kt:1171-1175` collects `TmdbSettingsRepository.uiState` only to feed it, and `Fetch:116-119` calls `TmdbSettingsRepository.ensureLoaded()`. **Delete** both functions and their parameters, and keep `CloudStreamDiscoveryPolicyTest` as a regression note if desired. Risk: low.

---

## 4. Modularity and layering

- **No ViewModel layer.** `CloudStreamSettingsSection.kt` (2040 lines) calls `CloudStreamRepository.*` directly from about 30 lambdas, launches coroutines in `rememberCoroutineScope`, maps results to toasts, and duplicates business rules:
  - bulk eligibility appears twice (UI:130-135 and UI:883-888);
  - switch eligibility (UI:1093-1094) duplicates the `setPluginEnabled` gate (Repo:793-794);
  - the re-enable-after-update workaround (UI:1185-1192);
  - the discovery magic strings (UI:1236-1241).

  **Change:** introduce a `CloudStreamManagerViewModel` (or a plain presenter class in `commonMain`, since this project uses singletons rather than AndroidX VMs) that exposes `CloudStreamHubUiState` and `onAction(CloudStreamAction)`, plus `effects: Flow<CloudStreamEffect>` for toasts (§8). Rules go into pure functions on the model, for example `CloudStreamPluginItem.canToggle`, `.primaryAction`, `.blockers` (listed under §8). MUI.
- **Copy class.** `CloudStreamSettingsCopy` (UI:1598-1975, about 380 lines of `if (turkish) … else …`) bypasses Compose resources, while the Home picker already uses `Res.string.mew_cs_picker_*`. **Change:** move it to `composeResources/values{,-tr}/strings.xml`. MUI. Risk: low but tedious.
- **Repository object does too much** (1583 lines): persistence, repository fetch, install pipeline, update scheduler, four caches, request coalescing, profile guards. **Suggested split** (same package, keeping the `expect` facade):
  1. `CloudStreamStateStore` (restore/persist/migration, Repo:1384-1499);
  2. `CloudStreamRepositorySync` (add/replace/discover/refresh/fetch, Repo:207-505, 1264-1336);
  3. `CloudStreamInstaller` (install/update/remove/bulk, Repo:653-892, 1163-1262);
  4. `CloudStreamUpdateScheduler` (Repo:507-620);
  5. `CloudStreamProviderGateway` (getMainPage/search/load/loadLinks + caches, Repo:894-1161, 1510-1554).

  Each of the four caches repeats the same TTL+LRU+mutex code (Repo:62-99, 905-947, 1005-1020, 1050-1068, 1120-1131). **Merge** them into one `TtlLruCache<K,V>(max, ttl)` with `clear()`, which also makes the `tryLock()`-or-skip clearing in `onProfileChanged` (Repo:134-153, copy-pasted at 175-194) correct; today a held lock means the cache is silently not cleared.
- **Runtime ↔ Repository cycle.** Runtime calls `CloudStreamRepository.addRepository` and reads `CloudStreamRepository.uiState` (Runtime:622, 660, 691). Repository calls Runtime. **Change:** Runtime should emit `nativeRepositoryRegistered: Flow<String>` and let the repository decide. Risk: low.
- **iOS adapter path in the Android build.** `CloudStreamProviderRegistry` (`fullCommonMain/.../CloudStreamProvider.kt:3-10`) and `CloudStreamCompatibilityResolver.crossPlatformAdapters` (`CloudStreamCompatibility.kt:11-13`) make KickTR use the hand-written `KickTrCloudStreamProvider` (289 lines, hardcoded Turkish categories) **on Android too**, instead of the real `.cs3`. Repo:812 and Repo:1525 check the registry before Runtime. **Change:** apply the adapter only when `!supportsAndroidDex`, or move `KickTrCloudStreamProvider` and the registry to `iosFull` and delete the `tr` sort rule. Risk: low (behaviour change for KickTR users on Android, who get the upstream plugin).
- **Naming collision.** `features/cloud/CloudStreamSource.kt` (`CLOUD_ADDON_ID = "nuvio-cloud"`) is unrelated to CS3. Rename it to `NuvioCloudSource` to avoid confusion. Risk: low.

---

## 5. Performance

1. **Persistence on the caller thread** (Repo:1432-1450). `persist()` encodes the full `StoredCloudStreamState` (every plugin of every repository) and `SharedPreferences.putString().apply()`s it from `setPluginEnabled` (main), `acceptSecurityWarning` (main), `setAutoUpdatesEnabled` (main), and each install commit. A MegaRepo state of over 1 MB in a single prefs XML also costs startup time, because SharedPreferences loads the whole file into memory. **Change:** a per-profile JSON file (`filesDir/cloudstream/state-<profile>.json`) written by a debounced (about 300 ms) `persistJob` on `Dispatchers.IO` with atomic rename, plus a flush on `onStop`. Store remote metadata separately from user state (`installed`, `userEnabled`, `order`) so toggles rewrite only a few bytes. MUI: no. Risk: medium (migration from prefs key `${stateKey}_$profileId`).
2. **Restore on main** (Repo:101-110, 1384-1430). `packageExists` calls `legacy.copyTo(...)` for legacy packages (`CloudStreamPlatformStorage.android.kt:59-63`), which means **copying files on the caller thread** from `HomeRepository.refresh`. **Change:** move restore and migration into the `ensureRestored()` Deferred on IO (S4).
3. **Main-page cache thrash** (Repo:96-97, `MAIN_PAGE_CACHE_MAX_ENTRIES = 16`). Home "All extensions" scans every runnable plugin (`HomeSup:394-444`), so with more than 16 the LRU evicts the scan's own earlier results and each Home re-entry refetches everything. **Change:** size the cache to `max(16, runnableCount)`, or cache per provider without a global cap but with a byte budget. Same check for `LOAD_RESULT` and `LOAD_LINKS` at 16.
4. **Home fan-out.** Concurrency is 4 and the timeout per provider is 35 s (`HomeSup:27-28`). Runtime then uses up to `CLOUDSTREAM_API_CONCURRENCY` inner requests per API. With 40 providers, a cold Home can take minutes to settle, and every `MainAPI` waits for the single `pluginLoadLock` the first time. **Change:** warm up enabled plugins after restore (§2.6). Consider defaulting Home to the persisted selected provider instead of "All".
5. **Update check busy-wait** (Repo:534-537): `delay(100)` polling for up to 45 s. **Change:** `refreshRepository` returns a `Job`; use `refreshAll().joinAll()` with `withTimeoutOrNull(45_000)`.
6. **Kotlin reflection in the sync poll** (§2.5).
7. **`CloudStreamPlatformRuntime.provider()` runs `syncNativeRepositories` + `scheduleNativeRepositorySync` after every load** (Runtime:221-230), so a cold start with N plugins produces N sync passes plus one 7.5 s poll job. Acceptable once reflection is gone. Better: run it only for plugins that registered zero MainAPIs or touched `RepositoryManager` (a counter in the shim).
8. **Hub recomputation.** UI:125-126 (unused `languages`/`types`) and UI:1274-1275 sort all plugins on every recomposition. `filterCloudStreamPlugins` (UI:1243) lowercases and joins 4 fields for every plugin on every keystroke. **Change:** precompute a `searchKey` per plugin in the VM and filter in a `combine(state, filters)` on `Dispatchers.Default`. MUI.
9. `HomeScreen.kt:1160-1168` creates two separate `collectMappedAsState` subscriptions to the same flow, each calling `initializeInBackground()`. Merge them into one VM-derived `CloudStreamHomeFabState`. FAB.

---

## 6. Maintainability

- Comments reference line numbers in other files (UI:1186-1189 "CloudStreamRepository.kt:1019 / :587"), and those numbers are already wrong (the real lines are 1231 and 737). Remove them.
- `installPlugin` and `updatePlugin` are identical (Repo:653-655). Keep a single `install(pluginId)` (update = install); the UI already picks the label.
- `scope.async { … }.await()` wrappers (Repo:653-658) exist to escape caller cancellation, but they are undocumented. Add a doc comment, or use `withContext(NonCancellable + scope.coroutineContext)` explicitly.
- `CloudStreamRepositoryParser` keeps the higher version on duplicates (`:82`). With `-1` it must treat `-1` as the highest (§2.6).
- Stub flavors (`androidPlaystore/.../CloudStreamRepository.android.kt`, `iosAppStore/.../CloudStreamRepository.ios.kt`) must be kept in sync with every `expect` change. Each new API in §8 needs stubs there.

---

## 7. Dead, duplicated and outdated code — exact actions

| Item | Location | Action |
|---|---|---|
| `cloudStreamProviderDetailItems` / `cloudStreamRepositoryDetailItems` (unreachable since commit `02e9c477c`, which removed `when (page)`) | UI:661-746, UI:747-1005 | Either restore the dispatch in `cloudStreamSettingsItems` (UI:114) as a hotfix, or delete them when the hub redesign lands. The new sheet must cover their features (repository filter, per-repository bulk install, "remove installed plugins", provider detail + breadcrumb). |
| `page` parameter ignored | UI:116 | Hotfix (restore dispatch) or remove. |
| `MewTutorialCloudStreamHook()` no longer invoked (the import is dead) | UI:94; `tutorial/mew/MewTutorialHost.kt:73-77` | Call it from the new hub sheet's first composition. |
| `CloudStreamModal.RemoveInstalledPlugins` never opened | UI:110, 270-282 | Wire it to a repository action ("Remove installed extensions") or delete it. |
| `CloudStreamModalStore`, `RepositoryDetailActionsState` | UI:638-640, 1007-1010 | Delete (§1.3). |
| Unused `languages`, `types` | UI:125-126 | Delete. |
| Bulk-eligibility duplicate | UI:130-135, 883-888 | Move to `CloudStreamPluginItem.needsBulkAction`. |
| Discovery magic strings | Repo:378-383, UI:154, 1236-1241, 1481 | Add one `CloudStreamDiscovery.isDirectoryInput()` and a constant `CS_REPOS_DB_URL`. Better: a dedicated "Browse repository directory" action instead of typing "MegaProvider". |
| `isCloudStreamDiscoveryAllowed`, `shouldUseCloudStreamExtensions` (always true) | `CloudStreamCompatibility.kt:7-8`, `MewCloudStreamSearchSupport.kt:28` and about 10 call sites | Delete. |
| `cloudStreamMainPageSectionTitle` (only used by tests) | `commonMain/.../cloudstream/CloudStreamMainPageSections.kt` | Delete it and `CloudStreamMainPageSectionsTest`, or use it in `buildCloudStreamHomeSections` (`HomeSup:67-101`), which re-implements duplicate-name numbering. Pick one. |
| `onProfileChanged` / `clearLocalState` bodies duplicate each other | Repo:118-157 vs 159-199 | Extract `cancelAllAndClearCaches()`. Wire both (P0-2). |
| Four hand-rolled TTL+LRU caches | Repo:62-99 et al. | Merge into `TtlLruCache`. |
| `installPlugin` == `updatePlugin` | Repo:653-655 | Merge. |
| KickTR adapter on Android; `tr` sort rule | `KickTrCloudStreamProvider.kt`, `CloudStreamProvider.kt` (fullCommonMain), `CloudStreamCompatibility.kt:11-13`, Fetch:670 | Limit to iOS; delete the `tr` rule. |
| Reflection access to our own shim | Runtime:245-308, 598-611, 742-743 | Replace with direct calls. |
| `CloudStreamPickerSelection` resolved twice | `HomeScreen.kt:1182-1190` and `MewCloudStreamHomeScreenSupport.kt:113-116` | Pass the resolved selection into the picker. |
| UI re-enable-after-update workaround | UI:1185-1192 | Delete after `userEnabled` (P1-6). |

---

## 8. Proposed ViewModel / state API for the redesigned hub (FAB + bottom sheet)

Put it in `commonMain/kotlin/com/nuvio/app/features/cloudstream/manage/`. The repository gets small additions (marked **NEW**). Store flavors get no-op stubs.

```kotlin
// ---------- Read model ----------
data class CloudStreamHubUiState(
    val isRestored: Boolean,
    val securityWarningAccepted: Boolean,
    val autoUpdatesEnabled: Boolean,
    val homeMode: NuvioCloudStreamHomeMode,                 // Always / Auto / Off (moved into the hub)
    val homeSource: CloudStreamHomeSourceUi,                // current FAB selection (persisted)
    val counts: CloudStreamCounts,                          // repos, enabled, disabled, notDownloaded, updatesAvailable, failed
    val repositories: List<CloudStreamRepositoryUi>,
    val discovered: DiscoveredReposUi,                      // directory browse results
    val extensions: List<CloudStreamExtensionUi>,           // already filtered + ordered
    val filters: CloudStreamFilters,
    val filterOptions: CloudStreamFilterOptions,            // languages, tvTypes, repositories (precomputed)
    val bulk: BulkActionUi,                                 // eligible count, running, lastResult
    val updateCheck: UpdateCheckUi,                         // Idle | Running | Done(updatedNames, failed)
    val sheet: CloudStreamSheet,                            // which sheet/page is open (replaces CloudStreamModal + SettingsPage detail pages)
)

data class CloudStreamRepositoryUi(
    val url: String, val name: String, val description: String?, val iconUrl: String?,
    val isRefreshing: Boolean, val error: String?,
    val counts: CloudStreamCounts,
    val isRemovable: Boolean = true,
)

data class CloudStreamExtensionUi(
    val id: String,                     // pluginId
    val repositoryUrl: String, val repositoryName: String,
    val name: String, val authors: List<String>, val description: String?, val iconUrl: String?,
    val language: String?, val tvTypes: List<String>, val fileSize: Long?,
    val availableVersion: Int, val installedVersion: Int?,
    val status: CloudStreamPluginStatus,          // Ok/Slow/BetaOnly/Down/Unknown/+Unlisted (NEW)
    val integrity: IntegrityBadge,                // Sha256Verified / HashUnverified / PackageChecked / Unchecked
    val platform: CloudStreamPlatformSupport,
    val compatibilityReason: String,
    val userEnabled: Boolean,                     // NEW: user intent
    val isRunnable: Boolean,                      // effective
    val runtime: ExtensionRuntimeStatus,          // NEW: NotLoaded | Loading | Loaded(apis) | Failed(message, retryAtMs, permanent)
    val apis: List<ProviderApiUi>,                // NEW phase 2: MainAPIs inside the plugin
    val isInstalling: Boolean,
    val installError: String?,
    val primaryAction: ExtensionPrimaryAction,    // Install | Update | Reinstall | None
    val canToggle: Boolean,
    val toggleBlockers: List<BlockerReason>,      // NotInstalled, Unverified, Down, Incompatible
    val actionBlockers: List<BlockerReason>,      // SecurityWarning, Down, Unverified
    val isPinnedSource: Boolean,
    val orderIndex: Int,                          // NEW: user ordering
)
data class ProviderApiUi(val className: String, val name: String, val hasMainPage: Boolean, val enabled: Boolean)

data class CloudStreamFilters(
    val query: String = "", val languages: Set<String> = emptySet(), val tvType: String? = null,
    val repositoryUrl: String? = null,            // replaces repository-detail page filtering
    val state: ExtensionStateFilter = ExtensionStateFilter.All, // All | Installed | Enabled | Updates | Failed | NotInstalled
)

sealed interface CloudStreamHomeSourceUi {
    data object AllExtensions : CloudStreamHomeSourceUi
    data class Extension(val pluginId: String, val apiClassName: String? = null, val label: String, val isStale: Boolean) : CloudStreamHomeSourceUi
}

sealed interface CloudStreamSheet {
    data object None : CloudStreamSheet
    data object Hub : CloudStreamSheet                        // tabs: Providers(Home source) / Extensions / Repositories
    data class AddRepository(val prefill: String = "", val busy: Boolean = false, val error: String? = null) : CloudStreamSheet
    data class EditRepository(val url: String, val draft: String, val busy: Boolean = false, val error: String? = null) : CloudStreamSheet
    data class Repository(val url: String) : CloudStreamSheet  // repository detail
    data class Extension(val id: String, val fromRepositoryUrl: String?) : CloudStreamSheet
    data class Confirm(val kind: ConfirmKind) : CloudStreamSheet // RemoveRepository(url) | RemovePlugin(id) | RemoveInstalledInRepo(url)
    data class RepositoryError(val url: String?, val name: String, val message: String) : CloudStreamSheet
}

// ---------- Actions ----------
sealed interface CloudStreamAction {
    // sheet navigation
    data class Open(val sheet: CloudStreamSheet) : CloudStreamAction
    data object Back : CloudStreamAction
    // global
    data object AcceptSecurityWarning : CloudStreamAction
    data class SetAutoUpdates(val enabled: Boolean) : CloudStreamAction
    data object CheckForUpdatesNow : CloudStreamAction          // = "Update all"
    data object RefreshAllRepositories : CloudStreamAction
    data class SetHomeMode(val mode: NuvioCloudStreamHomeMode) : CloudStreamAction
    data class SelectHomeSource(val pluginId: String?, val apiClassName: String? = null) : CloudStreamAction
    // repositories
    data class AddRepository(val input: String) : CloudStreamAction          // URL, short link, or directory keyword
    data object BrowseRepositoryDirectory : CloudStreamAction                 // replaces "MegaProvider" magic
    data class InstallDiscoveredRepository(val url: String) : CloudStreamAction
    data class ReplaceRepository(val oldUrl: String, val newInput: String) : CloudStreamAction
    data class RefreshRepository(val url: String) : CloudStreamAction
    data class CopyRepositoryLink(val url: String) : CloudStreamAction        // emits Effect.CopyToClipboard
    data class RemoveRepository(val url: String) : CloudStreamAction
    data class RemoveInstalledInRepository(val url: String) : CloudStreamAction
    data class InstallAndEnableAll(val scope: BulkScope) : CloudStreamAction // Visible(filters) | Repository(url)
    // extensions
    data class Install(val id: String) : CloudStreamAction                    // install/update/reinstall
    data class SetEnabled(val id: String, val enabled: Boolean) : CloudStreamAction
    data class Remove(val id: String) : CloudStreamAction
    data class RetryLoad(val id: String) : CloudStreamAction                  // NEW: clears memo + eager load
    data class SetPinned(val id: String, val pinned: Boolean) : CloudStreamAction
    data class Reorder(val orderedIds: List<String>) : CloudStreamAction      // NEW
    data class SetApiEnabled(val id: String, val apiClassName: String, val enabled: Boolean) : CloudStreamAction // NEW phase 2
    // filters
    data class UpdateFilters(val filters: CloudStreamFilters) : CloudStreamAction
    data object ClearFilters : CloudStreamAction
}

sealed interface CloudStreamEffect {
    data class Toast(val message: UiText) : CloudStreamEffect
    data class CopyToClipboard(val text: String) : CloudStreamEffect
    data object OpenFullSettings : CloudStreamEffect
}

// ---------- FAB (Home) read model, separate tiny flow ----------
data class CloudStreamHomeFabState(
    val visible: Boolean,                // shouldShowCloudStreamHomeProviderPicker(...)
    val label: String, val isLoading: Boolean,
    val groups: List<CloudStreamPickerMenuGroup>,   // reuse existing builder (HomeSup:264)
    val showSearch: Boolean,
    val updatesAvailable: Int, val failedCount: Int, // badge on FAB
)
```

Repository additions the VM needs:
- `usableProviders: StateFlow<List<CloudStreamPluginItem>>`
- `runtimeStatus: StateFlow<Map<String, ExtensionRuntimeStatus>>`, emitted from Runtime on load start, success or failure
- `suspend fun setPluginEnabled(...) : EnableResult` (returns refused reasons)
- `refreshRepository(...) : Job`
- `retryPluginLoad(id)`
- `setProviderOrder(ids)`
- persisted `homeSource`
- `install(id)` (merged)

Every mutator must be safe to call from main (non-blocking).

---

## 9. Inventory of current user actions (must survive the redesign)

### Settings → CloudStream hub (`cloudStreamSettingsItems`, UI:114-636)
1. ⋮ Management menu (UI:304) → **Add repository** (UI:1343), **Discover repositories** (prefills "MegaProvider", UI:154/1344), **Refresh all repositories** (UI:155-159), **Update all plugins** = forced update check, with "started" / "already running" toast (UI:160-166), Cancel.
2. Header badges: repository count, enabled, disabled, not downloaded (UI:310-316).
3. **Auto-update installed extensions** switch (UI:322-333).
4. **Accept security warning** button (UI:336-357). It gates install and bulk.
5. Repository list (UI:367-431): card tap (meant to open repository detail; currently broken, P0-1); refreshing badge, enabled/disabled/plugin-count badges; inline error + **Details** → error sheet with **Retry** (refresh) / **Remove** / Cancel (UI:221-252, 1504-1531); ⋮ → **Copy link** ("name : url", toast), **Edit URL** (replace; same URL = refresh; rejects directory keywords), **Refresh**, **Remove** → confirm sheet (UI:186-219, 253-268, 1354-1380).
6. Empty state → **Add repository** button (UI:432-453).
7. Add/Edit sheet (UI:1384-1500): prefilled from clipboard on add; accepts URL, short link, "MegaProvider", "MegaRepo" or ".../self-similarity/MegaRepo" (directory discovery); shows inline errors and an error sheet; "already added" message.
8. **Discovered repositories** list → **Install** per item, with busy state and toast (UI:456-499).
9. Providers section: **search** (name/internalName/description/authors), **language multi-select chips**, **single TV-type chip**, **Clear search & filters** (UI:1263-1323), **Install & enable all (N)** on the filtered set with a summary message (UI:500-569); no-match card with **Clear** (UI:570-596).
10. Plugin card (UI:1012-1233), per plugin: **Pin/Unpin as stream source** (installed or already pinned); **Enable/Disable switch** (blocked when not installed, unverified, Down, incompatible or installing); **Install / Update / Reinstall** (label by state, "Downloading…"); **Remove** → confirm; badges for status (Down/Slow/Beta), available version, installed version, language, each TV type, integrity (SHA-256 verified, hash unverified, checked, unchecked), platform (Android+iOS / Android / incompatible), file size; compatibility reason; error text (localized; integrity errors hidden); blocker reasons. Card tap → provider detail (currently broken).
11. Dead but intended (from the repository-detail page, UI:747-1005): repository header (icon, description, badges, error), **per-repository search/filters**, **per-repository Install & enable all**, **Remove installed plugins (in this repository)** → confirm; provider detail page with a **Back to repository** breadcrumb and a "not available" state with **Back to CloudStream** (UI:661-746).
12. CloudStream tutorial tour on first open (`MewTutorialCloudStreamHook`, currently not invoked).

### Settings → Enhanced
13. **CloudStream on Home**: Always / Auto / Off (`NuvioEnhancedSettingsPage.kt:233-241`).

### Home FAB / picker (`HomeScreen.kt:1160-1630`, `MewCloudStreamHomeScreenSupport.kt:98-540`)
14. A floating "CS3" pill, shown when the mode allows it and at least one runnable provider exists. It hides on scroll down and stays visible while the menu is open. The pill shows the current label and a loading spinner.
15. Popup menu: **All extensions** row (check mark when selected); providers **grouped by repository** (alphabetical headers), with icon and status indicator (Down/Slow/Beta), check on the selected one; **search field** when there are more than 10 providers, with clear; empty and loading states with **Clear search**; auto-scroll to the selected row.
16. Selecting a row calls `HomeRepository.setSelectedCloudStreamProvider(id|null)`, which also changes Search/Discover's preferred provider (`SearchRepository.kt:337`).
17. Footer **Manage CloudStream extensions** → opens settings (`onCloudStreamSettingsClick`).
18. Home empty card when the selected extension produced no sections (`shouldShowCloudStreamHomeEmptyCard`, HomeSup:371).
19. A silent auto-update check on Home entry (`HomeScreen.kt:1159`), with a notification listing updated plugins (Repo:584-591).

---

## 10. Suggested sequencing

1. Hotfixes, independent of the redesign: P0-2 (wire profile and sign-out hooks), P0-3 (diff the native registry before and after load), P0-4 (move IO and unload out of `profileMutationLock`), P1-7 (`-1` always-update). Restore the UI:114 `when (page)` dispatch if the redesign is more than a few days away.
2. Model changes: `userEnabled` + `runtimeStatus` + `Unlisted` status + persisted `homeSource` and `providerOrder`, with stored-state migration and tests in `CloudStreamRepositoryManagementTest` / `CloudStreamUpstreamParityTest`.
3. VM layer (§8); the management UI redesign consumes it. Delete the §7 items.
4. Performance: file-based debounced persistence, `ensureRestored()`, cache sizing and keys, warm-up, removing reflection.
5. Phase 2: per-`MainAPI` enable and Home source.
