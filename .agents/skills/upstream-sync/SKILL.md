---
name: upstream-sync
description: Evaluate and integrate commits from the luqmanfadlli/NuvioMobile-Enhanced upstream into MewMobile. Use when the upstream tracking issue updates, when asked to sync or merge upstream, or when deciding whether to adopt, adapt, skip or defer an upstream commit.
---

# Upstream sync

Background, chain and tooling: [docs/upstream/README.md](../../../docs/upstream/README.md).
Rules: merge or cherry-pick, never rebase ([ADR 0002](../../../docs/adr/0002-upstream-merge-not-rebase.md));
never touch `enhanced` directly; branding stays Mew.

## 1. Report

```bash
git remote get-url upstream 2>/dev/null || git remote add upstream https://github.com/luqmanfadlli/NuvioMobile-Enhanced.git
gh repo set-default somilkhan/MewMobile          # a remote named "upstream" confuses gh otherwise
python3 scripts/upstream/upstream_report.py --fetch --base origin/enhanced \
  --out docs/upstream/reports/latest.md --json /tmp/upstream.json
```

The report lists every upstream non-merge commit since `docs/upstream/BASELINE`, already-in-Mew
commits (`git cherry` patch-id), recorded decisions, per-commit cherry-pick conflict prediction
and the whole-merge prediction (`git merge-tree --write-tree`). Verdicts with `?` are heuristics.

## 2. Decide each commit

| Decision | When |
| --- | --- |
| adopt | Bug fix or test, clean pick, no protected/Mew-custom overlap (`scripts/upstream/areas.json`) |
| adapt | Useful, but conflicts with a Mew file or duplicates a Mew capability: port by hand, keep Mew behavior and hooks |
| skip | Upstream release bookkeeping (`store*.json`, `Version.xcconfig`, "bump version"), upstream README, Nuvio/Enhanced branding, features Mew replaced deliberately |
| defer | Large features/redesigns, UI changes needing device screenshots, anything touching files under active CloudStream work, iOS-only work. Write what is needed to un-defer |

Consolidate duplicates instead of keeping two implementations: when upstream and Mew both solve
the same problem (downloads, updater, details screen, Live TV, Discord removal), prefer the Mew
capability, take upstream's fix into it, and record the decision. Never drop a Mew capability
to take an upstream one without maintainer approval.

## 3. Integrate on a sync branch

```bash
git worktree add ../MewMobile-upsync -b upstream/sync-$(date -u +%Y%m%d) origin/enhanced
cd ../MewMobile-upsync && git config rerere.enabled true
git cherry-pick -x <sha>                         # oldest first; one commit at a time
git commit --amend --no-edit --trailer "Co-authored-by: Perplexity <noreply@perplexity.ai>"  # if an agent did it
python3 scripts/upstream/postmerge_check.py --against origin/enhanced   # markers, Mew hooks, branding
```

- A pick that conflicts in a Mew file: `git cherry-pick --abort`, mark it adapt/defer. Do not
  "resolve" by taking upstream's side of a Mew file.
- For a full merge (only when the report says it is clean or conflicts are understood):
  `git merge --no-ff upstream/enhanced`, resolve, then move `docs/upstream/BASELINE` to the
  merged upstream SHA in the same branch.
- Regression tests: keep upstream's tests; when adapting, add a host test for the Mew-side
  behavior you preserved.

## 4. Verify and record

1. Push; `upstream/**` pushes run `mew-cloudstream-build.yml` (host tests + compile). Get it
   green on the exact head SHA ([ci-verify](../ci-verify/SKILL.md)).
2. Add one row per commit to `docs/upstream/decisions.tsv`
   (`sha<TAB>decision<TAB>date<TAB>branch<TAB>reason`, decisions `adopted|adapted|skipped|deferred`).
3. Write `docs/upstream-merges/upstream-sync-<yyyymmdd>.md`: what was taken, deferred, and the CI run.
4. Regenerate `docs/upstream/reports/latest.md` and commit it with the decisions.
5. Open a draft PR into `enhanced` (or let the workflow do it). A maintainer merges; agents never do.

## Automation

`.github/workflows/upstream-sync.yml` runs weekly and on dispatch: report → tracking issue
(label `upstream-sync`) → merges the cleanly mergeable upstream slice onto
`upstream/sync-<date>-<sha>` → host tests → draft PR. It never pushes to protected branches.
Dispatch: `gh workflow run upstream-sync.yml --repo somilkhan/MewMobile --ref <branch>`.
