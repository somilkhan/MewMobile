# Specs

Lightweight spec-driven changes for work that is bigger than a bug fix: a new feature, a
cross-module refactor, an upstream feature adaptation, or anything that needs maintainer
approval under [CONTRIBUTING.md](../CONTRIBUTING.md). Bug fixes and small maintenance do not
need a spec; the issue + PR template is enough.

## Flow

1. Copy the template: `cp -r specs/_template specs/<yyyymmdd>-<slug>`.
2. Fill `spec.md` (what and why, acceptance criteria). Get it approved in the issue/PR before
   writing code. Status: `draft` → `approved`.
3. Fill `plan.md` (how: files, Mew hooks, tests, risks). Architecture-level choices become an
   ADR in [docs/adr/](../docs/adr/README.md).
4. Break the plan into `tasks.md`: small, ordered, each with its own verification. Parallel
   tasks list the paths they own ([parallel protocol](../docs/agents/PARALLEL_WORK.md)).
5. Implement on `integrate/<slug>`; tick tasks with commit SHAs and CI run ids.
6. When merged, set status `done`. Keep the folder; it is the design record.

Keep specs short. A spec that grows past two screens should be split.

## Index

| Spec | Status |
| --- | --- |
| (none yet) | |
