# Mew Studio — Design Concepts (research deliverable)

Author: design researcher. Inputs: Bingr teardown (`research/bingr/BINGR_NOTES.md`), current Mew code
(read-only, `integrate/mew-studio`), owner device screenshots, Apple TV / Netflix / Disney+ / Infuse references,
lenses `apple-hig-design`, `apple-fluid-motion`, `design-system-audit`.

Rules this document obeys (BRIEF + ADDENDUM):
- Every surface has **V0 Classic = exactly today's behaviour** (the default) plus **at least five new, structurally
  different variants (V1–V5+)**. Variants differ in layout / structure / interaction, never only color or spacing.
- Variants are opt-in from Mew Enhance, previewable in the existing `MewLivePreviewStage`, and combine with a
  shared knob set; each surface ends with a **compatibility matrix** (✓ applies · ◐ partial/clamped · — ignored).
- Mew-only code: `features/<feature>/mew/*.kt`; upstream files get one-line `// Mew hook` calls.
- Priority: **P0** = high impact, low/medium cost, ship first · **P1** = high impact, higher cost or medium/medium ·
  **P2** = nice-to-have or expensive.

Contents
0. What Mew already has (so we don't rebuild it)
1. Mew signature — how every variant is made "uniquely Mew"
2. Shared knob vocabulary (K-codes)
3. Surfaces A–T (variants + matrices)
4. Presets (6)
5. Priority roll-up & suggested build order
6. Data-model & engineering notes
7. External references

---

## 0. Inventory — what already exists (ground truth from code)

| Area | Already in code | Where |
|---|---|---|
| Nav | Floating jelly pill with drag-to-select, spring thumb, accent glow, label collapse on scroll (`NuvioNavBarScrollState.labelVisibility`), Liquid Glass materials `LIQUID/FROSTED/CLEAR/SOLID` (kyant backdrop; lens needs API 33) | `core/ui/FloatingNavigationBar.kt`, `core/ui/glass/*`, `NavigationBar.kt` |
| Home hero | Upstream styles `FULL_BLEED` / `CARD` (28dp radius, 12dp inset); Mew visual styles `Default / PosterArt / StreamingShowcase` (+ video preview, sound); display modes `Cinematic / Balanced / InfoRich`; compact metadata, ratings, overview, details button, "original Nuvio banner", refresh haptics; pill page indicator (8dp dot → 32dp active); hero stretch on overscroll | `HomeHeroSection.kt`, `home/components/mew/MewHomeHeroSection.kt`, `core/ui/HeroStretchOverscroll.kt` |
| Details | Background `Normal / Cinematic / DominantColor`; Mew `CinematicDetailHeader` (+ content Productions / WhereToWatch / Hidden); hero trailer (delay, unmuted); icon action row; section reorder + tab grouping; episode cards `Horizontal / List`; floating header; poster transition; rating map | `MetaScreenSettingsRepository.kt`, `details/components/*` |
| Cards | Poster width/height/radius (126×189, r12), landscape mode, hide labels, clear-logo on landscape, library badge; depth effect per surface; poster lift / open motion; zoom action overlay | `core/ui/PosterCardStyle*`, `CardDepth*`, `PosterLift.kt`, `PosterOpenMotion.kt` |
| Home extras | Concierge, Smart shelves, Release radar, Quiet home, CloudStream FAB | `HomePremiumSections.kt`, `home/mew/MewCloudStreamHomeFab.kt` |
| Tokens | Space scale s1–s96; radius roles (card 24, poster 12, sheet 24, dialog 28, chip full); type roles labelXs…displayMd | `core/ui/Tokens.kt`, `TypeScale.kt` |

Implication: the nav pill, glass, and hero already have **engines**; Mew Studio mostly needs new *layouts and
behaviours* that reuse them, plus a single settings object to select them. This keeps divergence low.

---

## 1. Mew signature (applies to every variant)

Bingr's look is "alpha on black, art is the color". Copying it would make Mew generic. Five Mew-only motifs,
each cheap, each switchable (K-codes in §2):

1. **Ambient Glow** — the artwork's dominant color (existing `ArtworkDominantColor` / `BrightDominantColor`)
   bleeds as a soft radial light *behind* chrome (nav pill under-glow, hero bottom, details top). Infuse's
   Ambient Mode does this for letterbox bars ([Infuse release notes](https://apps.apple.com/gt/app/infuse/id1136220934?l=en-GB)); Mew does it for UI.
   Cost: one `drawBehind` radial gradient, color animated with `animateColorAsState(tween 600)`. No blur.
2. **Jelly physics** — the existing nav jelly (squash ~1.18×0.92 → settle) becomes the house spring for every
   "selection moves" interaction (segmented filters, chip bars, tab indicators). One spec:
   `spring(dampingRatio = 0.72f, stiffness = 420f)` for position, `0.55f / 600f` for squash.
3. **Tuck, don't vanish** — chrome that hides on scroll *tucks into a nub* (Bingr's fold-to-circle generalised):
   nav → 48dp orb, FAB → 6dp edge tab, search bar → icon. Always a visible, tappable remainder (HIG: don't hide
   navigation without an affordance).
4. **Whisker hairlines** — section separators are 0.5dp lines that fade at both ends (`horizontalGradient(
   transparent, onBg@12%, transparent)`), never full-width rules. Subtle cat reference, zero cost.
5. **Purr haptic** — long-press / peek uses a two-tick soft haptic (`HapticFeedbackType.LongPress` then
   `TextHandleMove` 60ms later). Off when system haptics off. Gated by K12.

---

## 2. Shared knob vocabulary

Knobs are global (apply to all compatible variants) unless a surface overrides them. Every knob has a default
equal to today's behaviour.

| Code | Knob | Values (default **bold**) | Notes |
|---|---|---|---|
| K1 | Glass material | **App setting** / Liquid / Frosted / Clear / Solid | Reuses `LiquidGlassMaterial`. Liquid & Frosted need API 31+, lens API 33+; auto-fallback to Solid. |
| K2 | Motion level | **System** / Full / Reduced / Off | System = read animator duration scale; Reduced = crossfades only, no parallax/scale; Off = snap. |
| K3 | Corner family | **Classic** (current radii) / Sharp (4) / Soft (12) / Round (20) / Squircle (continuous, 16) | Squircle via `AbsoluteSmoothCornerShape`-style path (cache per size). |
| K4 | Density | **Comfortable** / Compact (×0.85 sizes, gutter 16) / Spacious (×1.15, gutter 24) | Multiplier on card widths, row gaps, section top padding. |
| K5 | Ambient Glow | **Off** / Subtle (18% alpha) / Rich (32%) | Signature 1. |
| K6 | Scrim style | **Gradient** / Progressive blur / Frosted half / Flat dim | Progressive blur: single masked backdrop blur on API 31+, else Gradient. |
| K7 | Trailer autoplay | **Off** / Wi-Fi only / Always; + sound on/**off**; + delay 0–5s (**2s**) | Reuses existing showcase preview + `heroTrailerStartDelaySeconds`. |
| K8 | Metadata chips | multiselect: **rating, year, genre** / runtime, certification, seasons, quality, language, studio | Order = selection order. |
| K9 | Title treatment | **Logo→text fallback** / Text only / Logo only (hide if missing) | Clear-logo max-height per variant. |
| K10 | Auto-advance | Off / 5s / **8s** / 12s | Hero / rails that page. Pauses on touch, TalkBack, reduced motion. |
| K11 | Parallax | Off / **Subtle (0.3)** / Deep (0.5) | Scroll-linked `graphicsLayer.translationY` factor. Off when K2 ≤ Reduced. |
| K12 | Haptics | **On** / Off | Selection ticks, purr, snap. |
| K13 | Labels | **Always** / Selected only / Never | Nav, chips, rows. |
| K14 | Accent source | **Theme accent** / Artwork color / Monochrome (white) | Artwork color clamped to WCAG 4.5:1 vs its background via existing `readableDetailContentColor`. |

---

## 3. Surfaces

Each variant lists: **Look** (dp, radii, color roles, type roles) · **From** (borrowed) → **Mew twist** · **Cost** ·
**Knobs** · **Priority**. Color roles: `bg`, `surface`, `surfaceHi` (raised), `onBg@x%`, `accent`, `artTint`
(dominant artwork color). Type roles are `MaterialTheme.nuvio` roles (`titleLg`, `bodySm`…).

### A. Floating navigation pill

Engine: existing `FloatingNavigationBar` (keep; variants are layout + behaviour wrappers in `core/ui/mew/` or
`app/mew/` via one hook where the bar is placed).

- **A0 Classic** — today's pill (64dp track, jelly thumb, glow, labels collapse on scroll).
- **A1 Split Search ("Duo")** — main pill holds Home / Library / Profile; Search detaches as a 56dp circle,
  12dp to the right, same material. Pill height 64, tab width `min(96, (W-32-56-12)/n)`. Thumb 56dp tall,
  radius full, fill `onBg@12%` + 1dp inner top highlight `onBg@8%`.
  From: Bingr tab bar. Twist: on Search screen the circle *expands* (shared-bounds `animateBounds`) into the search
  field at the top — the button becomes the field. Cost: low (layout + one shared element). Knobs K1 K2 K3 K5
  K12 K13. **P0**.
- **A2 Tuck Orb** — on scroll down (>10dp accumulated) the pill folds into a 48dp orb at bottom-left showing the
  current tab icon; Search (if split) collapses into it (scale 0.6 + fade). Scroll up 6dp, reaching top, or tapping
  the orb unfolds. Fold = animated `clip` rounded-rect from full width → 48dp + translateX, spring
  (0.85, 380). From: Bingr fold-to-nub. Twist: orb keeps a 2dp progress ring of the page scroll (where you are
  in Home), and long-press on the orb opens a radial quick-jump (tabs fanned 72° above, 48dp targets).
  Cost: medium (clip animation must use `graphicsLayer { clip = true; shape = … }` — no relayout per frame).
  Knobs K1 K2 K5 K12. TalkBack: orb = "Open navigation, Home". **P0**.
- **A3 Dock Rail ("Shelf")** — full-width docked bar 72dp, no float, top whisker hairline, content scrolls
  under a 24dp scroll-edge fade (not a hard border). Selected tab = 4dp-tall accent bar *above* the icon that
  jelly-slides; labels always visible. For users who want a stable, Android-native bottom bar and max contrast.
  From: Material/Infuse iPhone. Twist: whisker hairline + jelly bar. Cost: low. Knobs K1 (Solid/Frosted only)
  K3 — K13. **P1**.
- **A4 Context Stack** — Classic pill plus a contextual 32dp sub-pill floating 10dp above it with second-level
  destinations of the current tab (Home: Movies | Series | Anime | Live; Library: Watchlist | History |
  Downloads). Sub-pill chips 12.5sp semibold, separated by 1×14dp `onBg@15%` dividers; appears with rise-in
  (translateY 12→0, 400ms ease-out-expo), hides with the A2 fold. From: Bingr contextual chip. Twist: the sub-pill
  remembers the last chosen sub-filter per tab and the jelly thumb also lives in it. Cost: medium (needs real
  sub-destinations; Home filters must map to existing catalog type filters — no fake routes). Knobs K1 K2 K12
  K13. **P1**.
- **A5 Lens Tabs (icon-only, magnifier)** — 56dp icon-only pill, no labels ever; the thumb is a Liquid Glass
  *lens* that magnifies the icon under it by 1.15×; dragging across shows the label in a 24dp tooltip bubble
  above the finger. From: iOS 26 Liquid Glass tab bar ([Apple newsroom](https://www.apple.com/in/newsroom/2025/06/apple-tv-brings-a-beautiful-redesign-and-enhanced-home-entertainment-experience/)). Twist: bubble tinted by K5 glow.
  Cost: high on API 33+ (RuntimeShader lens exists already in `LiquidGlass`), fallback to A0 thumb below 33.
  Knobs K1(Liquid forced, else fallback) K2 K12. **P2**.
- **A6 Edge Side-Rail (one-hand)** — for tall phones: a vertical 56dp pill docked to the right (or left, mirror
  setting) edge at 62% screen height, icons stacked 56dp apart; swipe along the rail to scrub tabs (jelly
  vertical). From: Bingr desktop sidebar, translated for thumbs. Twist: auto-hides to a 6dp edge tab (Tuck).
  Cost: medium; must not conflict with system back-gesture zone — place 16dp inset and use
  `Modifier.systemGestureExclusion` only on the 56dp rail. Knobs K1 K2 K12 K13(no). **P2**.

Matrix (A):

| Knob | A0 | A1 | A2 | A3 | A4 | A5 | A6 |
|---|---|---|---|---|---|---|---|
| K1 glass | ✓ | ✓ | ✓ | ◐ | ✓ | ◐ | ✓ |
| K2 motion | ✓ | ✓ | ✓ (fold becomes fade at Reduced) | ✓ | ✓ | ✓ | ✓ |
| K3 corners | — (pill) | — | — | ✓ | — | — | — |
| K5 glow | ✓ | ✓ | ✓ | ◐ | ✓ | ✓ | ✓ |
| K12 haptics | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K13 labels | ✓ | ✓ | ✓ | — (always) | ✓ | — (never) | — |
| Combines with A2 fold | ✓ | ✓ | n/a | — | ✓ | ✓ | own tuck |

Per-surface knobs: *Hide on scroll* (Never / Labels only [A0 today] / Fold to orb), *Search placement*
(In pill / Detached / Top bar), *Tab order*, *Show profile avatar as tab icon* (Bingr uses the avatar).

### B. Home hero (layout of the hero block inside the feed)

Engine: `HomeHeroSection` / `MewHomeHeroSection`. New layouts go in `home/components/mew/hero/*` and are
dispatched from the existing Mew hero entry point.

- **B0 Classic** — today (FULL_BLEED or CARD × Default/PosterArt/StreamingShowcase × display mode).
- **B1 Marquee (Bingr-style bottom-left)** — height `min(0.72×viewport, 640dp)`, edge-to-edge, art aligned top.
  Copy block bottom-left, width 85%, bottom padding = nav height + 26dp: clear-logo max-h 64dp, meta line
  (`labelSm`, `onBg@90%`, `·` at 30%), overview 3 lines `bodySm @70%`, actions row: 48dp solid `onBg` Play
  circle (icon `bg`) + 40dp glass pill "Details" + 40dp glass round "+" (watchlist). Trailer 40dp glass button
  bottom-right. Scrim: K6 (Progressive blur on bottom 55%). Horizontal pager with snap.
  From: Bingr hero. Twist: K5 glow rises from the bottom edge in `artTint` and crossfades between pages
  (600ms); first launch shows a 1-time "swipe" hint (8dp nudge). Cost: low–medium. Knobs K2 K5 K6 K7 K8 K9
  K10 K11 K14. **P0**.
- **B2 Filmstrip** — hero 60% viewport + a 56dp-tall thumbnail strip overlapping its bottom (thumbs 88×50dp,
  radius 8, 8dp gap; active = 2dp `onBg` ring + scale 1.08, inactive 50% alpha). Tapping a thumb jumps; the
  strip auto-centres active (`animateScrollToItem` with offset). From: Bingr desktop filmstrip. Twist: strip
  thumbs show a 2dp progress bar for auto-advance (K10) — progress is the indicator; no dots. Cost: medium
  (extra small images — use `w300` TMDB backdrops). Knobs K2 K6 K8 K9 K10 K14. **P1**.
- **B3 Deck (stacked cards)** — 3 hero cards stacked like a deck: front card 88% width, aspect 4:5, radius 28;
  next two peek 12dp/24dp below and are scaled 0.94/0.88 with 60%/35% alpha. Swipe left/right flings the front
  card off (rotation ±8°, velocity-projected) and the next card springs forward. From: Netflix "Top Picks"
  cards. Twist: Tuck physics + purr haptic on the throw; swipe up on the card = open details (shared element).
  Cost: medium (custom `pointerInput` + `Animatable` offsets; only 3 images composed). Knobs K2 K3 K5 K8 K9
  K12 K14. **P1**.
- **B4 Spotlight Split** — art occupies the top 58% as a *poster* (2:3, 62% width, centred, radius 20,
  shadow 24dp `bg@60%`) floating over a blurred/zoomed copy of itself as backdrop (scale 1.4, blur 40 or K6
  fallback = 50% dim + dominant-color fill). Title (`titleLg`, 2 lines, centred), chips, Play. Pager below.
  From: Apple TV app cinematic poster art ([9to5Mac](https://9to5mac.com/2025/07/16/apples-tv-app-gets-fresh-design-in-ios-26-and-tvos-26-heres-whats-new/)). Twist: poster tilts ≤4° with the pager offset
  (3D `rotationY`), and the backdrop colour drifts with K5. Cost: medium; backdrop blur API 31+ only, else
  dominant-colour wash (free). Knobs K2 K3 K5 K6 K8 K10 K11 K14. **P1**.
- **B5 Editorial Headline** — no full-bleed image. A 280dp block: eyebrow (`labelXs`, caps, tracking 0.14em,
  `accent`) e.g. "TONIGHT · NEW EPISODE", headline `displaySm` 2 lines, 1-line reason ("Because you watched
  …" from Concierge data), then a horizontally scrolling row of 3 landscape cards (240×135, radius 12).
  From: Apple TV "Up Next" + Disney+ badges ([Disney+](https://www.disneyplus.com/explore/articles/disney-plus-app-redesign-new-features)). Twist: content is real Concierge /
  Release Radar data (already computed in `HomePremiumModels`) — no new data source. Cost: low (no big image,
  great for low-end). Knobs K3 K4 K8 K14. **P0** (cheap, very different).
- **B6 Mosaic** — a 2×2 asymmetric grid hero (one 2:3 tall tile left 56% width, two 16:9 tiles stacked right,
  one wide 21:9 tile under), 6dp gaps, radius 16; each tile = a hero item with clear-logo only. Tiles
  cross-fade content every K10. From: Disney+ brand row / editorial grids. Twist: tapping a tile expands it
  to full hero (shared bounds) before navigating. Cost: medium (4 images). Knobs K2 K3 K4 K9 K10. **P2**.

Matrix (B):

| Knob | B0 | B1 | B2 | B3 | B4 | B5 | B6 |
|---|---|---|---|---|---|---|---|
| K2 motion | ✓ | ✓ | ✓ | ✓ (throw → crossfade) | ✓ | ✓ | ✓ |
| K3 corners | ◐ (card style) | — | ✓ thumbs | ✓ | ✓ | ✓ | ✓ |
| K5 glow | — | ✓ | ✓ | ✓ | ✓ | — | — |
| K6 scrim | — | ✓ | ✓ | ◐ | ✓ | — | — |
| K7 trailer | ✓ (Showcase) | ✓ | ✓ | — | ◐ (in poster) | — | — |
| K8 meta | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | — |
| K9 title | ✓ | ✓ | ✓ | ✓ | — (text) | — (text) | ✓ (logo) |
| K10 auto-advance | ✓ | ✓ | ✓ | — | ✓ | — | ✓ |
| K11 parallax | ✓ | ✓ | ✓ | — | ✓ | — | — |
| Existing display mode (Cinematic/Balanced/InfoRich) | ✓ | ✓ maps to overview on/off | ✓ | — | ✓ | — | — |

Per-surface knobs: *Height* (Short 52% / Standard 72% / Tall 85% viewport, clamped 360–720dp), *Item count*
(5/8/10), *Actions* (Play+Details / Play+Watchlist / Details only), *Indicator* (dots / bar / strip / none).

### C. Cinematic hero (immersive, first-viewport takeover modes)

These are "full-screen" behaviours, an evolution of today's `StreamingShowcase` + `Cinematic` display mode.
They own the first viewport; rows start below the fold. Chosen separately from B (B = layout in feed; C =
immersive takeover; when a C variant is active, B is disabled — see matrix).

- **C0 Classic Showcase** — today's StreamingShowcase (+ video preview).
- **C1 Curtain** — hero fills 100% viewport; on first scroll the hero *doesn't* scroll away — it scales to 0.92,
  rounds to radius 28 and dims to 40% while rows slide up over it like a sheet (rows container has top radius
  24, `bg`). Past 1 viewport it releases. From: iOS sheet presentation. Twist: the hero keeps playing muted
  behind the "sheet" peek (12dp of it visible). Cost: medium (nested scroll connection, graphicsLayer only).
  Knobs K2 K5 K7 K8 K9. **P1**.
- **C2 Trailer Loop ("Living Poster")** — muted trailer starts after K7 delay, cropped to 9:16 with art-safe
  centre; a 2dp progress hairline at the bottom; tap = toggle sound; swipe up = details; double-tap = add to
  list (heart burst 300ms). Falls back to Ken Burns still (scale 1→1.08 over 12s, linear) when no trailer or
  data-saver. From: Disney+ hero video, Netflix Clips ([The Verge](https://www.theverge.com/streaming/920179/netflix-vertical-video-feed-mobile-app-ui)). Twist: sound toggle chip shows
  equaliser bars tinted K5. Cost: high (video decoder on home; must pause on scroll-out, on lifecycle pause and
  in battery saver). Knobs K2 K5 K7(required) K8 K9 K12. **P1**.
- **C3 Reel (vertical pager)** — first viewport is a vertical `VerticalPager` of 5 hero items, each full height;
  swipe up = next title, the last page "lands" into normal rows. Right-side 48dp action stack (Play, +, Info,
  Share). From: Netflix Clips vertical feed ([Netflix](https://about.netflix.com/en/news/introducing-exciting-new-ways-to-find-and-enjoy-your-next-favorite-on-mobile)). Twist: page dots are vertical *whiskers* at the
  right edge (3×16dp lines). Cost: medium (nested vertical paging inside a LazyColumn needs a nested-scroll
  hand-off; spike first). Knobs K2 K7 K8 K9 K12. **P2**.
- **C4 Spotlight Fade (focus-pull)** — still art; as the user scrolls, the art *depth-of-field* pulls: background
  dims & scales 1→1.06, the clear-logo stays pinned and shrinks into the top bar (logo becomes the collapsed
  title at 28dp height). From: Apple TV app collapsing logo. Twist: logo picks up K14 accent on collapse.
  Cost: low–medium (scroll-linked graphicsLayer; no blur needed). Knobs K2 K5 K9 K11. **P0**.
- **C5 Title Card ("Opening Credits")** — black screen, art fades in over 900ms from 0→100% with a 1.04→1 scale,
  then title text (not logo) types in as two lines of `displayMd` with letter-spacing animating 0.2em→-0.01em;
  genre line beneath. Only on app cold start or pull-to-refresh, never on tab return. From: film title cards.
  Twist: honours K2 (Reduced: plain 200ms fade). Cost: low. Knobs K2 K8 K9. **P2**.
- **C6 Ambient Stage** — art is shown as a centred 16:9 card (radius 20, 92% width) on a field filled by its
  own blurred, colour-boosted extension (Infuse Ambient Mode for UI). Copy under the card, centred. From:
  Infuse ambient bars. Twist: the field breathes (alpha 0.85↔1, 6s) unless K2 Reduced. Cost: low with
  colour-wash fallback; blur only API 31+. Knobs K2 K3 K5(forced on) K6 K8. **P1**.

Matrix (C):

| Knob | C0 | C1 | C2 | C3 | C4 | C5 | C6 |
|---|---|---|---|---|---|---|---|
| K2 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K3 | — | ✓ (curtain radius) | — | — | — | — | ✓ |
| K5 | ◐ | ✓ | ✓ | — | ✓ | — | forced |
| K6 | ✓ | ✓ | ✓ | ✓ | ◐ | — | ✓ |
| K7 | ✓ | ✓ | required | ✓ | — | — | — |
| K9 | ✓ | ✓ | ✓ | ✓ | logo required (text fallback) | text only | ✓ |
| B-variant active at same time | — | — | — | — | — | — | — |

Rule: C ≠ None ⇒ B selector greys out with "Cinematic hero in use". Auto-falls back to B0 when Data Saver or
`isLowRamDevice`.

### D. Details-page hero

Engine: `DetailHero`, `CinematicDetailHeader`, `DetailFloatingHeader`. New heroes in `details/mew/hero/*`.

- **D0 Classic** — today (Normal / Cinematic / DominantColor background, optional cinematic header).
- **D1 Fixed Backdrop + Frosted Half** — backdrop fixed (does not scroll, 70% viewport, min 500dp); content
  scrolls over it; a dim layer fades 0→70% across the first 400dp scroll; lower 66% of the backdrop gets a
  frosted layer (blur 26, saturation 1.35, brightness 0.62, masked gradient) or fallback 3-stop gradient
  `bg@0 → bg@60 (40%) → bg (100%)`. Copy bottom-left (16dp gutter): logo max-h 72, meta line, 3-line overview,
  genres as `|`-separated links (tap → genre browse), actions 48dp. From: Bingr details. Twist: K5 glow behind
  the action row; genre links use jelly underline on press. Cost: medium (one blur layer; fixed-backdrop is
  just not putting the image in the LazyColumn). Knobs K2 K5 K6 K7 K8 K9 K11 K14. **P0**.
- **D2 Poster Lift** — compact 280dp backdrop band, poster card (2:3, 120dp wide, radius 12, shadow) overlaps the
  band's bottom by 60dp at left; title + meta sit to the right of the poster. The poster is the shared element
  from the tapped card (existing `posterTransitionEnabled` engine). From: Letterboxd / Infuse. Twist: poster has
  K3 corners and a 1dp `onBg@8%` rim. Cost: low. Knobs K2 K3 K8 K9. **P0**.
- **D3 Centered Theatre** — 16:9 trailer/backdrop *card* at top (inset 16dp, radius 20) with a play glyph; under
  it centred logo (max-h 80), centred meta chips, full-width 52dp Play button (radius full, `onBg`/`bg`),
  secondary icon row (Watchlist, Download, Trailer, Share) 48dp each, labels `labelXs`. From: Apple TV / Disney+
  mobile details. Twist: the card glows with K5 and pressing Play morphs the button into the player transition.
  Cost: low. Knobs K2 K3 K5 K7 K8 K9 K14. **P1**.
- **D4 Immersive Scrub** — full-height backdrop (100%); the copy block is collapsed to logo + Play; dragging the
  copy block upward (or scrolling) reveals overview/meta progressively — scroll fraction drives alpha/translate
  of each line (staggered 40ms equivalent in scroll distance). From: Apple TV app product page. Twist: one-time
  "lift" hint chevron with purr. Cost: medium. Knobs K2 K6 K7 K9 K11. **P1**.
- **D5 Split Panel (tablets/landscape, also phones in landscape)** — left 42% = poster+actions in a glass panel
  (K1), right 58% = backdrop with meta overlaid; on phones portrait degrades to D2. From: Bingr desktop
  sidebar layout. Twist: panel tint K5. Cost: medium. Knobs K1 K3 K5 K8. **P2**.
- **D6 Color Field** — no image hero at all: page background = artwork dominant colour gradient (top `artTint`
  @100% → `bg` at 480dp), poster small (96dp) top-left, big text title `displaySm`. Fast, readable, unique.
  From: Spotify-style album pages. Twist: K14 accent forced to Artwork. Cost: very low. Knobs K3 K8 K9. **P0**.

Matrix (D):

| Knob | D0 | D1 | D2 | D3 | D4 | D5 | D6 |
|---|---|---|---|---|---|---|---|
| K1 | — | — | — | — | — | ✓ | — |
| K2 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K3 | — | — | ✓ | ✓ | — | ✓ | ✓ |
| K5 | ◐ | ✓ | — | ✓ | ✓ | ✓ | forced |
| K6 | — | ✓ | ◐ | — | ✓ | — | — |
| K7 | ✓ | ✓ | — | ✓ | ✓ | — | — |
| K11 | ✓ | ✓ (fixed = max) | ✓ | — | ✓ | — | — |
| Existing background mode | ✓ | overrides | ✓ | ✓ | overrides | ✓ | overrides |
| Cinematic header content (Productions/WhereToWatch) | ✓ | ✓ below copy | ✓ | ✓ | — | ✓ | ✓ |

### E. Metadata layout (shared by hero B/C and details D)

One composable `MewMetaLine(style, items)`; items from K8.

- **E0 Classic** — today's chips / compact meta rows (`HomeHeroMetaRows`).
- **E1 Dot Line** — single line `labelSm` semibold: `★ 6.5 · 2026 · PG-13 · 2h 32m`; separators `onBg@30%`
  6dp margins; tabular numerals; overflow drops lowest-priority item rather than ellipsis. From: Bingr.
  Cost: trivial. **P0**.
- **E2 Glass Chips** — 24dp chips, radius full, `onBg@10%` fill + 0.5dp `onBg@15%` rim, `labelXs` medium; rating
  chip uses IMDb/TMDB mark. Max one row, horizontally scrollable with fade edge. Cost: trivial. **P0**.
- **E3 Spec Table** — two-column mini table (label `labelXs @50%` caps / value `bodySm`), 4 rows max: Rated,
  Runtime, Genre, Studio. For InfoRich lovers; details page only (too tall for hero). From: Infuse info pane.
  Cost: low. **P1**.
- **E4 Score Badges** — ratings promoted to 40dp square badges (source logo 14dp + score `titleSm`), row of up to
  4 (IMDb, TMDB, RT, Metacritic — only those actually returned by the existing OMDb/TMDB data); other meta
  falls back to E1 below. Cost: low. **P1**.
- **E5 Ticker** — one line that auto-crossfades between meta groups every 3s (Year·Runtime → Genres → Ratings),
  pausable; reduced-motion = static E1. Very compact for hero. Cost: low. **P2**.
- **E6 Eyebrow + Line** — caps eyebrow above the title (`labelXs`, tracking 0.14em, `accent`): "SERIES · 3
  SEASONS" or "NEW EPISODE FRIDAY" (from Release Radar), with E1 beneath the title. From: Bingr sheet eyebrow,
  Disney+ badges. Cost: low. **P0**.

Matrix (E): all variants take K8 (items) and K14 (accent for rating/eyebrow). E3 only on D; E5 only on B/C;
E4 needs ratings ≥2 sources, else renders E1.

| Variant | Home hero B | Cinematic C | Details D | Cards (G3 info) |
|---|---|---|---|---|
| E0 | ✓ | ✓ | ✓ | — |
| E1 | ✓ | ✓ | ✓ | ✓ |
| E2 | ✓ | ✓ | ✓ | — |
| E3 | — | — | ✓ | — |
| E4 | ◐ (2 badges) | ◐ | ✓ | — |
| E5 | ✓ | ✓ | — | — |
| E6 | ✓ | ✓ | ✓ | — |

### F. Details-page design (body structure under the hero)

Engine: section list + `tabLayout` + reorder already exist (`MetaScreenSectionKey`). Variants re-skin the
container, not the sections' data.

- **F0 Classic** — today's stacked sections (optional tab groups).
- **F1 Rail Stack (Bingr)** — every section is a titled horizontal rail: section title `titleMd`, 56dp top
  spacing, actors as 112dp 2:3 portrait cards radius 12 (name `bodySm` medium, role `labelXs @50%`), collection
  as a 200dp banner (radius 16, backdrop @80%, left scrim, glass "View collection" pill). Cost: low. **P0**.
- **F2 Segmented Tabs (sticky)** — under the hero, a sticky 40dp segmented control (Episodes | More like this |
  Cast | Details | Comments) with jelly thumb; swiping horizontally on content switches tabs (`HorizontalPager`).
  Uses existing tab-group data. From: Netflix/Disney+ details tabs. Twist: segmented control tucks into the
  floating header when stuck. Cost: medium. **P0**.
- **F3 Card Stack** — each section lives in its own rounded surface card (radius 24, `surface`, 16dp inset,
  12dp gap), collapsible headers (chevron rotates 180°, spring). Calm, settings-like, great for long series
  pages. Cost: low. **P1**.
- **F4 Story Scroll** — long-form editorial: overview as a pull-quote (`titleMd`, 20sp, 1.4 lh, with a 3dp
  accent bar), then alternating full-width image/text blocks (backdrops from the existing image list) between
  sections. Movies only; series fall back to F2. Cost: low–medium (images already fetched). **P2**.
- **F5 Bottom Sheet Details** — details open as a draggable sheet over the previous screen (detents 55% / 92%),
  hero inside the sheet, background screen scaled 0.94 and dimmed (iOS card presentation). Quick peek from
  Home, full page on second detent. From: Apple TV app, iOS sheets. Twist: Tuck physics with velocity handoff.
  Cost: high (navigation semantics; back handling; must be its own route variant). **P2**.
- **F6 Season Hub (series-first)** — for series the season/episode navigator becomes the page's spine: sticky
  season pills under the hero, episodes as 16:9 rows with progress, all other sections behind a "More" chip
  row at the end. Movies → F1. Cost: medium (reuses `DetailSeriesContent`, `DetailEpisodeNavigator`). **P1**.

Matrix (F):

| Knob | F0 | F1 | F2 | F3 | F4 | F5 | F6 |
|---|---|---|---|---|---|---|---|
| K2 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K3 | ◐ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K4 density | ✓ | ✓ | ✓ | ✓ | — | ✓ | ✓ |
| Section reorder/enable (existing) | ✓ | ✓ | ✓ (= tab order) | ✓ | ◐ | ✓ | ◐ |
| Episode card style (existing Horizontal/List) | ✓ | ✓ | ✓ | ✓ | — | ✓ | forced Horizontal-16:9 |
| Works with D1–D6 | all | all | all | all | D1 D4 D6 | D2 D3 D6 | all |

### G. Poster cards

Engine: `PosterCardStyle*` (size/radius already user-set) + `CardDepth` + `PosterLift`. Variants change what
is *around/on* the image.

- **G0 Classic** — today (126×189, r12, label below, library badge).
- **G1 Ringed (Bingr)** — no shadow; 1dp ring `onBg@5%` (pressed `onBg@20%`, focused `onBg@60%`); title
  `bodySm` semibold below (1 line), meta `labelXs @50%` `★ 6.9 · 2026 · Movie`. Press = translateY −4dp spring.
  Cost: trivial. **P0**.
- **G2 Clean (art only)** — no text, no ring, radius per K3; title only for TalkBack; a 3dp progress bar
  inset at the bottom when partially watched. Max density, Apple-TV-poster feel. Cost: trivial. **P0**.
- **G3 Info Overlay** — text over the image's bottom 36%: gradient `bg@0→85%`, title `labelSm` semibold 2 lines,
  E1 meta. Good for posters without baked titles (CloudStream thumbs). Cost: low. **P0**.
- **G4 Badge Corners** — G1 + up to two corner badges, 18dp: top-left status (NEW / FINALE / NEW EP — from
  Release Radar data), top-right quality/rating. Badge = radius 6, `bg@70%` + `onBg` `labelXs` bold. From:
  Disney+ "Season Finale" badges ([Tom's Guide](https://www.tomsguide.com/entertainment/disney-plus/disney-plus-gets-a-major-redesign-heres-whats-changing)). Cost: low (data exists). **P1**.
- **G5 Glass Footer** — label lives in a 36dp frosted strip *inside* the card bottom (K1 material, Solid
  fallback `bg@60%`). Reads as Liquid Glass poster art (Apple TV iOS 26). Cost: medium if real blur per card →
  **use Solid fallback by default in lists**; real glass only when ≤12 visible. **P2**.
- **G6 Tilt Peek** — G2 visuals + long-press opens a 1.6× peek preview (poster tilts ±6° following the finger,
  backdrop fades in behind, quick actions under it: Play, +, Details) — extends existing zoom overlay.
  Twist: purr haptic. Cost: medium. **P1**.

Matrix (G):

| Knob | G0 | G1 | G2 | G3 | G4 | G5 | G6 |
|---|---|---|---|---|---|---|---|
| Size/radius (existing) | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K1 | — | — | — | — | — | ✓ | ◐ (peek bg) |
| K2 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K3 | ✓ (overrides radius if not Classic) | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| K8 meta | — | ✓ | — | ✓ | ✓ | ✓ | — |
| K13 labels | ✓ (= hideLabels) | ✓ | — never | — overlay | ✓ | ✓ | — |
| Depth effect (existing) | ✓ | ◐ (ring replaces shadow) | ✓ | ✓ | ✓ | ✓ | ✓ |

### H. Carousels / rows

Engine: `HomeCatalogRowSection`, `ShelfComponents`. Variant = row container.

- **H0 Classic** — today's titled LazyRow.
- **H1 Bleed Rail** — row scrolls edge-to-edge, first card aligned to gutter via contentPadding; header
  `titleSm` 18sp semibold `onBg@90%` + "View all" `labelSm @50%` right-aligned with press underline; snap to
  card start (`rememberSnapFlingBehavior`). Cost: trivial. **P0**.
- **H2 Top 10 Numerals** — for any row flagged "trending/popular": big rank numeral (112sp, heavy display font,
  scaleX 1.2, vertical gradient `onBg → transparent` clipped to glyph, or 2dp outline stroke) overlapping the
  110dp poster by −10dp. Twist: numerals use a Mew-chosen font (see Q) and stroke in K14 accent.
  From: Bingr/Netflix Top 10. Cost: low (TextStyle with Brush). **P0**.
- **H3 Chip-Filtered Row** — header + a 36dp chip bar (sub-genres / types / years) above a landscape row; chip
  switch crossfades the row (no relayout jump: keep height). Chips come from data the catalog supports
  (Stremio `extra` genre filter) — hide bar if none. From: Bingr genre rows. Cost: medium. **P1**.
- **H4 Hero Row (Featured first)** — first item is a wide 16:9 card (300×169), rest are posters; the wide card
  autoplays trailer muted when ≥70% visible and K7 on. From: Disney+/Apple TV "featured shelf". Cost: medium.
  **P1**.
- **H5 Pager Shelf (one-up)** — row becomes a `HorizontalPager` with 84% page width, 12dp page spacing, scale
  0.92 for off-centre pages and 0.6 alpha; dots below. Cinematic, few items (max 10). Cost: low. **P1**.
- **H6 Grid Peek (2 rows)** — two-row horizontal grid (`LazyHorizontalGrid`, rows=2) of 96dp posters, shows 2×
  more titles per screen (Apple TV iOS 26 goal "more content on-screen" — [9to5Mac](https://9to5mac.com/2025/09/15/apple-releases-tvos-26-software-update-for-apple-tv-heres-whats-new/)).
  Cost: low. **P1**.
- **H7 Stacked Fan** — like a hand of cards: posters overlap by 40%, the centred one at full scale, neighbours
  rotate ±4° and scale 0.9; scroll spreads them. Cost: medium (graphicsLayer per item from scroll offset).
  **P2**.

Matrix (H):

| Knob | H0 | H1 | H2 | H3 | H4 | H5 | H6 | H7 |
|---|---|---|---|---|---|---|---|---|
| Card variant G* | ✓ | ✓ | ◐ (G2/G1 only) | landscape I* | ✓ | ✓ | ◐ (no G3 text) | G2 |
| K2 | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ (fan → flat) |
| K4 | ✓ | ✓ | ✓ | ✓ | ✓ | — | ✓ | — |
| K7 | — | — | — | — | ✓ | ◐ | — | — |
| Snap | — | ✓ | ✓ | ✓ | ✓ | page | ✓ | ✓ |

Per-row override: each catalog row can pick H-variant in Home catalog settings (extends existing
`HomeCatalogRowPlacement`), else global default.

### I. Landscape cards / Continue watching

- **I0 Classic** — today's continue-watching card.
- **I1 Progress Underline** — 240×135 radius 12, 3dp accent progress bar under the image (not on it), title
  `bodySm` + "S2 · E5 · 23m left" `labelXs @50%`. Cost: trivial. **P0**.
- **I2 Resume Overlay** — big 40dp glass play circle centre + remaining time chip top-right; one tap resumes
  directly (skips details) — matches Smart Resume. Cost: low. **P0**.
- **I3 Episode Still + Logo** — episode still with series clear-logo bottom-left (max-h 28), progress as a
  2dp line across the full bottom edge. Cost: low. **P1**.
- **I4 Compact List** — vertical list block (max 4) of 72dp rows: 112×63 thumb, title, progress ring 20dp at
  right. For heavy watchers. Cost: low. **P1**.
- **I5 Spotlight Resume** — the most recent item rendered as a 92%-width 16:9 card with backdrop + "Resume
  S2E5" 48dp pill, rest as I1 rail. Cost: low. **P1**.

Knobs: K2 K3 K4 K14 on all; blur-unwatched (existing) on all.

### J. Search & discovery

- **J0 Classic**.
- **J1 Sticky Field + Segmented** — sticky header with top gradient (`bg → bg@70% → 0`), 56dp field radius 16
  `surface`, rim `onBg@7%` (focused `onBg@20%`); segmented All | Movies | Series | Anime with jelly thumb;
  empty query = Trending grid (2–3 cols). From: Bingr /explore. Cost: low. **P0**.
- **J2 Bottom Search (thumb-reach)** — field pinned above the nav (or replaces the Duo search circle A1),
  results grow upward; keyboard pushes field via `imePadding`. From: iOS 26 Safari/Apple TV bottom search.
  Cost: medium. **P1**.
- **J3 Discovery Grid First** — before typing: big 2-col tiles of Genres/Languages/Studios (K-section) with
  recent searches as chips; typing morphs into results. Cost: low (reuses K tiles). **P0**.
- **J4 Live Preview Results** — results list of 96dp rows (poster 64×96, title, E1 meta, 2-line overview)
  instead of a grid; top result gets a landscape hero card. Cost: low. **P1**.
- **J5 Filter Sheet** — "Filters" pill opens a sheet: type, genre multi-select, year range slider, rating ≥,
  language, sort; active filters shown as removable chips. Only filters the add-ons/TMDB actually support.
  Cost: medium. **P1**.

Knobs: K1 (header glass), K2, K3, K4, K13.

### K. Category / genre / language browsing

Today there's `TmdbEntityBrowseScreen` (companies/networks) and catalog genre filters; no dedicated hub.

- **K0 Classic** (no hub; existing entry points).
- **K1 Tile Rails Hub** — "Browse" screen: rows Genres / Languages / Studios / Networks, each 160×90 tiles radius
  8, background = top title backdrop for that genre (fetched from the first catalog page) + 50% scrim + label
  `titleSm`. From: Bingr /categories. Twist: tile tint = genre colour hash → K5 glow. Cost: medium (image per
  tile; cache). **P1**.
- **K2 Colour Blocks (no images)** — 2-col grid of 72dp blocks with a hand-tuned colour per genre and a white
  glyph; zero image cost, instant. Cost: very low. **P0**.
- **K3 Language Wheel** — languages as a horizontal chip row with native-script labels (हिन्दी, தமிழ், 日本語) —
  important for Mew's audience; selecting filters all rows on Home ("Home in Tamil"). Cost: low (TMDB
  `with_original_language` only where catalog supports it). **P1**.
- **K4 Mood Cards** — curated combos ("Late-night thrillers", "Feel-good anime") = genre+year+rating presets,
  displayed as 3:4 cards with a collage of 3 posters. Cost: medium. **P2**.
- **K5 A–Z Index** — full-screen list with a right-edge fast-scroller (letters 12sp, jelly bubble). Power users.
  Cost: low. **P2**.

### L. Studios & collections

- **L0 Classic** (`HomeCollectionRowSection`, `DetailProductionSection`).
- **L1 Logo Tiles** — studio logos centred on `surface` 160×90 tiles radius 12, logo max 60% width, monochrome
  white (tinted to brand colour on press). Cost: low. **P0**.
- **L2 Collection Banner** — details-page "Part of the X Collection" banner, 200dp, radius 16 (Bingr). **P0**.
- **L3 Collection Timeline** — collection page shows films on a horizontal timeline (year ticks, watched check),
  "Play in order" CTA. Cost: medium. **P1**.
- **L4 Brand Row** — Disney+-style row of studio tiles that cycle the studio's latest title backdrop every K10
  behind the logo ([Disney+](https://www.disneyplus.com/explore/articles/disney-plus-app-redesign-new-features)). Cost: medium. **P2**.
- **L5 Studio Page Hero** — studio page opens with a colour-field hero (D6 technique, brand colour) + logo, then
  H-rails "Popular / New / Top rated" for that company. Cost: medium. **P2**.

### M. FAB / quick actions

Existing: CloudStream home FAB.

- **M0 Classic**.
- **M1 Back-to-top Orb** — 44dp `surfaceHi@90%` circle, rim `onBg@10%`, shadow 0/8/24 `bg@45%`, appears after
  1.5 viewports scrolled at bottom-right above nav; tap = animated scroll to top + hero re-expand. (Bingr.)
  Cost: trivial. **P0**.
- **M2 Speed Dial** — 56dp FAB expands vertically into 3 labelled 44dp actions (Random pick, Continue last,
  Search), stagger 30ms, scrim `bg@40%`. Cost: low. **P1**.
- **M3 Shuffle ("Surprise me")** — 48dp dice FAB: picks a random title from visible catalogs weighted by
  rating, shows a 1s card shuffle, then opens details. Cost: low. **P1**.
- **M4 Edge Tab (Tuck)** — the FAB is a 6dp×48dp tab on the right edge; drag it out to reveal actions. Never
  covers content. Cost: medium. **P2**.
- **M5 Merge into Nav** — no FAB; the action becomes a 4th circle next to the nav (A1 slot). Cost: low. **P1**.

### N. Skeletons & empty states

- **N0 Classic** (`HomeSkeletonLoading` shimmer).
- **N1 Breathing Alpha** — no shimmer sweep: blocks `onBg@7%` breathe 1 → 0.42 → 1 over 1.8s, per-card delay
  +65ms, per-element +40ms; Reduced motion = static. Skeletons mirror the *chosen* variants (H2 numerals, B1
  hero copy, etc.). From: Bingr `skel`. Cost: trivial, cheaper than shimmer (no gradient per frame). **P0**.
- **N2 Art-Tinted Placeholders** — once item metadata arrives but images haven't, fill posters with the
  TMDB-provided dominant colour if available, else hash of title → hue at 18% sat. Cost: low. **P1**.
- **N3 Progressive Reveal** — rows fade in (600ms) as they load instead of popping; already-visible rows never
  reflow (reserve height). Cost: low. **P0**.
- **N4 Friendly Empty** — empty/error states use a 120dp line-art cat glyph (Mew), one sentence, one action
  pill (Retry / Add catalog / Clear filters). Cost: low (one vector). **P0**.
- **N5 Offline Poster Wall** — when offline, Home shows a dimmed wall of cached posters with a glass card
  "You're offline — Downloads still work" + Downloads button. Cost: low (existing `NetworkOfflineCard`). **P1**.

### O. Scroll-responsive / collapsing chrome

- **O0 Classic** (labels collapse; floating header on details).
- **O1 Fold to Orb** — A2 behaviour for any chrome (nav + FAB + top actions).
- **O2 Scroll-edge fade** — where content passes under floating chrome, a 24dp gradient/blur mask fades it
  (top and bottom) — replaces hard bars. HIG "scroll edge effect" ([Apple newsroom on Liquid Glass](https://images.apple.com/qa/newsroom/2025/09/new-versions-of-apples-software-platforms-are-available-today/)).
  Cost: low. **P0**.
- **O3 Logo-to-title** — C4: hero clear-logo shrinks into the top bar on details/home. **P0** (shared w/ C4).
- **O4 Immersive (all chrome hides)** — after 2s of no touch while scrolled, everything except content fades
  to 0; any touch restores. For "poster wall" browsing. Cost: low. **P2**.
- **O5 Header Tint Follow** — floating header background takes the K5 artwork tint as you scroll past the
  hero (alpha 0→85% over 200dp). Cost: low. **P1**.

### P. Sheets & dialogs

Existing: `BottomSheet`, `NativeBottomSheet`, `Dialog`.

- **P0 Classic**.
- **P1 Grabber Sheet** — `#0b0b0d`-like `surface`, top radius 24, 36×4dp grabber `onBg@15%`, eyebrow + title
  24sp bold −0.025em, 44dp pill actions (primary `onBg`/`bg`, secondary `onBg@6%` + 1dp inner rim). Open
  spring (0.86, 380) from the bottom — iOS curve. (Bingr.) Cost: low. **P0**.
- **P2 Floating Card Sheet** — sheet detached 12dp from edges with full radius 28 and glass K1 — iOS 26 style.
  Cost: low. **P1**.
- **P3 Anchored Popover** — action menus originate from the tapped element (scale from anchor, 180ms) instead
  of bottom — apple-fluid-motion "anchor to source". Cost: medium. **P1**.
- **P4 Full-screen Glass** — large pickers (sources, subtitles) open as full-screen frosted overlays with
  content behind blurred — API 31+, else Solid. Cost: medium. **P2**.
- **P5 Stacked Push-back** — when a sheet opens, the screen behind scales 0.94 and dims; nested sheets
  progressively push back. Cost: medium. **P2**.

### Q. Typography & icons

- **Q0 Classic** (app font setting).
- **Q1 Inter Tight** — tracking −1% on titles, `tabular-nums` (`fontFeatureSettings = "tnum"`) on all meta.
  Cost: trivial. **P0**.
- **Q2 Display Condensed** — hero/section titles in a condensed display face (Bebas Neue-like; ship an OFL font
  like *Oswald* or *Anton*) uppercase, tracking +2%; body stays system. **P1**.
- **Q3 Editorial Serif** — titles in a serif (OFL *Fraunces* / *DM Serif Display*), body sans; pairs with B5/F4.
  **P1**.
- **Q4 Rounded** — Nunito-like rounded sans + rounded icon set (Material Symbols Rounded, weight 500) — friendly,
  "cat" personality. **P1**.
- **Q5 Large Text Comfort** — +2sp body, 1.5 lh, min 14sp anywhere, heavier weights on glass. Accessibility.
  **P0**.
Icons: outline when idle, filled when selected (all Q); Material Symbols axes (FILL 0→1 animated 200ms).
Fonts add APK size (~150–300KB each); download-on-demand is not worth it — bundle max 2 extra families.

### R. Glass / effects

- **R0 Classic** (current Liquid Glass setting).
- **R1 Progressive Blur Scrims** — one masked blur (radius 24) on hero bottom 55% using kyant backdrop
  `drawBackdrop` with gradient mask; API <31 → 3-stop gradient. **P0** (if perf passes on mid-tier).
- **R2 Ambient Glow** (Signature 1). **P0**.
- **R3 Grain** — 3% film-grain noise overlay on hero/details art (static tiled 128px bitmap, no animation).
  Adds cinema texture, hides banding in gradients. Cost: trivial. **P1**.
- **R4 Specular Rim** — 1dp top-edge highlight gradient on glass surfaces (`onBg@20%` → 0 over 40% height) —
  Bingr's inset highlight / Liquid Glass rim. **P0**.
- **R5 Depth Parallax** — hero art 0.5× scroll + logo 1.0× + chips 1.1× (three planes). Off at Reduced. **P1**.
- **R6 None (Performance)** — kill all blur/glow/grain/parallax; solids only. Auto-suggested on
  `isLowRamDevice` or if frame-time sampling detects jank >5%. **P0**.

### S. Section headers (inside rows/pages)

- **S0 Classic**. **S1 Quiet** (18sp semibold @90% + View all @50%, Bingr). **S2 Eyebrow** (caps eyebrow
  "BECAUSE YOU WATCHED" + title). **S3 Numbered** (`01` mono numeral `onBg@30%` before title — structure
  encodes order, HIG lens). **S4 Inline Chevron** (title + chevron, whole header is the button, 48dp tall).
  **S5 Whisker Divider** (whisker hairline above each header, no extra text). All trivial; **S1/S4 P0**.

### T. Player chrome (existing Player category; low-risk visual-only)

Playback logic untouched; only overlay layout. Hook into existing player overlay composables.
- **T0 Classic**. **T1 Glass Island** — controls grouped in a single floating glass capsule at the bottom
  (iOS 26 player, [9to5Mac](https://9to5mac.com/2025/07/16/apples-tv-app-gets-fresh-design-in-ios-26-and-tvos-26-heres-whats-new/)). **T2 Minimal Scrub** — only a 2dp progress line + time; controls appear
  on tap. **T3 Big Centre** — 72dp play, 56dp ±10s, title top-left large. **T4 Corner Cluster** — all controls
  in the bottom-right thumb zone. **T5 Ambient Bars** — letterbox bars glow with frame colour (sampled every 2s,
  Infuse-like). T1/T2 **P1**, others **P2**. Risk note: must keep the existing gesture map and accessibility
  actions intact.

Categories that cannot honestly support five structural variants: **Downloads** (list/grid/compact are the only
real structures — offer 3) and **Backup/Diagnostics** (functional screens; variants would be filler).

---

## 4. Presets (bundles; one tap in Mew Enhance → "Studio presets", then individually tweakable)

| Preset | Nav | Home hero / Cinematic | Details hero + body | Meta | Cards / rows | Skeleton | Effects | Type | Motion |
|---|---|---|---|---|---|---|---|---|---|
| **Classic** (default) | A0 | B0 / none | D0 + F0 | E0 | G0 / H0 | N0 | R0 | Q0 | System |
| **Cinema** | A1 + A2 fold | C4 Spotlight Fade (C2 if K7 on) | D1 + F2 | E6 + E1 | G1 / H1 + H2 on trending | N1 | R1 R2 R3 | Q2 | Full |
| **Glass** | A5 (→A0 <33) | B4 Spotlight Split | D3 + F3 | E2 | G5 (solid in lists) / H5 | N1 | R1 R4 R2 | Q1 | Full |
| **Midnight** (Bingr-inspired, alpha-only) | A1 + A4 | B1 Marquee | D1 + F1 | E1 | G1 / H1 + H2 + H3 | N1 | R1 R4 | Q1 | System |
| **Minimal** | A3 Dock | B5 Editorial | D6 + F3 | E1 | G2 / H6 | N1 | R6 | Q1 | Reduced |
| **Gallery** (max titles on screen) | A2 fold | B2 Filmstrip (short) | D2 + F1 | E1 | G2 / H6 | N2 | R2 | Q1 | System |
| **Lite** (low-end / battery) | A0 Solid | B5 | D6 + F0 | E1 | G1 / H1 | N1 static | R6 | Q0 | Reduced |

Preset rules: applying a preset writes concrete values (not a pointer), and stores `appliedPreset` so the UI
can show "Cinema (modified)" once the user changes any field. "Reset to Classic" restores defaults.

---

## 5. Priority roll-up & build order

**Wave 1 (P0, low cost, high visibility):** A1 Duo search, A2 Tuck orb, B1 Marquee, B5 Editorial, C4 Spotlight
fade/logo-to-title (O3), D1 Fixed+Frosted, D2 Poster lift, D6 Colour field, E1/E2/E6, F1 Rail stack, F2 Sticky
tabs, G1/G2/G3, H1/H2, I1/I2, J1/J3, K2, L1/L2, M1, N1/N3/N4, O2, P1, Q1/Q5, R1/R2/R4/R6, S1/S4,
+ Presets Classic/Midnight/Minimal/Lite.
**Wave 2 (P1):** A3 A4, B2 B3 B4, C1 C2 C6, D3 D4, E3 E4, F3 F6, G4 G6, H3–H6, I3–I5, J2 J4 J5, K1 K3, L3, M2 M3
M5, N2 N5, O5, P2 P3, Q2–Q4, R3 R5, T1 T2, Presets Cinema/Glass/Gallery.
**Wave 3 (P2):** A5 A6, B6, C3 C5, D5, E5, F4 F5, G5, H7, K4 K5, L4 L5, M4, O4, P4 P5, T3–T5.

Count check vs ADDENDUM (≥5 new per surface): A 6 · B 6 · C 6 · D 6 · E 6 · F 6 · G 6 · H 7 · I 5 · J 5 ·
K 5 · L 5 · M 5 · N 5 · O 5 · P 5 · Q 5 · R 6 · S 5 · T 5.

---

## 6. Data-model & engineering notes

- **One nested object, not 80 new top-level fields**: add `val studio: MewStudioPrefs = MewStudioPrefs()` to
  `StoredNuvioEnhancedSettings` (kotlinx default ⇒ old JSON loads unchanged; `ignoreUnknownKeys` keeps
  downgrade safe). Inside, every variant is a **string key** (`"classic"`, `"marquee"`…) parsed with a
  `fromKey(raw) ?: Classic` fallback (same pattern as `HomeHeroStyle.fromStorageValue`) so removing/renaming a
  variant never crashes. Knobs as small enums/ints with defaults.
- **Dispatch pattern (minimal divergence)**: upstream composable keeps its body; at its top a single
  `// Mew hook` line: `if (MewStudio.renderHomeHero(state, …)) return` — Mew file renders the variant and
  returns true, or false for Classic. Same for details hero, nav placement, row container, card.
- **Live preview**: each surface already has a `Mew*LivePreview`; add a variant carousel (segmented thumbnails
  64×40dp) above it; preview uses real cached items (no mock data — fall back to "Open Home once to preview").
- **Performance budget** (mid-tier = Pixel 4a / SD 730G class, low-end = Android Go): no per-item blur in
  lazy lists; at most one live backdrop blur on screen; trailers only one at a time and paused off-screen;
  every scroll-linked effect via `graphicsLayer {}` lambdas reading state (no recomposition per frame);
  gradients/brushes `remember`ed by size; images: hero `w1280`, rails `w342`, thumbs `w300`.
- **Reduced motion**: read `Settings.Global.ANIMATOR_DURATION_SCALE` (0 ⇒ Off) combined with K2. All
  auto-advance (K10), breathing skeletons, glow breathing, parallax obey it.
- **Accessibility**: all icon-only targets 48dp (orb, trailer button, badges are decorative), TalkBack labels
  for orb state ("Navigation collapsed, Home, double-tap to expand"), artwork-tinted text clamped to 4.5:1 via
  existing `detailContrastRatio`, Top-10 numerals `clearAndSetSemantics { contentDescription = "Number 1, …" }`.
- **API gates**: blur/lens features check `isLiquidGlassAvailable()` / SDK 31/33 and silently fall back; the
  settings UI shows a small "Needs Android 12+" note instead of hiding the option.

---

## 7. External references

- Bingr teardown: [bingr.st home](https://bingr.st/home), [movie details](https://bingr.st/movie/1003596) — see `bingr/BINGR_NOTES.md`.
- Apple TV / iOS 26 Liquid Glass + cinematic poster art: [Apple Newsroom (tvOS 26)](https://www.apple.com/in/newsroom/2025/06/apple-tv-brings-a-beautiful-redesign-and-enhanced-home-entertainment-experience/), [9to5Mac TV app redesign](https://9to5mac.com/2025/07/16/apples-tv-app-gets-fresh-design-in-ios-26-and-tvos-26-heres-whats-new/), [9to5Mac portrait posters](https://9to5mac.com/2025/09/15/apple-releases-tvos-26-software-update-for-apple-tv-heres-whats-new/), [Apple Newsroom (platform releases)](https://images.apple.com/qa/newsroom/2025/09/new-versions-of-apples-software-platforms-are-available-today/).
- Netflix mobile redesign & Clips vertical feed: [Netflix](https://about.netflix.com/en/news/introducing-exciting-new-ways-to-find-and-enjoy-your-next-favorite-on-mobile), [The Verge](https://www.theverge.com/streaming/920179/netflix-vertical-video-feed-mobile-app-ui), [TechCrunch](https://techcrunch.com/2025/05/07/netflix-is-getting-into-short-videos-with-a-new-vertical-feed-for-mobile/).
- Disney+ redesign (hero video, brand row, poster art, badges): [Disney+](https://www.disneyplus.com/explore/articles/disney-plus-app-redesign-new-features), [Tom's Guide](https://www.tomsguide.com/entertainment/disney-plus/disney-plus-gets-a-major-redesign-heres-whats-changing).
- Infuse (ambient mode, poster/fanart/logo artwork model): [App Store notes](https://apps.apple.com/gt/app/infuse/id1136220934?l=en-GB), [Firecore artwork docs](https://support.firecore.com/hc/en-us/articles/4405042929559-Overriding-Artwork-and-Metadata).
