# CloudStream Mission — Status Board

Branch: `integrate/cloudstream-full-integration` (base `f850b62ac` on `integrate/luqman-1.1.0-beta.5-rebase`)
Builds: GitHub Actions only (`mew-cloudstream-build.yml`). Local phone builds banned (RAM).

## Evidence base (2026-12-11, read-only audits)

- Log `/sdcard/Download/mewmobile/11_12-10-52-40_071.log`: no crash. 38,400 lines/7 min.
- Root causes proven in code:
  1. `AccountManager` + sync family missing from shims/AAR → StreamPlay/TorraStream `NoClassDefFoundError`, retried uncached every operation.
  2. Repo re-import loop: trim-only vs normalized URL comparison → 368× "already added" ×11 repos.
  3. Timeout layering conflict: 25s outer cap kills providers using legitimate 120s stage budgets; 15s discovery clamp vs upstream 120s.
  4. Work multiplication: nested semaphores (8×3, 4×4) + detached zombie tasks releasing permits early; sequential per-provider verify chains.
  5. No negative caching for failed plugin loads; no search/main-page result cache; HLS variant expansion sequential per link.
  6. Logging amplification ~57 lines/s through one synchronized logger; O(n) copy-per-entry in-app logger.
  7. Cold load serialization: global `pluginLoadLock` + whole-file read + pure-Kotlin SHA-256.
  8. UI gaps: CS3 no dedicated screen/route/progress/confirms/empty states; per-provider errors swallowed in streams UI; CS torrents excluded from debrid.

## Mission board

| # | Task | Owner | State |
|---|---|---|---|
| P0-1 | AccountManager/sync shim surface (upstream-faithful, fail-soft) | Write specialist → CEO | ✅ Done — CI green (48734027637 on old history; shim-identical after clean rebase onto `0ff62d0e8`) |
| P0-2 | Repo import loop fix (normalize both sides, typed AlreadyAdded, attempt memo + poll quiet-break) | Write specialist | ✅ Done `339031b6a` — batched CI green (48736426087) |
| P0-3 | Plugin load-failure memo/backoff + surface load error on plugin card | Write specialist | ✅ Done `1000c7e65` — batched CI green |
| P0-4 | Timeout layering: per-stage budgets (discovery 30s/120s, chain 300s, outer 360s), permit held to true completion + 30s grace | Write specialist | ✅ Done `c6a726fcf` — batched CI green |
| P0-5 | Logging gate (debug flag) + InAppLogger append-only | Manager plan → write specialist | Queued |
| P1 | Search/main-page caches, HLS expansion defer/parallel, MessageDigest streaming hash, per-plugin load locks | — | Queued |
| P1 | CS3 screen parity (route, lazy list, progress, confirms, empty states), streams error surfacing, debrid for CS torrents | — | Queued |
| Gate | Full `[build-apk]` CI build → device test on POCO (install, repo add, StreamPlay load, search, play) | Read-only verifier + Founder device | ✅ **Final APK built** (run 48753596049, artifact `mew-cloudstream-full-debug`) — verifier rounds 1–3 clean (F1–F10), all CI green. **Pending: founder device test.** Earlier P0-only APK (48738145116) superseded. |
| P0-5 | Logging gate (RuntimeDiagnostics debug-gated summaries), InAppLogger append-only (no copy-per-entry), release min-severity | Write specialist | ✅ Done (P1a/5 `e8e910fbd`) |
| P1a | Search-result cache, getMainPage TTL cache, load-cache TTL (10min upstream), loadLinks TTL 120s→20min, streaming MessageDigest in androidFull loadPlugin verify | Write specialist | ✅ Done A1–A5 (`f97bc46ad`…`e8e910fbd`) + CEO `addRepository` revision bump; CI green (48739786609) |
| P1b | UI mechanical: CS settings LazyColumn, streams per-group error surfacing, Home narrow flow projection, initialize() off composition, streams remember(group) | Write specialist | ✅ Done B1–B5 (`0eca88836`…`12055b0e5`), CI green (48742066327) |
| P1c | CS torrent→infoHash/debrid eligibility, DdosGuard/Cloudflare bypass timeout bound, iOS per-plugin install guard | Write specialist | ✅ Done C1–C3 (`f51b90e7d`…`1f70548e9`), CI green (48744503411, after portal-outage reruns) |

## Verifier fixes (2026-12-11 night, post-audit)

- F1: repo-sync poll quiet-break removed (full 15×500ms window restored; memo prevents re-fetch). F2: bypass gate — late Responses closed, pool max 2 threads, interrupt-drain. F3: getMainPage single per-provider deadline, Catalog 125s outer, downloads provider cap 15s→300s + total cap 25s→360s (CEO: downloads may legitimately take minutes for slow CS providers, matching streams worst case), grace-cancellation swallowed into timed-out result. F4: streams error rows reachable when all groups fail. F5: debrid predicates coherent for CS (repo prefix, pending-autoplay, uncached presentation). F6: search/mainPage/load cache keys profile-scoped. F7: stale plugin load-error cleared on success; restore/addRepository dedup (LazyColumn key safety); per-plugin gate also requires `canInstall`.
- Superseded limitations below that F5/F7 resolved are kept struck-through by date: debrid pending/presentation gates and per-plugin `canInstall` are now handled.

- Verifier round 2 (file-by-file, 67 files): 0 HIGH; MED-1/MED-2/LOW-3/5/6 fixed in F9/F10 (`34586cb0d`, `05336ad02`). Verifier round 3 spot-check of F9/F10: all correct, safe to ship pending CI (green 48751898722).

## 2026-12-14 session (runtime-driven)

- Runtime baseline on CL APK 48753596049 @046a2c90a (virtual screen vs official CloudStream Prerelease 4.9.1-PRE): search works (~3.7s multi-provider), Discover catalogs work, duplicate repo rejected, disable/enable/remove/install-restore works. P0 breaks found: CS movie details rendered blank black (only Back), Animetsu series "provider returned no details" surfaced as misleading offline text, Home ignored 48 enabled CS providers ("No content sources").
- Root causes proven in code (independent investigator): MetaDetails.id was minted from playback `dataUrl`, so the screen's exact id match rejected the loaded meta and the `when` had no else branch; the details error chain (`getOrNull` → `catch(Throwable){null}` → generic text → network-condition substitution) replaced the real provider error; Home discarded CS sections at three stacked gates (screen empty-state pre-emption, settings-items-only rendering, hero sources add-on-only).
- Fixed (verifier-checked): requested-route id for MetaDetails with playback route kept on the video, terminal `else` in details, in-flight dedup, load-error discriminator logs, honest provider error propagation, details outer 120s cap removed in favour of the inner stage clamp (+ KickTr non-Dex cap), Home gates/hero/stale-selection/error propagation, CS3 suffix on stream groups, Failed-group chips, hub grouping toggle, CloudflareKiller cookie clear once per process, discovery-failure logging, eager plugin load on enable, silent-empty surfaces as failure, repo/provider detail pages with inline edit/confirm, hub toasts/confirm sheets/refresh state/pin gate/status badges/disabled reasons, picker label+checkmarks, store-flavor gating, details provider attribution badge, URL redaction in logs/errors.
- Independent verification: cumulative verifier FAIL (M1 back-nav, M2 red test, M3 raw URLs) → fixed → re-check M1/M2/M3 PASS, no new must-fix.
- Retest round 3 on APK @497620bdf (CI run 49220530647 green, virtual screen, Nuvio plugin switch OFF): CS movie details → Play enabled → 12/12 streams → video played (firstFrame 2180ms, READY 3809ms, isPlaying, AVC 720p/AAC); series episode 36/36 streams → played (firstFrame 2201ms); Home hero cold start settles ~6s with visible skeleton; provider detail consistent (48/48/48); hub↔detail back-nav all correct; refresh toast + remove confirm/cancel; native Continue Watching regression clean, no crashes.
- Remaining provider-specific issues (not Mew bugs, documented): Animetsu returns null details, Dizipal search 35s timeout, MovieBox occasionally returns no links.
- Pending: founder physical-device test (real playback/WebView/Cloudflare flows); merge decision vs `origin/enhanced`.

## Retest notes (FIXER-4, 2026-12-14)

- NiceHttp `HTTP_PROXY_AUTH` (407) in logcat: not caused by Mew's configuration. The add-on OkHttp client explicitly sets `Proxy.NO_PROXY` (`composeApp/src/androidMain/kotlin/com/nuvio/app/features/addons/AddonPlatform.android.kt:173`). The CloudStream NiceHttp client (`composeApp/src/androidFull/kotlin/com/lagradost/cloudstream3/network/RequestsHelper.kt:28-45`) sets no proxy at all, so OkHttp falls back to the JVM default `ProxySelector`, i.e. the phone's configured HTTP proxy. A 407 is that proxy demanding credentials. Pending-user evidence (check the phone's Wi-Fi/global proxy setting); no code change.
- Animetsu series details: the provider itself returns null for that series load. The app now surfaces it honestly in ~2.35s as a provider error; the existing discriminator line `CloudStream load provider returned null ... responseNull=true` (`composeApp/src/androidFull/kotlin/com/nuvio/app/features/cloudstream/CloudStreamPlatformRuntime.android.kt:1015-1022`) already records it, so no extra diagnostic was added. No per-extension hack: open until device evidence shows official CloudStream loads it.

## 2026-12-25 session (CS3 repository menu)

- Implemented `docs/designs/cs3-repository-menu.md` on `enhanced`: removed duplicate CS3 grouping toggle/duplicate repository edit flows, added `replaceRepository`/`removePluginsInRepository`/`checkForUpdates(force)` contracts, unified hub/detail/provider management into shared modal-driven surfaces, added repository counts/filtering/manual update actions, and added regression tests.
- Verification (local, phone-safe): `python3 scripts/check_no_nuvio_branding.py` OK; `git diff --check` clean. Full Gradle build/tests are CI-gated only per project rules.

## Known limitations (end-of-mission device pass decides)

- `StreamAutoPlaySelector.isPendingDebridAutoPlay` and `DebridStreamPresentation.isUncachedDebridStream` still gate on `isInstalledAddonStream` — CS NOT_CACHED torrent streams are shown (not hidden) and not classified pending for autoplay. Deliberately untouched during night batches (autoplay timing risk without device feedback). **[Resolved by F5 — kept for history.]**
- Per-plugin install gate uses `isRunnable` only; bulk install additionally filters `status.canInstall`/action-needed. **[Resolved by F7 — kept for history.]**
- Search has no in-flight coalescing (cache dedups sequential repeats only).
- SearchRepository.search() still calls synchronous initialize() (async would race first search; TODO in code).
- Tablet CS settings item spacing inherits host 18dp (was 12dp internal Column).
- WebView bypass worker ignoring interrupts can poison the single bypass thread; subsequent bypasses fail-soft (proceed without clearance) by design.
- DRM/playlist extractor links still dropped at runtime mapping (diagnostics only).

## Decisions taken

- 2026-12-11: No local builds (device RAM). CI is the only build path.
- 2026-12-11: Shims follow upstream `recloudstream/cloudstream @ 3496e5f` signatures; no-account fail-soft semantics (no fake logged-in state).
- 2026-12-11: Read-only audit → CEO synthesis → write tasks, per AGENT_ORG.md.
- 2026-12-11 (Manager batch-2 plan rulings):
  - P0-2/R2-3: success/already-added memo permanent per generation; transient failures retry only on next plugin-load-triggered sync (never in poll loop), timestamped.
  - P0-2/R2-2: poll breaks after 2 consecutive no-op passes; any new plugin load or registry-set change resets.
  - P0-3/R3-2: `setPluginEnabled(true)` clears load-failure memo (explicit user retry); automatic paths stay backoff-bound (30s→300s cap, fingerprint-invalidated).
  - P0-4/R4-1: provider chain 300s, streams outer backstop 360s; discovery default 30s, max 120s; home/search settle outers 35s (surface-only). Perceived wait bounded by progressive rendering + user autoplay timeout.
  - P0-4: legacy-5s hint treatment applied to all stages, falsifiable via new `cs-*-timeout-config` diagnostic logs.
  - Order: P0-2 → P0-3 → P0-4 sequential, each gated on CI host tests + compile green. P0-1 shim fix (aa6a0dbe6) must pass CI first.
- 2026-12-11 (founder directive, supersedes sequential CI gates): **Batched mode** — implement P0-2+P0-3+P0-4 fully first (separate commit per task for bisect/revert safety), then run CI once and fix all compile/test errors in one pass. Rationale: CI run ≈9 min; Kotlin reports all module errors in one compile. P0-1 already proven green on old history (run 48734027637) and shim-identical after clean rebase onto `0ff62d0e8`; clean-base CI (48735421973) is a formality confirmation.

## Branding invariant (permanent, every merge)

- Branding assets must stay Mew on every merge/rebase into this branch: never accept upstream Nuvio wordmark artwork.
- Startup/loading wordmark = the Mew SVG `composeApp/src/commonMain/composeResources/drawable/mew_brand_logo.svg`, rendered through Coil (`AppBrandWordmark` + `PreloadAppBrandWordmark` warms the cache). Compose Resources' SVG painter is not supported on Android; Coil's SVG decoder is.
- Icon/theme wordmark mapping (`AppIconOption.wordmarkResource`, `AppTheme.wordmarkResource`) always resolves to the Mew wordmark drawable `mew_wordmark.xml` (vector XML, because SVG image resources cannot load in Android host tests).
- Host tests pin it: `AppIconOptionTest.wordmarkIsAlwaysTheMewBrandLogo` asserts all `AppIconOption` entries and the gold theme map to the Mew wordmark, so a rebase that silently restores Nuvio artwork fails CI.
- Gate: `python3 scripts/check_no_nuvio_branding.py` must stay OK.
