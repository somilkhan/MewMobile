# MewMobile status

Updated 2026-12-24.

## Current state
- `enhanced` compiles and passes all Android host tests again (run 51462293448 at `05293a5e0`).
- Plugin network guard merged via PR #79.
- Built-in sources (Phase 1) are blocked on an Owner decision about a legal source set (RISKS R4).

## Done (with evidence)
- PR #78: compile fix `d2077048d` + stale test alignment `50f357a05`. CI 51459994229 green, fullDebug APK built.
- PR #79: `PluginNetworkPolicy` + per-hop redirect checks (`73187eb52`) and Android `PublicOnlyDns` (`32fcb9963`). CI 51462478246 green, fullDebug APK built. Policy tests also passed 7/7 on a local JVM run.

## Not verified
- No emulator or device in this environment: branding screens, plugin playback after the guard, and all UI flows need a physical-device check.

## Next
1. Owner: approve a built-in source policy (licensed or user-owned sources only) and enable branch protection on `enhanced`.
2. Phase 2 Sources Hub design over existing add-on, plugin and CS3 pages.
3. iOS plugin redirect/DNS parity (R1/R2) and restoring `tools/upstream-merge` (R7).
