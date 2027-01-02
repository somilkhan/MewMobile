# Upstream sync merge: luqmanfadlli/NuvioMobile-Enhanced `enhanced` @ `cb565881e`

Branch: `upstream/sync-20270101` (from MewMobile `enhanced` @ `4d7aa5583`). Draft PR into `enhanced`.
Previous baseline: `0df8c3320` (1.1.0, 2026-12-31). Upstream tip merged: `cb565881e`
("Merge pull request #584 … av1-dolby-vision-label"). Real merge (`git merge --no-ff`), never rebase
([ADR 0002](../adr/0002-upstream-merge-not-rebase.md)). `docs/upstream/BASELINE` moved to `cb565881e`.

## Divergence at merge time

- Upstream: 16 commits (13 non-merge), 87 files.
- Whole merge: 5 conflicted paths, all understood (below). No upstream commit touches CloudStream
  paths, `.github/`, Gradle build files or ProGuard.

## Decisions

One row per commit in [decisions.tsv](../upstream/decisions.tsv): 9 adopted, 4 adapted, 0 skipped.

| Commit | Subject | Decision |
| --- | --- | --- |
| `038cd471b` | Live TV On Demand: one connection for seek preview | adopted |
| `4458572da` | SportsHub dates in the viewer's region order | adopted |
| `f0375756b` | Seek-bar thumbnails off live games, released after drag | adopted |
| `0eaf6d47e` | Anime4K modes (A/B/C/A+A/B+B/C+A), tiers, line sharpener | adopted |
| `ebc276725` | Anime4K 1440p upscale kept, only distinct modes | adopted |
| `2f40c0df5` | My teams row on Home | adapted (HomeScreen conflict) |
| `e42fbc912` | My teams cards show the dynamic background | adopted |
| `0f0c222d6` | Person credits by role | adopted |
| `f97ee7fda` | Smart Streams compression ranking + quality profiles | adapted (CS pin kept) |
| `cde103669` | Play best matches the list | adapted (CS pin re-applied) |
| `7a8bc3906` | ESPN score requests no longer refused | adapted (branding) |
| `1c0984f78` | Import fonts whose file name can't be read | adopted |
| `c68cb7e61` | AV1 tagged as Dolby Vision profile 8 on ExoPlayer | adopted |

## Conflict resolutions

| Path | Resolution |
| --- | --- |
| `streams/SmartStreamRanking.kt` | Upstream `compute()` (no `allState`; best = first playable of the filtered list by `bestMatchOrder`). This supersedes Mew's `86c6601ee` fix for the same bug. Mew's CloudStream pin (`preferredCloudStreamGroupAddonId` / `preferredCloudStreamProviderAddonId`) re-applied: the best pick prefers the opened provider among playable listed streams. `rankForAutoPlay` keeps Mew `preferredAddonIds` with upstream `runtimeSeconds`. |
| `streams/StreamsRepository.kt` | Both: Mew `preferredGroupWasLoading` + `preferredAddonIds`, upstream `smartRuntime`. |
| `streams/StreamsScreen.kt`, `StreamsTabletLayout.kt` | Mew `listUiState` (still used for the search-empty state), `allState` argument dropped, upstream `runtimeSeconds`. |
| `home/HomeScreen.kt` | Mew no-sources condition (CloudStream shelves and runnable providers count as a source) plus upstream `homeSportsSection` calls. Only the conflict hunk was touched; PR #103 (Studio v2) also edits this file, so it is re-resolved when `enhanced` is merged back. |

Post-merge fixes:

- `SmartStreamRankingScopeTest` (Mew) moved from `isEpisode` to `runtimeSeconds` (API change in `f97ee7fda`).
- `live_tv_sports_hub_refused` (en/in/id, `7a8bc3906`) said "Nuvio"; rebranded to Mew.

## Checks

- `mewSourceFailover` references (case-insensitive, excluding docs): 13 before, 13 after.
- `postmerge_check.py --against origin/enhanced`: OK, Mew hooks 117 → 117.
- `check_no_nuvio_branding.py`: OK. `check_repo_hygiene.py`: OK.
- CI: see the PR (run id quoted there).

## Mew issue #96

Upstream's quality profiles (Efficiency / Balanced / Maximum) only change how Smart Streams ranks
streams for Best match and Smart auto-play before playback. #96 asks for a CloudStream extension
ping/health indicator and an in-player quality choice that switches to another server with that
quality. Neither is covered, so #96 stays open; the profile is a building block for it.
