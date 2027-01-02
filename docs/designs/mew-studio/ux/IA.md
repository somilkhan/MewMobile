# Mew Studio — information architecture, options, variants & data model

Companion docs: `AUDIT.md` (what exists, what is dead), `HOOKS.md` (where each variant plugs in),
`../motion/SYSTEM.md` (Motion category — referenced, not redefined here).
Branch: `feature/mew-enhance` (based on `enhanced`). Paths relative to `composeApp/src/commonMain/kotlin/com/nuvio/app/`.

## 0. Ground rules this IA enforces

1. **Default = today, byte for byte.** Every style enum has a `Default` (or `Legacy`) value that routes to the
   existing code path; every knob's default is today's value. A user who never opens Studio runs zero new code.
2. **Structure, not paint.** A "variant" changes layout, hierarchy or interaction. Colour/radius/size knobs that
   upstream already offers (Appearance, Poster Card Style, Navigation Bar, Detail Page — AUDIT §7) are never
   duplicated; Studio pages show a "Managed in Settings › …" link row instead.
3. **Dead options first.** The 11 dead rows (AUDIT §2.10) are wired or hidden *before* any new option ships.
4. **Every option has a consumer** (column "Consumer" below) and a live preview binding.
5. **One concept, one name** across hub summary, page row, preview label, search and backup (AUDIT §3.2).
6. User-visible text says "Mew"; third-party brand names (Netflix, Apple) never appear in labels.

---

## 1. New top-level structure

Settings › System › **Mew Enhanced** keeps its entry (title stays "Mew Enhanced"; hub header reads
"Mew Studio"). Hub groups:

| Group | Categories (page) | Status |
|---|---|---|
| **Studio — look & feel** | 1 Home hero · 2 Rows & cards · 3 Navigation · 4 Details · 5 Sheets & menus · 6 Player look · 7 Typography & density · 8 Motion · 9 Effects · 10 Comfort & accessibility | 1, 4 extend existing Hero/Details pages; rest new |
| **Features** | 11 Home & Concierge (smart features) · 12 Playback tools · 13 Interface · 14 Search (phase 2) | 11–13 = existing Home/Player/App pages, cleaned up; Downloads' single row moves to 4 Details ("Season batch download" lives where the button is) and the Downloads page becomes a link to upstream Downloads |
| **Your data** | 15 Presets & backup (old Backup) · 16 Diagnostics | |
| **Community** | GitHub, Telegram · *Support Mew* (donations split out of Help) | |

`MewSettingsSection` gains entries (`Rows`, `Navigation`, `Sheets`, `PlayerLook`, `Typography`, `Motion`,
`Effects`, `Comfort`, `Presets`), each mapped to a new `SettingsPage.Mew*` (page enum lives in upstream
`SettingsModels.kt` — **one block of new entries**, same pattern used for the existing Mew pages). Old
`MewDownloads` page id stays routable (redirects to Details) so saved back-stack / search entries never break.

---

## 2. Hub (entry) design

```
┌ Mew Studio ───────────────────────────── [Search] ┐
│ ┌ Your look ─────────────────────────────────────┐ │  live composite thumbnail: current hero
│ │ [ mini hero ][ row of 3 cards ][ nav pill ]    │ │  variant + current card + current pill,
│ │ Poster art hero · Caption cards · Split pill   │ │  rendered by the real variant composables
│ │ 4 changes from default         [Compare] [▸]   │ │  (scaled, static frame)
│ └────────────────────────────────────────────────┘ │
│ Presets  (Default)(Cinema)(Minimal)(Showcase)(Dense)(Comfort)(+ Save current) │ horizontal chips w/ thumb
│                                                     │
│ STUDIO                                              │
│ ┌──────────┐┌──────────┐   2-column tiles (1 col at │
│ │ thumb    ││ thumb    │   fontScale>1.3); each tile │
│ │Home hero ││Rows&cards│   = live thumbnail of the   │
│ │Poster art││Caption   │   current variant + value   │
│ │●changed  ││          │   summary + "changed" dot   │
│ └──────────┘└──────────┘                            │
│ FEATURES  (list rows, outcome summaries)            │
│ YOUR DATA · COMMUNITY                               │
└─────────────────────────────────────────────────────┘
```

- Summaries describe the **result** ("Poster art · Tall · Thumbnails"), never "x of n on". Built by a pure,
  localized `MewHubSummary` (replaces English `sectionPreviewSummary`; test in `MewPreviewSummaryTest`).
- "Changed" dot = category differs from Default (computed from settings, not seen-ids). "New" badges keep
  the existing `NuvioEnhancedFeature` mechanism; "Mark all seen" moves to the hub overflow menu.
- "Compare" on the Your-look card: press-and-hold shows the Default composite; release returns.
- Tablet / landscape: Your-look card left (sticky), tiles right.
- Low-end (`motionPerformanceMode=Lite` or `ActivityManager.isLowRamDevice`): thumbnails render once to a
  static bitmap (`GraphicsLayer.toImageBitmap`) and are cached per variant.

## 3. Category page template

```
┌ ← Home hero                         [⋯] ┐  ⋯ = Reset Home hero · Copy as preset · Help
│ ┌ PREVIEW (pinned) ───────────────────┐ │  sizes: Collapsed 56dp bar (thumb + summary) /
│ │  real variant, real home content    │ │  Compact 200dp / Large 40% height; drag handle +
│ │ [Hold to compare] [Split] [Replay]  │ │  button (48dp) toggles; size persisted globally
│ └─────────────────────────────────────┘ │
│ STYLE  ◀ [tile][tile][TILE✓][tile] ▶    │  variant picker (§4)
│   Poster art — tall poster crop with    │  1-line description of selected variant
│   actions on the right.                 │
│ ESSENTIALS  (3–6 knobs that apply)      │
│ ▸ More options (advanced knobs)         │  collapsed by default; global "Always show
│ ── Managed elsewhere ──                 │  advanced options" in Interface
│ Hero style & trailers  › Home Layout    │  deep links to upstream pages, never duplicated
│ Notes: "Overview is always shown in     │  compatibility notes (§6) when something was
│  Showcase."                             │  auto-adjusted
└─────────────────────────────────────────┘
```

- **Pinned preview**: the Mew page emits its own `stickyHeader` (title + back + preview); the upstream title
  sticky is suppressed for Mew pages by one hook (HOOKS §12). Collapsed bar keeps a 48dp expand target and
  announces "Preview, collapsed. Poster art hero." Preview never autoplays video or sound; Replay plays motion
  once (respects reduced motion).
- **Before/after**: (a) *Hold to compare* — press-and-hold renders the Default variant with the user's content
  (and TalkBack action "Show default"); (b) *Split* — draggable vertical divider, left = Default, right = current,
  divider handle 48dp, keyboard ←/→ moves 10 %. Both are pure preview state, nothing persisted.
- **Reset**: per knob (rows that differ from default show a "Changed" dot; long-press / overflow → "Reset to
  default"); per category (page ⋯ → "Reset Home hero" → immediate reset + Snackbar "Home hero reset · Undo",
  8 s); global ("Reset Mew Studio" in Presets & backup, confirm dialog; a snapshot is saved first so it can be
  restored from "Recent snapshots"). Resets never touch feature toggles or upstream settings.
- **Descriptions**: one outcome sentence per option ("Shows the next title's poster peeking at the edge"),
  plus a chip "Applies to: Poster art, Peek" when a knob is variant-specific. Disabled rows say *why* and
  *how to fix* ("Turn on Hero ratings to change this") through localized strings and `stateDescription`.
- **Beginner vs advanced**: Style + Essentials visible; "More options" holds the rest. Search always finds
  advanced options and auto-expands the section when landing on one.
- **Search**: all options come from one registry `MewStudioOption(key, section, titleRes, descRes, keywordsRes,
  advanced, appliesTo)` that also drives rendering, hub counts and backup labels → search can't drift. Results
  deep-link to the row (scroll + 1 s highlight pulse, `liveRegion` announcement). Synonyms per option
  ("banner, carousel, spotlight" …).
- **Rows**: Mew-owned `MewStudioSwitchRow` uses `Modifier.toggleable(role = Role.Switch)` and
  `Switch(onCheckedChange = null)` (one focus stop); choice rows use `selectableGroup` + `Role.RadioButton`;
  min height 56dp, targets ≥ 48dp.

## 4. Variant picker UX ("Style" carousel)

- **Layout**: horizontal `LazyRow` of tiles, 9:16 tiles 112×200dp on phones for vertical surfaces (hero, details),
  16:9 168×96dp for horizontal ones (nav pill, rows, sheets). Snap to tile start; 12dp gap; first tile is always
  **Default** (today's look) labelled with a "Default" badge; selected tile shows 2dp ring + check badge + label in
  bold; tile caption = variant name (max 2 lines, never truncated mid-word; tile grows in height at large font).
- **Live mini-previews**: each tile renders the *real* variant composable inside a fixed virtual viewport
  (e.g. 360×640dp) scaled with `graphicsLayer { scaleX = scaleY = tileW/360 }`, fed with the user's actual
  content: current hero items from `HomeRepository` (first item), first catalog row, current nav items, the
  last-opened title for details. If content is not loaded yet, the tile shows the variant's skeleton silhouette
  (from `HomeSkeletonLoading` shapes) and caption "Loads your content" — no fake titles (brief: no mock data).
  Tiles are static frames: no video, no auto-advance; only the tile in the big pinned preview animates.
- **Interaction**: tap = select & apply immediately (reversible; big preview cross-fades ≤200 ms; Snackbar not
  needed because the previous tile stays one tap away). Long-press / TalkBack custom action "Preview without
  applying" shows the variant in the big preview with an "Apply · Cancel" bar (try-before-commit for people who
  dislike instant apply). Swiping the **big preview** horizontally steps through variants (preview only, Apply
  bar appears).
- **Incompatible variants** are still shown but dimmed with a lock-free "Needs …" caption (e.g. "Needs bottom
  navigation") and open an explainer + one-tap fix (deep link to the upstream page). Never silently hidden — the
  user must learn why.
- **Accessibility**: `Modifier.selectableGroup()` on the row; each tile `selectable(role = Role.RadioButton)`,
  contentDescription "Poster art, style 5 of 11, selected, changed from default". Visible focus ring for keyboard/
  D-pad. Picker also available as a plain radio list (toggle "List view" icon, and automatically when TalkBack is
  on and `fontScale ≥ 1.3`).
- **Perf**: tiles composed lazily; at most 4 live tiles; Lite mode renders each tile once to bitmap and reuses it.

---

## 5. Categories, style pickers, knobs and options

Notation — Type: `S` switch, `E` enum/segmented, `N` number/stepper, `L` link. **Bold** value = default (today).
Consumer = file that reads the value. Variant columns in the compat tables: ✓ applies · – hidden (n/a) ·
A auto-adjusted (explained in a note).

### 5.1 Home hero  (extends existing Hero page)

**Style picker `heroStyle: MewHeroStyle`** — existing looks become named variants (they already exist as
booleans/enum; picker writes the legacy fields, see §7.3), plus new ones:

| # | Variant | Structure / interaction | Origin | Consumer |
|---|---|---|---|---|
| 0 | **Default** | whatever the legacy fields say | existing | `HomeScreen.kt` hero block |
| 1 | Classic banner | original upstream Nuvio banner | existing `originalNuvioHeroBannerEnabled` | `MewHomeHeroSection` |
| 2 | Balanced | Mew default page, centred logo, meta rail, CTA pair | existing `heroDisplayMode=Balanced` | `HeroContentBlock` |
| 3 | Cinematic | taller, minimal chrome, artwork-led | existing `Cinematic` | same |
| 4 | Info rich | overview card + ratings rail | existing `InfoRich` | same |
| 5 | Poster art | poster crop + right action rail | existing `posterArtHeroEnabled` | `PosterArtHeroPage` |
| 6 | Showcase | streaming-style hero with muted video preview, sound button, signals row | existing `streamingShowcaseHeroEnabled` | `StreamingShowcaseHeroPage` |
| 7 | **Peek carousel** *(new)* | inset rounded card (~84 % width) with previous/next cards peeking; logo + one meta line under the card; swipe moves cards, not the whole screen | new | `mew/MewHeroPeekCarousel.kt` |
| 8 | **Split spotlight** *(new)* | artwork occupies end 60 %, fades into a solid text column at start (landscape/tablet); on phones artwork top 55 % with text block on solid surface below → maximum legibility, no text over busy art | new | `mew/MewHeroSplitSpotlight.kt` |
| 9 | **Logo stage** *(new)* | full-bleed art, only title logo + one Play pill; metadata, overview and secondary actions revealed by tap on the logo ("progressive disclosure") | new | `mew/MewHeroLogoStage.kt` |
| 10 | **Filmstrip** *(new)* | full-bleed hero with a thumbnail strip of the other hero items along the bottom acting as the pager (tap a thumb to jump; current thumb enlarged) — replaces dots | new | `mew/MewHeroFilmstrip.kt` |
| 11 | **Mosaic** *(new)* | static editorial grid: one large tile + two stacked small tiles (3 hero items visible at once), no auto-advance → good for low-end/no-motion users | new | `mew/MewHeroMosaic.kt` |

**Knobs** (shared, stored in Studio blob unless marked *legacy*):

| Knob | Type / values | Consumer |
|---|---|---|
| Artwork source *(legacy `heroArtworkSource`)* | E **Backdrop**/Poster | `HomeScreen.kt:1329` |
| Metadata layout | E → §5.4 (`metaStyle`) | hero variants |
| Ratings *(legacy `showHeroRatings`)* / Ratings above metadata *(legacy)* | S / S | `HomeScreen.kt:1337–1338` |
| Overview *(legacy `showHeroOverview`)* | S | `HomeScreen.kt:1341` |
| View details button *(legacy `showHeroDetailsButton`)* | S | `HomeScreen.kt:1344` |
| Hero height | E **Variant default**/Short/Tall | `mobileHeroHeight`, `posterArtHeroHeight`, `MewHomeHeroReservedSpace` |
| Page indicator | E **Variant default**/Dots/Bars with progress/Counter "2/8"/None | `HeroPageIndicator`, `StreamingShowcaseIndicators` |
| Call-to-action layout | E **Variant default**/Play + Info/Play only/Icon buttons | `HeroCtaButton`, `StreamingShowcaseNetflixActionRow` (rename to `…ShowcaseActionRow` in Mew code) |
| Title display | E **Logo when available**/Always text | `selectHomeHeroLogoUrl` |
| Auto-advance interval | E **Upstream default**/5 s/8 s/12 s (only when upstream auto-scroll on) | pager effect in `MewHomeHeroSection` |
| Video preview + sound *(legacy, Showcase only)* | S/S | `HomeScreen.kt:1333–1335` |
| Hero items count | E **All**/5/3 | hero item list in `HomeScreen.kt` (Mew block) |

New non-style options in this category (≥5): hero height, page indicator, CTA layout, title display,
auto-advance interval, hero items count. "Hero refresh haptics" (dead) is removed until pull progress is ported.

**Compatibility (home hero)**

| Knob \\ Variant | Classic | Balanced/Cinematic/Info rich | Poster art | Showcase | Peek | Split | Logo stage | Filmstrip | Mosaic |
|---|---|---|---|---|---|---|---|---|---|
| Artwork source | – | ✓ | A (poster forced) | A (backdrop) | ✓ | ✓ | ✓ | ✓ | ✓ |
| Metadata layout | – | ✓ | ✓ | ✓ | A (one line max → Minimal) | ✓ | ✓ (revealed panel) | ✓ | A Minimal |
| Ratings / above | – | ✓ | ✓ | ✓ | – | ✓ | ✓ | ✓ | – |
| Overview | – | ✓ | ✓ | A (always on) | – | ✓ | ✓ (revealed) | ✓ | – |
| Height | – | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ |
| Page indicator | – | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | A (thumbs are the indicator) | – |
| CTA layout | – | ✓ | A (rail) | ✓ | ✓ | ✓ | A (Play only) | ✓ | – |
| Auto-advance | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | ✓ | – (static) |
| Video preview | – | – | – | ✓ | – | – | – | – | – |

Global: upstream Home Layout hero style **Card** or **hero trailers on** → all Mew hero variants inert (existing
`useUpstreamHero`); page shows a banner "Mew hero styles are paused while Home Layout › Hero uses Card style or
trailers" + link. Reduced motion → auto-advance off unless user explicitly set an interval; Peek scale animation
becomes cross-fade.

### 5.2 Cinematic header (details) — sub-picker shown when Details hero = Cinematic

**Style `cinematicLayout: MewCinematicLayout`** (applies on top of `CinematicDetailHeader`, `components/CinematicDetailHeader.kt`):

| # | Variant | Structure |
|---|---|---|
| 0 | **Default** | trailer/backdrop band + logo + productions/where-to-watch logo row |
| 1 | Letterbox | 2.39:1 band with black bars; title and meta live *in* the lower bar like opening credits |
| 2 | Theatre | artwork fills ~85 % of viewport; content sheet overlaps and pulls up over it on scroll |
| 3 | Logo spotlight | centred large title logo over vignette; productions row becomes a slowly scrolling marquee (static under reduced motion) |
| 4 | Credits | artwork top; "Directed by / Starring / Studio" set as typographic credit lines instead of logo chips |
| 5 | Poster inset | backdrop band with the poster card overlapping the bottom edge, meta to its right |

Knobs: content row (*legacy* `cinematicHeaderContentMode` Productions/Where to watch/Hidden — applies to 0, 3, 5;
A→Hidden in 1; 4 uses credits instead), band height (Short/**Default**/Tall: 0, 2, 5), trailer autoplay inherits
upstream Detail Page trailer setting (never duplicated), bottom fade (**Default**/Soft/Hard), logo size (**Auto**/Large).

### 5.3 Details hero  (extends existing Details page)

**Style `detailsHero: MewDetailsHeroStyle`**

| # | Variant | Structure / interaction | Consumer |
|---|---|---|---|
| 0 | **Default** | `DetailHero` on phone, `TabletDetailHero` on tablet | `MetaDetailsScreen.kt:1428` |
| 1 | Cinematic header | existing (`cinematicDetailHeaderEnabled`), + §5.2 layouts | `CinematicDetailHeader` |
| 2 | **Poster split** | poster card start, title/meta/actions end, over dimmed backdrop — scannable, like a catalogue page | `details/components/mew/MewDetailHeroPosterSplit.kt` |
| 3 | **Immersive sheet** | full-screen artwork; the whole details body is a draggable sheet with two detents (peek with title+Play, full) | `…/MewDetailHeroImmersive.kt` |
| 4 | **Compact banner** | short 16:9 strip, title & actions below on solid surface → content-first, fastest to episodes | `…/MewDetailHeroCompact.kt` |
| 5 | **Centred logo** | symmetric: big centred logo, centred meta and pill actions, gradient to background | `…/MewDetailHeroCentered.kt` |
| 6 | **Gallery** | hero is a pager of backdrops/stills (from meta images) with counter; tap opens full-screen viewer | `…/MewDetailHeroGallery.kt` |

Knobs: metadata layout (§5.4), actions layout (**Default**/Icon row/Stacked full-width/Floating play button),
hero height (Short/**Default**/Tall), overview length (**3 lines**/5/Full with "More"), show genres (S **on**),
logo vs text title (**Logo when available**/Text). Upstream-owned & linked: background mode, trailer, icon action
row, poster transition.

Compat: Cinematic ⟂ Mew Read stays (existing rule). Immersive sheet → upstream `posterTransitionEnabled` still
works (shared element lands on sheet poster); Immersive + upstream **tab layout** → A to Compact banner (tabs need a
fixed header). Gallery with < 2 images → A to Default. Tablet landscape: 3 & 4 A to Poster split. Actions "Floating
play" disabled when `MewAiAssistantFab` visible on the same corner → moves FAB to start.

### 5.4 Metadata layout (shared by home hero & details hero)

**Style `metaStyle: MewMetaStyle`** + scope knob `metaScope` (**Both**/Home only/Details only)

| # | Variant | Structure |
|---|---|---|
| 0 | **Default** | per-surface current rendering (`HeroMetaGlassRail` / `DetailMetaInfo`) |
| 1 | Dot line | single line: 2024 · 2h 14m · 16+ · Drama, tabular numbers |
| 2 | Chip row | each fact in an outlined pill; ratings as logo chips |
| 3 | Two-tier | primary line large (year · runtime · rating), secondary small (genres, network) |
| 4 | Icon rail | icon + value pairs (calendar, clock, star, tv) — scannable, language-light |
| 5 | Score-first | large rating numerals block (IMDb / TMDB / RT) then a small dot line |
| 6 | Minimal | year + runtime only |

Knobs: fields (multi-select: Year, Runtime, Age rating, Genres, Seasons, Network/studio, Ratings — default = today's
set), separator (Dot/Slash/Bar — Dot line & Two-tier only), ratings sources order (reuse upstream ratings settings; no
duplicate), max genres (**2**/1/3), age-rating badge style (**Text**/Outlined badge).
Consumers: `MewHomeHeroSection` meta composables, `DetailMetaInfo` via Mew wrapper `MewDetailMetaLine`.
Compat: Score-first requires ratings on (home `showHeroRatings`; details upstream overall ratings) else A→Two-tier;
Peek/Mosaic home heroes force Minimal (§5.1).

### 5.5 Details design (page body)

**Style `detailsBody: MewDetailsBodyStyle`** — wraps each upstream section; order/visibility stay upstream.

| # | Variant | Structure |
|---|---|---|
| 0 | **Default** | current stacked sections |
| 1 | Grouped cards | each section in an inset rounded container with header — clearer boundaries |
| 2 | Editorial | large section titles, generous rhythm, cast as portrait tiles with role below, pull-quote overview |
| 3 | Accordion | dense: sections collapse to headers with one-line summary; tap to expand (state remembered per section) |
| 4 | Two-pane | tablet/landscape: hero + actions pinned left, sections scroll right; phone A→Grouped |
| 5 | Episodes first | series: episodes directly under actions, "About" (overview, cast, info) folds into one expandable card; movies A→Default |

Knobs: section spacing (**Default**/Tight/Airy), section headers (**Default**/Large/Small caps), show section
dividers (S **off**), remember expanded sections (S **on**, Accordion only), "Season batch download" (*legacy*
`seasonBatchDownloadEnabled`, moved here from Downloads page), Mew Read (*legacy* `nuvioReadEnabled`).
Consumer: `MetaDetailsScreen.kt` section loop → `details/mew/MewDetailSectionFrame.kt`.
Compat: upstream **tab layout on** → body styles A→Default (banner explains); Two-pane ✕ Immersive sheet → Immersive
wins, body A→Grouped.

### 5.6 Rows & cards (home)

**Card style `cardStyle: MewCardStyle`** (scope: Home catalog rows; `HomePosterCard` hook)

| # | Variant | Structure |
|---|---|---|
| 0 | **Default** | upstream `NuvioPosterCard` with title below |
| 1 | Caption overlay | title + year inside the artwork on a bottom gradient; no text below → denser rows |
| 2 | Caption strip | opaque translucent strip at the bottom of the card (no blur) with title and progress |
| 3 | Art only + focus label | no text; title appears as floating label on press/focus and in TalkBack |
| 4 | Ranked | large outlined numeral beside the poster (rows chosen by knob) |
| 5 | Info card | poster + side panel (title, year, rating, 2 genres) — wide card for browsing by facts |
| 6 | Ambient | poster with a soft glow from its dominant colour (cached `ArtworkDominantColor`) |

**Row style `rowStyle: MewRowStyle`** (`HomeCatalogRowSectionContent` hook)

| # | Variant | Structure / interaction |
|---|---|---|
| 0 | **Default** | `NuvioShelfSection` LazyRow |
| 1 | Spotlight first | first item rendered as a 2× landscape card with logo, then normal cards |
| 2 | Centre peek | paged, centred item at 100 %, neighbours 90 % and dimmed; title of centred item shown under row |
| 3 | Two-row grid | `LazyHorizontalGrid` with 2 rows — twice the items per screen |
| 4 | Expand on tap | first tap expands the card in place to a landscape preview with overview + Play/Details; second tap opens |
| 5 | Wall | 3-column vertical grid of 6 items + "See all" tile — good for short rows |

Knobs (rows & cards): ranked rows (**Rows named Top/Trending**/First row/All), card title lines (**1**/2),
show year (S **today's**), progress on cards (S **off**; uses watch progress already loaded), "See all" as end card
(S **off**), row header style (**Default**/Large/Compact with count), row item count cap (**All**/10/20), apply cards
to Library & Search (S **off**, phase 2, `NuvioPosterCard` hook risk H).
Linked upstream: width/height/corner radius/landscape/hide labels/depth effect/In-library badge (Poster Card Style),
Continue Watching style (upstream has 3 — Mew adds none; justified).

Compat: upstream **landscape mode** → card styles 4 (Ranked) and 5 (Info card) A→Caption overlay; upstream **hide
labels** → Default/Caption strip keep art-only; row 3 (Two-row grid) ✕ card 5 (Info card) → card A→Default; row 2 (Centre
peek) ✕ card 4 (Ranked) → numerals move under card; row 1 Spotlight first uses landscape art regardless of card style;
motion `carouselSnap` (M5) is ignored by rows 2 and 5 (they define their own snapping/none).

### 5.7 Navigation (floating pill)

**Style `navStyle: MewNavStyle`** (`MainTabsDestination.kt:189` hook)

| # | Variant | Structure / interaction |
|---|---|---|
| 0 | **Follow Navigation Bar settings** | upstream `FloatingNavigationBar` untouched |
| 1 | Split search | tabs pill + separate 56dp round Search button beside it (search one tap from anywhere) |
| 2 | Sliding thumb | icons over labels, a capsule thumb slides between tabs following finger on drag-across |
| 3 | Icon dock | icons only, active icon enlarged with its label in a small tooltip above |
| 4 | Minimal underline | no container; icons on scrim with a short underline under the active tab |
| 5 | Orb | resting state is one circle showing the current tab's icon; tap (or swipe up) fans out the full pill |
| 6 | Profile end | pill of tabs + avatar button at the end that opens the profile switcher (replaces the Profile tab) |

Knobs: labels (**Variant default**/Always/Active only/Never — not on 3/4), haptic on tab change (motion M11), hide
on scroll (motion M2 — single source), search button position (Start/**End**, variant 1), badge style
(**Dot**/Count). Upstream-owned & linked: style, position, glass, glow, icon colour, liquid glass parameters.
Compat: requires upstream style ≠ Classic, position Bottom, not iOS native tabs, not tablet top rail → otherwise
picker tiles show "Needs bottom floating bar" and the resolved style is Follow. Orb ✕ motion M2 "Minimize to orb"
→ M2 A→Classic. Glass/blur params flow into every variant via the given `backdrop`; < Android 12 no blur.

### 5.8 Sheets & menus

**Sheet style `sheetStyle`** (`core/ui/BottomSheet.kt › NuvioModalBottomSheet` chrome hook): **Default**, Floating card
(detached, 12dp inset, all corners rounded), Centred dialog (short sheets ≤ 5 actions become dialogs), Side panel
(tablet/landscape from the end edge; phone A→Default), Compact list (denser 48dp rows, grouped with headers),
Full-height large title (expands to top with large title + close).
**Poster quick menu `quickMenuStyle`** (`PosterActionSheet.kt` hook): **Default** (sheet), Context menu (zoomed poster
+ anchored action list at the card — iOS-like), Action grid (2×3 tiles with icons), Inline bar (actions slide up from
the card itself), Radial (hold-drag to choose; always paired with tappable buttons for a11y).
Knobs: scrim strength (**Default**/Light/Strong), drag handle (S **on**), dismiss on scrim tap (S **on**), sheet max
width on tablets (**Default**/480/640dp), show poster header in quick menu (S **on**).
Presentation animation belongs to motion M6 (no duplication); "Floating card" in M6 = motion only, layout here.
Compat: player sheets (`PlayerSheets`) excluded; Centred dialog never used for sheets with text fields or lists > 6.

### 5.9 Player look (Mew overlays only; layouts stay upstream)

**Status overlay style `playerStatusStyle`** (`MewPlayerControlsExtras.kt`, existing hook PlayerControls.kt:372):
**Off (today, legacy `playerStatusOverlayEnabled=false`)**, Corner clock, Info pill (clock · battery · ends at), Top
strip (title · episode · clock), Minimal dot clock, Progress hairline (thin progress line at bottom edge while
controls hidden). Fixes the AUDIT P3 copy: "shown while controls are hidden".
**Seek feedback style `seekFeedbackStyle`** (double-tap/skip feedback): **Default**, Side arcs with accumulating
"+30 s", Centre pill, Ripple from tap point, Minimal text.
Knobs: overlay position (Top start/**Top end**/Bottom end), overlay opacity (**70 %**/50/90), show battery (S on),
24-hour clock (**System**/On/Off), seek bar thickness (**Default**/Thin/Thick — via `MewSeekBar`).
Upstream-owned & linked: layout, toolbar buttons, glass controls, end time, skip seconds, seek previews.

### 5.10 Typography & density

Options: Respect system text size (S **off** = today's forced fontScale 1; on = honour up to 1.3×, app-wide, Advanced,
`Theme.kt` hook); Density for Mew surfaces (**Comfortable**/Compact/Spacious); Hero title style when no logo
(**Bold**/Condensed caps/Light large); Section header case (**As is**/Small caps tracked); Numeral style (**Default**/
Tabular in meta lines); Line clamp for overviews (**3**/4/5). Custom font stays upstream (link).
Consumers: Mew variants via `LocalMewStudioStyle.typography`; app-wide only for the first switch.

### 5.11 Motion

Fully specified in `../motion/SYSTEM.md` §1 (M1–M14: intensity, nav pill scroll behaviour, hero transition, card press,
carousel snap, sheet presentation, details entrance, FAB expand, state transitions, skeleton style, haptics level,
shared elements, performance mode, navigation transitions). Studio page = same template; style pickers are the
motion variant sets. Storage: inside the Studio blob as `motion` (§7) — **recommend the motion spec adopt this
instead of new flat fields on `StoredNuvioEnhancedSettings`.**

### 5.12 Effects (Mew surfaces only)

Options: Hero vignette (**Off**/Soft/Strong), Film grain on heroes (S **off**; pre-rendered tiled bitmap, no shader,
disabled in Lite), Ambient glow behind details poster (S **off**; dominant colour gradient), Text scrim behind hero
copy (**Auto**/Always/Off — legibility on bright art), Row edge fade (S **off**; fades rows into the gutter),
Artwork tint on Mew sheets/pill (S **off**). Theme, glass, dynamic background, depth effect stay upstream (links).

### 5.13 Comfort & accessibility (new category)

Options: No autoplay video previews (S **off**; overrides Showcase/cinematic previews), Previews start muted (S **off**
→ ends sound-on autoplay concern; presets turn it on), Reduce transparency (S **off**; Mew variants use solid surfaces),
Bigger touch targets in Mew controls (S **off**; 56dp), High-contrast text on artwork (S **off**; forces scrim + 4.5:1),
Follow system reduced motion (S **on** — reads `rememberSystemMotionSignals` from motion spec), Hold-to-confirm for
destructive Mew actions (S **off**).

### 5.14 Features pages (existing, cleaned)

- **Home & Concierge** → rename "Smart features"; master toggle label = "Smart features"; rows moved: Concierge block
  says "Shown on Settings › Profile"; dead rows wired or hidden (AUDIT §2.10). New useful options (≥5, all already
  backed by data): Concierge position (**Profile page**/Top of Home — one Mew hook in HomeScreen), Ready badge wired
  into Continue Watching (fix H4), Release Radar row on Home (wire `libraryEnhancedSections`), Smart shelves on Home
  (wire `HomeSmartShelfComposerSection`), Quiet Home actually hides Concierge/Radar/Smart shelves (fix H10).
- **Playback tools** — remove dead selector/Next Ep rows or wire Next Ep gate; fix status overlay copy; keep
  prefetch/autoplay/sync/random/memory-safe. (Visual items moved to Player look.)
- **Interface** — status bar (Android only; hide on iOS), highlights, live preview, Always show advanced options,
  preview size default, tours.
- **Downloads** — page removed; season batch moved to Details; link to upstream Downloads. (Fewer than 5 justified:
  every other download option is upstream-owned.)
- **Diagnostics** — 2 actions; fewer than 5 justified (support tool, not customization).
- **Search (phase 2)** — search bar placement (**Top**/Bottom reachable/Floating pill), results layout (**Grid**/List
  with meta/Mixed), recent searches style (**List**/Chips), show CloudStream results inline (existing behaviour) vs
  section, empty state (**Discover**/Recents only).

---

## 6. Compatibility engine (cross-category)

A pure function in `features/settings/mew/MewStudioResolver.kt`:

```kotlin
data class MewStudioContext(
    val upstreamHeroCardOrTrailers: Boolean, val navBarStyle: NavBarStyle, val navOnTop: Boolean,
    val nativeTabs: Boolean, val isTablet: Boolean, val isLandscape: Boolean,
    val detailTabsEnabled: Boolean, val landscapePosters: Boolean, val hideLabels: Boolean,
    val reducedMotion: Boolean, val lowPerformance: Boolean, val sdkInt: Int,
)
data class MewStudioAdjustment(val key: MewStudioOptionKey, val reason: MewAdjustReason)
fun resolveMewStudio(s: MewStudioSettings, legacy: NuvioEnhancedSettingsUiState, ctx: MewStudioContext):
    Pair<ResolvedMewStudioStyle, List<MewStudioAdjustment>>
```

- Stored settings are **never rewritten** by the resolver (a temporary constraint, e.g. rotating to landscape, must not
  lose the user's choice). Pages render `adjustments` as notes; picker tiles use them for "Needs …" captions.
- Precedence: Comfort > Upstream constraints > Performance (Lite) > Reduced motion > per-variant rules > knobs.
- Disallowed combos (hard): Cinematic header + Mew Read (existing); Poster art + Showcase (now impossible — single
  enum); Orb nav + "Minimize to orb" scroll behaviour.
- Auto-adjusted (soft): everything marked A in §5 tables; Lite → Ambient/grain/glass strip → solid, video off, tiles
  static; < Android 12 → no RenderEffect blur anywhere (strips use translucent solid).
- Unit-tested as a table: every (variant × knob × context flag) row has an expected outcome (§8).

## 7. Settings data model

### 7.1 Options evaluated

| Option | Pros | Cons |
|---|---|---|
| A. New flat fields on `StoredNuvioEnhancedSettings` (+UiState +publish) | simplest decode; motion spec's current plan | ~60+ fields × 3 places of manual copy; one bad enum resets **all** Mew settings (no `coerceInputValues`); a downgraded build re-persists the payload **without** the new fields → Studio wiped on downgrade |
| B. One nested field `studio: MewStudioSettings` inside the same payload | 3 one-line edits; backup/import free | same downgrade wipe; decode failure still all-or-nothing unless nested lenient decoding |
| **C. Separate `MewStudioSettings` blob, own key** ✅ | old builds never touch it (survives downgrade); a corrupt/unknown Studio blob can't reset existing Mew options; independent `schemaVersion`; Studio repo is fully Mew-owned & testable; no growth of the 583-line repo | needs a second key in storage actuals (~10 lines × android/ios/desktop) and backup wrapper |

**Decision: C.** Key `ProfileScopedKey.of("mew_studio_payload")` in the same `nuvio_enhanced_settings` prefs file
(add `loadStudioPayload()/saveStudioPayload()` to the existing `NuvioEnhancedSettingsStorage` expect object, which is
Mew-owned). Profile switch: `MewStudioSettingsRepository.onProfileChanged()` called next to the existing enhanced
reload (one line in the same Mew call site). Writes use `apply()` and are debounced 300 ms (sliders/steppers).

### 7.2 Shape

```kotlin
@Serializable data class MewStudioSettings(
    val schemaVersion: Int = 1,
    val hero: HeroStudio = HeroStudio(),          // style = Legacy, knobs = Variant default …
    val cinematic: CinematicStudio = CinematicStudio(),
    val detailsHero: DetailsHeroStudio = DetailsHeroStudio(),
    val meta: MetaStudio = MetaStudio(),
    val detailsBody: DetailsBodyStudio = DetailsBodyStudio(),
    val rows: RowsStudio = RowsStudio(),
    val nav: NavStudio = NavStudio(),
    val sheets: SheetsStudio = SheetsStudio(),
    val playerLook: PlayerLookStudio = PlayerLookStudio(),
    val typography: TypographyStudio = TypographyStudio(),
    val motion: MotionStudio = MotionStudio(),     // fields from motion/SYSTEM.md §1
    val effects: EffectsStudio = EffectsStudio(),
    val comfort: ComfortStudio = ComfortStudio(),
    val ui: StudioUiPrefs = StudioUiPrefs(),       // preview size, advanced visible, picker list view
    val userPresets: List<MewStudioPreset> = emptyList(),   // max 5
    val snapshots: List<MewStudioSnapshot> = emptyList(),   // last 3, for global-reset/preset undo
)
```

- **One enum style + shared knobs per surface**: `data class HeroStudio(val style: MewHeroStyle = Legacy, val height:
  MewHeroHeight = VariantDefault, val indicator: …, val cta: …, val title: …, val autoAdvance: …, val itemCount: …)`.
  Knobs are stored independently of style, so switching variants and back restores the user's knobs.
- Every enum carries stable `@SerialName("peek_carousel")` ids and uses a **lenient serializer** (unknown → default),
  generated per enum by a tiny `MewLenientEnumSerializer<T>(entries, default)`. The Studio `Json` also sets
  `coerceInputValues = true`, `ignoreUnknownKeys = true`, `encodeDefaults = true`. Each sub-object decodes
  independently (`JsonObject` → per-section `runCatching` decode) so one bad section resets only itself.
- Recommend the same `coerceInputValues = true` one-liner for the existing enhanced `Json` (fixes AUDIT §1 risk).

### 7.3 Legacy fields ↔ new style enums (no destructive migration)

- Existing options remain the source of truth in `StoredNuvioEnhancedSettings` (hero booleans, `heroDisplayMode`,
  `cinematicDetailHeaderEnabled`, `nuvioReadEnabled`, `playerStatusOverlayEnabled`, `seasonBatchDownloadEnabled`…).
- `HeroStudio.style = Legacy` means "derive from legacy fields" → a pure `effectiveHeroStyle(legacy, studio)`.
- Picking an **existing** look (Classic/Balanced/Cinematic/Info rich/Poster art/Showcase) **writes the legacy fields**
  (exactly what today's toggles write) and sets `style = Legacy`; picking a **new** look sets `style = PeekCarousel`
  etc. and leaves legacy fields untouched. Consequences: downgrade shows the user's last legacy look; backup files
  import on old builds; no migration code ever deletes data. Same pattern for details hero (Cinematic ⇄
  `cinematicDetailHeaderEnabled`) and status overlay (Off ⇄ `playerStatusOverlayEnabled=false`).
- `schemaVersion` bump hook: `migrate(from, json)` steps, each covered by a golden-JSON test.

### 7.4 Profile sync (`core/sync/ProfileSettingsSync.kt`)

Today Mew options are **not** synced (AUDIT §6.1). The blob goes to `api.nuvio.tv`, the upstream backend shared with
other Nuvio clients that decode `MobileProfileSettingsFeatures` and re-push their own shape — an extra Mew key would
be dropped by those clients and ping-pong. **v1: do not sync Studio.** Provide portability through backup files and
**preset share codes**. If Mew later runs its own backend (or upstream adds an opaque per-client field), add
`@SerialName("mew_studio_payload") val mewStudioPayload: String = ""` to `MobileProfileSettingsFeatures`, apply only
when non-empty and newer (`updatedAt`), behind an Interface toggle "Sync Mew Studio (beta)".

### 7.5 Backup & restore (`NuvioEnhancedBackup*`, `ProfileSettingsSync.exportBackupJson/importBackupJson`)

- Export stays a **superset of today's file**: the existing enhanced JSON object plus one extra top-level key
  `"mew_studio": { … }`. Old builds ignore the key (ignoreUnknownKeys) → old builds can import new files; new builds
  import old files (no key → Studio untouched or reset to default — ask: "This backup has no Studio look. Keep current
  look / Reset look").
- Before any import or preset apply, the current Studio blob is pushed to `snapshots` (undo).
- Optional "Include upstream options shown on Mew pages" (hero auto-scroll/motion preview, subtitle sync, random next,
  memory-safe buffer) — fixes AUDIT §6.2; page copy rewritten to state exactly what is included.
- Presets: `MewStudioPreset(name, studio-only subset)`; share code = `mew1:` + base64url(gzip(json)); paste dialog
  validates and previews before applying. Built-in presets are code constants (not stored).

### 7.6 Built-in presets (touch Studio look fields only)

| Preset | Hero | Cards / rows | Nav | Details | Other |
|---|---|---|---|---|---|
| Default | Legacy | Default/Default | Follow | Default | everything default (= Reset) |
| Premiere | Logo stage, Tall | Caption overlay / Spotlight first | Minimal underline | Cinematic + Theatre | vignette Soft, motion Standard |
| Minimal | Split spotlight | Art only / Default | Icon dock | Compact banner + Accordion | meta Minimal |
| Showcase | Showcase (legacy) | Ranked on Top rows / Centre peek | Split search | Immersive sheet | previews muted |
| Dense | Mosaic, Short | Caption strip / Two-row grid | Follow | Poster split + Accordion | density Compact |
| Comfort | Split spotlight | Info card / Default | Split search | Compact banner + Grouped cards | Comfort: no autoplay, muted, reduce transparency, high-contrast, big targets; motion Reduced |

## 8. Tests (commonTest unless noted)

1. `MewStudioSettingsSerializationTest`: empty `{}` → defaults; golden v1 JSON round-trip; unknown enum id → default;
   one corrupt section resets only that section; unknown keys ignored; `encodeDefaults` stable output.
2. `MewStudioDefaultsAreTodayTest`: `resolveMewStudio(MewStudioSettings(), legacy, ctx)` yields `Default/Legacy` for
   every surface for a matrix of legacy states → guarantees "default users see no change".
3. `MewHeroStyleLegacyMappingTest`: `effectiveHeroStyle` for all 6 legacy combinations; picker write-back produces
   exactly the legacy fields today's toggles produce.
4. `MewStudioResolverTest`: table-driven compatibility matrix (§5 tables + §6 rules), incl. upstream Card/trailers,
   nav Classic/Top/native, tabs, landscape posters, Lite, reduced motion, sdk < 31.
5. `MewStudioBackupTest`: new export contains old payload unchanged + `mew_studio`; old file imports; new file decodes
   with the *old* `StoredNuvioEnhancedSettings` serializer (forward compat); snapshot pushed before import.
6. `MewPresetShareCodeTest`: encode/decode, rejects foreign prefixes, size limit.
7. `MewStudioOptionRegistryTest`: every option has title/desc/keywords strings in `values/strings.xml`, a consumer
   tag, and appears in search; no option title contains "Nuvio".
8. Extend `MewUpstreamDuplicateOptionTest` (androidHostTest) to scan **all** `features/settings/mew/*.kt` and Studio
   pages, and add the upstream repositories used by Poster Card Style, Navigation Bar and Meta Screen pages to the
   forbidden-setter list.
9. `MewHubModelTest`/`MewPreviewSummaryTest`: summaries localized, describe outcome, exclude dead/irrelevant knobs.
10. Compose UI tests (androidHostTest/Robolectric where available): picker semantics (selectableGroup, RadioButton,
    contentDescription with index/selected), 48dp targets, compare hold shows Default, reset → Undo restores.
11. Screenshot baselines per variant at default knobs, light content and fontScale 1.3 (when Respect system text size).

## 9. Phasing (recommended)

1. **Foundation**: fix dead options + copy (AUDIT), lenient JSON, Studio blob + repository + resolver + registry,
   page template with pinned preview/compare/reset, hub v2, search deep-links, backup superset.
2. **Hero & details**: home hero variants 7–11, metadata layouts, details hero 2–6, cinematic layouts, details body.
3. **Rows & cards, Navigation**, Comfort, Effects, Typography (Mew surfaces), Motion (with motion team).
4. **Sheets & menus, Player look, Search**, app-wide typography opt-in.

## 10. Reconciliation with research (`research/CONCEPTS.md`, `ux/REVIEW_OF_RESEARCH.md`)

- Superseded by `spec/DECISIONS.md` D4/D5 and `spec/OPTION_MATRIX.md` (binding). User-facing label for every no-op
  value is **"Classic"**; the original upstream banner variant is therefore renamed **"Original banner"**. Preset "Cinema" renamed **"Premiere"**.
- The Home hero picker is **one enum, two groups**: *Feed* (variants above + CONCEPTS B1 Marquee, B3 Deck, B4 renamed
  "Poster stage") and *Immersive* (C4 Spotlight fade, C6 Ambient stage, C1 Curtain, C2 Trailer loop). C3 Reel, C5,
  B5 Editorial (blocked by dead Concierge/Radar wiring) are out of phase 1–2.
- Details hero adds CONCEPTS D6 *Color field* and D1 re-scoped as *Bottom-left copy* (never changes upstream
  background mode). CONCEPTS F5 (details as a route-level sheet) is replaced by this IA's in-page *Immersive sheet*.
- Nav adds CONCEPTS A6 *Edge rail* (P2); A4 Context stack is dropped until real sub-destinations exist.
- Rows add H1 *Bleed rail* and H7 *Stacked fan* (P2); ranked rows are a per-row choice stored as
  `rows.perRow: Map<sectionKey, MewRowOverride>` in the Studio blob (not in upstream `HomeCatalogRowPlacement`).
- Persistence: separate `mew_studio_payload` key is kept (REVIEW_OF_RESEARCH §3.6); motion settings live in
  `studio.motion`. One `MewStudioProvider` provides `LocalMewStudioStyle` + `LocalMewMotion`.
