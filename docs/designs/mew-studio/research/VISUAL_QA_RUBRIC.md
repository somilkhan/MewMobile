# Mew Studio — Visual QA rubric (screenshots)

Owner: design researcher (visual design reviewer). Binding names: `spec/DECISIONS.md` (D4/D5) > `ux/IA.md` §5/§10.
Concept dp/roles: `research/CONCEPTS.md`. Reference values: `research/bingr/BINGR_NOTES.md`.
Mew tokens used below are the real ones in `core/ui/Tokens.kt` / `TypeScale.kt`:
type `labelXs 11/14 · labelSm 12/15 · bodySm 13/18 · bodyMd 14/20 · bodyLg 16/22 · titleSm 18/22 · titleMd 22/26 ·
titleLg 28/32 · displaySm 32/36 · displayMd 48/52` (sp size/line-height); space `4·8·12·16·20·24·32·40·48·56·64`
(plus legacy odd steps 5/7/10/14/18/22 — see S-3); radius `xs4 · sm6 · md8 · lg12 · xl16 · xxl24 · full`.

"Premium" here means: **the artwork is the hero, the chrome is quiet and exact, nothing is accidental.** Every rule
below is checkable on a still screenshot with a colour picker and a dp ruler. Rules marked 🔴 are blockers (variant
cannot ship), 🟠 major (fix before preset uses it), 🟡 minor (polish backlog).

---

## 0. How to capture and judge

### 0.1 Capture spec (every variant, every time)
- Device: 412×915 dp portrait (1080×2400 @ 2.625), plus 1 landscape shot (915×412) and 1 tablet (800×1280) for
  variants that claim tablet/landscape behaviour. Status bar visible, gesture nav. Dark theme, AMOLED off/on as
  noted. fontScale 1.0, plus 1.3 when *Respect system text size* is on.
- States per surface: **rest**, **scrolled** (hero 50 % out / details 400 dp in), **pressed** (hold), **loading**
  (skeleton), **empty/error**, and for nav **collapsed** (M2) state.
- **Test content set** (real items, never mock — D9). Pick from the live catalog and keep fixed across runs:
  1. *Bright art*: a title with a near-white sky/snow backdrop (worst case for white text).
  2. *Busy art*: crowd/foliage high-frequency backdrop.
  3. *Dark art*: near-black backdrop (checks that scrims don't muddy, glow is visible).
  4. *No logo*: a title without clear-logo (text fallback).
  5. *Long title*: ≥ 38 characters, and one non-Latin title (Japanese/Hindi).
  6. *Sparse meta*: no rating, no runtime (CloudStream/anime-style item).
  7. *Series with progress* (for progress bars, "S2 · E5").
- File name: `<surface>_<variant>_<state>_<content#>.png` in the QA run folder.
- Motion stills: for any variant with motion, also capture one frame at ~50 % of the transition (screen record →
  frame). Mid-frames reveal clipping, z-order and blur bugs that rest frames hide.

### 0.2 Default gate (runs before anything else) 🔴
Every surface with all Studio values at **Classic**: screenshot must match the pre-Studio baseline from the
same build of `feature/mew-enhance` before Studio commits — pixel diff 0 outside dynamic regions (artwork
content, clock, progress). Any diff = the "default = today" rule is broken; nothing else is reviewed.

### 0.3 Scoring
Per screenshot: list findings as `[🔴/🟠/🟡] rule-id — observation — measured value`. A variant **passes** with
0 🔴, ≤ 1 🟠 and the variant-specific "signature check" (§2) met. Preset passes when all its variants pass and
the preset coherence check (§2.13) passes.

### 0.4 How to measure
- dp = px ÷ 2.625 on the reference device. Round to nearest 1 dp; tolerance ±1 dp for spacing, ±0.5 dp for
  hairlines/rings (measure in px: 1 dp ring = 2–3 px).
- Contrast: sample the **lightest** background pixel inside the text's bounding box expanded by 4 dp (for white
  text) and compute WCAG ratio against the text colour actually rendered (pick the glyph stem, not antialiasing).
- Alignment: draw a vertical guide at the screen gutter (16 dp unless variant states otherwise); every text block
  start, card start and button start in that column must sit on it ±1 dp.

---

## 1. Global premium bars (apply to every variant)

### H — Hierarchy
- **H-1** 🔴 One primary per viewport region: exactly one filled/high-emphasis action per hero/details header
  (Play). Secondary actions are glass/outline/tonal; never two solid buttons of equal weight side by side.
- **H-2** 🟠 Three-level text hierarchy max per block: title (logo or `titleLg+`), meta (`labelSm/bodySm`),
  body (`bodySm`). A fourth level (eyebrow) only in variants that name it (Editorial, Marquee eyebrow, sheets).
- **H-3** 🟠 Hierarchy by **size + alpha**, not hue: secondary text = onBg @70 %, tertiary @50 %. A coloured
  (accent) text element appears at most once per screen region (eyebrow or rating star), never for body text.
- **H-4** 🟡 Squint test: blur the screenshot ~8 px; the artwork, the title/logo and Play must still be the three
  identifiable masses, in that order.

### C — Contrast (measured, WCAG 2.1)
| Element | Minimum | Notes |
|---|---|---|
| Body/meta text < 18.66 sp bold / < 24 sp regular | **4.5:1** 🔴 | Includes overview, card titles, meta lines, chips |
| Large text (titles, numerals ≥ 24 sp, or ≥ 18.66 sp bold) | **3:1** 🔴 | Clear-logos are images: judge as large text, 3:1 on ≥ 80 % of the logo's area |
| Icons that are the only label (nav, glass round buttons) | **3:1** 🔴 against what's directly behind | 1.4.11 non-text |
| Component boundary when it's the only affordance (glass pill edge, chip outline, search field) | **3:1** 🟠 | Or a fill that achieves 3:1 vs the surface |
| Disabled text | none required, but ≥ 2.5:1 🟡 so it's still readable | Must also carry a reason (IA §3) |
| Decorative (whisker hairlines, Top-10 numeral gradient tail, grain) | none | Must be `clearAndSetSemantics`/no semantics |

Reference numbers (computed) for alpha-on-dark text, so QA can reject by spec value without a picker:
| White @ | on #000 | on #0F1014 | on #1A1C24 | on #25252B |
|---|---|---|---|---|
| 40 % | 3.66 ✗ | 3.84 ✗ | 3.80 ✗ | 3.67 ✗ |
| 45 % | 4.43 ✗ | 4.55 ✓ | 4.43 ✗ | 4.25 ✗ |
| 50 % | 5.32 ✓ | 5.36 ✓ | 5.18 ✓ | 4.91 ✓ |
| 60 % | 7.37 | 7.20 | 6.82 | 6.42 |
| 70 % | 9.90 | 9.49 | 8.85 | 8.20 |

→ **C-1** 🔴 No body/meta text below white @50 % on any dark surface (Bingr's 40–45 % tiers are for ≥ 24 sp or
decorative only). → **C-2** 🔴 Text over artwork: the scrim/frost under body text must darken the *brightest*
art pixel to ≤ luma ~102 (≈ black @60 % over pure white; black @50 % over luma-200 art gives 5.9:1, over white
only 3.95:1 ✗). Test with content #1. → **C-3** 🟠 Accent-coloured text (K14 Artwork accent, eyebrows, Color
field titles) re-checked per title — artwork-derived colours must be clamped (≥ 4.5:1) by
`readableDetailContentColor`; any single failing title is a 🔴 for that variant.

### S — Spacing rhythm
- **S-1** 🔴 Gutter: one gutter value per screen (16 dp default; Marquee/Bleed rail may use 16 with edge-bleed
  rows). Hero copy, row headers, first cards, section titles share the same start line ±1 dp.
- **S-2** 🟠 Vertical rhythm from the 4-dp grid with **≤ 4 distinct gaps per screen**: e.g. 4 (meta inner), 8
  (title→meta), 16 (block→block / title→row), 32 (section→section). Any gap not on the 4-grid (5, 7, 10, 14, 18,
  22 dp — legacy tokens exist) introduced by a *new* Mew variant = 🟡; three or more different ones = 🟠.
- **S-3** 🟠 Row spacing: header → first card = 12–16 dp; card → card = 8–12 dp (one value per row type);
  row → next header = 24–32 dp. Same row type must use identical numbers everywhere on Home.
- **S-4** 🟠 Bottom clearance: last interactive element in hero/details copy sits ≥ 16 dp above the nav pill's top
  edge (or its collapsed orb) in rest state; nothing is hidden behind floating chrome at scroll end (content
  padding = nav reserved height + 16).
- **S-5** 🟡 Optical balance: icon+label buttons have equal visual padding (icon side 4 dp less than text side is
  acceptable and preferred); circular buttons have the icon optically centred (play triangle nudged +1–2 dp right).

### T — Type
- **T-1** 🔴 Only Mew type roles (§ header) or the Studio display face chosen in Typography; no ad-hoc sizes
  (13.5, 15.5, 17…). Check by measuring cap height ÷ 0.7 ≈ size.
- **T-2** 🟠 Max **2 families** per screen (app font + optional display face for hero titles/numerals) and **3
  weights** (Regular/Medium/SemiBold or Bold). ExtraBold only for `display*` roles and numerals.
- **T-3** 🟠 Line length 30–45 characters for overviews on phone (copy block width 85–92 % of screen); overview
  clamped (3 lines default) with a clean ellipsis at a word boundary, never mid-word, never a lone word on the
  last line of a title if avoidable (prefer balanced 2-line titles).
- **T-4** 🟠 Numbers in meta/ratings/time use tabular figures where the variant promises it (Dot line, Two-tier,
  Score-first, progress "23m left"); columns of numbers line up.
- **T-5** 🟡 Tracking: titles ≥ 28 sp tracking −1 to −2 %; caps eyebrows `labelXs` tracking +10–14 %; body 0.
  Caps never used for more than one line or for body text.
- **T-6** 🔴 No text truncation that hides the meaning: titles may ellipsize only after 2 lines; button labels
  never truncate (they shrink to icon+tooltip or wrap per variant spec). At fontScale 1.3 nothing clips
  vertically (descenders, "g", "y" fully visible; check chips and nav labels).

### A — Artwork treatment
- **A-1** 🔴 Correct aspect: posters 2:3, backdrops 16:9, stills 16:9; never stretched (circle in art stays
  circular). `ContentScale.Crop` focal point keeps faces/logos in frame: backdrops aligned top or by art-safe centre
  as the variant specifies (Marquee: top; Logo stage: centre).
- **A-2** 🔴 Resolution: no visible upscaling blur/JPEG blocks at 2.625×. Hero ≥ w1280, details ≥ w1280,
  posters in rows ≥ w342, thumbs ≥ w300 (CONCEPTS §6). Soft art on a hero = 🔴.
- **A-3** 🟠 Scrims are **shaped, not flat**: gradients have ≥ 3 stops (e.g. 0 → 60 % at 40 % height → 100 %)
  with no visible banding (check dark art #3 for 8-bit steps; Grain/dither allowed). A single 2-stop linear black
  gradient across the whole hero = 🟠 ("cheap scrim").
- **A-4** 🟠 Scrim only where text is: e.g. Marquee darkens bottom-left quadrant + bottom band, leaves the top
  ~45 % of art untouched (luma within 5 % of the source). Whole-image dim > 20 % at rest = 🟠 (art looks dead).
- **A-5** 🔴 Clear-logo: max-height per variant (Marquee 64 dp, Logo stage 96 dp, Centred logo 80 dp, cards/strips
  28 dp); width ≤ 70 % of copy block; preserved aspect; no white box/matte around transparent PNGs; fallback to
  text title (not a blank) when missing (content #4).
- **A-6** 🟠 Placeholder before image load = variant's skeleton silhouette or dominant-colour fill, never a grey
  box with an icon in the middle, never a broken-image glyph.
- **A-7** 🟡 Edge quality: artwork that meets the screen edge under a rounded container has anti-aliased corners
  (no 1-px light fringe at radius); posters with rings show the ring *over* the image edge, not a gap.

### E — Shape, elevation, material
- **E-1** 🔴 Radius family per surface: posters use the upstream poster radius (user setting) — Mew variants must
  not override it; Mew-owned containers use `md8 / lg12 / xl16 / xxl24 / full` only, and nested radii follow
  `inner = outer − padding` (a 24-dp card with 8-dp padding holds 16-dp children). Mismatched nesting = 🟠.
- **E-2** 🟠 One depth language per screen: either rings (Bingr: 1 dp white @5 %, pressed @20 %, focus @60 %) or
  soft shadows (0/8/24 black @45 % for floating round buttons) — not ring + shadow + glow on the same element.
- **E-3** 🔴 Max one live blur on screen (D9). In screenshots: glass sheet over glass pill over blurred hero = 🔴.
  Under API < 31 the glass fallback must be a translucent solid that still meets C-rules (no "fake blur" with a
  pattern).
- **E-4** 🟠 Glass looks like glass: translucent fill (onBg @6–12 % on dark, or surface @60–90 %), 0.5–1 dp
  rim/top specular (onBg @10–20 %), content behind visibly softened. Flat grey pill labelled "glass" = 🟠.
- **E-5** 🟡 Hairlines are 0.5–1 dp and fade at both ends (Mew whisker) or span the content column only; never a
  full-bleed 1-dp grey rule across artwork.

### K — Colour
- **K-1** 🟠 The UI is neutral; colour comes from the artwork (ambient glow, dominant colour, Color field). At
  most one accent hue per screen besides artwork-derived colour (theme accent for focus/progress).
- **K-2** 🟠 Ambient glow (K5) is soft: radial falloff with no visible edge, alpha 18 % (Subtle) / 32 % (Rich),
  derived from the current title — and it **changes** when the title changes (check two pages of the hero).
- **K-3** 🔴 AMOLED mode: true black stays `#000` in background areas a variant owns; no #0x0x0x near-blacks
  creating visible slabs next to pure black.
- **K-4** 🟡 Progress bars: accent fill on onBg @20 % track, 2–3 dp tall, square or fully rounded ends (pick one
  app-wide).

### I — Icons & controls
- **I-1** 🟠 One icon family and one style state rule: outline when idle, filled when selected (nav, watchlist). No
  mixing rounded and sharp Material symbol sets on the same screen.
- **I-2** 🔴 Touch targets ≥ 48 dp (glass round buttons may be 40 dp *visually* if the hit area is 48 — verify via
  layout bounds overlay); orb 56 dp.
- **I-3** 🟡 Icon sizes on a 4-dp step: 16 (inline meta), 20 (chip), 24 (buttons/nav). 22/26 dp = 🟡.

### L — Loading, empty, error
- **L-1** 🟠 Skeleton geometry matches the selected variant within ±4 dp (hero height, card aspect, Top-10
  numeral slot, landscape vs poster). A poster skeleton under a landscape row = 🟠; content "jumps" > 8 dp when
  loaded (compare skeleton vs loaded screenshot) = 🟠.
- **L-2** 🟠 Skeleton blocks onBg @6–8 %, radii equal to the real component's; text lines as rounded bars at
  60 % / 40 % width, not full-width stripes.
- **L-3** 🟠 Empty/error: one illustration max (Mew line-art cat ≤ 120 dp), one sentence, one action pill — centred
  in the *visible* area (above nav), not the full screen.

### X — Copy (visible strings)
- **X-1** 🔴 No "Nuvio" in user-visible text; no third-party brand names in labels ("Netflix-style", "Apple-like");
  no raw enum names ("InfoRich", "WhereToWatch"); no unformatted placeholders (`%d`, `%1$s`, `{count}`) — the hub
  "%d new" bug is the canonical example.
- **X-2** 🟠 Descriptions state the visible outcome ("Title and year sit on the poster") — not adjectives
  ("Stunning immersive experience").
- **X-3** 🟡 Sentence case for labels and buttons; caps only for eyebrows.

---

## 2. Per-surface & per-variant checks

Each variant: **Signature check** (what must be visibly true for it to count as that variant — if this fails, the
variant is indistinguishable from another and fails 🔴), then specific measurements. Global rules always apply.

### 2.1 Home hero — Feed group
| Variant | Signature check | Specific bars |
|---|---|---|
| Classic (Default) | identical to baseline (0.2) | — |
| Mew banner (+Content knob Minimal/Balanced/Info rich) | three Content values produce visibly different text amounts on the same art | Info rich overview ≤ 4 lines; Minimal shows logo + Play only; meta never wraps to 3 lines |
| Classic banner (original upstream) | matches upstream Nuvio banner layout | — |
| Poster art | 2:3 poster crop with right action rail | rail buttons vertically centred on poster, 48 dp, 12–16 dp apart; poster edge ring or shadow, not both (E-2) |
| Showcase | muted video preview area + sound button + signals row | sound button 48 dp hit, top-right inside safe area; video frame and still frame align (no 1-frame jump between poster and video crop) |
| Marquee (Bingr) | copy bottom-left at 85 % width; Play = 48 dp solid onBg circle; Details + "+" are glass | logo ≤ 64 dp high; copy block bottom = nav top + ≥ 26 dp; progressive blur (API 31+) or 3-stop gradient covers bottom ~55 %, top 45 % untouched (A-4); left-to-right scrim keeps copy column C-2 compliant on content #1 |
| Peek carousel | inset card ~84 % width with neighbours peeking 12–24 dp at both sides | neighbours dimmed (≤ 70 % luma) and same radius; logo + one meta line under card, never over it |
| Split spotlight | text column on a **solid** surface (no text over art) | art→surface transition is a ≥ 3-stop fade ≥ 96 dp tall; text start aligned to gutter |
| Logo stage | only logo + one Play pill at rest; meta/overview appear on tap | logo 72–96 dp tall, centred optical (not geometric) centre; revealed panel uses the same gutter |
| Filmstrip | thumbnail strip replaces dots; active thumb ring 2 dp + scale 1.08 | thumbs 16:9 (≈ 88×50 dp), 8 dp gap, inactive @50 %; strip doesn't overlap Play/CTA (≥ 12 dp clear) |
| Mosaic | 3+ items visible at once, static | 6 dp gaps everywhere equal; logos only, each ≤ 28 dp tall; tiles share radius |
| Deck | front card + 2 peeking cards stacked below | peeks exactly 12/24 dp, scales 0.94/0.88, alpha 60/35 %; front card shadow soft, no ring |
| Poster stage (CONCEPTS B4) | floating 2:3 poster over its own zoomed/colour-washed backdrop | poster 62 % width, radius 20, shadow 24 dp @60 %; backdrop wash has no visible blur artefacts/edges on API < 31 (colour wash fallback) |
| Editorial | no full-bleed image; eyebrow + headline + reason + 3 landscape cards | eyebrow caps `labelXs` accent, headline `displaySm` ≤ 2 lines, reason line real data (never generic "Recommended for you" without a reason) |

### 2.2 Home hero — Immersive group
| Variant | Signature check | Specific bars |
|---|---|---|
| Logo collapse / Spotlight fade | on scroll, the logo shrinks into a 28 dp top-bar title | mid-scroll frame: logo never overlaps status bar icons; collapsed bar background meets C-1 against content scrolling beneath |
| Curtain | rows rise over the hero like a sheet; hero scales to ~0.94 and rounds | mid-frame: sheet top radius 24, hero radius grows 0→28; 12 dp of hero visible behind sheet top |
| Ambient stage | centred 16:9 card on a field coloured by its own art | field never shows hard edges; card radius 20 at 92 % width; copy centred under card |
| Trailer loop | full-bleed muted video with 2 dp progress hairline | still fallback identical crop; sound chip readable on bright frames (C-2) |

Hero-wide 🔴: title/logo, meta, Play present on content #1–#6 with no overlap; page indicator never collides with
copy; status bar icons keep 3:1 (add top 0→40 % gradient ≤ 96 dp tall if needed).

### 2.3 Details hero (+ cinematic header)
| Variant | Signature check | Specific bars |
|---|---|---|
| Classic | baseline | — |
| Cinematic header + layouts Letterbox / Theatre / Logo spotlight / Credits / Poster inset | each layout differs in structure (bars / overlapping sheet / centred logo + marquee / typographic credits / overlapping poster) | Letterbox bars pure black, 2.39:1 band exact (±2 dp); Credits lines are typographic (`labelXs` caps role + `bodyMd` names), not chips; Poster inset poster 120 dp wide overlapping band by ~60 dp |
| Bottom-left copy (Bingr fixed backdrop + frosted half) | backdrop doesn't move while content scrolls; lower 66 % frosted (API 31+) or 3-stop gradient | 400 dp scrolled shot: dim layer ~70 %, copy still C-2; genre links `|`-separated @30 % separators, 48 dp tall rows |
| Poster split | poster at start, title/meta/actions at end | poster 2:3, top of poster aligned with title cap height ±2 dp |
| Immersive sheet | full-screen art with a 2-detent sheet; peek detent shows title + Play | grabber 36×4 dp onBg @15 %; sheet top radius 24; at peek the art's focal area isn't covered |
| Compact banner | 16:9 strip then text on solid surface | strip ≤ 240 dp tall; episodes/sections visible above fold on 915 dp screen |
| Centred logo | symmetric | logo, meta, actions share one centre axis ±1 dp; full-width primary 52 dp |
| Gallery | pager of stills with counter "2/8" | counter `labelSm` on glass chip; stills not letterboxed inside the pager |
| Color field | no image hero; page tinted top→bg by dominant colour by 480 dp | title `displaySm` passes C-3 on that tint for 5 different titles; poster 96 dp, ring 1 dp @8 % |

Details-wide 🟠: actions row — Play solid, others tonal/glass 48 dp, 12 dp gaps, labels below icons `labelXs` if the
variant uses labelled icon row; floating header after scroll has the same title style family as the hero.

### 2.4 Metadata layouts (check on hero *and* details where scope = Both)
| Variant | Signature check | Specific bars |
|---|---|---|
| Dot line | one line, `·` separators @30 % with 6 dp margins | tabular numerals; overflow drops lowest-priority item — never ellipsis mid-line (content #6 shows no orphan separators "· ·") |
| Chip row | each fact in a 24 dp outlined/tonal pill | chip padding 8–10 dp horizontal, 6 dp gaps, one row with fade edge, rim 0.5 dp @15 % |
| Two-tier | larger primary line + small secondary line | size ratio ≥ 1.2 (e.g. `bodyMd` over `labelSm`), 4 dp between tiers |
| Icon rail | icon + value pairs | icons 16 dp, 4 dp to value, 12 dp between pairs, baseline aligned |
| Score-first | big rating numerals block first | numerals ≥ `titleMd`, source marks 14 dp, only sources actually returned (no "N/A" tiles) |
| Minimal | year + runtime only | nothing else leaks in |

### 2.5 Details body
| Variant | Signature check | Specific bars |
|---|---|---|
| Grouped cards | each section in its own inset container | container radius 24 → children 16 (E-1), 16 dp inset, 12 dp between cards, surface one step above bg (not a bordered black-on-black card) |
| Editorial | large section titles, pull-quote overview, portrait cast tiles | pull-quote `titleMd` with 3 dp accent bar; cast 112 dp 2:3 radius 12, name `bodySm` Medium, role `labelXs` @50 % |
| Accordion | collapsed headers with one-line summaries | header rows ≥ 56 dp, chevron 24 dp end-aligned, summary @70 % single line |
| Two-pane (tablet/landscape) | left pinned hero/actions, right scrolling sections | split 42/58 ±2 %, divider whisker or gutter only |
| Episodes first | episodes directly below actions | "About" folds into one card; season pills sticky with clear selected state (fill, not only colour) |

### 2.6 Poster cards (Home rows)
| Variant | Signature check | Specific bars |
|---|---|---|
| Classic | baseline | — |
| Caption overlay | title + year on the art over a bottom gradient | gradient covers bottom 36 % only; text C-2 on content #1; 2-line titles stay inside the card with 8 dp padding |
| Caption strip | opaque/translucent strip at card bottom (no blur) | strip height consistent (36 dp) across the row; progress line sits on strip's top edge |
| Art only + focus label | no visible text at rest; label floats on press/focus | floating label never clipped by row bounds (row has top/bottom room) |
| Info card | poster + side facts panel | panel text start aligns with poster top; card width consistent within the row |
| Ambient | soft dominant-colour glow behind poster | glow ≤ 12 dp spread, invisible seam between cards; no glow on placeholders |
| Meta line (Bingr) | title 1 line + "★ 6.9 · 2026 · Movie" below | title `bodySm` SemiBold @90 %, meta `labelXs` Medium @50 % tabular, 4 dp between |

Card-wide 🔴: same card size within a row; text block heights equal across the row (missing year doesn't shift
neighbours); badges ≤ 2 per card, 18 dp, never covering faces (top corners only).

### 2.7 Rows / carousels
| Variant | Signature check | Specific bars |
|---|---|---|
| Bleed rail | row scrolls under the screen edge, first card on gutter | header `titleSm` SemiBold @90 % + "View all" `labelSm` @50 % baseline-aligned |
| Spotlight first | first item a 2× landscape card with logo | landscape card height = poster height (rows don't get uneven bottoms) |
| Centre peek | centred item full, neighbours 90 % + dimmed | centred item's title shown under row, centre axis ±1 dp |
| Two-row grid | 2 rows of posters | vertical gap = horizontal gap; rows share the same start line |
| Expand on tap (P2) | tapped card expands in place to landscape preview | expanded card never pushes the row height (overlay), Play/Details 48 dp |
| Wall | 3-column grid of 6 + "See all" tile | "See all" tile same size & radius, text centred, not a different colour family |
| Chip-filtered | chip bar above a landscape row | chip bar 36–42 dp, selected chip = fill (onBg @90 %/bg text) + unselected tonal; hidden when no filters |
| Stacked fan (P2) | overlapping posters, centred full, neighbours ±4° | rotation symmetric, no clipped corners at row edges |
| Top-10 treatment | big rank numerals overlapping posters | numerals ≥ 100 sp display/rank face, gradient onBg→transparent or 2 dp outline, overlap −10 dp, numeral never covers the poster's face area; numeral semantics "Number 1, <title>" |

Row-wide 🟠: ≥ 1 partially visible card at the end edge (peek 24–40 dp) to signal scroll; no row starts with a
card cut at the gutter.

### 2.8 Navigation pill (+ M2 states)
| Variant | Signature check | Specific bars |
|---|---|---|
| Follow (Default) | baseline | — |
| Split search | tabs pill + separate 56 dp search circle | same height, same material, 12 dp gap; group centred on screen |
| Orb | resting state = one 56 dp circle with current tab icon | orb 16 dp from edges + safe area; expanded fan targets ≥ 48 dp |
| Profile end | avatar replaces Profile tab | avatar 32 dp inside 48 dp target, 1 dp ring @15 %, real avatar image (not initials placeholder unless no avatar) |
| Context stack | 32 dp sub-pill 10 dp above the bar | sub-pill chips `labelSm` (12 sp) SemiBold, 1×14 dp dividers @15 %; sub-pill never overlaps content CTAs at scroll end (S-4) |
| Icon dock / Minimal underline (if kept after verification) | per IA §5.7 | Minimal underline: underline 3 dp × 16 dp under active icon; icons pass 3:1 against scrolling content (needs bottom scrim) |
| M2 collapsed states (Scroll-linked shrink / Hide / Minimize to orb / Recede / Pinned) | mid-frame and end frame captured | Recede: alpha ≥ 0.72 still passes 3:1 for icons; Hide: 48 dp tap-strip affordance exists (TalkBack check); Minimize: orb not overlapping FAB (≥ 12 dp) |

Nav-wide 🔴: selected state distinguishable without colour (fill/thumb/weight), pill clears gesture bar, pill
width never exceeds screen − 32 dp.

### 2.9 Sheets & menus
| Variant | Signature check | Specific bars |
|---|---|---|
| Floating card | detached 12 dp from edges, all corners rounded | radius 28, scrim visible on all four sides, bottom clears gesture bar |
| Centred dialog | ≤ 5 actions as a centred dialog | max width 460 dp token, title `titleSm`+, actions full-width 48 dp |
| Side panel (tablet) | slides from end edge | width 360–480 dp, full height, its own top inset |
| Compact list | 48 dp rows with group headers | headers `labelXs` caps @50 %, row dividers whisker |
| Full-height large title | large title + close | title `titleLg`, close button 48 dp top-end |
| Quick menu: Context menu / Action grid / Inline bar / Radial | per IA §5.8 | Context menu: zoomed poster + list anchored to the card (no jump to screen bottom); Action grid 2×3 equal tiles; Radial always has tappable buttons |
Sheet-wide (P1 look, Bingr): grabber 36×4 @15 %, top radius 24, eyebrow + title 24 sp Bold, pills 44–48 dp
(primary solid onBg/bg, secondary onBg @6 % + 1 dp inner rim @10 %), scrim black ≥ 60 % (so sheet body passes
C-1 regardless of what's behind).

### 2.10 Player look (overlays only)
Status styles (Corner clock, Info pill, Top strip, Minimal dot clock, Progress hairline) and seek feedback (Side
arcs, Centre pill, Ripple, Minimal text): text on video passes C-2 on a bright frame (needs its own 50–60 % chip
or shadow), sits inside a 16 dp safe area incl. display cutout, never overlaps subtitles' area (bottom 20 %) while
controls hidden; tabular time digits (no jitter between frames 0:59 → 1:00 — compare two frames).

### 2.11 Skeletons, empty, loading
See L-1…L-3. Per variant: skeleton screenshot laid over loaded screenshot at 50 % opacity → blocks align ±4 dp.
Pulse/Wave/Glint mid-frame: highlight never brighter than onBg @14 %.

### 2.12 Studio settings UI itself
- Hub: "Your look" composite uses **real** artwork (no grey wireframe — AUDIT L2) 🔴; tiles 2-col, thumbnails
  share aspect and radius; "Changed" dot ≥ 8 dp with text alternative; header "Mew Studio" (D4).
- Picker tiles: 112×200 dp (vertical surfaces) / 168×96 dp (horizontal); selected = 2 dp ring + check + bold
  caption; captions never truncated mid-word; tile content = scaled real variant, not an icon.
- Pinned preview: stays visible when scrolled to the last option (capture at page bottom); collapsed bar 56 dp.
- Default value label reads **"Classic"** (D4 "Today → Classic") consistently on tiles, rows, summaries, presets.
- 🔴 Any option row whose screenshot shows no change in the preview after toggling (dead option on screen).

### 2.13 Preset coherence (screenshot Home, Details, a sheet per preset)
- 🟠 One radius family, one depth language (E-2), one scrim language across the three screens.
- 🟠 Type: ≤ 2 families across the preset; the display face (if any) used in the same roles on every screen.
- 🟠 Motion stills consistent (if Premiere uses Curtain, its sheets don't use Fade-scale dialogs everywhere).
- Midnight (Bingr-faithful) specific: canvas #000, alpha-only hierarchy, no accent hue in browsing UI except
  progress/focus, rings not shadows on cards, 16 dp gutter, Marquee + Bottom-left copy + Meta line + Top-10 +
  Split search all present.
- Lite: no blur anywhere, no glow, no grain; still passes every C-rule (solid scrims).

---

## 3. "AI-slop" tells — reject on sight

A screenshot showing any 🔴 tell fails regardless of other scores; 🟠 tells need a design justification in the PR.

### Colour & material
1. 🔴 Purple-to-blue/pink "AI gradient" backgrounds or buttons not derived from the artwork or theme.
2. 🔴 Glassmorphism on everything: three or more translucent blurred layers stacked (sheet on pill on hero), or
   glass used for body-content cards in lists.
3. 🟠 Neon outer glows on buttons/cards; glow + shadow + border on one element.
4. 🟠 Gradient text on body copy or buttons (only allowed: Top-10 numeral tail).
5. 🟠 Grey-on-grey text — e.g. #777 on #1A1A1A (≈ 3.9:1, fails) — "low-contrast elegance". Mid-grey hex text instead of white-at-alpha is itself a tell.
6. 🟠 Random accent colours per section (green chip here, orange badge there) with no meaning.
7. 🟡 Decorative blobs, bokeh, mesh gradients behind content that isn't artwork-derived.

### Layout & structure
8. 🔴 Everything centred: centred titles, centred meta, centred body paragraphs on a content screen (only Centred
   logo / Ambient stage / Editorial eyebrow-headline are centred by design).
9. 🔴 Card-in-card-in-card: bordered container holding bordered cards holding bordered chips.
10. 🟠 Uniform 24 dp radius on every element regardless of size (pills, posters, sheets all the same) or mixed
    radii 10/14/18/20 on one screen.
11. 🟠 The "three equal feature cards" grid, or a stat-tile row ("4.8★ · 120 min · 2024" as three big boxes)
    replacing a natural meta line.
12. 🟠 Inconsistent spacing — 13/17/22 dp gaps, items "almost" aligned (off by 2–3 dp from the gutter).
13. 🟠 Oversized hero headline with tiny low-contrast body under it; dramatic size jumps without an intermediate.
14. 🟡 Excessive pills/badges: more than 2 badges per card, or every fact as a chip in a hero (outside Chip row).

### Type & iconography
15. 🔴 Emoji used as icons or bullets (🎬 ⭐ 🔥 ✨) anywhere in UI or strings.
16. 🟠 Mixed icon sets (outlined + filled + rounded + sharp on one screen), or icons at random sizes (22/26 dp).
17. 🟠 Letter-spaced ALL CAPS for multiple lines or body; more than 3 weights; faux-bold/italic.
18. 🟡 Ellipsis mid-word or orphaned single words in 2-line titles.

### Artwork
19. 🔴 Stretched/squashed art, upscaled blurry backdrops, visible JPEG blocks, wrong aspect posters.
20. 🔴 Text placed on busy art without a scrim/frost (fails C-2) — "it looks cinematic" isn't an excuse.
21. 🟠 Flat 2-stop black gradient over the whole hero (dead art), or visible gradient banding.
22. 🟠 Clear-logo with a white/black matte box, or logo placed over an equally coloured area.
23. 🟡 Same placeholder colour/shape for every loading tile regardless of the real layout.

### Motion stills / interaction evidence
24. 🟠 Mid-frame shows content popping in from scale 0 or flying > 24 dp; bouncy overshoot on taps.
25. 🟠 Blur visible in a mid-scroll frame (animated blur during scroll is forbidden — motion SYSTEM §3.5).
26. 🟡 Skeleton shimmer brighter than the loaded content or not matching shapes.

### Copy & data
27. 🔴 Mock or lorem data: "Movie Title", "Lorem ipsum", "John Doe", "Sample", "Example", identical items repeated
    in a row, placeholder stars "★★★★☆" without a source — D9 "no mock data".
28. 🔴 Marketing filler in UI copy: "Unleash", "Elevate your viewing experience", "Seamless", "Immersive journey",
    "Powered by AI", "Revolutionary". Descriptions must name the visible outcome.
29. 🔴 Raw format strings or enum names (`%d new`, `InfoRich`, `Subs: Nuvio`); "Nuvio" or third-party brands in
    labels.
30. 🟠 Generic reason lines ("Recommended for you", "Top picks") where the variant promises a specific reason
    (Editorial, eyebrow).

### Settings UI
31. 🔴 Variant tiles that are icons or grey wireframes instead of the real variant (users can't tell variants apart).
32. 🟠 Two pickers that change the same visual (e.g. sheet "Floating card" in both layout and motion pages).
33. 🟠 A long list of switches without grouping/preview — "settings dump".

---

## 4. QA report template (one per variant)

```
Variant: <surface> / <variant>   Build: <sha>   Device: 412×915 @2.625   fontScale: 1.0 | 1.3
Signature check: PASS/FAIL — <what is/isn't visibly true>
Content set: #1 bright  #2 busy  #3 dark  #4 no-logo  #5 long/non-Latin  #6 sparse  #7 progress
Findings:
- [🔴] C-2 — overview on #1 measures 3.6:1 (scrim stop at 40 % too light) — shot hero_marquee_rest_1.png
- [🟠] S-2 — 5 distinct vertical gaps (8/12/14/16/22)
- [🟡] T-5 — eyebrow tracking 0 %
Slop tells: none | #<n> ...
Verdict: PASS / FIX / REJECT
```
