# Mew 1.3.0 — draft CHANGELOG section (lead, 2027-01-01)

Goes into CHANGELOG.md on enhanced in the final release PR (with MARKETING_VERSION=1.3.0, CURRENT_PROJECT_VERSION=169).
1.2.0 was bumped on 2026-12-23 but never tagged or published, so 1.3.0 is the first public release after 1.1.1 and its notes cover both.
Only list items that were device-verified (see RECORD.md); keep "Known issues" honest.

## 1.3.0 - 2027-01-XX

Mew Studio v2, a repaired CloudStream pipeline with automatic source failover, and upstream NuvioMobile Enhanced 1.1.0 plus the fixes after it. Includes everything from the unpublished 1.2.0 below.

### Added

- Mew Studio: one place to customise Mew. Choose a Home hero (Off, Default, or the Mew styles Cinematic, Poster card, 3D carousel, Spotlight, Billboard, Banner strip, Filmstrip and Mosaic), poster cards, the floating navigation pill, details layouts, rows, metadata, motion, typography and effects. Live previews, presets, saved looks and per-page reset. The default look is unchanged.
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

### Known issues

- Some CloudStream providers fail on their own hosts (HTTP 401/403/500 from workers.dev, pixeldrain, MoviesBlast). Mew moves to the next source; these are provider-side.
