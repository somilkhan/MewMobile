# Agent Organization — MewMobile

> Superseded for day-to-day agent work by [docs/agents/PARALLEL_WORK.md](../agents/PARALLEL_WORK.md)
> and [AGENTS.md](../../AGENTS.md). Kept as the record of the 2026-12-11 CloudStream mission setup.

Adopted 2026-12-11 by founder directive. Founder = final authority.

## Hierarchy

| Role | Who | Permissions | Responsibility |
|---|---|---|---|
| **Founder** | User | Final authority | Vision, goals, go/no-go on major decisions |
| **CEO** | Main agent (this session) | Decide, delegate, review, merge-gate | Strategy, architecture, trade-off calls, evidence standards, final sign-off |
| **Manager** | General sub-agent per mission | Coordinate + implement via specialists; edits only through specialist tasks | Break CEO strategy into tasks, assign, monitor, integrate results, report blockers |
| **Specialist (read-only)** | Explore sub-agents | No edits/branches | Research, audits, verification, perf/log analysis |
| **Specialist (write)** | General sub-agents, narrow scope | Edit only assigned files, on assigned branch | Implementation of a single defined task |

## Operating rules

1. **Evidence before decisions.** No assumption when code/logs/upstream source can be checked.
2. **Read-only first.** Every major change starts with a read-only audit; CEO synthesizes root causes before any write task is issued.
3. **Separation of duties.** Whoever implements does not verify own work; a read-only specialist verifies after implementation (compile/test evidence).
4. **No local builds on founder's phone.** All Gradle builds/tests run on GitHub Actions (`mew-cloudstream-build.yml` on `integrate/**` pushes). Local work is source edits + light git/gh queries only.
5. **Branch discipline.** Base: `integrate/luqman-1.1.0-beta.5-rebase` (`f850b62ac`). Mission branches: `integrate/cloudstream-<kaam>`. One mission = one branch = one PR/unit of review.
6. **Commit hygiene.** Agents commit only their assigned paths (explicit pathspecs, never `git add -A` — parallel founder sessions share this working tree).
7. **Long-term over quick.** Prefer fixing root causes (upstream-faithful shims, correct concurrency) over workarounds; per-plugin special cases only as documented stopgaps.
8. **Short reporting.** CEO reports decision + evidence + next step, briefly. Full detail lives in mission docs/logs, not chat walls.

## Escalation

Manager escalates to CEO when: evidence contradicts the plan, a fix needs an architectural ruling, scope grows beyond the assigned task, or CI verification fails twice on the same error.
