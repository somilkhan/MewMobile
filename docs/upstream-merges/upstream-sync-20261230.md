# Upstream sync 2026-12-30: selected bug fixes from luq `enhanced`

Branch: `upstream/sync-20261230` (base Mew `enhanced` @ `b1434f66e`). Not merged into `enhanced`;
a maintainer decides. Upstream: luqmanfadlli/NuvioMobile-Enhanced `enhanced` @ `5eae3f613`
(1.1.0-beta.13-1). Baseline (last full merge) stays `54630d1a7`: this is a cherry-pick slice,
not a merge, because the whole merge conflicts in 26 files.

Method: `git cherry-pick -x` of upstream commits that pick cleanly, are bug fixes with tests,
and do not touch protected (active CloudStream), Mew-custom or hybrid files
(`scripts/upstream/areas.json`). Each pick keeps upstream authorship and the
`(cherry picked from commit …)` line. Decisions for all 121 upstream commits since the
baseline are in `docs/upstream/decisions.tsv` (on `integrate/ai-engineering`).

## Taken (11)

| Upstream | Change |
| --- | --- |
| `2d2099de4` | fix(player): match numbered opening/ending chapters with song titles and longer end credits |
| `c9105d6ea` | fix(simkl): read the anime watched fallback only while Simkl is the watch source |
| `b6bd7bf02` | fix(player): show the next episode card after a short credits tail |
| `c20eed59b` | fix(trackers): send only missing episodes to Trakt and Simkl when marking several watched |
| `dc8cac12a` | fix(trakt): download only the watchlist or lists that changed |
| `2e5edd6e2` | fix(watch-progress): keep the credits marker when applying synced progress |
| `af92c7717` | fix(profiles): show the primary profile on new accounts |
| `286427288` | fix(addons): accept manifests with null or list behavior hints |
| `2856c7870` | Fix #3158: remove Debrid API keys at sign-out |
| `52a5d84c8` | fix(profiles): say why the PIN could not be checked in the profile switcher |
| `8a6bc0ed0` | fix(logs): hide keys inside addon links |

## Picked, then reverted (5) — now deferred

CI run [52662841950](https://github.com/somilkhan/MewMobile/actions/runs/52662841950) failed
their new tests on the Mew code base:

- `be2759667`, `5d745f6f3`, `2d17d3d66`, `525d390b6` (#3192/#3195/#3196/#3197, ASS subtitle
  rebuild and audio-track selection): new ExoPlayer surface tests fail with
  `UninitializedPropertyAccessException` (the test never receives a controller) on Mew's player.
  Needs adaptation against Mew's `PlayerEngine` wiring and a device check.
- `6c3f08969` (Trakt Retry-After on activity checks): `TraktApiSyncRemoteTest` expects a 900 s
  delay, but the shared `retryAfterDelayMillis` clamps to 30 s (identical upstream), so the
  upstream test does not hold as written. Needs an adapted fix.

## Known failure not caused by this branch

`CloudStreamMatchTest.doesNotSelectPrefixOnlyMovieForShortTitle` also fails on `enhanced`
itself (run [52638883597](https://github.com/somilkhan/MewMobile/actions/runs/52638883597),
head `b1434f66e`) and is fixed on `integrate/cloudstream-repair` (green run 52659625290 on
`ef3b7140e`). To show the picks are sound, `upstream/verify-20261230` merges this branch into
`integrate/cloudstream-repair` @ `ef3b7140e` and runs the same CI.

## Checks

- `python3 scripts/upstream/postmerge_check.py --against origin/enhanced`: OK (Mew hooks 91 → 91,
  branding OK, no conflict markers, legacy stub inert).
- Host tests + compile: see the CI runs listed in the PR / handover. Device testing: NOT RUN.
