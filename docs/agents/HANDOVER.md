# Handover

Persistent, short state for the next agent. Update it when you stop with work open
([handover skill](../../.agents/skills/handover/SKILL.md)). Keep only current facts; move history
to commit messages, `docs/upstream-merges/` or a `notes/` branch. Last updated: 2026-12-30.

## Active branches and owners

| Branch | Owner / purpose | Owns (paths) | State |
| --- | --- | --- | --- |
| `integrate/cloudstream-repair` | CloudStream repair (coordinator) | CloudStream runtime + surfaces | Active, 8 commits ahead of `enhanced` |
| `integrate/cloudstream-hub` | CloudStream hub UI agent | `fullCommonMain/.../plugins/CloudStreamSettings*`, settings/home hub UI | Active |
| `integrate/cloudstream-arch` | CloudStream architecture agent | `composeApp/**/cloudstream/**`, `MewCloudStream*` | Active |
| `integrate/ai-engineering` | AI-engineering environment + upstream tooling | `AGENTS.md`, pointer files, `.agents/`, `docs/{adr,agents,architecture,upstream}`, `specs/`, `scripts/upstream/`, `scripts/check_repo_hygiene.py`, `upstream-sync.yml`, `repo-hygiene.yml` | Ready for review |
| `upstream/sync-20261230` | Upstream cherry-picks (11 bug fixes) on `enhanced`; record in `docs/upstream-merges/upstream-sync-20261230.md` there | upstream-owned files only | Ready for review; not merged. Only CI failure is the pre-existing `CloudStreamMatchTest` also red on `enhanced` |
| `upstream/verify-20261230` | CI-only: `upstream/sync-20261230` merged into `integrate/cloudstream-repair` @ `ef3b7140e` | none | Never merge; delete after review |
| `feature/cs3-addon-metadata` | CloudStream metadata engineer: opt-in add-on metadata for CS3 details + Home hero (PR #108, issue #107) | `*/mew/MewCloudStreamAddonMetadata*`, `home/mew/MewCloudStreamHeroMetadata.kt`, `fetchLightweightCloudStreamMeta` in `details/mew/MewCloudStreamDetailsSupport.kt`, the add-on metadata toggle in `plugins/mew/MewCloudStreamAddonMetadataToggle.kt` (hook line in `plugins/CloudStreamSettingsSection.kt`) | Draft PR; head 8833c9700 (whole settings row toggleable + hero a11y swap tests), CI run 53210682038 green (host tests + APK); phone emulator on ci/emu-out3 `design_20270102/81f6828ca/phone/` (meta_off/meta_on/meta_set/meta_play3) and `design_20270102/8833c9700/phone/` @ 674f18e1e (meta_row, PARTIAL: device row-text tap not verified). Known hero double title content-desc is in the Studio-owned `MewHomeHeroSection`. Overlaps #103 only in `MetaDetailsScreen.kt` + `HomeRepository.kt`, `git merge-tree` clean. Next: owner review |
| `notes/cloudstream-repair` | Transient repair logs/screenshots | `RECORD.md`, `reviews/` | Never merge |

Protected/active CloudStream globs for upstream evaluation: `scripts/upstream/areas.json` (`protected`).

## Open decisions

- Merge `upstream/sync-20261230` into `enhanced` (maintainer).
- Next upstream slice: see the open `upstream-sync` issue and
  [docs/upstream/reports/latest.md](../upstream/reports/latest.md).
- Deferred upstream work and reasons: [docs/upstream/decisions.tsv](../upstream/decisions.tsv).

## Known gaps

- `enhanced` host tests are red at `b1434f66e`: `CloudStreamMatchTest.doesNotSelectPrefixOnlyMovieForShortTitle`
  (run 52638883597). Fixed on `integrate/cloudstream-repair`; until that merges, every branch cut
  from `enhanced` (including scheduled `upstream/sync-*` branches) shows this one failure.
- Upstream tracking issue: #99 (label `upstream-sync`). The validation dispatch used
  `base_ref=integrate/ai-engineering`, so it also produced `upstream/sync-20261230-812ba940f`
  and a draft PR into `integrate/ai-engineering`; close both once this branch is merged.

- Scheduled `upstream-sync.yml` only runs from `enhanced`; until `integrate/ai-engineering` is
  merged, the old workflow version is what the schedule runs.
- `MEW_INTEGRATION.md` used to list `tools/upstream-merge/*.py` checks that were never committed;
  the equivalents now are `scripts/upstream/postmerge_check.py` and the branding script.
