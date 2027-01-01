# External skills (from skills.sh)

Installed with `npx skills add <owner/repo@skill> -a codex -y`; pinned in `/skills-lock.json`.
Restore on a fresh machine: `npx skills experimental_install`.

| Skill | Source | Use it for |
|---|---|---|
| mobile-android-design | wshobson/agents | Material 3 / Compose layout, navigation, motion on Android |
| kotlin-patterns | affaan-m/ecc | Idiomatic Kotlin, sealed models, immutability |
| kotlin-coroutines-flows | affaan-m/ecc | StateFlow, structured concurrency, cancellation |
| emil-design-eng | emilkowalski/skills | Interaction/motion craft (easing, springs, micro-interactions) |
| frontend-design | anthropics/skills | Distinctive visual direction, avoiding generic look-alike variants |
| impeccable | pbakaus/impeccable | Design critique/polish passes (typography, spacing, hierarchy) |
| ui-ux-pro-max | nextlevelbuilder/ui-ux-pro-max-skill | Style/palette/typography catalogs for genuinely distinct variants |
| code-review | mattpocock/skills | Independent reviewer passes on PRs |
| find-skills | vercel-labs/skills | Discovering further skills |

Web-oriented skills (frontend-design, impeccable, ui-ux-pro-max) are used for design principles only; implement in Compose Multiplatform.

## Added 2026-12-31 (ui-skills.com + skills.sh)
| Skill | Source | Use it for |
|---|---|---|
| better-ui | jakubkrehel/skills | Polish details: shadows, radii, stagger, enter/exit |
| improve-animations | emilkowalski/skills | Read-only motion audit → implementation plan |
| apple-design | emilkowalski/skills | Apple-grade restraint, materials, spring motion |
| interaction-design | wshobson/agents | Microinteractions, transitions, feedback |
| mobile-ios-design | wshobson/agents | iOS HIG parity for the iOS target |
| design-taste-frontend | leonxlnx/taste-skill | Layout variance — makes variants genuinely different |
| no-ai-slop | petergyang/no-ai-slop | Strip generic AI look and copy |
| systematic-debugging | obra/superpowers | Root-cause debugging before fixing |
| verification-before-completion | obra/superpowers | Evidence before claiming done |
| writing-plans | obra/superpowers | Small executable plans |
| diagnosing-bugs | mattpocock/skills | Bug diagnosis workflow |
| caveman | juliusbrussee/caveman | Terse output to save tokens/credits |

Also: improve-ui (ibelick, via `npx ui-skills get improve-ui`) — read-only UI audit → plans; resolving-merge-conflicts (mattpocock, restored from repo history daa01d8^) — upstream/branch merges.

## Added 2027-01-01 (design review; see SKILLS_AUDIT.md)
| Skill | Source | Use it for |
|---|---|---|
| compose-animations | chrisbanes/skills @4eb304e | Correct Compose animation API choice, AnimatedContent identity |
| compose-component-design | chrisbanes/skills @4eb304e | Slot/modifier API for shared MewDisplay* components |
| roborazzi | takahirom/roborazzi @1695987 | Emulator-free screenshot goldens (Default-unchanged, sizes, themes). Do not enable roborazzi-ai. |
