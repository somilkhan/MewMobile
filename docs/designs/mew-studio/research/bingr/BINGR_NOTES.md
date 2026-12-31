# Bingr (bingr.st) — teardown notes

Method: server-rendered HTML of /home, /movie/1003596, /explore, /categories, /categories/all/GENRES, /genre/Action
plus the compiled CSS (`all.css`) and the mobile tab-bar JS chunk (`TabBarHost`, chunk 1341). Outlines saved
next to this file (`outline.txt`, `page_*.outline`). No sandbox browser was available to this agent, so there
are no screenshots; every value below is read from markup/CSS/JS (Tailwind px -> treat 1px ≈ 1dp).
Bingr is a Next.js + Tailwind 4 site. Inspiration only — nothing here is to be copied literally.

## Global system
- Canvas: pure `#000`. Surfaces: `#0f1014` (search field, tab bar @96%), `#141419`/90 (floating round buttons),
  `#16181f` (category tile bg), `#1a1c24` (poster placeholder), `#25252b`/95 (active/raised chip).
- Text: white at 90 / 70 / 50 / 45 / 40 / 30 % opacity — hierarchy is done almost entirely with alpha, not hue.
  Nav idle icon `#8f98a2`. No brand accent color anywhere in browsing UI; the artwork is the color.
- Type: Inter (variable 100–900) for everything; Bebas Neue = `--font-display`; Alfa Slab One = `--font-rank`
  (Top-10 numerals). Scale (mobile): section title 18/semibold/tracking-tight @90%; card title 14/semibold;
  card meta 11/medium @50% with `·` separators @30% and `tabular-nums`; hero meta 13/semibold; hero overview
  13 (13.5 on details)/1.5 line-height @65–70%, 3-line clamp; "View all" 13/medium @50% with underline that
  scales from the left on hover (300ms, cubic-bezier(.2,.8,.2,1)); page H1 30/bold/-0.02em.
- Radii: poster 8 (`rounded-lg`); cast poster 12; landscape skeleton 12 (`rounded-xl`); category tile 6
  (`rounded-md`); collection banner 16; search field 16; sheet top 24; everything interactive = full pill.
- Rings instead of shadows: cards have `ring-1 white/5`, hover `white/20`, focus `white/60`. Floating buttons
  use `border white/10` + `shadow 0 8 24 rgba(0,0,0,.45)`.
- Spacing: page gutter 24 (16 on details), section top 32, title->row 16 (+16 row top pad for hover lift),
  row gap 12, grid `2 cols` gap-x 12 gap-y 32. Rows bleed edge-to-edge with `scroll-padding` = gutter.

## Motion vocabulary (from CSS custom properties)
- `rise-in` .4s cubic-bezier(.16,1,.3,1) translateY 12->0 + fade (icons, placeholders, chips).
- `fade-zoom-in` .5s ease-out scale .95->1 (hero title logo); `fade-in` .5s (backdrop image).
- `sheet-up` .34s cubic-bezier(.32,.72,0,1); `sheet-down` .3s cubic-bezier(.32,.5,.3,1) (iOS-sheet curve).
- `toast-in` .42s cubic-bezier(.34,1.4,.64,1) (overshoot); `pop-in` .14s; `swap-in`/`step-next` .22s.
- `skel` 1.8s ease-in-out infinite, opacity 1 -> .42 -> 1, with per-element `animation-delay` stagger
  (+60–70ms per card, +40ms between a card's image/title/meta) and `motion-reduce:animate-none`.
- Content reveal: lazily-loaded rows replace skeletons with `fade-in .7s`.
- Details hero copy: transform+opacity 560ms cubic-bezier(.32,.72,0,1) (scroll-linked lift/fade).

## Mobile tab bar (the most interesting piece) — `TabBarHost`
- Layout: a pill (height 64, inner track 62, radius 999) holding 3 tabs (Home, Categories, My Space — My Space
  icon is the user avatar), each tab width `min(96, (screenW-32-56-12)/3)`; plus a SEPARATE 56dp round Search
  button 12dp to the right. Centered horizontally. Pill: `#0f1014`@96%, border white/10, shadow 0 12 32 /.5.
  Tab content: 24dp icon over 11.5/semibold label, active white, idle white/60.
- Selection thumb: 56dp-high capsule, width tab-8, `white/12` + inset top highlight `rgba(255,255,255,.08)` +
  `0 2 8 /.35` shadow. Moves with `transform 520ms cubic-bezier(.34,1.35,.64,1)` (overshoot) and on each change
  plays a jelly squash keyframe: scale(1,1) -> (1.22,.9)@35% -> (.97,1.03)@75% -> 1, 480ms.
- Drag-to-select: pointer-down on the bar scales thumb to 1.14 (180ms); after 6px of horizontal travel the thumb
  tracks the finger 1:1 (pointer capture); release snaps to nearest tab (round((x-4)/tabW)) and navigates.
  A drag suppresses the click.
- Scroll behaviour: on scroll down >10px the bar FOLDS: clip-path animates from full pill to a 48dp circle at
  the left edge (`inset(16px, W-48px, 0, 0 round 999)`) while translating to x=16; the circle shows the current
  section's icon; Search button shrinks to scale .6 and slides into it. Scroll up >6px or y<24 unfolds.
  Timing: transform/opacity/clip-path 380/240/380ms cubic-bezier(.32,.72,0,1). Route change always unfolds.
  The folded nub is a real button: "Open navigation (Home)".
- Contextual sub-pill: on Home a small 32dp chip row floats 10dp ABOVE the bar (Movies | TV | Anime with 1px
  white/15 dividers, `#25252b`@95 + blur-md, `rise-in`), giving second-level navigation without a top bar.
- On detail routes the first tab's icon/label morphs to the section the detail belongs to (TV/Movies/Anime).

## Home
- Hero: 75vh (max 85vh), horizontally paged with CSS scroll-snap (10 items). Layers bottom->top: backdrop
  (object-top, fade-in) -> PROGRESSIVE BLUR on bottom 55% made of 3 stacked backdrop-blurs (3/10/24px) with
  staggered linear masks -> left-to-right scrim black/80->40->0 -> bottom-to-top scrim black->60%->0 -> extra
  160dp bottom fade. Copy block bottom-left, width 85%, pb 90 (clears tab bar): clear-logo (max-h 60 mobile,
  fade-zoom-in), meta line (rating · year · genre · genre), 3-line overview, actions: 48dp white circle Play +
  pill "See More" (glass `#0f1014`/60 + blur-md + white/20 border). A 40dp glass "Play trailer" button sits
  bottom-right. Desktop has a filmstrip of 72x42 thumbnails (active = 2px white ring + scale 1.1).
- Top chrome: only the logo top-left (safe-area + 16) and a glass status pill top-right. No app bar.
- Content overlaps hero by 16 (`-mt-4`).
- Rows: Trending Right Now = Top-10 with giant outlined-gradient numerals (100px Alfa Slab, scaleX 1.2,
  gradient white->transparent clipped to text, overlapping the 110dp poster by -10); New Movies / Popular TV =
  130dp posters 2:3 with title + meta below; genre rows (Sci-Fi & Fantasy Movies, Action Anime…) = 240dp 16:9
  landscape cards with a 42dp pill CHIP BAR above (filters inside the row); Studios / Popular Genres / Popular
  Languages = 160dp 16:9 artwork tiles (logo baked in), scroll-snap; ~14 rows total.
- Floating 44dp round buttons bottom-right: Back-to-top (appears after scrolling) and Chat.
- Footer is quiet 11px text with a gradient hairline divider.

## Details (movie)
- Backdrop is `position: fixed`, 70vh (min 500): content scrolls OVER it (free parallax), an opacity layer of
  black fades in with scroll, and the bottom gradient grows (`will-change: height`).
- Mobile: a heavy blur layer from 34% down (`backdrop-blur 26, saturate 1.35, brightness .62`, masked) — the
  "frosted lower half" makes copy legible without a flat scrim.
- Copy block (bottom-left, px 16, pb 48): logo, meta line `6.5 • 2026 • PG-13 • 2h 32m` (13/medium, bullets
  @40%), 3-line overview 13.5/1.5 @65%, genre links separated by `|` @30% (tap -> discover), actions: 48dp
  white Play circle, 48dp glass Watchlist, 48dp glass Download; trailer button bottom-right.
- Body: "Actors" = 112dp 2:3 portrait cast cards radius 12 (name 13/medium, role 12 @50%); "Part of the …
  Collection" = 200dp-tall 16-radius banner, backdrop @80% with left scrim, H2 + glass "View The Collection".
- Easter-egg: a full-screen dim + canvas effect on some actions (`fx-dim` 780ms).

## Search / discovery (/explore)
- Sticky header with top gradient (black->70%->0) holding a 56dp 16-radius search field (`#0f1014`, border
  white/7, focus -> `#15171d` + white/20), animated placeholder (`rise-in`).
- Segmented type filter All | Movies | TV Shows | Anime: 32dp pills inside a white/2 track, sliding indicator
  (transform+width 300ms cubic-bezier(.2,.8,.2,1)).
- Empty query shows "Trending Now" grid (2 cols) + "Discover" button -> /discover (filters).

## Categories
- H1 "Categories" + one-line subtitle "Studios, languages, genres and more — pick a lane."
- Rows of 160dp 16:9 tiles: Browse (Sparks, Anime, TV, Movies, News), Studios (Disney+, HBO Max, Peacock,
  Paramount, Netflix, Hulu, Prime Video, Apple TV+), Genres, Languages (English, Japanese, Korean, Hindi, Tamil,
  Telugu, Kannada, Malayalam, Marathi, Bengali…). Each row has View all -> /categories/all/<TYPE> (grid).
- Genre/studio pages: plain 2-col poster grid, skeleton = 14 cells.

## Sheets
- Bottom sheet: `#0b0b0d`, border white/10, top radius 24, 36x4 grabber white/15, eyebrow (11.5 caps
  tracking .14em + white "New" badge), title 24/bold/-0.025em, body 13.5 @70%, actions = 44dp pills (primary
  solid white/black, secondary white/6 + inset ring white/10). Scrim black/80 (blur only on desktop).

## What to take vs. leave
Take: alpha-only hierarchy, progressive bottom blur, tab-bar fold-to-nub, jelly thumb + drag-select, contextual
sub-pill, Top-10 numerals, chip-filtered landscape rows, 16:9 tiles for studios/genres/languages, fixed-backdrop
details with frosted lower half, sticky search with segmented filter, staggered alpha skeleton.
Leave: ads toggle, confetti, chat FAB, web hover states, 75vh hero on short phones, triple stacked blurs on
low-end Android (replace with one masked blur or a scrim).
