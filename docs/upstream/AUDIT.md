# Upstream audit (2026-12-30)

Snapshot of the MewMobile ↔ upstream history. Numbers are from `git` on 2026-12-30 with
`origin/enhanced` @ `b1434f66e`, `upstream/enhanced` (luqmanfadlli/NuvioMobile-Enhanced) @
`5eae3f613` (1.1.0-beta.13, 2026-12-29) and `nuvio/cmp-rewrite` (NuvioMedia/NuvioMobile).
Recompute live numbers with the [report](reports/latest.md); this file keeps the conclusions.


## Update 2026-12-31: full merge of 1.1.0

`upstream/sync-20261231` merges all of upstream `enhanced` up to `0df8c3320` (1.1.0) and moves
`BASELINE` there, so the 121 rows below are resolved and were removed from `decisions.tsv`.
The pending delta, evaluation table and Discord row below describe the state before that merge.
Discord was consolidated (Mew's dead copy deleted); SportsHub/Live TV, Usenet, autosync, the
i18n batch and the player fixes came in with the merge. Open follow-ups (upstream tests ignored on
Mew, device E2E list): [record](../upstream-merges/upstream-sync-20261231.md).

## Chain and merge-base

- luq `enhanced` contains all of NuvioMedia `cmp-rewrite` (0 behind; last merge
  `e4b7904f6 Merge upstream/cmp-rewrite up to ca6a1f1c1`). NuvioMedia `main` is the legacy app
  (2021 commits not in luq) and is not tracked.
- Mew `enhanced` ↔ luq `enhanced` merge-base: `54630d1a7` (1.1.0-beta.10-2, 2026-12-22), the
  last full upstream merge ([record](../upstream-merges/upstream-54630d1a7.md)). This is `BASELINE`.
- Mew `enhanced`: 1347 commits not in upstream; upstream: 172 commits not in Mew (121 non-merge,
  41 first-parent, 360 files, +24665/−6192). Against NuvioMedia `cmp-rewrite`: 2415 / 130.
- Other upstream branches vs Mew `enhanced` (upstream-only commits): `debugging` 259,
  `feat/sports-hub` 147, `feature/smart-streams` 8, `stable-release` 3, `feat/WebDAV-library`
  and `test-build` 0. Only `enhanced` is tracked; the others are previews of it.

## Prior integrations

Merges, never rebases ([ADR 0002](../adr/0002-upstream-merge-not-rebase.md)); records in
[docs/upstream-merges/](../upstream-merges/): luq 1.1.0-beta.3, beta.4, beta.5, beta.7,
`a79847046`, `54630d1a7` (PR #95). Before this change the scheduled `upstream-sync.yml` tried a
full merge onto `integrate/upstream-sync-*` and failed on any conflict (for example run
50921906560 with 20 conflicts), so it produced no usable output once the fork diverged.

## Pending delta (121 commits since BASELINE)

Whole merge: 26 conflicted files against `enhanced` (27 against `integrate/cloudstream-repair`),
mainly `README.md`, `AddonPlatform.*`, launch-animation JSON, `strings_discord.xml` (several
locales), `values-es/strings.xml`, `SupabaseProvider`, `DiscordRpcConfig`, player runtime
actions, `SettingsModels`, `ProviderFilterRow`, `StreamModels`, `StreamSearchSessions`,
`StreamsScreen`, `Version.xcconfig`, `store-beta.json`. Clean merge prefix: 1 of 41 first-parent
commits; first conflict at `99e7cffd8` (Enhanced launch animation). No upstream commit touches
the protected CloudStream globs.

Evaluation (all 121 recorded in [decisions.tsv](decisions.tsv)):

| Decision | Count | What |
| --- | --- | --- |
| adopted | 11 | Clean bug fixes with upstream tests: Trakt changed-lists sync, chapter matching, Simkl anime fallback, next-episode card, tracker missing episodes, credits marker, primary profile, null manifest hints, debrid keys removed at sign-out, PIN message, hidden keys in logs. On `upstream/sync-20261230` ([record on that branch](https://github.com/somilkhan/MewMobile/blob/upstream/sync-20261230/docs/upstream-merges/upstream-sync-20261230.md)). |
| skipped | 13 | Release bookkeeping (`store*.json`, version bumps), upstream README, the "Enhanced" launch-animation wordmark. |
| deferred | 97 | Five picks reverted after CI (ASS subtitle/audio fixes #3192/#3195/#3196/#3197 fail their new player tests on Mew; Trakt Retry-After test contradicts the shared 30 s clamp); SportsHub/Live TV redesign (20), translations (i18n batch with key-level merge and rebrand), usenet and autosync feature series, player fixes that conflict with Mew player code, plugin/cloud/details profile-scoping fixes, iOS-only work, launch-animation/startup, streams changes under active CloudStream work, Discord removal (consolidation, below). |

## Mew-only inventory (keep on every merge)

Since the baseline Mew added 422 files and changed 422 (68 files changed on both sides).
Capabilities upstream does not have, all to be preserved:

- CloudStream runtime: `androidFull` DEX loader, `com.lagradost.cloudstream3` shims, repository
  and `.cs3` installer, hub UI, `MewCloudStream*Support` surfaces ([architecture](../architecture/cloudstream.md)).
- Mew hooks: ~91 `// Mew hook` lines and the `features/<feature>/mew/` folders ([ADR 0003](../adr/0003-mew-folder-convention.md)).
- Branding: Mew icons, wordmark, splash, strings, package id `com.mew.mobile` ([MEW_INTEGRATION.md](../../MEW_INTEGRATION.md)).
- Mew updater + What's New (Mew release repo), Mew downloads (upstream's downloads rewrite was not
  adopted), Mew details screen, MyAnimeList/anime features, AI features, tutorial, sources,
  cinematic home hero, Mew settings hub, Watch Party, extra players, debrid extensions.

## Duplications and divergences

| Area | Upstream | Mew | Direction |
| --- | --- | --- | --- |
| Discord | Removed Discord login + Rich Presence (`f9e29bad4`) | Code still present, never exposed in Mew UI | Consolidate: take the removal in its own branch (delete Mew's dead copy, keep hooks compiling) |
| Live TV / Sports | SportsHub redesign (20 commits) | Mew Live TV with Mew intake hooks (`livetv/mew`) | Product decision first; then adopt as one batch keeping Mew hooks |
| Updater | iOS in-app update download | Mew updater against Mew releases | Keep Mew; port only fixes |
| Downloads | luq downloads rewrite | Mew downloads | Keep Mew |
| Details screen | Upstream details/trailer UI changes | Mew details screen | Keep Mew; take data-layer fixes only |
| Extensions | JS (QuickJS) plugins in `fullCommonMain/plugins` | Same plugins + CloudStream runtime | Both stay; plugin fixes are compatible but share a package with the CloudStream hub UI |
| User-Agent | Sends `NuvioMobile` UA | Mew network stack (DoH in `AddonPlatform`) | Decide Mew UA, then adapt |
| Launch animation | "Enhanced" wordmark, per-icon iOS animation | Mew splash | Keep Mew branding |
