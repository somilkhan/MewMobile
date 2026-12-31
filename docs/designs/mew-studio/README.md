# Mew Studio design docs

These are the working specs for the optional Mew Enhance customization studio. Every new look is opt-in, and the defaults render exactly like `enhanced`.

- `BRIEF.md`: mission, scope limits (minimal upstream divergence, everything user-selectable) and branch facts.
- `spec/DECISIONS.md`: binding decisions D1–D9 (storage, defaults, provider hook, naming, waves, file ownership, quality bars).
- `spec/OPTION_MATRIX.md`: every option and variant with IDs, defaults and QA checklist (§16).
- `ux/`: audit of existing Mew Enhance options (dead/misleading), upstream hook list, information architecture.
- `motion/`: motion audit, system tokens, snippets, acceptance tests (`ACCEPTANCE.md`, `qa/mewqa.sh`).
- `research/`: concept catalogue, bingr.st reference notes (notes and outlines only, no copied site code), visual QA rubric.

Branches: `feature/mew-enhance` (integration), `feature/mew-enhance-{foundation,home,details}` (per-area work). CloudStream work stays on `cs3`.
