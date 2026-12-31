# CS3 Repository Menu Enhancements

* **Author:** Zen
* **Status:** Proposed
* **Date:** 2026-12-25

--------------------------------------------------------------------------------

## Overview

Mew's CloudStream / CS3 settings section manages CloudStream repositories and the `.cs3` extensions listed by those repositories. Today that management is split across a hub card, repository rows, a repository detail page and a provider detail page. Some of those surfaces repeat the same control or the same state setter, and several repository-management features that exist in upstream CloudStream are missing.

This design removes the duplicate options, gives repository and provider management one consistent structure, and adds the upstream features that fit Mew's security and platform model. No production code is changed by this document; implementation happens only after approval.

## The Problem

Evidence in the current tree:

1. **Duplicate preference control.** `groupStreamsByRepository` is written by `PluginRepository.setGroupStreamsByRepository` in two places: `composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/plugins/CloudStreamSettingsSection.kt:213-228` and `composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/plugins/PluginsSettingsScreen.kt:172-195`. Both are switches on the same stored boolean. `composeApp/src/androidHostTest/kotlin/com/nuvio/app/features/settings/MewUpstreamDuplicateOptionTest.kt` only scans `NuvioEnhancedSettingsPage.kt`, so this duplication is not caught.
2. **Duplicate repository edit flow.** The hub "Add CloudStream repository" card (`CloudStreamSettingsSection.kt:254-327`) switches into edit mode when a repository row's Edit icon is tapped (`:365-373`), and calls `CloudStreamRepository.addRepository(requested)` followed by `CloudStreamRepository.removeRepository(previous)`. The repository detail page has a second URL field with the same add-then-remove flow (`:954-992`). Refresh and Remove also appear twice: on the hub row (`:374-388`) and in the repository detail header (`:937-953`).
3. **Duplicate provider detail.** `cloudStreamProviderDetailItems` renders a full metadata header (`:744-811`) and then `CloudStreamPluginCard` (`:812-819`), which renders the same name, authors, description, status, version, language, types, integrity state, compatibility state and compatibility explanation again (`:1084-1184`).
4. **Fragmented management state.** `composeApp/src/commonMain/kotlin/com/nuvio/app/features/settings/CloudStreamSettingsPage.kt:15-30` defines `CloudStreamSettingsContentParams` with 14 fields (11 `MutableState` form/selection holders plus 3 plain values), including `editingRepositoryUrl` used only by the duplicate edit flow. `composeApp/src/commonMain/kotlin/com/nuvio/app/features/settings/mew/MewSettingsHost.kt:82-121` constructs and subscribes to all of them.
5. **Missing upstream features.** Comparing with upstream `recloudstream/cloudstream` (`app/src/main/java/com/lagradost/cloudstream3/ui/settings/extensions/ExtensionsScreen.kt`, master branch), Mew lacks: clipboard prefill and IME submit in the add-repository dialog, per-repository Loading/Success/Failure status with an error dialog offering Reload and Delete, per-repository enabled/disabled/total counts, copy/share repository as `name : url`, multi-select inverse language filtering, grouped content-type filter chips, deleting installed plugins of one repository, a manual "Update all plugins" action, an overflow action menu, and the stacked installed/disabled/not-downloaded status bar.

Mew already provides the following capabilities in this area: third-party code warning, SHA-256/package verification, platform compatibility checks, per-plugin pinning, bulk install and enable, MegaRepo/MegaProvider discovery, and Turkish/English copy. These are retained and all new actions pass through the same gates.

## Definitions and project terms

* **Repository / manifest / source URL:** A CloudStream repository is a remote catalog identified by its normalized manifest URL (`sourceUrl`). The manifest (`repo.json`-style JSON) describes the repository and points to plugin lists.
* **Extension / plugin / provider:** A CloudStream extension is a downloadable `.cs3` package (plugin). Plugin metadata comes from the repository list; a plugin can expose one or more provider implementations used by search/details/streams. In the Mew UI, "provider/extension" rows refer to plugin items (`CloudStreamPluginItem`) shown as cards.
* **Hub:** The main CloudStream / CS3 settings page (`SettingsPage.CloudStream`) containing the overview/status/menu, repository list, discovered repositories, provider filter, and provider cards. Repository/provider detail pages are the separate `CloudStreamRepositoryDetail` and `CloudStreamProviderDetail` screens.
* **MegaRepo/MegaProvider discovery:** Existing Mew input shortcut. Entering `MegaProvider`, `MegaRepo`, or a MegaRepo URL in the add field (same detection already in `CloudStreamSettingsSection.kt`) calls `CloudStreamRepository.discoverRepositories(...)` and shows discovered repository manifests for install.
* **Profile:** Mew's active local profile. CloudStream state/storage is profile-scoped (`currentProfileId`); update checks and persisted state must not cross profiles.
* **Generation / registry revision:** `pluginInstallGenerationById` invalidates in-flight install commits for a plugin after remove/replace; `registryRevision` is a monotonic UI/state version bumped when plugin registry state changes. `isCloudStreamOperationCurrent`/profile-generation checks prevent stale async work from applying to a changed profile.
* **Package / storage key:** The installed `.cs3` file stored locally. `CloudStreamPluginId.storageKey` is a hash of the plugin identity; `CloudStreamPlatformStorage.migratePackage(oldStorageKey, newStorageKey)` moves an installed package file when a replacement keeps the same logical plugin.
* **Native runtime registration:** Android full builds register/unregister CloudStream repository metadata and loaded plugin runtimes through the CloudStream platform/runtime bridge (Mew-owned repository UI plus native CloudStream ABI compatibility). Play Store/iOS App Store flavors do not ship runnable CloudStream runtime; their stubs return no-op/unsupported results.
* **Restore race:** Existing detail screens handle the case where a selected repository/plugin is temporarily missing because CloudStream state has not been restored yet; they show a loading card before showing "not available" (`cloudStreamRepositoryDetailItems` and `cloudStreamProviderDetailItems` in `CloudStreamSettingsSection.kt`, loading/missing branches).
* **Security/verification gate:** The third-party warning must be accepted before install/update actions; enable/install paths also require installed/verified/compatible/canInstall checks as already enforced by repository logic.
* **Mew UI components:** `NuvioSurfaceCard`, `NuvioModalBottomSheet`, `NuvioInputField`, `NuvioPrimaryButton`, `NuvioInfoBadge`, and `NuvioToastController` are existing Mew settings/design-system composables; this design reuses them rather than introducing new UI primitives.

## Goals

* **G1 (No duplicate options):** Exactly one control per stored preference and exactly one implementation of each repository action (Add, Edit URL, Refresh, Remove, Copy link). No screen repeats the provider metadata block already rendered by `CloudStreamPluginCard`.
* **G2 (Efficient management):** Repository actions are reachable from the repository list; the repository detail page is a scoped management view with its own search/filter and bulk actions; provider detail has one action card. Shared composables replace duplicated UI code.
* **G3 (Upstream parity within Mew constraints):** Add the upstream repository-menu features listed in the Problem section, adapted to Mew's `NuvioSurfaceCard`, `NuvioModalBottomSheet`, `CloudStreamSettingsCopy` (English/Turkish), security warning and verification gates.
* **G4 (Regression proof):** Automated tests fail if duplicate repository setters are reintroduced across settings pages or if required menu actions disappear.

## Non-Goals

* Replacing `CloudStreamRepository`'s persistence, profile scoping, package verification, native `com.lagradost.cloudstream3` ABI shims, or download/update pipelines.
* Bundling default CloudStream repositories or copying upstream provider implementations.
* Porting upstream `ExtensionsScreen.kt` Compose code wholesale; it depends on upstream ViewModel/AAR types and lacks Mew's security gates.
* Building a CS3 "Test providers" runner. Mew's existing `PluginProviderTestPage.kt` tests JS scrapers, not `.cs3` providers; a CS3 runner needs its own runtime design.
* Changing stream matching, timeouts, playback or settings outside the CS3 menu.

## Open Questions

* None. The upstream feature comparison was based on `ExtensionsScreen.kt` (upstream master, accessed 2026-12-25). Mew-side owners cited in this document were located by source inspection in the current tree; implementation should still confirm no additional call sites before editing.

## Critical User Journeys (CUJs)

### CUJ 1: Remove duplicate grouping control

* **Given:** The user opens Settings → Plugins/JS Plugins and Settings → CloudStream / CS3.
* **When:** The user toggles "Group streams by repository".
* **Then:** Exactly one toggle exists (Plugins page). The CS3 section no longer renders it; the stored `PluginRepository` value and stream grouping behavior are unchanged. The duplicate-setter regression test passes.

### CUJ 2: Add a repository from clipboard, handle failure

* **Given:** The user copied a CloudStream repository manifest (`repo.json`) URL and opens CloudStream / CS3. The third-party code warning is visible until accepted; install/update/enable actions remain gated by the warning/verification checks.
* **When:** The user taps Add repository, sees the clipboard URL prefilled (only when the field is blank), and submits (button or keyboard Done).
* **Then:** A loading state is shown while `CloudStreamRepository.addRepository` runs. On success the repository appears with its icon, name, description/URL, status and counts, and a toast confirms it. On failure an error dialog explains the failure and offers Retry and Dismiss; no half-added repository remains.

### CUJ 3: Manage one repository without duplicated controls

* **Given:** At least one repository is installed with extensions.
* **When:** The user uses the repository row's action menu (Copy link, Edit URL, Refresh, Remove).
* **Then:** Each action is defined once and applies to that repository. Removing asks for confirmation and removes its plugins/packages as today. The repository detail page shows no second Edit/Refresh/Remove button set; instead it shows status, counts, a scoped search/filter row, bulk "Install and enable all in this repository", and bulk "Remove installed plugins in this repository" with a confirm sheet.

### CUJ 4: Filter providers in a repository like upstream

* **Given:** A selected repository has extensions in different languages and content types.
* **When:** The user searches by text, selects language filters, and selects content-type chips in the repository detail.
* **Then:** Only matching providers of that repository are listed; the clear-filters action restores the full repository list; bulk actions operate only on the filtered/eligible set. Repository-detail filters do not affect the hub list.

### CUJ 5: Manual update all and status overview

* **Given:** Repositories and installed plugins exist; automatic updates are off or the six-hour throttle is active.
* **When:** The user opens the management overflow menu and chooses "Update all plugins".
* **Then:** `CloudStreamRepository.checkForUpdates(force = true)` starts a manual check (bypassing the auto-update disabled setting and the 6-hour auto-update throttle, without writing auto-update throttle timestamps). The UI shows "Checking for extension updates" only when the call reports a check started; if a check is already active it shows "Update check already in progress" and does not start a second job. The status summary reports enabled, disabled and not-downloaded extension counts for the current scope; it is informational (no navigation route).

## Technical Plan (Architecture)

The design keeps `CloudStreamRepository` as the single state and operation owner, and turns `CloudStreamSettingsSection.kt` into a composition of shared, single-purpose composables. UI form state stays in `CloudStreamSettingsContentParams`. The duplicate `editingRepositoryUrl` is removed, and the obsolete add-card holders (`repositoryUrl`, `isAddingRepository`, `message`) are removed because the add/edit sheet owns its own local text/busy/error state and discovered-repository results use local state/toasts.

```text
SettingsScreen / MewSettingsHost
        │  CloudStreamSettingsContentParams (filter/selection state owner)
        ▼
CloudStreamSettingsSection.kt
 ├── CS3 overview card (counts + security warning)
 ├── Status summary (enabled/disabled/not downloaded; informational)
 ├── Management overflow menu
 │     ├── Add repository (opens one AddRepositorySheet: clipboard + IME + inline error)
 │     ├── Discover repositories (opens AddRepositorySheet prefilled with "MegaProvider")
 │     ├── Refresh all repositories
 │     └── Update all plugins (force, bypasses auto-update cooldown/disabled flag only)
 ├── Repository list (one RepositoryActionsSheet per row: Copy, Edit, Refresh, Remove)
 ├── Discovered repositories (existing; local busy/toast feedback)
 ├── Shared CloudStreamProviderFilterBar (query + multi-select language + grouped types)
 ├── Bulk install and enable (scoped to current list)
 └── Provider cards (single CloudStreamPluginCard implementation)
        │
        ▼
CloudStreamRepository (expect/actual)
 ├── uiState: repositories, plugins, discoveredRepositories, ...
 ├── addRepository / replaceRepository / refreshRepository / refreshAll
 ├── checkForUpdates(force)  [new parameter]
 └── removePluginsInRepository(manifestUrl)  [new operation]
        │
        ▼
CloudStreamPlatformRuntime / CloudStreamPlatformStorage (unchanged)
```

### Key structure decisions

* **One add/edit surface:** `CloudStreamRepositoryEditSheet` takes `initialUrl: String?`. `initialUrl == null` adds a new repository; non-null edits the existing one through a single repository operation, `CloudStreamRepository.replaceRepository(oldManifestUrl, rawNewUrl)`. The sheet owns its text, busy and error state locally; `editingRepositoryUrl` is deleted from `CloudStreamSettingsContentParams` and `MewSettingsHost`.
* **Atomic repository replace:** `replaceRepository` validates/fetches the new manifest first. If the normalized new URL equals the old URL, it refreshes that repository and returns success. If the normalized new URL belongs to a different existing repository, it returns an already-added/error result and changes nothing. Otherwise it computes the new repository/plugin catalog, maps old installed plugins to new plugin IDs by `internalName` when present, migrates package files with `CloudStreamPlatformStorage.migratePackage(oldStorageKey, newStorageKey)` where a matching installed package exists, then applies one `_uiState.update` that removes the old repository/plugins and adds the replacement repository/plugins, persists once, and finally updates native runtime registration (`registerNativeRepository` for new URL, `removeNativeRepository` for old URL). Package migration failure is surfaced as an error and the old installed state is not dropped silently. This avoids the add-then-remove split-brain window.
* **One repository action set:** `CloudStreamRepositoryActionsSheet` takes `repository` and exposes Copy link, Edit link, Refresh, Remove (with existing `CloudStreamConfirmRemoveSheet`). Hub rows open it from a single More icon (content description includes repository name); repository detail does not render a duplicate action bar.
* **One provider card:** `CloudStreamPluginCard` is rendered once per provider. `cloudStreamProviderDetailItems` keeps the breadcrumb and a single `CloudStreamPluginCard`; its duplicated header card is deleted. The `fileSize` badge remains visible in the single card.
* **One filter bar component, scoped state:** `CloudStreamProviderFilterBar` is a shared composable parameterized by available plugins plus filter values/setters. The hub uses `CloudStreamSettingsContentParams` (`query`, `selectedLanguage: Set<String>`, `selectedType`) so hub filters persist as before. Repository detail uses its own local `rememberSaveable` filter state (same value shapes/saver) scoped to that repository screen, so filtering in a repository does not leak to the hub or other repositories. An empty language set means all languages.
* **One error presentation rule:** Repository operation failures use one reusable `CloudStreamRepositoryErrorDialog` (title, message, optional Reload/Retry action, Dismiss, and Remove action only where the row/repository context makes removal valid). Success confirmations and lightweight status messages use toasts. The add/edit sheet shows inline loading and uses the same error dialog for actionable failures instead of a second ad-hoc error surface.
* **One modal owner:** The section keeps a single local modal state (sealed UI state / nullable active-dialog holder) for all management modals: overflow menu, add/edit sheet, repository actions sheet, error dialog, remove-repository confirm, and remove-installed-plugins confirm. Row/detail composables emit events; they do not own conflicting `mutableStateOf` modal booleans. Transient modal visibility is not process-restored.
* **Counts without new persisted CloudStream schema:** Counts are derived from the list in scope. Hub overview/status summary uses all `state.plugins`; repository row/detail uses plugins whose `metadata.repositoryManifestUrl` matches that repository. Predicates (mutually exclusive): enabled = `isInstalled && enabled && verified && compatibility.isRunnable`; disabled = `isInstalled && !(enabled && verified && compatibility.isRunnable)` (covers disabled, unverified, or incompatible installed packages); not downloaded = `!isInstalled`. No new CloudStream repository/plugin storage schema or payload keys are introduced; the saved UI filter shape for `selectedLanguage` changes (reset-safe).
* **Security gates preserved:** `securityWarningAccepted`, `status.canInstall`, `compatibility.isRunnable` and `verified` still gate installs, updates, bulk install and enabling. Remove operations keep their confirm sheets.

## Alternatives Considered

### Alternative A: Port upstream `ExtensionsScreen.kt` and `AndroidRepositoryManager.kt` into Mew

* **Pros:** Closest visual and behavioral parity with CloudStream; upstream maintains it.
* **Cons:** Pulls in upstream ViewModel, `Uuid`, persistent-set and AAR dependencies; bypasses Mew's profile-scoped `CloudStreamRepository`, package verification, compatibility gates and security warning; conflicts with [`docs/cloudstream/UPSTREAM_COMPATIBILITY.md`](../cloudstream/UPSTREAM_COMPATIBILITY.md) ("Mew owns repository UI/download state"; "smallest Mew-specific delta").
* **Reason for Rejection:** Rejected because it violates the documented Mew/CloudStream boundary (Mew-owned repository UI/download state, smallest Mew-specific delta) and would create a second state owner without Mew's security/verification gates.

### Alternative B: Delete duplicate rows only, keep three-page layout unchanged

* **Pros:** Smallest diff; no new composables or state refactoring.
* **Cons:** Leaves two repository edit flows (hub card and detail inline field), duplicated refresh/remove handlers, duplicated provider header, and no scoped filtering or bulk delete in repository detail.
* **Reason for Rejection:** Rejected because it removes visible duplicates but leaves duplicate repository-edit implementations/state and misses the requested management/filter/bulk improvements.

### Alternative C: Replace repository detail with one flat list and repository filter chips

* **Pros:** Fewer navigation routes; one list to render.
* **Cons:** Breaks `SettingsPage.CloudStreamRepositoryDetail`, `CloudStreamProviderDetail` and their back-breadcrumb handling; loses per-repository bulk actions and status display; increases cost of deep links from Home/Search.
* **Reason for Rejection:** Rejected because it removes existing routes/breadcrumbs and per-repository management surfaces while adding navigation/test churn without a management benefit.

## Risks & Mitigations

* **Split-brain repository edit (R1):** Existing edit flow is add-then-remove and can leave both URLs on partial failure. *Mitigation:* `replaceRepository` validates/fetches new manifest first, refuses conflicting existing target URL, mutates state once (remove old + add replacement), persists once, then performs native registration/unload side effects. On validation/fetch/migration failure it returns error with no state mutation.
* **Plugin identity/storage-key migration on URL change (R2):** Plugin ID/storage key includes normalized repository URL, so replacement changes IDs. *Mitigation:* map old installed plugins by `internalName`; migrate package file via `CloudStreamPlatformStorage.migratePackage` before state commit; preserve installed/enabled/verified/version/install time only on successful migration/match; if migration fails, abort with no state change. Unmatched new plugins remain uninstalled catalog entries.
* **In-flight refresh/install races (R3):** Refresh jobs and plugin installs are asynchronous. *Mitigation:* replace/remove increment plugin install generations under `profileMutationLock` before state commit; cancel or ignore old refresh job for the replaced/removed repository URL; keep existing `isCloudStreamOperationCurrent`/generation checks; unload removed runtimes only after state marks them removed.
* **Partial side effects after state commit (R4):** Persist/native registration/runtime unload are separate steps. *Mitigation:* treat persisted `uiState` as source of truth; perform state update + persist before native/runtime side effects; native registration/unload failures are logged and reconciled by next initialize/refresh (existing reconcile path), without reintroducing removed repository state.
* **Manual update feedback mismatch (R5):** Current `checkForUpdates()` returns Unit and silently ignores active job. *Mitigation:* change to `checkForUpdates(force): Boolean` (or equivalent typed status) returning `true` when a check was started and `false` when an active check already exists; UI toasts "Checking for extension updates" only when started and "Update check already in progress" when false.
* **Clipboard/privacy and empty clipboard (R6):** Clipboard can be empty or contain unrelated text. *Mitigation:* read clipboard only on explicit Add-sheet open, only when target field is blank, trim value, never auto-submit, never persist clipboard content.
* **Saved filter-shape migration (R7):** `selectedLanguage` changes from `String?` to `Set<String>`. *Mitigation:* use explicit saveable list saver; old saved value is discarded/reset to empty set (all languages), which is safe because it only broadens filtering.

## Non-Functional Requirements

* **Security & Privacy:** Add/replace go through `CloudStreamRepository` validation; install/update/enable actions remain behind the existing third-party warning and verification/compatibility gates. Refresh operates on already-added repository entries via the existing refresh path. Removing a repository or its installed plugins keeps generation invalidation so an in-flight install cannot commit afterwards. Clipboard read is used only to prefill an explicit user-opened field; it is never read silently or sent anywhere. Copied repository text contains only the repository name and URL.
* **Performance:** All filtering (query, language set, type list) runs over in-memory `CloudStreamUiState.plugins`; no new network calls per keystroke. Derived counts are computed in one pass per recomposition of the visible list. Existing `refreshJobs` and `Semaphore(REPOSITORY_DISCOVERY_CONCURRENCY)` continue to bound network concurrency.
* **Rollout & Rollback:** No new CloudStream repository/plugin persisted schema; existing repositories, plugins, settings and profile-scoped keys remain valid. Saved CS3 filter selection for `selectedLanguage` may reset to default (all languages) after upgrade. Rollback is a code revert of the listed files; no CloudStream data migration is required.

### Additional Resources

* `docs/cloudstream/STATUS.md` (mission status, prior verifier fixes, branding invariant)
* [`docs/cloudstream/UPSTREAM_COMPATIBILITY.md`](../cloudstream/UPSTREAM_COMPATIBILITY.md) (upstream boundary and change gate)
* `docs/UPSTREAM_PARITY_AUDIT.md` (section on CloudStream as separate ecosystem, ":1323-1328")
* Upstream reference: `https://github.com/recloudstream/cloudstream/blob/master/app/src/main/java/com/lagradost/cloudstream3/ui/settings/extensions/ExtensionsScreen.kt`

--------------------------------------------------------------------------------

## Detailed Implementation Plan

Work is ordered in four phases. Each phase leaves the codebase compiling and tests passing. No phase changes provider runtime, package inspection or stream selection.

### Phase 1 — Repository API additions and shared state cleanup

#### 1. `composeApp/src/commonMain/kotlin/com/nuvio/app/features/cloudstream/CloudStreamRepository.kt` (Modify)

* **Type / Scope:** Kotlin `expect object` contract.
* **Proposed Changes:**
  * Change `fun checkForUpdates()` to `fun checkForUpdates(force: Boolean = false): Boolean` (returns `true` when a check started, `false` when an active check already exists).
  * Add `suspend fun replaceRepository(oldManifestUrl: String, rawNewUrl: String): AddCloudStreamRepositoryResult`.
  * Add `fun removePluginsInRepository(manifestUrl: String)`.
  * Keep all other signatures unchanged.

#### 2. `composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/cloudstream/CloudStreamRepository.kt` (Modify)

* **Type / Scope:** Full-distribution CloudStream state owner.
* **Proposed Changes:**
  * In `checkForUpdates(force)`:
    * Common: if `updateCheckJob?.isActive == true` return `false`.
    * Auto branch (`force == false`): keep existing behavior exactly — return `false` when auto updates are disabled; return `false` when `shouldThrottleCloudStreamAutoUpdateCheck(...)` says throttled; set `lastUpdateCheckProfileId`/`lastUpdateCheckEpochMs = now`; run the existing job; in `finally` clear `lastUpdateCheckEpochMs` only on unsuccessful completion for the same profile (`!force` path only).
    * Manual branch (`force == true`): do not check auto-disabled and do not check/write throttle markers (`lastUpdateCheckProfileId`/`lastUpdateCheckEpochMs` remain unchanged). Run the same refresh+update body with profile/generation guards; pass `autoUpdatesEnabled = true` to `shouldContinueCloudStreamAutoUpdate(...)` so the disabled flag does not block the manual run; keep the 45s refresh-wait and existing install candidate rules. Do not touch `lastUpdateCheckEpochMs` in `finally`. Completion notification: when `updatedNames.isNotEmpty()` and profile is still current, show notification for both manual and auto runs (manual run is an explicit user action even if auto-updates setting is off).
    * Return `true` only when a job was actually started. Update signatures in common expect + full actual + androidPlaystore stub + iosAppStore stub. Stubs return `false`. `HomeScreen.kt:1159` keeps `CloudStreamRepository.checkForUpdates()` with default `force = false` (no call-site code change required; include file only in mental checklist, not in allowlist).
  * Implement `replaceRepository(oldManifestUrl, rawNewUrl)` (reuse existing normalize/fetch/persist/runtime helpers; no new abstraction layer):
    1. `initialize()`; capture `profileId = currentProfileId` and `operationGeneration = updateCheckGeneration`. Normalize old URL; if not in state return `Error("Repository not found")`. Resolve/fetch new manifest+plugins first (no state mutation). If `!isCloudStreamOperationCurrent(profileId, currentProfileId, operationGeneration, updateCheckGeneration)` return `Error("Active profile changed while replacing the repository")`.
    2. If normalized new URL equals old URL: call existing `refreshRepository(normalizedUrl)` and return `Success` for the current repository manifest.
    3. If normalized new URL belongs to a different existing repository, return `AlreadyAdded`.
    4. Build replacement plugin items (`newPluginItem`). Build migration map by `internalName` (non-null, unique in practice; if duplicate names exist, match first and leave others unmatched). For each matched old installed plugin, when storage keys differ and old package exists call `CloudStreamPlatformStorage.migratePackage(oldStorageKey, newStorageKey)`; preserve `installedVersion`, `installedAtEpochMs`, `enabled`, `verified` only on migration success/not-needed. On migration failure return `Error` with no state mutation.
    5. Capture old-repo installed plugins before mutation (`oldInstalled = state.plugins.filter { it.metadata.repositoryManifestUrl == oldUrl && it.isInstalled }`). Under `profileMutationLock`, increment install generations for those old plugin IDs. Under `synchronized(refreshJobsLock)` cancel/remove old refresh job. Apply one `_uiState.update` removing old repo+its plugin entries and adding replacement repo/plugins (bump `registryRevision` once). Call `persist()` after update (outside profileMutationLock, same as removePlugin).
    6. After persist: call `CloudStreamPlatformRuntime.registerNativeRepository(url = newManifestUrl, name = repository.name, iconUrl = repository.iconUrl)`, then `CloudStreamPlatformRuntime.removeNativeRepository(oldUrl)` when URLs differ. Unload every captured old installed plugin runtime via `unloadPluginAsync(oldPluginId, oldStorageKey)` (same guard as removePlugin) so ID-changed replacements do not leave stale runtimes. On side-effect failure after persist, log and rely on next initialize/refresh reconciliation; do not reinsert removed repository state.
  * Implement `removePluginsInRepository(manifestUrl)`:
    1. `initialize()`; normalize URL and return if blank or not present.
    2. Capture installed plugins for that repository (`plugin.isInstalled && plugin.metadata.repositoryManifestUrl == normalizedUrl`). If none, return.
    3. Under `profileMutationLock`, increment `pluginInstallGenerationById[id]` for each captured plugin.
    4. In one `_uiState.update` pass (outside lock, same pattern as `removePlugin`): for each captured plugin copy `installedVersion = null`, `installedAtEpochMs = 0L`, `enabled = false`, `verified = false`, `errorMessage = null`; bump `registryRevision` once.
    5. Call `persist()` once.
    6. For each captured plugin, call existing `unloadPluginAsync(pluginId, storageKey)` after state removal (same invariant as `removePlugin`). Do not use a different runtime-only deletion path.

#### 3. `composeApp/src/androidPlaystore/kotlin/com/nuvio/app/features/cloudstream/CloudStreamRepository.android.kt` (Modify)

* **Type / Scope:** Play-store flavor stub.
* **Proposed Changes:** `actual fun checkForUpdates(force: Boolean): Boolean = false`; add `actual suspend fun replaceRepository(oldManifestUrl: String, rawNewUrl: String): AddCloudStreamRepositoryResult = AddCloudStreamRepositoryResult.Error("CloudStream is available only in full builds")`; add `actual fun removePluginsInRepository(manifestUrl: String) = Unit`.

#### 4. `composeApp/src/iosAppStore/kotlin/com/nuvio/app/features/cloudstream/CloudStreamRepository.ios.kt` (Modify)

* **Type / Scope:** iOS App Store flavor stub.
* **Proposed Changes:** `actual fun checkForUpdates(force: Boolean): Boolean = false`; add same `replaceRepository` error stub and `removePluginsInRepository` no-op as Android play-store stub.

#### 5. `composeApp/src/commonMain/kotlin/com/nuvio/app/features/settings/CloudStreamSettingsPage.kt` (Modify)

* **Type / Scope:** Shared settings params holder.
* **Proposed Changes:** Remove `val editingRepositoryUrl: MutableState<String?>`, `val repositoryUrl: MutableState<String>`, `val isAddingRepository: MutableState<Boolean>`, and `val message: MutableState<String?>` (the add/edit card owned them). Keep filter/bulk/selection holders. Change `selectedLanguage: MutableState<String?>` to `MutableState<Set<String>>` where an empty set means all languages. All former `params.message` consumers (add/edit card, discovered-repo row, search/bulk block) must be migrated to local state/toasts as specified in Phase 2.

#### 6. `composeApp/src/commonMain/kotlin/com/nuvio/app/features/settings/mew/MewSettingsHost.kt` (Modify)

* **Type / Scope:** Process-scoped settings state provider.
* **Proposed Changes:** Remove the four deleted holders and their recomposition reads. Change `cloudStreamSelectedLanguage` to `rememberSaveable(stateSaver = listSaver(save = { it.toList() }, restore = { it.toSet() })) { mutableStateOf(emptySet<String>()) }` (or an equivalent explicit saver). Keep selection holders (`CloudStreamSettingsSelection`) process-scoped as before.

*No file change required:* `composeApp/src/commonMain/kotlin/com/nuvio/app/features/home/HomeScreen.kt` keeps `CloudStreamRepository.checkForUpdates()` because default `force=false` preserves source compatibility.

#### 7. `composeApp/src/commonMain/kotlin/com/nuvio/app/features/cloudstream/CloudStreamModels.kt` (Modify)

* **Type / Scope:** Shared CloudStream models/policy helpers (commonMain).
* **Proposed Changes:** Add `CloudStreamRepositoryCounts` and the pure helpers listed in Phase 3 item 11 for count/update/remove-candidate decisions. No UI/platform dependency.

### Phase 2 — Remove duplicates and introduce shared management composables

#### 8. `composeApp/src/fullCommonMain/kotlin/com/nuvio/app/features/plugins/CloudStreamSettingsSection.kt` (Modify)

* **Type / Scope:** Entire CS3 settings UI (1734 lines today).
* **Proposed Changes:**
  1. Delete `item(key = "cloudstream_grouping_toggle")` (lines 213-228) and remove now-unused `PluginRepository.uiState.collectAsState()`/imports. Remove dead grouping copy properties from `CloudStreamSettingsCopy`.
  2. Delete the inline "Add/Edit repository" card (lines 254-327). Replace with a management overflow icon in the overview card/header and an empty-state "Add repository" button. Use one local sealed modal state in `cloudStreamSettingsItems` (for example `sealed interface CloudStreamModal` with `None`, `ManagementMenu`, `AddRepository(prefill)`, `EditRepository(repoUrl)`, `RepositoryActions(repo)`, `RepositoryError(repoUrl,name,message)`, `RemoveRepository(repo)`, `RemoveInstalledPlugins(repoUrl,name)`). No row/detail `mutableStateOf` for modals.
  3. Add `CloudStreamRepositoryEditSheet(initialUrl, initialPrefill, copy, onDismiss)` using `NuvioModalBottomSheet`:
     * Local state: `url`, `isBusy`, `errorText`.
     * Prefill once: edit -> `initialUrl`; add with prefill -> `initialPrefill`; add without prefill -> clipboard text only when field blank. Trim.
     * `NuvioInputField` with IME Done submit and `NuvioPrimaryButton`; disabled while busy/blank.
     * Submit: MegaProvider/MegaRepo/MegaRepo URL detection uses one local helper `isCloudStreamDiscoveryInput(value)` extracted once (same conditions as current code). Add mode: discovery input -> `CloudStreamRepository.discoverRepositories(requested)` and show result toast/inline message; normal URL -> `addRepository(requested)`. Edit mode: discovery input -> show inline error "Discovery input is only supported when adding a repository." (no mutation); normal URL -> `replaceRepository(initialUrl, requested)`. Success -> toast+dismiss; AlreadyAdded -> toast/message; Error -> show error text and `CloudStreamRepositoryErrorDialog` (Retry + Dismiss).
  4. Add `CloudStreamRepositoryActionsSheet(repository, copy, onCopy, onEdit, onRefresh, onRemove, onDismiss)` (NuvioModalBottomSheet action list). Hub rows replace the three IconButtons with one More icon opening `RepositoryActions`; row click still opens repository detail. Repository detail actions are emitted to the same modal owner (no local action sheet state).
  5. Add `CloudStreamManagementMenuSheet(copy, onAdd, onDiscover, onRefreshAll, onUpdateAll, onDismiss)` as a `NuvioModalBottomSheet` action list (consistent with existing sheets; not DropdownMenu). Actions: Add repository, Discover repositories (prefill `MegaProvider`), Refresh all repositories (`refreshAll()` + toast), Update all plugins (`checkForUpdates(force=true)` -> "Checking for extension updates" or "Update check already in progress").
  6. Add `CloudStreamStatusSummaryCard(copy, state)` with badges for enabled/disabled/not-downloaded counts (hub scope = all plugins); informational only.
  7. Repository rows: show Loading badge when refreshing; show error text + Details action opening `CloudStreamRepositoryErrorDialog` (Reload + Remove when repository context exists). Show enabled/disabled/total count badges for that repository.
  8. Rewrite `cloudStreamRepositoryDetailItems`: keep restore-race/missing cards; read-only header (icon/name/URL/description/status/counts) with no refresh/remove/edit controls; local rememberSaveable filter state (`query`, `selectedLanguages` with list saver, `selectedType`); bulk actions "Install and enable all in this repository" and "Remove installed plugins in this repository" (confirm via modal owner calling `removePluginsInRepository`); render filtered plugins with `CloudStreamPluginCard`.
  9. Rewrite `cloudStreamProviderDetailItems`: keep breadcrumb, restore-race, missing-provider card, and one `CloudStreamPluginCard`; delete duplicated header. Add `fileSize` badge inside `CloudStreamPluginCard` (moved from deleted detail header).
  10. Extract `CloudStreamProviderFilterBar(availablePlugins, query, selectedLanguages, selectedType, onQueryChange, onLanguagesChange, onTypeChange, copy)`. Language predicate: `selectedLanguages.isEmpty() || plugin.metadata.language in selectedLanguages`. Type remains single-select (`null` = all). Clear resets query/languages/type.
  11. Discovered-repositories block and search/bulk block: replace shared `params.isAddingRepository`/`params.message` usage with local `remember` state or toasts (`NuvioToastController` for result messages). No global message holder.
  12. Add required English/Turkish strings in `CloudStreamSettingsCopy` (management menu title/actions, copy/edit/error/retry/update-started/update-in-progress/remove-installed-plugins-in-repository, status labels, filter labels, type labels as needed). Keep existing strings where meaning unchanged.

### Phase 3 — Regression tests

#### 9. `composeApp/src/androidHostTest/kotlin/com/nuvio/app/features/settings/CloudStreamSettingsDuplicateOptionTest.kt` (Create)

* **Type / Scope:** Plain JVM source-inspection test following `MewUpstreamDuplicateOptionTest.kt`.
* **Proposed Changes:** Reuse the same setter-call regex style (`([A-Za-z0-9]+Repository)(?:::|\.)set[A-Za-z0-9]+`) on `CloudStreamSettingsSection.kt` and `PluginsSettingsScreen.kt`; assert intersection is empty. Assert `CloudStreamSettingsSection.kt` contains no `setGroupStreamsByRepository(` and no `editingRepositoryUrl`.

#### 10. `composeApp/src/androidHostTest/kotlin/com/nuvio/app/features/settings/CloudStreamRepositoryMenuTest.kt` (Create)

* **Type / Scope:** Compose UI host test (Robolectric/compose test rule) following existing settings/home compose host-test patterns (for example `SettingsPagesTest.kt` and `CloudStreamHomeProviderPickerTest.kt` if present; otherwise use `SettingsPagesTest.kt` only).
* **Proposed Changes:** Use fake/stubbed repository UI state where practical. Test cases:
  * `managementMenuExposesAddRefreshUpdateDiscover` — menu shows Add/Discover/Refresh all/Update all actions.
  * `editSheetOpensFromRepositoryRowAndCloses` — More/Edit opens one URL field prefilled with repo URL; repository detail has no URL edit field.
  * `repositoryDetailHasNoDuplicateRefreshOrRemoveActionControls` — no duplicate refresh/remove action controls in repository detail.
  * `providerDetailHasSinglePluginCard` — provider detail contains one plugin card surface for selected plugin (stable test tag `cloudstream_plugin_card_<id>` added in card, asserted count == 1).
  * `clipboardPrefillOnAddSheet` — set clipboard via `LocalClipboardManager` test content/clipboard manager in test rule and assert prefilled text.
  * `copyRepositoryLinkWritesNameAndUrl` — Copy action writes `"<name> : <url>"`.

#### 11. `composeApp/src/commonTest/kotlin/com/nuvio/app/features/cloudstream/CloudStreamRepositoryManagementTest.kt` (Create)

* **Type / Scope:** Pure Kotlin commonTest for extracted helpers in `CloudStreamModels.kt`.
* **Proposed Changes:** Add internal helpers in commonMain `composeApp/src/commonMain/kotlin/com/nuvio/app/features/cloudstream/CloudStreamModels.kt` (or a new adjacent commonMain file in the same package if Models becomes crowded; pick one and list it in the commit). Helpers:
  * `data class CloudStreamRepositoryCounts(val enabled: Int, val disabled: Int, val notDownloaded: Int)`
  * `fun cloudStreamRepositoryCounts(plugins: List<CloudStreamPluginItem>, repositoryUrl: String): CloudStreamRepositoryCounts` (enabled = installed && enabled && verified && compatibility.isRunnable; disabled = installed && !(enabled && verified && compatibility.isRunnable); notDownloaded = !installed; scoped to repositoryUrl).
  * `fun shouldStartCloudStreamManualUpdate(isActiveJob: Boolean): Boolean`
  * `fun shouldRunCloudStreamAutoUpdateCheck(force: Boolean, autoUpdatesEnabled: Boolean, isThrottled: Boolean): Boolean`
  * `fun cloudStreamInstalledPluginIdsForRepository(plugins: List<CloudStreamPluginItem>, repositoryUrl: String): List<String>`
  Assertions: forced manual bypasses disabled/throttle; non-force respects them; active job blocks start; counts follow the predicates above; candidate IDs include only installed plugins for matching repo URL.

#### 12. `composeApp/src/commonTest/kotlin/com/nuvio/app/features/cloudstream/CloudStreamAutoUpdatePolicyTest.kt` (Modify only if needed)

* **Type / Scope:** Existing policy tests.
* **Proposed Changes:** Only extend if a changed signature/helper requires coverage; otherwise leave unchanged.

### Phase 4 — Documentation

#### 13. `docs/cloudstream/STATUS.md` (Modify)

* **Type / Scope:** Mission status board.
* **Proposed Changes:** Add a short dated entry under the latest session notes describing the CS3 repository menu enhancement (dedupe, management system, upstream features, verification commands); no change to branding invariant or prior decisions.

#### 14. `docs/designs/cs3-repository-menu.md` (Update) and `docs/designs/SITEMAP.md` (Update)

* **Type / Scope:** Finalized design document and design index.
* **Proposed Changes:** Keep this document as the final design with `Status: Proposed`; ensure its link, date, author, components and description are registered in `SITEMAP.md`.

### Verification Plan

* **Compilation/Build:** `./gradlew :composeApp:compileDebugKotlin` (or the CI `mew-cloudstream-build.yml` workflow; local phone builds remain banned per `docs/cloudstream/STATUS.md` line 4, so CI is the authoritative build gate).
* **Unit Tests:** `./gradlew :composeApp:commonTest` and `./gradlew :composeApp:androidHostTest` — must pass the three new test files plus all existing CloudStream tests (`CloudStreamAutoUpdatePolicyTest`, `CloudStreamUpstreamParityTest`, `MewUpstreamDuplicateOptionTest`, `SettingsPagesTest`).
* **Static Checks:** `python3 scripts/check_no_nuvio_branding.py` must stay OK; `git diff --check` clean.
* **Manual/Device Verification (post-implementation, owner/CI artifact):** install CI debug APK → open Settings → CloudStream / CS3 → verify one grouping toggle on Plugins page only, clipboard prefill, add/refresh/edit/remove via one action sheet, repository detail scoped filters and bulk actions, provider detail single card, forced "Update all plugins", and Turkish/English copy. Confirm no crash and no duplicate repo import log.

--------------------------------------------------------------------------------

*Drafted with EGM*
