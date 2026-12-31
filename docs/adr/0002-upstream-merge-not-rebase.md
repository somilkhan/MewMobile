# 0002. Merge upstream, never rebase; automate review, not integration

- Status: Accepted
- Date: 2026-12-30
- Deciders: maintainer (via coordinating agent)

## Context

Mew is >1300 commits ahead of luqmanfadlli/NuvioMobile-Enhanced. Rebasing replays every Mew
commit, so the same conflicts reappear per commit (observed in the 1.1.0-beta.5 rebase, which also
silently restored Nuvio artwork). A merge resolves each file once and keeps both histories.
Upstream ships ~100+ commits per beta; some are pure bug fixes, others touch Mew identity files.
The old `upstream-sync.yml` attempted a full merge onto an `integrate/` branch and failed whenever
any file conflicted, giving no per-commit insight.

## Decision

- Integrate upstream by `git merge --no-ff` (whole tip or a contiguous clean prefix) or, when a
  full merge is blocked, by `git cherry-pick -x` of individually evaluated commits onto
  `upstream/sync-<yyyymmdd>`. Never rebase Mew onto upstream.
- `docs/upstream/BASELINE` records the newest fully merged upstream commit; every later upstream
  commit gets a row in `docs/upstream/decisions.tsv` (adopted / adapted / skipped / deferred + reason).
- `upstream-sync.yml` runs weekly: report + tracking issue; if a clean slice exists, a sync branch,
  host tests and a draft PR. It never merges into `enhanced`.

## Consequences

- Cherry-picked commits are recognized later by patch-id (`git cherry`), so a future full merge
  of the same upstream history is cheap.
- Humans/agents still decide; the workflow only narrows the work. Commits touching active
  CloudStream files are deferred until that work lands.
