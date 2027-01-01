# CloudStream repair: working record

Dev branch: `cs3` (since 2026-12-31; created at 063c33023, contains all of `integrate/cloudstream-repair`). Draft PR #101 cs3 → enhanced supersedes the closed #100. Agent branches: `integrate/cloudstream-hub` (UI), `integrate/cloudstream-arch` (architecture).

## Fixes on integrate/cloudstream-repair (newest first)
- ef3b7140e: rename the bracketed release-year helper (JVM clash).
- 7f6d55885: cached-link reuse kept no stream subtitles; `CachedStreamLink.externalSubtitles` added.
- eb25d5f0d: release-style provider titles ("Download X (Season 1-5) Dual Audio [...] 480p") matched by base title; bracketed year used as movie year evidence. Device: MoviesDrive Breaking Bad S2E2 rejected with titleMatch=false.
- 95b5f7eb9: movie details route (page URL) no longer passed verbatim to loadLinks; resolved via load() -> dataUrl, like upstream. Device: Bollyflix threw JsonParseException on the page URL.
- b36725870: cs-match-rejected diagnostic.
- 4d7ff7f3a: canonicalize extension link/subtitle URLs (mpv "bad/illegal format").
- 75e7c63f5, f08adafb4: NiceHttp runtime clients, strict matching, dub/sub, session poisoning, player fixes.

## Classified provider-side failures
- Bollyflix 0 links: GDFlix (new12.gdflix.io) returns HTTP 403 to the CI/datacenter network; the same page serves DIRECT SERVER/FAST CLOUD links from another network. Not an integration bug.
- workers.dev (HubCloud) intermittent 403 regardless of UA.
- TopMovies dead domain; CineStream primesrc.me Cloudflare 403.

## Verified on emulator (API 34)
See the final report; summary: repo add/install, multi-provider search, MoviesDrive Inception ExoPlayer playback + seek + OpenSubtitles, mpv playback, CineStream Breaking Bad S2E2/S2E3, cancel/reopen, back navigation, continue watching.

## 2026-12-30 08:30 IST — device verification of run 52659625290 / 52663796546
- 52659625290 (ef3b7140e): MoviesDrive Inception now goes load() -> loadLinks (6 links); chosen workers.dev host 403 (provider-side). MoviesDrive Breaking Bad S2E2 matched (62 eps, 3 links) -> release-title fix VERIFIED. S2E2 played via CineStream HLS, resumed at 39:20.
- New bug: Bollyflix season-split pages ranked by name length within 3-candidate limit -> S01/S03/S04 tried, S2 never reached ("episode not found"). Fix ee6ddaf25 (cloudStreamReleaseSeasons + season rank) + tests.
- Merged integrate/cloudstream-arch (081d2bcae, clean). CI 52663796546 green, installed.
- S2E3: Bollyflix now loads S02 page (13 eps) first, finds episode, loadLinks=0 (gdflix 403, provider/network). MoviesDrive 3 links. Playback READY via CineStream HLS after CineTmdb 120s timeout — by design (opened provider preferred).
- User phone report forwarded to hub agent: full-screen dim behind snackbars, integrity "failed" vs "SHA-256 verified" contradiction, Retry no-op, Reinstall missing, NSFW filter request.
- 17a76ce69: provider order by DeviceLanguagePreferences (was hardcoded "tr" first) + test. KickTR adapter is real (KickTrCloudStreamProvider) -> left as is.
- Profile isolation VERIFIED on device: new profile "Kid" -> 0 repos/0 extensions, "No content sources"; switching back to Tester keeps CS home + Continue Watching.

## 2026-12-31 03:30 IST — recovered state, branch layout, device E2E (APK run 52837193240 = cs3 063c33023)

### Branch layout (per owner's branch rules)
- `enhanced`: protected stable, b1434f66e. Never pushed to directly.
- `cs3`: all CloudStream fixes. Workflow dispatch builds it (`gh workflow run mew-cloudstream-build.yml --ref cs3`). Draft PR #101.
- `feature/mew-enhance`: Mew Studio design integration. Base: origin/enhanced plus 53ef2e3e2 (string placeholder fix). Agent branches: `feature/mew-enhance-{foundation,home,details}`. Design docs: docs/designs/mew-studio/. Integrated only after independent QA.
- `integrate/cloudstream-repair`: superseded by cs3 and fully contained in it. Kept for reference (PR #100 closed).
- `upstream/sync-20261230` (18 upstream fix picks) and `upstream/sync-20261230-812ba940f` (includes #554, iOS launch animation): NOT in enhanced or cs3. This is pending upstream work, so keep it.
- Harness: `ci/remote-emulator` (workflow), `ci/emu-cmd3` / `ci/emu-out3` (live command/output). Deleted superseded `ci/emu-cmd2` (tip 64cd4d30e) and `ci/emu-out2` (tip 336d07acf). They held harness logs only and nothing referenced them.

### Fixes
- 063c33023 (cs3): Home hero for CloudStream sources loads details (backdrop, logo, genres, year, seasons, IMDb) instead of the upscaled poster. VERIFIED on device with CineStream as Home source (The Expanse, Dark Matter, Iron Man). Items without loaded details still show the poster briefly.
- 53ef2e3e2 (feature/mew-enhance, cherry-picked from cs3 work): Compose MP only substitutes positional `%1$d`. 79 non-positional placeholders across 30 locales showed raw "%d new" / "%d titles". Regression test: StringResourcePlaceholderTest.

### Device E2E (emulator API 34, remote harness)
VERIFIED: Megix repo add; install and enable of 5 extensions; multi-provider search (Inception); CineStream Inception playback (WebViewResolver HLS, 2:28:04); +10s seek; add-on subtitle selection and rendering (OpenSubtitles VTT, 1739 cues); back → in-app mini-player keeps playing → restore; Continue Watching entry ("2h 18m left") resumes at 09:27; Breaking Bad series details, Season 2 (13 eps) and S2E2 playback (correct S02E02 links from BollyFlix 8 and MoviesDrive 3).
Inconclusive: seekbar tap-to-seek.

### Open defects (assigned to cs3 engineer)
1. Auto-play holds "Finding stream source" until the preferred provider's 120s loadLinks timeout, although it already has links. Example: CineStream links=21 at timeout; others ready at +35s. Root cause: the Android runtime `loadLinks` returns a list only on completion/timeout, so partial callbacks never reach StreamsRepository. (The 2026-12-30 note calling this "by design" was only half right: preferring the opened provider is by design, withholding its collected links is not.)
2. Home source "All extensions" → "No Home content available".
3. Subtitle picker: 52 English entries all labelled "English / English".
4. Player shows "Ends at 12:12 AM" (clock card) and "Ends at 00:12" (seekbar) at the same time.
5. CloudStream posterHeaders ignored (referer-protected art).
6. Search sections reorder while results stream in (mis-taps). Fixed on feature/mew-enhance-details 0a1a3b438 (SR-00, default ON) plus a test; needs porting or merging.
7. CloudStreamMatchTest.doesNotSelectPrefixOnlyMovieForShortTitle fails on `enhanced` (fixed on cs3). Design branches fail CI on it until cs3 merges.

### Next agent checklist
- Verify the cs3 engineer's APK on device: items 1–4 above, then re-run the E2E list.
- Then merge cs3 into feature/mew-enhance (no force-push) and confirm CI is green.

## 2026-12-31 cs3 QA pass (cs_qa_engineer). APKs 52867917704 (0f3d6e930) then 52883417501 (075eb7ca6). Emulator API 34, harness runs 52841591357 / 52885374785 / current
Screenshots: ci/emu-out3 `cs3v/` (075eb7ca6) and earlier `res`-era commits for 0f3d6e930.

### Integration bugs found and fixed on cs3
1. Failover spent all 5 attempts on one dead provider ("same provider first"). Fixed in b22146cbd: rotate after 2 failures per provider (`MEW_SOURCE_FAILOVER_SAME_PROVIDER_LIMIT`). Test: `MewSourceFailoverTest.providerThatKeepsFailingIsRotatedOut`. VERIFIED on device, 075eb7ca6: a Bollyflix Interstellar start went Bollyflix 1/5, 2/5 → CineStream 3/5 → MoviesDrive 4/5 → CineStream 5/5. A MoviesDrive start went MoviesDrive ×2 → CineStream → Bollyflix → CineStream.
2. After a source switch, the player first re-prepared the previous (failed) URL with the new MIME type and headers. Fixed in b22146cbd (playReplacementSource, test `PlayerSourceFallbackTest.replacementBeforePlaybackStartedKeepsTheResumePosition`) and in 075eb7ca6 (switchToSource, switchToEpisodeStream). VERIFIED on device: every `prepare begin` after a switch has a new host (logcat NuvioPlayerDiag, 3 failover runs).

### Device results on 075eb7ca6
- (a) Pre-first-frame failover ending in playback is VERIFIED. VegaMovies "Hello Kadhal" started on a MoviesDrive link (max.indexserver.shop, HTTP 4xx), then "trying MoviesDrive (2/5)" moved to cloud-dl workers.dev: firstFrame after 8.0 s, READY, duration 7293 s, position advancing 4→69 s.
- Bollyflix and MoviesDrive Interstellar: every link returned HTTP 4xx/5xx (GDFlix/Hub-Cloud workers.dev, linkmove.spacemb.site). This is provider-side. After the 5-attempt budget, the app falls back to mpv and then shows the error screen. Screenshot: cs3v/bf_21.
- (c) The error screen shows the Go back and Sources buttons. Sources opens the panel with the Bollyflix, CineStream and MoviesDrive tabs (cs3v/sources_panel). VERIFIED on both APKs.
- (d) Playback with frames advancing plus a seek:
  - CineStream Interstellar and Breaking Bad S2E2: 280→343 s (0f3d6e930).
  - MoviesDrive "Avengers: Doomsday" (r2.dev): 75→84 s, then a seek to 157 s, then 170 s (cs3v/Bollyflix_play, cs3v/Bollyflix_seek).
  - MoviesDrive "Hello Kadhal" (workers.dev, above).
  - Bollyflix, Moviesmod and VegaMovies produced no playable link of their own from the CI network: Bollyflix returns HTTP 500 on all links, Moviesmod search timed out after 30 s / 0 links, and VegaMovies' own loadLinks returned 0 (its titles play through MoviesDrive). So two distinct providers are verified for playback. A third is blocked provider-side.
- (b) Subtitle labels read "CineStream / English / OpenSubtitles · VTT · n". VERIFIED on 0f3d6e930.
- (e) Series flow is VERIFIED: details → seasons → S2 "13 of 13" → Grilled plays → the Next Episode card opens S2E3 streams.
- (f) posterHeaders: not observed. Bollyflix, VegaMovies and Moviesmod catalog posters all load without headers (cs3v/discover).
- Observation (open, low): the user-configurable "Time for a source to start" (15 s by default) can cut a working HLS source. CineStream img1.hscow.com had reported tracks at +12 s but was failed over at +14 s on the slow emulator. Not changed; it is the user's setting.
- Environment: ANRs during playback come from emulator swiftshader (RenderThread in qemu_pipe_read), not from the app.

### Architecture review (docs/architecture/cloudstream.md, d148ce7d0)
- Fixed: #1 profile hooks, #3 lock nesting, #4 delisted plugins and version -1, #6 detail-page routing (96ac8486b).
- Partly fixed: #2 registry still process-global on profile switch, #5 remaining low items.

### QA E2E: Studio v2 integration (integrate/mew-studio-v2), 2026-12-31
APKs tested: 52923845512 (54e83683c), 52940491473 (60edc31), 52946945382 (f7bc45c). Evidence is on branch ci/emu-out3 under studio_v2_e2e/.

| Check | Result | Evidence |
|---|---|---|
| a) A single Mew Studio entry in Settings | PASS | 03_profile_bottom, 10_hub, 11_hub_scrolled, 12_hub_bottom |
| b) Live previews stable (bursts, scroll, landscape) | PASS | 24_Navigation_b1..6, 31_Hero_banner_b1..8, 32_Details_page_q_*, 31_*_land, 22_*_land |
| b) Orb nav showed a blank circle on Profile | FIXED 60edc31 | 31_Hero_banner_top |
| b) Literal `\'` in two Studio strings | FIXED 60edc31 | 22_Details_page_scroll1 |
| c) Hero picker offers Off / Default / Mew styles; a Mew style works with the upstream hero off | PASS | 40_home_upstreamHeroOff_classic, 42_heropage_picked_cinematic, 43_home_cinematic_via_ui_upstreamOff |
| d) Hero, cards, nav and details look distinct on real screens | PASS (Mosaic not captured: the swiftshader emulator crashes) | 43, 44_home_hero_*, 60_home_cards_*, 61_home_nav_*, 50_details_* |
| e) Presets apply and persist across a restart; reset restores the look | PASS | 70_*Glass, 76_home_Premiere, 77_home_Premiere_after_restart, 76_home_Midnight, 78_reset_dialog, 78_after_reset, 79_home_after_reset_restart |
| e) Default look unchanged from enhanced | FAIL, then FIXED f7bc45c | before: 87_ENH_run1/2 (logo, chips, CTA) vs 87_STU_run1 (bare artwork). After: 88_FIX_run1/2 |
| f) Search → details → play (CineStream) | PASS for the app; provider-side failure | 90_search, 91_details_CineStream, 97_details_opp, 97_play_a, 98_bb_seek |

- Default-look bug: the perf refactor added `heroPageLayerZIndex` (zIndex ≈ 1) to the artwork layers. The layers were siblings of the gradient overlays and the title/CTA column, so the artwork covered them. The fix wraps the layers in their own Box (MewHomeHeroSection.kt:527-573, +3 lines).
- f) Provider-side failures:
  - All Interstellar links returned HTTP 500 (workers.dev/gdflix).
  - MewSourceFailover went through 5/5 sources and then showed the error with Sources (93_player_c, 94_sources).
  - CineStream Oppenheimer and Breaking Bad resolved to a 22 s "Installation Failed" promo video. That video played 0→22 s and the seek worked, so the player is fine, but the provider gave no real movie stream.
- UX notes (open, low):
  - Gallery and FixedBackdrop details look close to Default when static.
  - The Magazine backdrop band ends behind the Play button.
  - The Hub "Details page" summary stays "Classic detail header" after a preset.
  - The "Home source" chip overlays content (pre-existing).

### QA smoke: PR #102 upstream/sync-20261231 (2ead52202), APK run 52927956327, 2026-12-31
The APK was installed over existing enhanced data (52883417501 plus the restored backup). Evidence is on branch ci/emu-out3 under upstream_102/.

| Check | Result | Evidence |
|---|---|---|
| Launch over existing data, no crash | PASS (FATAL count 0, same pid) | 01_home, u1/u5 logs |
| Home with hero, Continue Watching and the new SportsHub tab | PASS | 01_home |
| Search "Oppenheimer" across providers | PASS | 02_search |
| Details (CineStream, Bollyflix) | PASS | 03_details, 06_details_avengers |
| Playback with frames advancing (MoviesDrive pixeldrain 1080p) | PASS: 28→40→62→105→143 s | 07_play_avg_a |
| Seek (scrub to 20 %) | PASS: 333→64 s, frame changed | 08_seek_back |
| Source failover | PASS: Bollyflix HTTP 500 → MewSourceFailover "trying MoviesDrive (4/5)" → plays; CineStream 1→3/5 | u3 log, 04_play_a |
| Settings (Profile hub, Playback) | PASS | 09_profile, 12_settings_playback |
| Trakt screen opens | PASS ("Missing TRAKT_CLIENT_ID" is a CI build config) | 10_tracking, 11_trakt |

- Provider-side: CineStream Oppenheimer resolves to a 22 s MovieBox promo clip (04_play_a). This is not an app bug.
- Observation (low): the mini player overlaps the page header on Tracking and Playback (11_trakt, 12_settings_playback).

## Job 3 — Studio v2 + 1.1.0 (integrate/mew-studio-v2 f4f6f13c2, APK 52951807844; fix APK 52963210651) — QA
Evidence: ci/emu-out3 `job3_1.1.0/`. Installed over existing data (versionName 1.2.0).
| Check | Result | Evidence |
|---|---|---|
| Home Default hero (logo, chips, CTA, dots) | PASS | 01_home_default.png |
| Studio hub + presets | PASS | 02_hub.png |
| Heroes PosterCard / Carousel3D / Cinematic | PASS | 03_home_hero_*.png |
| Details PosterSplit | PASS | 04_details_PosterSplit.png |
| Premiere preset, persists after restart | PASS | 05_*, 06_home_Premiere_after_restart.png |
| Reset dialog → Default after restart | PASS | 07_reset_dialog.png, 08_home_after_reset_restart.png |
| Mosaic crash triage | emulator GPU/qemu death, not app (no crash/ANR, stable 90 s) | studio_v2_e2e/mosaic/ |
| Failover on dead links (Avengers Doomsday) | FAIL→fixed: infinite loop (refresh-expired-link swapped r2→pixeldrain, Mew chain reset each time). Fix 92d2663bb (PlayerScreenRuntimeSourceFallback.kt:33-35). After fix: 2/5→5/5 then "Playback error" + Sources | 13_play_b.png (loop), 15_fix2_play_100s.png |
| Play (Oppenheimer CineStream, failover 3/5 → aoneroom mp4) | PASS 8→20 s | 16_play_ok.png |
| Seek | NOT RE-VERIFIED in Job 3 (22 s promo clip ends before controls dump; harness flake). Job 2 seek PASS | 17_seek_*.png |
| FATAL EXCEPTION | 0 | logs |
Provider-side: MovieBlast mbfiles 500, MoviesDrive r2 401/500, pixeldrain 403/500, CineStream promo clip only.

## Lead takeover #5 — 2027-01-01 (premium design direction)
- PR #103 `integrate/mew-studio-v2` fast-forwarded to ebf4775ed (polish: mini player header overlap, no mini player for failed/sourceless sessions, hero indicator/CTA overlap, Spotlight tablet band, metadata preview parity). QA polish3 evidence: ci/emu-out3 qa_20270101/polish3/ (03_error → 04_after_back: no black mini card; 21–24 Home vs Studio preview chip parity; 26 default unchanged). FATAL=0.
- PR #104 `upstream/sync-20270101` QA t4 (qa_20270101/pr104/): streams list, filters sheet, Smart Streams efficiency/max ranking, play best, CS autoplay, seek drag 0→14 s with thumbnail preview (MovieBox promo clip, provider-side), My teams, home. FATAL=0. Merge-ready after #103.
- `validate_pr_body` = upstream PR-template policy; fails on all Mew PRs; not a code signal.
- Design diagnosis (owner dissatisfied with Studio design quality): Default Nuvio hero = benchmark (logo art, long scrim, small chips, single CTA). Mew heroes render raw CloudStream release names, ignore logo art, boxed cards, hard bands. "Home source" chip overlaps content.
- Active: /root/design_engineer on `design/premium-heroes` (draft PR → integrate/mew-studio-v2): title cleaner, shared hero content, curated ≤4 Mew heroes with value migration, Home-source chip fix, motion, Studio compare-with-Default. Independent design review on real APK screenshots before acceptance.
- Release order unchanged: #103 (+design PR if approved) → #104 → 1.3.0 release PR → owner approval → publish.
