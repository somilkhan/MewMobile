# Skills audit, 2027-01-01 (Design Reviewer)

## Existing set (23 skills): gaps and risks
Design and taste are already well covered (apple-design, emil-design-eng, impeccable, better-ui, no-ai-slop, design-taste-frontend, interaction-design, mobile-android-design, ui-ux-pro-max). Nothing was added in that area, to avoid duplicates.

The real gaps were:
- Compose-specific animation API correctness
- Compose component API design for the shared MewDisplayTitle/MewDisplayContent
- Emulator-free screenshot QA, for credit-cheap "preview == real" and Default-unchanged evidence

Risk notes on existing skills (guidance only, do not run scripts in CI):
- `impeccable/scripts/impeccable` is a launcher that downloads a platform binary with curl. It is checksum-verified against `engine-checksums.txt`, but it is still a network fetch of an executable. Use the SKILL.md/reference docs only.
- `design-taste-frontend/scripts/*` (about 200 .mjs files) spawn Chrome (`lib/proc.mjs`, `lib/browser.mjs`) and fetch from Wikimedia, picsum and jsDelivr (`photos.mjs`, `icons.mjs`). They are web-only and irrelevant to Compose, so read the reference/*.md only.
- `ui-ux-pro-max/scripts/*.py` are local CSV search tools, with network use limited to font URLs and tests. They are low risk.

## Installed (3). All are markdown-only (no scripts, no hooks, no install steps) under the Apache-2.0 licence, vendored as-is with LICENSE.

| Skill | Source | Commit | Why | Permissions reviewed |
|--|--|--|--|--|
| compose-animations | [chrisbanes/skills](https://github.com/chrisbanes/skills/tree/main/skills/compose-animations) (1.2k stars, by Chris Banes) | 4eb304e1f83ca20f1ab71c0d033179d4695df72e | Chooses the right API (AnimatedVisibility, AnimatedContent, updateTransition, Animatable), prevents the AnimatedContent identity bug where the lambda reads outer state (relevant to hero and Studio preview swaps), and defers animated reads to the draw phase | 1 SKILL.md with no URLs and no commands. Two relative links to non-vendored sibling skills were rewritten as plain text |
| compose-component-design | [chrisbanes/skills](https://github.com/chrisbanes/skills/tree/main/skills/compose-component-design) | 4eb304e1f83ca20f1ab71c0d033179d4695df72e | Slot and modifier API rules for the shared MewDisplayTitle/MewDisplayContent foundation, so Studio presets and real screens use one composable | 1 SKILL.md with no URLs and no commands |
| roborazzi | [takahirom/roborazzi](https://github.com/takahirom/roborazzi/tree/main/skills/roborazzi) (official skill from the library author, 1.1k stars) | 169598726041dd8744ca522364d1217fc4cbf335 | JVM screenshot tests without an emulator: record and verify Default goldens, size, font-scale and theme variants, CMP support | SKILL.md plus 13 reference .md files. The only network/credential mention is the optional `roborazzi-ai` module (OpenAI/Gemini key through env). **Do not enable the AI assertions.** |

## Rejected
- skydoves/android-testing-skills `enabling-accessibility-checks` is high quality, but it requires a real device or emulator at API 34+ and is inconclusive on Robolectric. That conflicts with the no-emulator-loop constraint. Revisit it for a final a11y pass.
- piyushverma0 compose-animation, krutikjain/almasumdev/gdvega accessibility skills, and claude-dev-suite compose-snapshot were rejected as low provenance and for duplicating the picks above or the official Roborazzi skill.
- Chinese community collections: no maintained Compose design skill repo found. The Juejin articles were used as research in `docs/design/mew-premium-research.md` instead.

## Not added to skills-lock.json
These are vendored copies pinned by the commit above, because the lock hash algorithm of the `skills` CLI is not reproducible here. To refresh one, re-copy from the pinned commit and re-review.
