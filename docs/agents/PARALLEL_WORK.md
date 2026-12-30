# Parallel agent protocol

How several agents (or people) work on MewMobile at the same time without overwriting each
other. Skill version with commands: [.agents/skills/parallel-worktrees/SKILL.md](../../.agents/skills/parallel-worktrees/SKILL.md).

## Roles

| Role | Does | Does not |
| --- | --- | --- |
| Coordinator (one per effort) | Splits work, assigns branches + file ownership, merges branches into the integration branch, owns the main worktree | Implement inside another agent's files |
| Worker | Implements one task in its own worktree and branch, pushes often, reports with evidence | Merge into shared branches, edit files it does not own |
| Reviewer / verifier | Read-only audit, CI evidence, device tests | Fix what it reviews (it reports back) |

Whoever implements a change does not sign off its verification.

## Worktrees and branches

- One `git worktree` per agent, never two agents in one checkout:
  `git worktree add ../MewMobile-<task> -b <branch> origin/<base>`.
- Branch names: `integrate/<topic>` (feature/integration work, CI on push),
  `upstream/sync-<yyyymmdd>[-<sha>]` (upstream integration, CI on push), `notes/<topic>`
  (transient logs, records, screenshots; never merged), `feature/<topic>` (experiments, CI via dispatch).
- Remotes are shared by all worktrees of a clone. Adding a remote named `upstream` changes
  `gh`'s default repo; run `gh repo set-default somilkhan/MewMobile` or pass `--repo`.

## File ownership

- The coordinator writes the ownership table into [HANDOVER.md](HANDOVER.md) before workers start:
  path globs per branch. A path has exactly one owner at a time.
- Shared hot spots (`strings.xml`, `MewSettingsHost.kt`, `MewSettingsSearch.kt`, `App.kt`,
  workflow files) get one owner; others send that owner a patch or a request.
- Doc-only references to another agent's files are allowed; edits are not.

## Commit and merge rules

1. `git add <explicit paths>` only. Never `git add -A`, `git reset --hard`, `git checkout -- .`,
   `git clean` or force-push on a branch someone else may use.
2. Push after every coherent commit so nothing exists only locally.
3. Workers do not merge. The coordinator merges worker branches into the integration branch with
   `git merge --no-ff`, in dependency order, and runs CI on the result.
4. Nothing reaches `enhanced` without a green CI run on the exact SHA and maintainer approval.
5. A conflict in a file you do not own: stop and ask its owner; do not resolve it for them.

## Reporting

Report to the coordinator: branch + head SHA, CI run id + result, files changed, what is
`VERIFIED` (with evidence) vs `NOT VERIFIED`, and open risks. Keep it short; details go in the
commit messages or a `notes/` branch.
