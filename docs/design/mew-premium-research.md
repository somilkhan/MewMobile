# MewMobile premium design research (2027-01-01)

Scope: principles that are concrete enough to implement in Compose Multiplatform, taken from Apple HIG, Material 3 motion specs, Android shared-element docs, Chinese design/dev communities (站酷 ZCOOL, 掘金 Juejin), and Dribbble streaming work (used mostly as a counter-example: most 2026 "cinematic streaming" shots are generic, often AI-made, and are what we must NOT look like).

Baseline observed in `ci/emu-out3` (job3_1.1.0 + studio_designs):
- Default Home hero is the strongest screen: logo art, centred pills, IMDb, one CTA, dots. Keep as the identity anchor.
- Cinematic hero shows raw provider titles ("How to Make a Killing (2026) Dual Audio {Hindi-…"). Messy metadata is the #1 thing that makes it look amateur.
- The floating "Home source · All extensions" chip overlaps Continue Watching and competes with the nav pill (two floating glass objects in the same corner zone).
- Details PosterSplit: good poster+backdrop layering, but the Play pill, 4 icon buttons and "via VegaMovies · CloudStream" chip all have equal visual weight; cast avatars fall back to grey initials.
- Some screens put content under the status bar (Caption overlay card screenshot).

## Principles

### Hero composition
1. Art first, UI second. Only one primary CTA per hero; secondary actions are icon-only or ghost. Sources: [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials), [Dribbble research summary](https://raw.githubusercontent.com/srinivas-kotha/streamvault-v2-archived/main/docs/design-research/dribbble-research.md). Apply as: max 1 filled button + ≤2 secondary controls in any hero.
2. Keep visual weight in the lower-left third and put operational info at the top right (ZCOOL 微光 5.0 card structuring). Source: [ZCOOL 微光5.0](https://www.zcool.com.cn/article/ZMTU3MzQxMg==.html). Apply as: title and metadata sit on a left or centre baseline at 62–72% of hero height. Badges go top-right.
3. Let the ambient colour follow the artwork: Tencent Video tints the top background from the active banner colour. Source: [ZCOOL Tencent Video teardown](https://www.zcool.com.cn/article/ZMTU3NDM0MA==.html). Apply as: derive the scrim and status-area tint from the palette of the current backdrop, and crossfade it with the effects spring.
4. Legibility comes from a gradient scrim, not from boxes. Follow HIG's dimming guidance for clear glass over bright media (~35% dark layer). Apply as: bottom gradient 0→85% black over ~45% of hero height, plus an extra 35% dim under any glass element placed on bright art.

### Title / logo-art treatment
5. Use the clearlogo when one exists. Otherwise render a sanitised title: strip `(year)`, `{…}`, `[…]`, "Dual Audio", codec/quality tokens and language lists, then limit it to 2 lines with balanced wrapping. Apply as: one shared `MewDisplayTitle` with a sanitiser and unit tests covering ugly real titles.
6. Logo sizing: constrain by BOTH max width (≈70% of the hero width) and max height (≈22% of hero height) so wide and tall logos look equally heavy. Apply as: fit inside that box and never upscale past the native size.
7. Use at most 2 typefaces, avoid Thin/Light weights on small text, and keep 11pt as the minimum size. Source: [HIG Typography](https://developer.apple.com/design/human-interface-guidelines/typography). Apply as: metadata ≥12sp Medium; display title SemiBold/Bold with tight tracking (−0.5 to −1%).

### Metadata hierarchy
8. Metadata has 3 tiers: (a) title, (b) one line of facts in a single row separated by "·" (Year · Runtime · Rating · Genre), (c) an optional overview of 2–3 lines. Don't mix pills and dot-separated facts in the same tier. Apply as: pills only for type/genre in Default, and a plain dot row elsewhere.
9. Leave missing data out entirely. An empty slot, "N/A", a dangling separator or an initials avatar is worse than nothing. Apply as: the row builder filters nulls, and the cast row hides when fewer than 3 people have photos (or uses a neutral silhouette, never grey initials).
10. Source/provenance ("via VegaMovies · CloudStream") is tier-4 info. Apply as: caption size, 60% opacity, below the actions and never above Play.

### Poster cards & rows
11. Standardise the structure: one aspect ratio per row type (2:3 poster, 16:9 landscape; ZCOOL 微光 uses 16:10 consistently), one corner radius (12dp poster / 16dp hero), and uniform title-below spacing. Apply as: tokens only, with no per-card magic numbers.
12. The row must always show that it scrolls: a partial next card peeks at 12–20% of the card width. Source: [ZCOOL TV UI spec](https://www.zcool.com.cn/article/ZMTMxOTU2NA==.html). Apply as: compute card width so N + 0.15 cards fit.
13. Don't use card chrome (borders, glows, drop shadows on dark backgrounds). Separate cards with spacing and the artwork itself. Apply as: elevation 0, and a 1px 8% white hairline only where the art is darker than the background.

### Carousels
14. Keep the active indicator small and quiet (pill 16×4dp, inactive 4dp dots at 40%), and cap it at 7 dots. Tencent-style custom shape indicators are fine only if the shape is part of the Mew identity. Apply as: auto-advance ≥6s that pauses on touch, with no auto-advance when reduced motion is on.

### Floating nav pill & floating chips
15. Glass belongs only to the functional layer (nav, sheets, transient controls), never to content. Use it sparingly, with one glass object per screen region. Source: [HIG Materials](https://developer.apple.com/design/human-interface-guidelines/materials). Apply as: the Home-source chip must not float over content next to the nav pill. Put it inline in the header/row, or inside the pill as a leading segment.
16. Give content bottom padding equal to pill height + inset + the system nav inset, so the last row is never hidden behind the pill.

### Details hero
17. Use a shared-element handoff from poster to details (poster or backdrop). In CMP, use `SharedTransitionLayout` around the NavHost and `sharedBounds` for containers that change shape, because `ContentScale` and clip shape do not animate with `sharedElement`. Sources: [Android shared elements (zh)](https://developer.android.com/develop/ui/compose/animation/shared-elements?hl=zh-cn), [customize](https://developer.android.com/develop/ui/compose/animation/shared-elements/customize?hl=zh-cn), [掘金 Compose 共享元素](https://juejin.cn/post/7369865018765033506). Apply as: key = `mediaId + origin(row id) + type`, and keep the nav pill in `renderInSharedTransitionScopeOverlay`.
18. Details actions: one full-width primary (Play/Resume with progress), then a row of at most 4 labelled secondary actions. Icons without labels fail discoverability.

### Sheets
19. Sheets use the regular (blurred) glass/material, not clear, because they hold text. Detents are medium and large. Dismiss by swiping down (the gesture matches the reveal direction). Source: [HIG Motion](https://developer.apple.com/design/human-interface-guidelines/motion).

### Motion specs (use tokens, not ad-hoc tweens)
20. Use springs because they can be interrupted and retargeted. The Material 3 tokens (exact values from `ExpressiveMotionTokens.kt`) are below; use Standard for Mew and Expressive only for hero moments. Sources: [M3 motion specs](https://m3.material.io/styles/motion/overview/specs), [androidx tokens](https://github.com/androidx/androidx/blob/androidx-main/compose/material3/material3/src/commonMain/kotlin/androidx/compose/material3/tokens/ExpressiveMotionTokens.kt).

| Use | damping | stiffness | ≈ settle |
|--|--|--|--|
| Press/tap, toggles (spatial fast) | 0.9 | 1400 | 230ms |
| Cards, pill expand, carousel snap (spatial default) | 0.9 | 700 | 320ms |
| Screen / sheet / shared element (spatial slow) | 0.9 (hero 0.8) | 300 (hero 200) | 500–650ms |
| Opacity/colour fast / default / slow (effects) | 1.0 | 3800 / 1600 / 800 | 150 / 230 / 330ms |

Apply as: never put a bouncy spring on opacity or colour. Press scale is 0.97, not 0.9. Don't animate frequent interactions (scroll, tab re-tap) beyond the press state. Motion can always be cancelled, and input is never blocked by an animation.
21. Reduced motion: if system animator scale is 0 or the Mew "reduce motion" setting is on, use crossfades of ≤150ms only, with no parallax, auto-advance, 3D carousel or shared-element travel. Source: [HIG Motion "Make motion optional"](https://developer.apple.com/design/human-interface-guidelines/motion).

### Haptics
22. Tie haptics to discrete, causal events only: carousel page snap (`SegmentFrequentTick`/`TextHandleMove`), long-press menus (`LongPress`), toggles (`ToggleOn/Off`), and add/remove in My List (`Confirm`/`Reject`). Don't use haptics on scroll or on every tap, and never tie the same pattern to opposite outcomes. Source: [HIG Playing haptics](https://developer.apple.com/design/human-interface-guidelines/playing-haptics). Apply as: one `MewHaptics` facade that respects the system setting.

## Anti-generic checklist (what makes it look AI-made)
- Neon or gradient glows, "futuristic" accents, and glowing active nav states (the common Dribbble 2026 look).
- A pill/chip on everything, with 3+ button styles in one hero.
- Perfectly symmetric centred layouts on every screen, with no typographic contrast.
- Placeholder data that survived into the real screen: initials avatars, raw filenames, "N/A".
- Decorative blur or glass on content cards.

---

## Review rubric (used in Phase 3; each item is scored 0–2)

| # | Criterion | 2 = pass | 0 = fail |
|--|--|--|--|
| R1 | Better than existing | Clearly beats the baseline screenshot on hierarchy and polish | Sideways or worse |
| R2 | Non-generic / not AI-looking | Passes the anti-generic checklist | Any 2 checklist hits |
| R3 | Hierarchy | One focal point and one primary CTA, with metadata in 3 tiers | Competing weights |
| R4 | Real, messy data | Raw provider titles sanitised, missing fields collapse, works with no logo, long titles and bright art | Raw filenames, overflow, empty slots |
| R5 | Preview == real | The Studio preview renders the same composable as the real screen | Separate mock |
| R6 | Responsive | 360dp, 411dp phone and tablet (≥600dp) all composed, not stretched | Clipped, overlapping, or nav/chip collision |
| R7 | Themes/contrast | Text ≥4.5:1 on scrim (3:1 for ≥18sp bold), in both light and dark | Illegible on bright art |
| R8 | Motion | Uses spring tokens, is interruptible, and has a reduced-motion path | Ad-hoc tweens, or blocking/bouncy fades |
| R9 | Mew identity | Default unchanged pixel-for-pixel, and the Mew pill, palette and logo-art language are kept | Default drifted |
| R10 | Insets/safe areas | Nothing under the status bar or nav pill, and the last row is reachable | Overlap |

Verdict: ACCEPT = ≥17/20 with no 0 on R4, R5, R9, R10. REDESIGN = fixable. RETIRE = R1 or R2 is 0 and no clear path.

Required evidence per change: phone, small (360dp) and tablet screenshots; a persistence check (kill + relaunch shows the same selection); a reduced-motion check (animator scale 0); and a Default-unchanged diff against `job3_1.1.0/01_home_default.png`.
