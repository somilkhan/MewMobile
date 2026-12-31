---
name: cloudstream-change
description: Make or review changes to the MewMobile CloudStream extension runtime, com.lagradost shims, repository/plugin install flow or Mew CloudStream surfaces. Use for any edit under composeApp/**/cloudstream/** or MewCloudStream* files.
---

# CloudStream change

Read [docs/architecture/cloudstream.md](../../../docs/architecture/cloudstream.md) first; it maps
the pipeline (manifest → parse → `.cs3` install + SHA-256 → DEX load through shims → `MainAPI`
calls → Mew surfaces → `StreamItem` → player) and the files for each stage.

## Before editing

1. Check [docs/agents/HANDOVER.md](../../../docs/agents/HANDOVER.md): CloudStream files are often
   owned by an active `integrate/cloudstream-*` branch. Do not edit owned files; coordinate.
2. Find the stage you are changing in the architecture doc and its existing tests
   (`rg --files composeApp/src | rg -i cloudstream | rg Test`).

## Rules

- Android-only runtime lives in `androidFull`; shared contracts in `fullCommonMain`/`commonMain`
  stay platform-neutral. Playstore builds must not contain the runtime.
- Shims in `com.lagradost.cloudstream3` keep upstream CloudStream signatures; extensions are
  compiled against them. Adding API = match upstream names and types exactly
  ([docs/cloudstream/UPSTREAM_COMPATIBILITY.md](../../../docs/cloudstream/UPSTREAM_COMPATIBILITY.md)).
- Never execute an extension that failed SHA-256 or package inspection.
- Network/extension calls get timeouts and cancellation; failures surface as provider errors,
  not crashes.
- Mew surfaces are `*/mew/MewCloudStream*Support.kt`; upstream files only get `// Mew hook` lines.

## Verify

- Host tests for parser, installer, adapter and repository logic (no device needed).
- CI ([ci-verify](../ci-verify/SKILL.md)); `[build-apk]` when a device test is planned.
- Real-extension behavior (search/load/links from a live provider) is device evidence only:
  label it `NOT VERIFIED` until someone runs it on a phone and records the log.
