# Changelog

## 1.3.0 - Unreleased

Mew Studio v2, a repaired CloudStream pipeline with automatic source failover, opt-in add-on metadata for CloudStream titles, and upstream NuvioMobile Enhanced 1.1.0 plus the fixes after it (synced to cb565881e). 1.2.0 was never published, so this release also includes everything in 1.2.0 below.

### Added

- Mew Studio, a single settings page for Mew's look. You can pick the Home hero (Off, Default, or the Mew styles Cinematic, Poster card, 3D carousel, Spotlight, Billboard, Banner strip, Filmstrip and Mosaic) and set poster cards, the floating navigation pill, details layouts, rows, metadata, motion, typography and effects. It has presets and saved looks, and each page has a live preview and its own reset. The default look is unchanged.
- Use add-on metadata for CloudStream titles (Settings > Content & Discovery > CloudStream / CS3, off by default, remembered after restart). When on, CloudStream details show the title, logo, description, genres and rating from your meta add-ons or TMDB with a "Metadata: <source>" line, and Home hero items use the add-on title and logo. Playback, the provider, the episode list and Continue Watching still come from CloudStream; episode titles are taken from the add-on only where season and episode numbers match.
- Automatic source failover: when a link fails before the first frame, Mew tries the next source (up to 5) and then shows a Playback error screen with a Sources button instead of looping.
- Smart Streams ranks by compression quality with Efficiency, Balanced and Maximum quality profiles (upstream).
- A person page lists credits by role; a My teams row for followed sports teams; Anime4K modes (upstream).

### Changed

- Mew Enhance and Mew Hub are merged into the single Mew Studio entry.
- "Play best" follows the stream list order and stays on the opened CloudStream provider.

### Fixed

- CloudStream: strict title/season matching, details resolved before links, links published as they arrive, an All extensions Home source, readable subtitle labels ("OpenSubtitles · VTT · n"), no duplicate end time, sharp hero backdrops for CloudStream sources.
- Source failover no longer bounces between two dead links when a link is refreshed.
- The mini player returns to its bottom dock after landscape full screen instead of covering the page header.
- Spotlight hero buttons no longer overlap the title and overview on small screens.
- AV1 files tagged as Dolby Vision profile 8 play on ExoPlayer; fonts with unreadable file names import; ESPN scores load; seek-bar thumbnails are hidden on live games (upstream).

### Premium Studio looks

- Home heroes: Cinematic, Filmstrip, Default hero with a seasons row, and Magazine on tablets; hero motion follows Reduce motion.
- Poster cards: Meta line, Backdrop title, Art only (replaces Caption overlay), Centre peek and Expand on tap; Top 10 rows show rank numerals.
- Rows and chrome: refreshed row headers, category chips that hide on scroll, and split labels in Search.
- Details: CloudStream Classic, Poster split and hero editorial layouts on tablets and small screens; the picked layout is remembered.
- Large text: Studio pages scale to 130% font size, with the largest sizes clamped so controls stay usable.

### Known issues

- Some CloudStream providers fail on their own hosts (HTTP 401/403/500 from workers.dev, pixeldrain, MoviesBlast). Mew can't fix these and moves to the next source.
- Some CloudStream details pages can take over a minute to load on slow providers.
- The add-on metadata setting applies from the next Home refresh or details load, and it is global rather than per profile.
- The Home hero can show the raw CloudStream name for a while after a cold start before the add-on title replaces it (about 1.5 minutes on the test emulator).
- On small screens at 130% font size the floating navigation pill truncates its labels.
- The Default hero can show raw CloudStream release names (present since 1.2.0), its year/date line can be inconsistent, and status and language are not shown.
- Home has no status-bar scrim; the Cinematic hero can show a faint ghost of the painted title; on small screens the floating chip can cover the hero page dots.
- The first CloudStream details load for a title shows a loading spinner until the provider answers.
- Showcase layouts on tablets can truncate long titles (inherited from upstream).
- iOS-only code paths are not compiled or tested by the Android CI for this release.

### Release

- Mew 1.3.0 (169).

## 1.2.0 - 2026-12-23

Brings in 349 upstream commits (NuvioMobile Enhanced 1.1.0-beta.10 era) plus a hardening pass across CloudStream, security, settings and downloads.

### Added

- CloudStream runtime updated to upstream 4.9.1, so extensions built against current CloudStream APIs load.
- CloudStream auto-play: Play on a CloudStream title starts the best resolved stream and cancels the remaining providers.
- Library status lists, a Cloud library as posters, saved-library source switch, and status sync from watch activity (upstream).
- Seek-bar filmstrip, subtitle sync panel, remembered brightness and libass/RTL subtitle fixes (upstream).
- Rebuilt Trakt snapshot sync, full Simkl rewatch handling, MDBList v2 endpoints (upstream).
- Provider manifest logos, "Best match / Last used" stream labels, animated splash (upstream).
- A redesigned Mew Enhanced hub: three named groups, live state summaries, "New" pills, a real deep-link fallback notice, and Help & community in one place.
- ONNX-based speech models, iOS GitHub updater and other upstream improvements.

### Changed

- Settings that upstream already owns now live only there: Live TV tab, downloads (Wi-Fi/mobile data, folder), hero trailer, ratings, episode card style, player clock and parental guide. No duplicate toggles remain in Mew pages.

### Fixed

- CloudStream extensions load in release builds: the Kotlin, coroutines and AndroidX class names Dynamic extensions resolve are kept from R8.
- CloudStream providers whose link loader expects the loaded payload (e.g. BollyFlix) receive it instead of the bare page URL.
- CloudStream speed against the official app: a direct route resolves only its provider, the year variant is searched only when needed, permanently broken plugins no longer consume fan-out slots, and the remaining providers stop loading once playback starts.
- CloudStream downloads: HLS/DASH playlists are no longer offered as fake file downloads, the whole chain shares one deadline, finished providers are kept on timeout, the CS link's container name is kept, SAF/exported downloads can read their subtitles, subtitle manifests no longer claim false completion, and cancel deletes the real sidecar path instead of pausing.
- Security: offline profile PIN verification is throttled with constant-time comparison, the stored account session is encrypted with the platform keystore/keychain, and a downloaded update APK is verified (checksum, signer, version) before install.
- Live TV guides are no longer silently truncated at 16 MB and can no longer OOM the app; oversized guides become a guide error.
- A settings change made during an in-flight sync is pushed afterwards instead of being dropped.
- Download progress no longer floods the main thread (coalesced to 250 ms / 1%).
- Mew branding: app label, wordmark on startup, About footer upstream attribution, AltStore feeds, issue templates and docs all point at Mew and the Mew repository.

### Known issues

- Some CloudStream providers still yield no links because their own extractor chain fails (e.g. BollyFlix), or return no results; this is provider-side and tracked.
- Providers from the BigBullApp repository may need a reinstall after a package integrity mismatch.
- The iOS session storage and some iOS-only paths are not compiled by the Android CI.

### Release

- Mew 1.2.0 (168).

## 1.1.1 - 2026-12-20

### Fixed

- Sign-in works again: the Nuvio account backend URL and its public key are now built-in defaults, so a build without backend configuration no longer tries to reach localhost and reports a connection error instead of a real server response.

## 1.1.0 - 2026-12-20

Built on luqmanfadlli's NuvioMobile Enhanced 1.1.0-beta.7, with the full CloudStream (CS3) extension integration merged in.

### Added

- CloudStream extensions end to end: install repositories, manage providers, search and open details, load sources and play, all in MewMobile's own pages with honest loading, empty and error states.
- A CloudStream provider picker on Home, grouped by repository, with search, provider status labels and a clear selected-extension state.
- Two guided first-time tours — one for the app in general and one for CloudStream — that can be skipped, are remembered per profile, and can be replayed from Mew settings.
- Stream search that finds CloudStream streams, reports its scope honestly, and keeps provider attribution on rows.
- The Mew Hero settings page is back: banner style, artwork source, poster-art and streaming-showcase designs, motion and trailer previews, with a live preview.
- Live TV toggle in the Mew App settings, subtitle-sync, random-next-episode and memory-safe buffer rows in the Mew Player settings, and a show-download-button row in the Mew Details settings.

### Fixed

- CloudStream playback no longer depends on the Nuvio plugin switch, and provider failures report the real reason instead of a generic network error.
- CloudStream providers whose link loader expects the loaded payload (for example BollyFlix) now receive it instead of the bare page URL.
- Release builds keep the Kotlin, coroutines and AndroidX class names that CloudStream Dex extensions resolve, so extensions load instead of failing with "Failed resolution".
- Home offers a Manage extensions action when there are no content sources, a disabled addon no longer hides the CS3 picker, and the automatic extension update check now runs on Home entry.
- Provider detail no longer claims an extension is unavailable while the repository state is still restoring.
- The Mew wordmark now renders on startup for every icon variant and theme, and the About footer credits upstream Nuvio correctly.
- Mew settings drill-in pages no longer re-show the tab bar, and search rows no longer point at removed pages or controls. Settings search now also finds the restored player rows.
- AltStore feeds and repository docs point at the Mew repository instead of the upstream Nuvio projects.

### Known issues

- Some CloudStream providers still fail inside their own extractor chain or return no results; this is provider-side and tracked separately.
- Providers from the BigBullApp repository may need a reinstall after a package integrity mismatch.

### Release

- Mew 1.1.0 (166).

## 0.6.0-beta.1 - 2026-11-27

First beta built on luqmanfadlli's NuvioMobile Enhanced 1.1.0-beta.3. It is published as a pre-release and only reaches people on the Beta update channel.

### Added

- A Beta update channel. Switch between Stable and Beta in Settings, under About.
- A Mew settings hub that groups home, hero banner, details page, player, download and diagnostics options, with backup and restore of all Mew settings to a file.
- Live TV from luqman's module: several playlists at once, Xtream and Stalker portals, XMLTV guides (including gzip), and Guide, Sports and On Demand tabs.
- Jellyfin and Emby media servers.
- Episode ratings on details pages, chapter titles in the player and optional chapter skip.
- Season batch downloads from the details hero, a Wi-Fi only option and a redesigned downloads screen with a pausable queue.
- A new launcher icon and splash with the Mew ghost, and a smoother hand-off from splash to the first screen.
- Alternate app icons (Arctic Blue, Emerald, Rose Gold, Copper, Graphite) rebuilt from the Mew ghost on Android and iOS.

### Improved

- Settings now use luqman's layout, with Mew's own sections kept.
- The player picks up luqman's fixes for HLS start-up, stall recovery, buffering, Matroska chapters and OpenSubtitles hashing.
- AutoSync uses luqman's newer subtitle sync engine.
- Mixed right-to-left and left-to-right text now lays out correctly.
- DNS is now one setting, in Settings under Advanced. It covers every Mew connection, including the player, addons, CloudStream plugins, trailers and sync. A provider picked on either of the old DNS rows is kept, and Mew settings no longer has its own DNS row.

### Fixed

- TorBox cache checks now match alternative hashes.
- Home keeps your catalog choices when sync runs early after launch.
- Episode cards fall back to other artwork when an image fails to load.
- Subtitle outline width stays inside its allowed range.
- Plugins that ask for an unsupported crypto algorithm are rejected instead of failing silently.
- Episode release notifications show the Mew ghost and your chosen app icon instead of old Nuvio artwork.
- If you used an old Nuvio Enhanced icon, it now falls back to the Mew icon instead of a Nuvio one.

### Known issues

- Cast photos need TMDB metadata turned on with your own TMDB key (Settings, TMDB). Without it, Cinemeta only provides names, so cast shows initials.
- Some internal identifiers still use Nuvio names.

### Release

- Mew 0.6.0-beta.1 (122).
- Existing 0.5.1 installs only check Stable, so they will not be offered this beta. Install the APK by hand to try it, then updates arrive in the app.

## 0.5.1 - 2026-11-16

### Added

- Added automatic subtitle synchronization for embedded and sidecar subtitles, with improved subtitle timeline alignment.
- Restored the Watch Party action in the player and the in-player playback-engine switch.
- Added an optional Liquid Glass player layout while preserving Mew's existing player experience.

### Improved

- Improved Android playback stability, seeking, playback-state restoration, and player rotation handling.
- Improved subtitle selection, rendering, and compatibility across playback engines.
- Improved CloudStream add-on catalog handling, including multi-section provider results and Home catalog behavior.
- Improved plugin runtime compatibility with safer JavaScript execution, timers, settings bridges, and binary HTTP responses.
- Improved Trakt anime episode matching, including season-zero specials.

### Fixed

- Fixed playback regressions involving stale seek state, subtitle handling, surface recreation, and video rendering.
- Fixed CloudStream catalog/section mapping and plugin scraper timeout handling.

### Release

- Mew 0.5.1 (120), based on the integrated Nuvio 0.4.11 codebase.
- Existing Mew player UI remains the default; no broad player redesign is included.

## 0.5.0 - 2026-09-30

### Added

- Added native CloudStream repository and provider integration through the existing CloudStream runtime.
- Added dynamic external repository registration without a built-in provider catalog.
- Added Mew-facing Content & Discovery onboarding while keeping TMDB metadata enrichment optional.

### Improved

- Reworked the product-facing identity around Mew while preserving required Nuvio compatibility identifiers and deep links.
- Improved stream request lifecycle handling, cancellation, caching, and playback identity protection.
- Improved repository/plugin lifecycle handling and large CloudStream scraper memory behavior.
- Improved release signing and update compatibility safeguards.

### Fixed

- Fixed stale stream and metadata results crossing title, episode, or profile boundaries.
- Hardened playback state restoration and watch-progress identity handling.
- Removed remaining user-facing legacy Discord, Ko-fi, and Nuvio Enhanced branding from the current product surface.
- Hardened Android release configuration against accidental debug-certificate signing.

### Release

- Mew 0.5.0 (119), focused on native CloudStream compatibility, productization, stability, and release readiness.

All notable Mew changes are recorded here. GitHub release notes use the same
user-facing summary so the in-app updater can display it before download.

## 0.4.14 - 2026-09-06

### Added

- Added privacy-safe runtime diagnostics and persistent local crash reports with
  a dedicated copy action under Nuvio Enhanced system settings.
- Added optional cinematic detail headers, richer production and network
  information, regional streaming-provider availability, and expanded series
  statistics.
- Added custom profile backgrounds with resilient loading, theme-matched
  supporter presets, and refreshed profile and startup presentation.

### Improved

- Metadata requests now share cached work, avoid duplicate loading, and enforce
  bounded initial loading while optional enrichment continues into the cache.
- Episode playback now reuses cached video identifiers, and stream requests
  handle cancellation, replacement, provider failures, and timeouts more safely.
- Plugin repositories now store scraper code separately, consolidate local
  persistence, and isolate refreshes between profiles for substantially lower
  memory usage with large repositories.
- Improved detail-page layouts, episode navigation, Home refresh behavior,
  keyboard focus, hero trailer playback, and release artwork fallbacks.
- Improved Simkl progress reconciliation, transient scrobble retries, watched
  episode transitions, and protection against stale provider snapshots.

### Fixed

- Fixed metadata text and artwork changing repeatedly while a detail page was
  loading or after late enrichment completed.
- Fixed stream screens becoming stuck in loading states or showing results from
  an older title, episode, or profile.
- Fixed out-of-memory failures when loading and persisting large plugin scraper
  repositories.
- Fixed supporter theme backgrounds not following the selected theme. Explicit
  custom background images remain unchanged when switching themes.
- Fixed stale remote profile data replacing valid local backgrounds and improved
  custom-background recovery after returning to the foreground.
- Hardened Android and iOS crash reporting so diagnostics cannot replace the
  original failure or expose private identifiers, URLs, tokens, or email
  addresses.

Enhanced settings remain preserved when updating from an earlier release.

### Release

- This release is based on official NuvioMobile `0.4.11` and is versioned
  independently as Mew `0.4.14 (118)`.

## 0.4.13 - 2026-08-30

### Fixed

- Restored AniList and MyAnimeList client configuration in public Android builds.
- Added release validation for the AniList, MyAnimeList, Premiumize, and Simkl
  Client IDs so a build cannot be published with those integrations disabled.

Enhanced settings remain preserved when updating from an earlier release.

### Release

- This hotfix is based on official NuvioMobile `0.4.11` and is versioned
  independently as Nuvio Enhanced `0.4.13 (117)`.

## 0.4.12 - 2026-08-30

A special thank you for the most recent donation. Your support has helped greatly
in recognizing the value of my work and allows me to continue improving Nuvio
Enhanced. Thank you for believing in the project.

### Added

- Integrated selected improvements from the official NuvioMobile `0.4.11`
  release while preserving the Enhanced experience.
- Added faster and more reliable automatic EPG support for plain XML, GZIP, XZ,
  and ZIP TV guides, with safer matching and last-known-good caching.
- Added improved SRT, VTT, ASS, SSA, TTML, and DFXP subtitle support, including
  ExoPlayer sidecar switching without reloading playback.
- Added better forced subtitle and regional language selection for Portuguese,
  Brazilian Portuguese, European Spanish, and Latin American Spanish.
- Added AniList and MyAnimeList anime tracking, editing, and reconciliation.
- Added Nuvio Read, expandable biographies, episode ratings, landscape artwork,
  and refined season and episode presentation.
- Added per-profile Discover preferences and stronger profile data isolation.
- Added safer libmpv stream loading, track handling, request headers, external
  audio, protected subtitles, and surface lifecycle coordination.
- Added improved keyboard, DeX, TV, and external-display navigation.

### Fixed

- Fixed libmpv concurrency, release, snapshot, and lifecycle races.
- Fixed black-screen risks during rotation, Picture-in-Picture, and surface
  recreation.
- Fixed stale queued operations affecting newly selected streams.
- Fixed playback position or buffer loss when switching external subtitles.
- Fixed slow subtitle responses replacing the user's current selection.
- Fixed incorrect matching between European and Latin American Spanish.
- Fixed EPG matching for channel names containing HD, FHD, UHD, and 4K suffixes.
- Fixed M3U parsing with BOM, CRLF, mixed casing, and complex attributes.
- Fixed performance when processing large XMLTV guides and resilience when EPG
  servers are temporarily unavailable.
- Fixed foreground service, Picture-in-Picture, autoplay, search, profile, and
  several Android stability issues.

Enhanced settings remain preserved when updating from an earlier release.

### Credits

- SankyouGit, for introducing EPG support to Nuvio Enhanced.

### Release

- This release is based on official NuvioMobile `0.4.11` and is versioned
  independently as Nuvio Enhanced `0.4.12 (116)`.

## 0.4.11 - 2026-08-21

### Added

- Added new Enhanced visual themes: Gold, Jade, Rose Gold, Arctic Blue, and
  Graphite.
- Added Enhanced supporter badge visuals, themed wordmarks, visual accents, and
  offline profile background presets.
- Added Simkl fallback support for local and debug builds compiled without
  `SIMKL_CLIENT_ID`; release builds with the GitHub secret continue to work
  normally.
- Added improved download source search and batch download flow support.

### Improved

- Improved DeX, TV, and external display readability, scaling, and navigation
  behavior.
- Improved audio track selection and Android/libmpv audio labels with richer
  codec, language, channel, bitrate, and sample-rate details.
- Improved P2P tracker extraction from stream sources, resolved client sources,
  and magnet tracker parameters.
- Local P2P streams can now be auto-selected without being blocked by
  debrid/cache pending states.
- Stream autoplay now re-evaluates as new stream groups and results arrive.

### Credits

- Credits to EaZy for authorizing the implementation of his new visual changes
  in Nuvio Enhanced.

### Release

- This release is based on official NuvioMobile `0.4.7` and is versioned
  independently as Nuvio Enhanced `0.4.11 (115)`.

## 0.4.8 - 2026-08-13

### Added

- Added a configurable Android download folder using the system folder picker,
  so each profile can save completed downloads in any permitted location.
- Added a persistent Android download service that continues downloads while the
  app is backgrounded or the screen is locked.
- Added a monthly Trakt maintenance goal to the Supporters page and disconnected
  Trakt card, including the next monthly reset date.
- Added a clear notice that donation totals are shown before payment and bank
  fees, localized across the supported app languages.

### Improved

- Improved the Library Downloads tab with a high-contrast progress badge,
  clearer movie and series episode labels, and a full download action overlay.
- The download action overlay now closes when the background around its content
  is tapped.
- Next Up now starts resolving from local completed episodes immediately, without
  waiting for remote sync to finish.
- Custom Android subtitle fonts now use their embedded font family name, so they
  are applied correctly by libmpv.
- Android tablet navigation now adapts to the current orientation, using the
  floating top bar in wide landscape windows and bottom navigation in portrait.

### Fixed

- Fixed removal of files saved through Android's Storage Access Framework and
  automatically remove completed downloads that were deleted outside the app.
- Fixed completed episodes taking too long to appear as Next Up on Home.
- Fixed custom subtitle fonts importing successfully but not being applied during
  Android libmpv playback.
- Fixed Android tablet navigation remaining in its old position after rotation.
- Removed the obsolete Nuvio Enhanced feedback card from Settings.

### Release

- This release is based on official NuvioMobile `0.4.4` and is versioned
  independently as Nuvio Enhanced `0.4.8 (112)`.

## 0.4.7 - 2026-08-12

### Added

- Added the release calendar to the Saved Library with exact release dates.
- Added episode artwork to calendar entries, falling back to season or title
  artwork when an episode thumbnail is unavailable.
- Added episode titles and season/episode codes to calendar entries.
- Added a Downloads tab to the Library with active downloads, completed movies,
  completed shows, and local playback.
- Added Enhanced audio selector and Next Episode button settings.

### Improved

- Improved release calendar and release radar loading with concurrent metadata
  resolution and profile-scoped caching.
- Improved Library downloads presentation with progress, grouping, and direct
  playback for completed local files.
- Improved player subtitle, audio, and next-episode controls.

### Fixed

- Removed the post-login preparation gate so profiles open directly into the app.
- Removed the redundant “Manage your downloaded movies and episodes” card from
  the Saved Library view.
- Fixed calendar entries that previously showed only a date and parent title by
  preserving episode artwork and episode metadata.

### Release

- This release is based on official NuvioMobile `0.4.4` and is versioned
  independently as Nuvio Enhanced `0.4.7 (111)`.

## 0.4.6 - 2026-08-11

### Fixed

- Restored the Trakt sponsor card as the primary disconnected-state action when
  no Trakt API credentials are distributed with the release.
- Restored the Donate button, recent supporter avatars, donor count, and direct
  Supporters navigation in the tracking card.
- Removed Trakt API credentials from GitHub release configuration so public APKs
  do not ship with maintainer credentials.
- Updated the repository homepage and download links in English.

### Release

- This release is based on official NuvioMobile `0.4.4` and is versioned
  independently as Nuvio Enhanced `0.4.6 (110)`.

## 0.4.5 - 2026-08-11

### Added

- Added Ko-fi donations at `ko-fi.com/nuvioenhanced`, with recent public
  supporters, approved avatars, profiles, messages, and supporter totals in the
  existing Supporters page.
- Added recent supporter avatars and direct Supporters navigation to the Trakt
  card when sponsored Trakt access is unavailable.
- Added a Cloudflare Worker and D1 backend for verified Ko-fi webhooks, public
  donation data, contributor data, profile administration, and privacy removals.
- Added release-safe public defaults for the donation, contributor, and Ko-fi
  URLs without embedding verification or administration secrets in the app.

### Changed

- Integrated the official Nuvio `0.4.4` codebase while retaining Enhanced
  features and adopting the current Trakt and Simkl tracking architecture.
- Displayed the Enhanced release version separately from the official Nuvio base
  version in Settings: Nuvio Enhanced `0.4.5`, based on Nuvio `0.4.4`.
- Opened Supporters by default and loaded each community tab only when needed.
- Updated the Cloudflare deployment toolchain to a supported release with no
  known npm audit vulnerabilities.

### Fixed

- Fixed Supporters navigation from the Trakt card when using native phone
  settings navigation.
- Hid monthly donation progress when Ko-fi does not provide a real monthly goal,
  instead of presenting an artificial zero-percent target.
- Hardened the webhook with bounded streaming input, constant-time token checks,
  idempotent inserts, approved avatar hosts, and authenticated donation removal.
- Stored only public donation names, messages, dates, and approved profile data;
  email addresses, amounts, payment data, and raw webhook payloads are not stored.

### Upstream

- Includes NuvioMobile `0.4.4` through commit `f9ad843b`.

## 0.4.4 - 2026-08-11

### Changed

- Integrated NuvioMobile 0.4.4 while retaining the Enhanced settings, Live TV,
  release radar, library health, subtitle sync, player clock, and episode shuffle.
- Adopted the new provider-neutral tracking and library architecture, including
  Trakt and Simkl support.
- Updated the Android application structure, plugin runtime, media engine, and
  notification services to the latest upstream implementations.
- Restored the complete Tracking page with Trakt and Simkl, Downloads navigation,
  native settings transitions, source-aware Home behavior, and upstream animations.
- Restored the original app icon picker with all six icon colorways.

### Fixed

- Preserved immediate subtitle synchronization, custom subtitle fonts, volume
  boost, memory-safe buffering, exact seeking, and stable libmpv playback.
- Reloaded Enhanced and Live TV settings correctly when switching profiles.
- Restored Enhanced Live TV navigation and incoming playlist, stream, and magnet
  routing after the upstream navigation migration.
- Kept the Enhanced Android package, launcher, signing continuity, notification
  routing, iOS bundle identifiers, primary icon, and packaged Compose resources.
- Reconciled the Enhanced Home experience with the latest upstream caching and
  next-up behavior.
- Restored upstream PiP control handling, parental-guide behavior, autoplay
  fallback preference, transient Next Up retries, and Hebrew language selection.

### Upstream

- Includes NuvioMobile `0.4.4` through commit `f9ad843b`.

## 0.3.4 - 2026-07-27

### Changed

- Reorganized Enhanced settings into a compact, wrapping category selector.
- Added a dedicated New category for subtitle sync, player time, and episode shuffle.
- Removed decorative icons from the three new player settings.
- Added a translated setting to choose between the Enhanced and Nuvio subtitle
  selectors.
- Kept subtitle synchronization as a dedicated player action instead of showing
  it again inside the subtitle selector.
- Made the Nuvio Enhanced artwork the default application icon.
- Removed the alternate app icon picker and added a one-time migration back to
  the default icon to avoid launcher component conflicts.
- Made the update repository configurable for local builds and forks.
- Pointed release badges, in-app project links, and default update checks to
  `AKRusso/NuvioMobile-Enhanced`.
- Allowed release builds to read Trakt credentials from GitHub Actions secrets.

### Fixed

- New player settings are highlighted once per feature revision and stay dismissed
  after the user marks them as seen.
- Fork releases can be discovered by the existing in-app updater.
- Release builds no longer depend on Trakt credentials being stored only in
  `local.properties`.
- Release publishing now stops when an APK is not signed with the certificate
  used by existing Nuvio Enhanced installations.
- The player clock now respects the top safe area, leaves more room below header
  actions, and uses stronger contrast over video.
- Expanded navigation no longer resets to Adaptive when an older sync payload
  does not contain a navigation style.
- Selecting a subtitle line in Sync now applies it immediately at the captured
  playback position.
- The player clock now stays directly below the header actions without overlapping
  them on different screen sizes.
- Restored smooth hero artwork, metadata, and indicator transitions while swiping
  or auto-advancing.

### Upstream

- Includes NuvioMobile `cmp-rewrite` through commit `88d3cbdf`.
