# CloudStream repair: working record

Dev branch: `integrate/cloudstream-repair`. Agent branches: `integrate/cloudstream-hub` (UI), `integrate/cloudstream-arch` (architecture).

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
