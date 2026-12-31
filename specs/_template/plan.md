# Plan: <title>

Spec: [spec.md](spec.md)

## Approach

Short description of the design. Link an ADR if a durable architecture choice is made.

## Files

| Path | Change | Upstream-owned? |
| --- | --- | --- |
| `composeApp/src/commonMain/.../mew/MewX.kt` | new | no (Mew folder) |
| `composeApp/src/commonMain/.../X.kt` | one `// Mew hook` line | yes |

## Tests

- Host tests to add/extend:
- CI: `mew-cloudstream-build.yml` (host tests + compile)
- Device checks (if any):

## Risks and rollback

- ...
