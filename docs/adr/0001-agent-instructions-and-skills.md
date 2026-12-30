# 0001. AGENTS.md as the single agent entry point; skills in `.agents/skills`

- Status: Accepted
- Date: 2026-12-30
- Deciders: maintainer (via coordinating agent)

## Context

The repo had a dozen root/`docs` markdown files that each claimed to be "read first"
(`UPSTREAM_PARITY_AUDIT.md`, `MEW_CONTINUATION_STATE.md`, `AGENT_ORG.md`, …), several stale.
Agents from different vendors read different files: Claude Code reads `CLAUDE.md` (and
`.claude/skills`), Gemini CLI reads `GEMINI.md`, Copilot reads `.github/copilot-instructions.md`
and `AGENTS.md`, Codex/OpenHands/Cursor/GitLab Duo/Antigravity read `AGENTS.md` and
`.agents/skills`. The [agents.md](https://agents.md/) convention defines the nearest
`AGENTS.md` as the one that applies; the [Agent Skills spec](https://agentskills.io/specification)
defines `SKILL.md` (frontmatter `name` + `description`) and the
[client guide](https://agentskills.io/client-implementation/adding-skills-support) names
`.agents/skills/` as the cross-client project location.

## Decision

- Root `AGENTS.md` holds all repo-wide agent rules. Nested `AGENTS.md` only add module rules.
- `CLAUDE.md` and `GEMINI.md` are import-only pointers (`@AGENTS.md`); `.github/copilot-instructions.md`
  is a pointer. None of them carry rules.
- Repo skills live in `.agents/skills/<name>/SKILL.md`; `.claude/skills` is a relative symlink to it.
- Lightweight spec-driven development: `specs/NNN-topic/{spec,plan,tasks}.md` from
  `specs/_template`, inspired by GitHub Spec Kit, without installing its CLI.
- `scripts/check_repo_hygiene.py` (CI `repo-hygiene.yml`) enforces links, pointer files and skill
  frontmatter, so the structure cannot silently rot.

## Consequences

- One place to update. Pointer files must stay short (the hygiene check limits them).
- Windows checkouts without symlink support see `.claude/skills` as a text file; Claude Code users
  on Windows can copy the folder instead.
- External vetted skills (Compose, coroutines, testing) are referenced, not vendored, to avoid
  stale copies.
