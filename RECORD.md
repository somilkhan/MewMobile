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
