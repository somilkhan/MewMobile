# 0003. Mew-only code in `mew/` files with `// Mew hook` call sites

- Status: Accepted (documents the convention in use since luq 1.1.0-beta.3)
- Date: 2026-12-30
- Deciders: maintainer

## Context

Upstream keeps editing the same files Mew customizes. Conflicts are cheapest when Mew changes in
upstream files are tiny and easy to re-apply.

## Decision

Mew-only code goes in `features/<feature>/mew/*.kt` in the upstream package. Upstream files only
get one-line calls marked `// Mew hook`. Compat shims (`Mew*Compat.kt`) adapt upstream APIs onto
Mew implementations. Internal `nuvio` identifiers are not renamed. Full rules and the file list:
[MEW_INTEGRATION.md](../../MEW_INTEGRATION.md).

## Consequences

On a conflict in a hook-only file, take upstream's file and re-apply the hooks
(`rg -n "Mew hook" <file>`). The hook count is checked after every upstream merge (~90 today).
