# CloudStream integration: architecture and durable knowledge

How Mew runs CloudStream (CS3) extensions, where each stage lives, and the lessons that keep
being relearned. Mission logs live elsewhere ([docs/cloudstream/STATUS.md](../cloudstream/STATUS.md),
branch `notes/cloudstream-repair`); this file keeps only what stays true.
Provenance rules and the change gate: [docs/cloudstream/UPSTREAM_COMPATIBILITY.md](../cloudstream/UPSTREAM_COMPATIBILITY.md).
How-to for changes: [.agents/skills/cloudstream-change/SKILL.md](../../.agents/skills/cloudstream-change/SKILL.md).

Paths below are relative to `composeApp/src/`.

## Pipeline

```text
repo URL ──► CloudStreamRepository.addRepository          fullCommonMain/.../cloudstream/CloudStreamRepository.kt
              └─ CloudStreamRepositoryParser (repo.json + pluginLists)   commonMain/.../cloudstream/
install  ──► download .cs3 → size + SHA-256 + zip checks (CloudStreamPackageInspector, CloudStreamSha256)
              └─ CloudStreamPlatformStorage.android.kt (private, per-profile storage)
load     ──► CloudStreamPlatformRuntime.android.kt (androidFull)
              └─ PathClassLoader(.cs3) → BasePlugin.load() through com.lagradost.cloudstream3 shims
                 (PluginManager, RepositoryManager, AccountManager, NiceHttp RequestsHelper, CloudflareKiller…)
              └─ registers MainAPI providers + extractors
call     ──► CloudStreamRepository.getMainPage / search / load / loadLinks (TTL + LRU caches, profile-scoped keys)
surfaces ──► Home     commonMain/.../home/mew/MewCloudStreamHomeSupport.kt (+ HomeScreenSupport: CS3 picker)
             Search   commonMain/.../search/mew/MewCloudStreamSearchSupport.kt (Discover providers/main pages)
             Catalog  commonMain/.../catalog/mew/MewCloudStreamCatalogSupport.kt
             Details  commonMain/.../details/mew/MewCloudStreamDetailsSupport.kt  (load() → MetaDetails)
             Metadata commonMain/.../details/mew/MewCloudStreamAddonMetadata.kt (opt-in: add-on/TMDB presentation over CS3 meta)
                      commonMain/.../home/mew/MewCloudStreamHeroMetadata.kt     (same, Home hero items; cached)
             Streams  commonMain/.../streams/mew/MewCloudStreamFetchSupport.kt    (title match, episode map, loadLinks)
convert  ──► CloudStreamNuvioAdapter (commonMain): CloudStream items → MetaPreview / MetaDetails / StreamItem
play     ──► StreamDestination.kt, StreamLinkCacheRepository.kt (cached-link reuse incl. subtitles) → player
manage   ──► fullCommonMain/.../plugins/CloudStreamSettingsSection.kt + settings/CloudStreamSettingsPage.kt (hub UI)
```

Store flavors (`androidPlaystore`, `iosAppStore`) ship disabled stubs for every API above.
iOS full cannot execute DEX; it only uses reviewed built-in adapters (`KickTrCloudStreamProvider`).

## Identity and routing

- Plugin id = `normalizedRepoUrl#internalName`. One plugin can register several `MainAPI`s;
  `AndroidDexCloudStreamProvider` fans out over all of them.
- Route ids: `cloudStreamRouteId(providerId, data)` / `parseCloudStreamRouteId` (adapter).
  `MetaDetails.id` must be the *requested* route id, not the playback `dataUrl`, or the details
  screen rejects its own result (blank screen bug, Dec 2026).
- A movie details route is a page URL. Resolve it through `load()` to get the `dataUrl` before
  `loadLinks`, like upstream does. Passing the page URL to `loadLinks` breaks providers.

## Behavior contracts (keep these)

- `ExtractorLink` callbacks are authoritative. A provider may return `false` after emitting links,
  and a timeout returns the links already emitted.
- Plugin lifecycle matches upstream: register `PluginData` with `PluginManager` before
  `BasePlugin.load()`. A plugin with zero `MainAPI`s is not a failure (bootstrap/repo plugins).
- Timeouts are layered per stage (discovery 30 s default / 120 s max, provider chain 300 s,
  streams outer 360 s; home/search settle 35 s). Do not add a shorter outer cap: it kills
  providers that legitimately use the upstream 120 s budgets.
- Load failures are memoized with backoff (30 s → 300 s); enabling a plugin clears the memo.
- Provider errors propagate honestly (no generic "offline" substitution); URLs are redacted in logs.
- Title matching is strict but accepts release-style names (`Title (Season 1-5) Dual Audio [...]`)
  by base title, with a bracketed year as movie-year evidence.
- Extension link and subtitle URLs are canonicalized before reaching mpv/ExoPlayer.

## Known structural debt (from the Dec 2026 architecture review)

Tracked on `integrate/cloudstream-arch`; check [docs/agents/HANDOVER.md](../agents/HANDOVER.md)
before starting any of these:

Status as of cs3 `075eb7ca6` (2026-12-31 QA pass; checked in code, plus device runs where noted):

1. FIXED: `onProfileChanged()` / `clearLocalState()` are not wired into profile switch / sign-out.
   They are now called from `ProfileRepository` and `LocalAccountDataCleaner`
   (`CloudStreamLocalStateTest`).
2. PARTLY FIXED: the native `RepositoryManager` registry is process-global, so repositories can
   leak across profiles. Sign-out now wipes it (`clearLocalStateWipesEveryProfileStateAndNativeRegistry`).
   A profile switch still only resets the import memo, so the registry stays process-global
   (open, low).
3. FIXED: lock nesting. The install commit held `profileMutationLock` while `Runtime.unload()`
   waited on `pluginLoadLock` (ANR risk). The unload now runs outside the mutation lock, and
   `clear()` unloads in the background.
4. FIXED: refresh dropped installed plugins that were missing from the remote list. They are now
   kept as `delisted`. `version = -1` (always update) now survives parsing
   (`CloudStreamStateSupportTest`). Still open (low): `enabled` mixes user intent with
   runnability.
5. PARTLY FIXED: state JSON is now persisted through the async `stateWriter`, and the main-page
   cache now holds 96 entries. Still open (low): "usable provider" is computed in several places,
   and the hub uses `CloudStreamHubController` rather than a ViewModel.
6. FIXED (review P0-1): repository and extension detail pages were unreachable from Settings.
   Routing is pinned by a test (`96ac8486b`).

## Provider-side failures that are not Mew bugs

Datacenter/CI networks get HTTP 403 from some hosts (GDFlix, workers.dev/HubCloud, Cloudflare on
primesrc.me); some domains are dead (TopMovies); some providers return null details (Animetsu).
A NiceHttp 407 means the device's own HTTP proxy wants credentials (the CS client uses the JVM
default `ProxySelector`). Classify with device evidence before changing code.

## Testing

Host tests: `CloudStream*Test` in `commonTest`, `androidHostTest` and `androidFullHostTest`
(23 files), plus `StreamLinkCacheRepositoryTest`. Runtime behavior (DEX load, WebView/Cloudflare,
playback) needs an emulator or device; label it `NOT VERIFIED` until then. Reference upstream for
comparison: `recloudstream/cloudstream` (shims follow `3496e5f` signatures; AAR built from
`v4.9.1` by `build-cloudstream-aar.yml`).
