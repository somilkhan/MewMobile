# Archived working notes

These files are handoff notes and device test records from the 0.5.x
development cycle (November 2026). They describe branches and candidates that
no longer exist and are kept only for history. Current integration notes live
in [MEW_INTEGRATION.md](../../MEW_INTEGRATION.md) and
[docs/upstream-merges](../upstream-merges).

Open items from the old tracker that still apply should be filed as GitHub
issues rather than added here.

## Archived 2026-12-30 (AI engineering cleanup)

| File | Was | Why archived |
| --- | --- | --- |
| `CLOUDSTREAM_CROSS_PLATFORM_COMPATIBILITY.md` | repo root | Describes a no-DEX experimental branch; contradicts the current runtime |
| `PROMPT_MELHORIA_DOWNLOADS.md` | repo root | One-off agent prompt for a past downloads review |
| `strings-hr-draft.xml.txt` | `Strings HR.xml.txt` at the root | Draft Croatian strings; the live file is `composeApp/src/commonMain/composeResources/values-hr/strings.xml` |
| `UPSTREAM_PARITY_AUDIT_2026-11.md` | `docs/UPSTREAM_PARITY_AUDIT.md` | Audit of branches that no longer exist; superseded by `docs/upstream/` |

`CLOUDSTREAM_UPSTREAM_COMPATIBILITY.md` moved (not archived) to
[docs/cloudstream/UPSTREAM_COMPATIBILITY.md](../cloudstream/UPSTREAM_COMPATIBILITY.md), and the
vendored Stremio addon SDK docs moved from `Docs/Stremio addons refer/` to
[docs/reference/stremio-addon-sdk/](../reference/stremio-addon-sdk/README.md) (a `Docs/` next to
`docs/` collides on case-insensitive file systems).
