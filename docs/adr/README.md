# Architecture Decision Records

Short records of decisions that are expensive to reverse, in the
[Nygard format](https://github.com/joelparkerhenderson/architecture-decision-record) (Context,
Decision, Consequences). One file per decision, numbered, never rewritten: supersede with a new
ADR and set the old one's status to `Superseded by NNNN`.

Write an ADR when a choice affects more than one module, changes how upstream merges work,
adds a dependency or tool, or would surprise the next agent. Copy [0000-template.md](0000-template.md).

| ADR | Title | Status |
| --- | --- | --- |
| [0001](0001-agent-instructions-and-skills.md) | AGENTS.md as the single agent entry point; skills in `.agents/skills` | Accepted |
| [0002](0002-upstream-merge-not-rebase.md) | Merge upstream, never rebase; automate review, not integration | Accepted |
| [0003](0003-mew-folder-convention.md) | Mew-only code in `mew/` files with `// Mew hook` call sites | Accepted |
| [0004](0004-ci-is-the-build-of-record.md) | GitHub Actions is the build of record; JDK-free local gates | Accepted |
