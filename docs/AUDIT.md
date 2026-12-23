# MewMobile audit (Phase 0)

Baseline audited: `enhanced` @ `4cdba3c99`, version 1.2.0 (168), 2026-12-24.
Method: repository read, GitHub Actions logs, repo static checks, local JVM run of pure-Kotlin tests.
No emulator or physical device was available in this session; every UI claim below is from code, not from screens.

## Repository state

| Item | Finding | Evidence |
|---|---|---|
| Live tip | Matches the recorded baseline `4cdba3c99`, 1.2.0 / 168 | `git log`, `iosApp/Configuration/Version.xcconfig` |
| CI on `enhanced` | **Red since `e3cf8f4ac`**: 12 commits never compiled. Last green: `541e5bba8` (run 51181720842) | runs 51188746632, 51192048604, 51198469748 |
| Branches | `enhanced` (default) plus 7 integration/feature branches | `gh api .../branches` |
| Merge-check tools | `MEW_INTEGRATION.md` documents `tools/upstream-merge/*.py`; **none exist** in the repo | `ls tools/upstream-merge` |
| Branding (text) | `scripts/check_no_nuvio_branding.py` OK; splash JSONs have no "Nuvio"; Android 12 splash uses `mew_splash_icon`; remaining "Nuvio" strings are internal (URL schemes, User-Agents, keys) | script output, `rg` |
| Branding (visual) | **NOT VERIFIED** - needs emulator/device screenshots of cold start, profile picker, launcher/splash | - |

## Findings, ranked

| # | Finding | Class | Impact | Status |
|---|---|---|---|---|
| F1 | `compileAndroidMain` fails: missing `parseCloudStreamRouteId` import; `timeoutJob` widened to `Any` | bug (P0, release blocker) | No build, no APK, no tests | Fixed, PR #78 (`d2077048d`), CI 51459994229 green |
| F2 | 3 CS matching tests stale against intentional hardening (`49d4aaa37`, `8ee89f1c0`) | bug (test) | CI red | Fixed in PR #78 (`50f357a05`) |
| F3 | `TraktHistoryServiceTest.removing a movie by tmdb id...` failed on code identical to last green | flaky test | CI noise | Flaky: passed on the next 3 runs; RISKS R5 |
| F4 | JS plugin `fetch()` could reach loopback, LAN, link-local/metadata hosts, also via redirects | security risk (P1) | Untrusted scraper can probe user network | Fixed, PR #79 (`73187eb52`) |
| F5 | iOS `httpRequestRaw` ignores `followRedirects` | missing guard | iOS plugin redirects not hop-checked | Open (RISKS R2) |
| F6 | Plugin network policy is URL-text based; DNS rebinding not covered | missing guard | Residual SSRF path | Fixed on Android, PR #79 (`32fcb9963`); iOS open (RISKS R1) |
| F7 | Integration doc references non-existent tooling | docs drift | Merge safety checks cannot be run as documented | Open (ROADMAP P2) |
| F8 | CI uses deprecated `actions/setup-java@v4` | maintenance | Future CI break | Open (ROADMAP P3) |

## Feature inventory (code paths)

All under `composeApp/src/commonMain/kotlin/com/nuvio/app/features/` unless noted.

- Mew Enhanced hub: `settings/mew/MewSettingsHub.kt` + live previews (`MewHeroLivePreview.kt`, `MewHomeLivePreview.kt`, ...).
- CloudStream / CS3: `cloudstream/*`, runtime `composeApp/src/androidFull/.../cloudstream/CloudStreamPlatformRuntime.android.kt`, AAR `composeApp/libs/cloudstream-runtime-api-4.9.1-c92e0cf.aar`, resolution `streams/mew/MewCloudStreamFetchSupport.kt`, mission board `docs/cloudstream/STATUS.md`.
- Stremio add-ons: `addons/*` (manifest parser, HTTP client).
- JS plugins / scrapers: `plugins/*`, sandbox runtime `composeApp/src/fullCommonMain/.../plugins/runtime/` (QuickJS, fetch/url/crypto/dom/wasm bridges, 15 s scrape deadline, 60 s hard cap).
- Debrid: `debrid/*`. Usenet: `usenet/*`.
- Downloads: `downloads/*` (36 files). Live TV: `livetv/*`. Profiles: `profiles/*`. Tours: `tutorial/mew/`.

## Matching-safety hardening (re-checked, present)

Exact normalized title + year, no prefix matching (`CloudStreamSearchRouteIndex.find`); verified-year provider-ranked fallback with minimum token similarity, never for series (`matchesCloudStreamRequest`); opened-provider pinning (`ca9797bd4`); provider route in cache key (`4cdba3c99`, `CloudStreamSearchRequest.routeIdentity`); exact in-episode fallback (`18b8dec64`); direct-route mismatch logging (`16c3407b1`). These had no CI coverage until PR #78.

## Conflict matrix (initial, code-read only)

| Area | Observation | Class |
|---|---|---|
| Provider identity | CS groups keyed `cloudstream:<sha256(providerId)[:16]>`; Stremio by add-on id; no cross-system equivalence | acceptable for now |
| Cache keys | CS search cache includes route identity; profile-scoped (F6 of CS mission) | acceptable |
| Timeouts | Plugins 15 s / 60 s; CS chain 300 s, outer 360 s; auto-play CS floor 10 s | acceptable, documented |
| Wrong-title candidates | Guarded as above; now under test | acceptable |
| Plugin network boundary | See F4-F6 | security risk |

Not yet audited in depth: duplicate stream rows across add-on + CS + plugin for the same file, debrid key reuse across systems, profile-specific source sets.
