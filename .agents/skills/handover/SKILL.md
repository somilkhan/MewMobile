---
name: handover
description: End a MewMobile work session or pick up someone else's work with a durable, repo-based handover. Use when stopping with work open, when context is about to be lost, or when starting on a branch you did not create.
---

# Handover

The durable handover lives in [docs/agents/HANDOVER.md](../../../docs/agents/HANDOVER.md) on the
integration branch. Transient logs (command output, screenshots, long notes) go on a
`notes/<topic>` branch, never into the product branches.

## Ending a session

1. Commit and push everything: `git status --short` must show nothing of yours.
2. Update your row in HANDOVER.md: branch, head SHA, last CI run id + result, owned paths,
   state (`in progress` / `blocked` / `ready for review`), the next concrete step, and open risks.
3. Move durable decisions out of chat into the repo: ADR (`docs/adr/`), upstream decision
   (`docs/upstream/decisions.tsv`), or the relevant doc.
4. Commit HANDOVER.md with an explicit pathspec and push.

## Picking up

1. Read [AGENTS.md](../../../AGENTS.md), then HANDOVER.md, then the branch log:
   `git log --oneline origin/enhanced..origin/<branch>`.
2. Confirm the last CI run matches the branch head before trusting "green":
   `gh run list --repo somilkhan/MewMobile --branch <branch> --limit 3`.
3. Create your own worktree; do not reuse another agent's checkout.
4. Claim ownership in HANDOVER.md before editing.
