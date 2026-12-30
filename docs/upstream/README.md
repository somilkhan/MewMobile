# Upstream tracking

Mew is the third link of a fork chain. Every change from upstream enters through this process.

```
NuvioMedia/NuvioMobile  cmp-rewrite           (original KMP app; its main is the legacy RN app)
        │  merged by luqman ("Merge upstream/cmp-rewrite …"), currently 0 commits behind
        ▼
luqmanfadlli/NuvioMobile-Enhanced  enhanced   ("upstream" / "luq": what Mew tracks)
        │  merged into Mew with git merge / cherry-pick -x (never rebase, ADR 0002)
        ▼
somilkhan/MewMobile  enhanced                 (Mew default + release branch)
```

Mew tracks only luqman's `enhanced`; NuvioMedia changes arrive through it. Audit of the history
and the Mew-only inventory: [AUDIT.md](AUDIT.md). Runbook: [upstream-sync skill](../../.agents/skills/upstream-sync/SKILL.md).

## Files

| File | Purpose |
| --- | --- |
| [BASELINE](BASELINE) | Last fully merged upstream commit (`baseline=`) and tracked ref. Moved only by a full merge. |
| [decisions.tsv](decisions.tsv) | One row per upstream commit after the baseline: `adopted`, `adapted`, `skipped` or `deferred`, with branch and reason. |
| [reports/latest.md](reports/latest.md) | Last committed report (regenerate, never edit). |
| `../upstream-merges/*.md` | One record per integration (what was taken, conflicts, CI run). |
| `scripts/upstream/upstream_report.py` | Report generator (no JDK). |
| `scripts/upstream/postmerge_check.py` | Post-merge static checks: conflict markers, Mew hook count, branding, inert stubs. |
| `scripts/upstream/areas.json` | Path globs: `protected` (active CloudStream work), `mew_custom`, `hybrid`, and area names. |

## Report

```bash
git remote add upstream https://github.com/luqmanfadlli/NuvioMobile-Enhanced.git   # once
gh repo set-default somilkhan/MewMobile                                             # once, see AGENTS.md
python3 scripts/upstream/upstream_report.py --fetch --base origin/enhanced \
  --out docs/upstream/reports/latest.md --json /tmp/upstream.json
python3 scripts/upstream/test_upstream_report.py                                    # tool self-test
```

What it computes: merge-base and ahead/behind; upstream non-merge commits since `BASELINE`;
which are already in Mew (`git cherry` patch-id); recorded decisions; per-commit cherry-pick
conflict prediction and whole-merge prediction with `git merge-tree --write-tree` (Git ≥ 2.38,
no working-tree changes); the longest cleanly mergeable first-parent prefix; a heuristic verdict
(`ADOPT?`, `ADAPT?`, `SKIP?`) from the areas file. `--fail-on-pending` exits 3 when commits
have no decision.

## Scheduled workflow

`.github/workflows/upstream-sync.yml` (Mondays 03:00 UTC, or
`gh workflow run upstream-sync.yml --repo somilkhan/MewMobile --ref <branch>`):

1. report: runs the script against `base_ref` (default `enhanced`), uploads the report, writes the job summary;
2. issue: opens or updates the single open issue labelled `upstream-sync` while commits are pending or deferred
   (comments when the upstream tip moves);
3. sync: merges the whole upstream tip if clean, otherwise the clean prefix, onto
   `upstream/sync-<yyyymmdd>-<sha>` (`git merge --no-ff`, never rebase);
4. host-tests: `testAndroidHostTest` + `compileAndroidMain` on that branch;
5. draft-pr: opens or updates a draft PR into `enhanced` with the test result. This repository
   currently does not allow Actions to create PRs (Settings → Actions → General → "Allow GitHub
   Actions to create and approve pull requests" is off), so the job instead comments on the tracking
   issue with a compare link for a human to open the PR.

It never pushes to `enhanced` or any release branch and never merges a PR. Only the version on
`enhanced` runs on schedule.

## After integrating

1. Rows in `decisions.tsv` for every commit you looked at.
2. A record in `docs/upstream-merges/`.
3. After a full merge of upstream up to X: set `baseline=X` in `BASELINE`, remove rows older than X.
4. Regenerate and commit `reports/latest.md`.
