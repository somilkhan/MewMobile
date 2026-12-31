---
name: parallel-worktrees
description: Start, coordinate and merge parallel agent work in MewMobile with one git worktree and branch per agent. Use when splitting a task across agents, when you are a worker given a branch, or when merging worker branches.
---

# Parallel worktrees

Protocol and roles: [docs/agents/PARALLEL_WORK.md](../../../docs/agents/PARALLEL_WORK.md).
Current owners: [docs/agents/HANDOVER.md](../../../docs/agents/HANDOVER.md).

## Coordinator

```bash
git fetch origin
git worktree add ../MewMobile-<task> -b integrate/<task> origin/<base>   # one per worker
git worktree list
```

1. Write the ownership table (branch → path globs) in HANDOVER.md and commit it on the
   integration branch before workers start. One owner per path; shared hot spots
   (`strings.xml`, `App.kt`, settings host/search, workflows) get exactly one owner.
2. Give each worker: worktree path, branch, owned globs, files it must not touch, done criteria.
3. Merge in dependency order: `git merge --no-ff origin/integrate/<task>`; run CI on the result.
4. Remove finished worktrees: `git worktree remove ../MewMobile-<task>` (only when clean and pushed).

## Worker

- Work only in your worktree. `git add <explicit paths>`; never `-A`, `reset --hard`, `clean`,
  `checkout -- .` or force-push.
- Commit + push often: `git push -u origin <branch>`.
- Rebase/merge your branch only from its base, never from another worker's branch unless told.
- Conflict in a file you do not own: stop and message its owner/coordinator.
- Report: branch + SHA, CI run id + result, files changed, VERIFIED vs NOT VERIFIED, risks.

## Gotchas

- Remotes and `git config` are shared by all worktrees of one clone. `gh repo set-default
  somilkhan/MewMobile` once after adding the `upstream` remote.
- Do not delete or rewrite branches you did not create.
