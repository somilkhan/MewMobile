# Mew Studio — option matrix (final, QA checklist)

Author: UX architect (spec custodian). Baseline `feature/mew-enhance` @ `53ef2e3e2`.
Inputs, in order of precedence: `spec/DECISIONS.md` (binding) > `research/REVIEW_NOTES.md` §6.2–6.3 +
`motion/REVIEW_NOTES.md` > `ux/IA.md` §5–§10 > `research/CONCEPTS.md` (visual detail only).
Where this file names a variant, option, owner or test, it is final. Changes go through root and this file.

## 0. How to read / use

- **ID**: stable QA id. Prefix = category. Tests and commit messages should quote it (`feat(studio): HH-07 …`).
- **Type**: `P` style picker value · `E` enum knob · `S` switch · `N` number · `L` link to upstream page.
- **Values**: first value in **bold** = default = today's behaviour (D2). Picker no-op tile label = **"Classic"** (D4).
- **Owner** (D7): **F** foundation (`wt-foundation`) · **H** home (`wt-home`) · **D** details (`wt-details`).
  "F→H" = foundation creates the model field, the owner implements the consumer.
- **Consumer**: file that reads the resolved value. `…/mew/` = `features/<area>/components/mew/` unless shown.
  New Mew files only; upstream files appear only as a one-line `// Mew hook` (HOOKS.md).
- **Store**: field path in `MewStudioSettings` (blob key `mew_studio_payload`, D1) or `legacy:<field>` =
  existing `StoredNuvioEnhancedSettings` field that stays source of truth (IA §7.3; picker writes it back).
- **Test**: test class (commonTest unless `[a]` = androidUnitTest/Robolectric, `[ui]` = Compose UI test,
  `[dev]` = on-device QA step with emulator harness). Every row additionally inherits the global tests G-T1…G-T6.
- **Pri**: P0 = W2/W3 must ship · P1 = should ship · P2 = only if time, may be cut without re-spec.
- **QA columns** (fill during W4): ☐ functional ☐ persisted (kill/relaunch) ☐ default unchanged ☐ a11y ☐ RM
  (reduced motion / animator 0) ☐ Lite ☐ API<31 ☐ tablet. Copy the checkbox line per row into the QA log.

### 0.1 Global acceptance rules (apply to every row; reviewer checks these on every diff)

1. Default value → no new composable in the tree (G-T1). Sole exception: SR-00 (default-on bug fix, root ruling). Picking "Classic" after another value restores today exactly.
2. Option persisted in the Studio blob (or legacy field) and survives relaunch, profile switch, backup→restore.
3. Unknown/garbled value for this field decodes to its default without touching other fields (G-T2).
4. If the resolver auto-adjusts the value, the page shows the reason (`MewStudioAdjustment`) — never a silent no-op.
5. 48 dp targets, TalkBack label + role + state on picker tiles and knobs; picker has radio-list fallback.
6. Motion only through `LocalMewStudio.motion` tokens; graphicsLayer/draw-phase reads; RM clamp honoured.
7. Max one live blur per screen; `RenderEffect` only API ≥ 31 and not Lite, otherwise the listed fallback.
8. No mock data: previews/tiles render real loaded items or skeleton silhouettes; tiles run with motion Off,
   no haptics, no shared-element keys (motion REVIEW I2).
9. All user strings in the owner's `strings_mew_*.xml`; say "Mew", never "Nuvio"/"Netflix"/"Apple".
10. No two variants share a user-visible name across categories (D4). Renames made here are listed in §14.

---

## 1. Foundation (F) — infrastructure rows

| ID | Item | Store / API | Consumer | Test | Pri |
|---|---|---|---|---|---|
| G-01 | Enhanced Json gets `coerceInputValues=true` + `ignoreUnknownKeys` | — | `NuvioEnhancedSettingsRepository.kt` Json | `NuvioEnhancedSettingsLenientDecodeTest` (one unknown enum keeps all other fields) | P0 (W0) |
| G-02 | `MewStudioSettings` root + one file per section, `schemaVersion`, `@SerialName` stable, lenient enums (`toMewEnum(fallback)`) | `mew_studio_payload` (`ProfileScopedKey`) | `features/settings/mew/studio/model/*` | `MewStudioSettingsCodecTest` (round-trip, per-section garbage → section default, missing key → all default) | P0 |
| G-03 | Repository: StateFlow, update{} + persist, profile-scoped load/clear | storage actuals `NuvioEnhancedSettingsStorage.*` | `MewStudioRepository.kt` | `MewStudioRepositoryTest` (profile switch isolates; downgrade: legacy Stored re-persist does not touch Studio key) | P0 |
| G-04 | Resolver `resolveMewStudio(settings, legacy, ctx) → MewStudioResolved + adjustments`; precedence Comfort > Upstream > Lite > RM > variant > knob; never rewrites storage | — | `features/settings/mew/studio/MewStudioResolver.kt` | `MewStudioResolverTableTest` (table: every A/✕ cell in this file) | P0 |
| G-05 | One provider hook in MainAppContent: `LocalMewStudio` (incl. `MewMotionScheme`) | — | `MainAppContent.kt` (1 line) → `core/ui/mew/MewStudioProvider.kt` | `MewStudioProviderTest [ui]` (default resolved == `MewStudioResolved.Classic`) | P0 |
| G-06 | Motion tokens, scheme, `rememberMewAmbientClock`, expect/actual system signals (animator scale, `areAnimatorsEnabled`, iOS Reduce Motion, power-save) observed live | `studio.motion` | `core/ui/mew/motion/*` | `MewMotionResolverTest` (5 levels × signals × followSystem), `MewSystemMotionSignalsTest [a]` | P0 |
| G-07 | Hub v2 ("Mew Studio" header; entry label stays "Mew Enhanced"), category list, registry search | — | `features/settings/mew/studio/MewStudioHub.kt` | `MewStudioRegistryTest` (every option in this file has a registry entry, unique id, string resource) | P0 |
| G-08 | Page template: pinned live preview, hold-to-compare (150 ms crossfade, instant at Off), split view, per-page reset + undo snackbar, Beginner/Advanced | — | `…/studio/MewStudioPageScaffold.kt` | `MewStudioPageResetUndoTest`, `[ui]` hold-compare semantics | P0 |
| G-09 | Variant picker carousel: real composables 112×200 (portrait) / 168×96 (landscape) tiles, "Classic" badge, ring+check selected, "Needs …" caption from adjustments, radio-list fallback for TalkBack, ‹ › stepping (no swipe on preview, motion REVIEW I3) | — | `core/ui/mew/studio/MewVariantPicker.kt` | `[ui] MewVariantPickerSemanticsTest` (role=RadioButton, selected state, caption read), tiles composed with motion Off | P0 |
| G-10 | Page-content interface for surface agents (`MewStudioCategoryPage`) | — | `…/studio/MewStudioCategoryPage.kt` | compile + `MewStudioRegistryTest` | P0 (first) |
| G-11 | Presets (D4): Classic(=Reset), Premiere, Glass, Midnight, Minimal, Gallery, Spotlight, Easy view, Lite — touch look fields only; motion values explicit | — | `…/studio/MewStudioPresets.kt` | `MewStudioPresetsTest` (Classic == `MewStudioSettings()`; every preset decodes; each sets M1 explicitly; no preset changes upstream fields) | P0 (W3 wiring) |
| G-12 | Share codes `mew1:` (base64url of minified blob, size cap 2 KB, version check) | — | `…/studio/MewStudioShareCode.kt` | `MewStudioShareCodeTest` (round-trip, foreign/garbage code → error, newer version → partial apply + notice) | P1 |
| G-13 | Snapshots (3 named slots, local only) | `studio.snapshots` | `…/studio/MewStudioSnapshots.kt` | `MewStudioSnapshotsTest` | P1 |
| G-14 | Backup superset: `"mew_studio"` object in enhanced backup; old backups restore = Studio default; old app ignores key | — | `NuvioEnhancedBackup*` | `NuvioEnhancedBackupStudioTest` (old→new, new→old JSON shape) | P0 |
| G-15 | No cloud sync v1 (api.nuvio.tv is shared upstream); hub footnote "Saved on this device" | — | hub | review only | P0 |
| G-16 | Dead-option triage (AUDIT §2.10): wire where data exists, else hide with recorded reason | legacy fields | see §13 | `MewDeadOptionsTest` (no visible row maps to an unread field) | P0 (W1) |

### Global tests (every row inherits)

| ID | Test | Asserts |
|---|---|---|
| G-T1 | `MewStudioDefaultsAreTodayTest` | `resolveMewStudio(MewStudioSettings(), legacyDefaults, anyCtx)` is Classic in every section; Classic code paths only (no Mew variant composable selected) |
| G-T2 | `MewStudioPerFieldLenientTest` | for each enum field: unknown string → default; neighbours unchanged |
| G-T3 | `MewStudioLegacyWriteBackTest` | picker values that map to existing looks write the legacy field and read back identically (IA §7.3 table) |
| G-T4 | `MewStudioResolverTableTest` | each compat cell in §2–§12 |
| G-T5 | `MewStudioStringsTest` | every registry label/description resolves in all `strings_mew_*.xml`; no "Nuvio"/"Netflix"/"Apple" in values |
| G-T6 | `[dev]` QA pass | checkbox line from §0 on emulator (phone + tablet, API 29 + 34, animator 0, Lite) |

---

## 2. Home hero — `studio.hero` (H)

Style picker `hero.style: MewHeroStyle`. 12 tiles; 11 non-Classic.

| ID | Variant | Store | Consumer | Test | Pri |
|---|---|---|---|---|---|
| HH-00 | **Classic** (whatever legacy fields say) | `hero.style=Classic` | `HomeScreen.kt` hero block (unchanged) | G-T1 | P0 |
| HH-01 | Original banner (upstream banner) | legacy `originalNuvioHeroBannerEnabled` | `MewHomeHeroSection.kt` | G-T3 | P0 |
| HH-02 | Mew banner + **Content** knob (Artwork-led / **Balanced** / Info rich) | legacy `heroDisplayMode` (Cinematic/Balanced/InfoRich) | `HeroContentBlock` | G-T3 + `MewHeroContentKnobTest` | P0 |
| HH-03 | Poster art | legacy `posterArtHeroEnabled` | `PosterArtHeroPage` | G-T3 | P0 |
| HH-04 | Showcase | legacy `streamingShowcaseHeroEnabled` | `StreamingShowcaseHeroPage` | G-T3 | P0 |
| HH-05 | Peek carousel | `hero.style` | `…/mew/MewHeroPeekCarousel.kt` | `[ui]` page count/semantics; neighbour scale in graphicsLayer (review) | P0 |
| HH-06 | Split spotlight | `hero.style` | `…/mew/MewHeroSplitSpotlight.kt` | `[ui]` text on solid surface; landscape layout | P0 |
| HH-07 | Logo stage (tap logo reveals meta/actions) | `hero.style` | `…/mew/MewHeroLogoStage.kt` | `[ui]` reveal toggles, TalkBack action "Show details" | P1 |
| HH-08 | Filmstrip (thumb strip = pager) | `hero.style` | `…/mew/MewHeroFilmstrip.kt` | `[ui]` tap thumb → page; progress in drawBehind active thumb only | P1 |
| HH-09 | Mosaic (1 large + 2 small, static) | `hero.style` | `…/mew/MewHeroMosaic.kt` | `[ui]` 3 tiles; no auto-advance | P0 |
| HH-10 | Marquee (Bingr: bottom-left copy, 48 dp Play circle + glass pills, progressive blur bottom 55 % API≥31, 3-stop gradient fallback) | `hero.style` | `…/mew/MewHeroMarquee.kt` | `[ui]`; `MewBlurPolicyTest` (API 30 / Lite → gradient) | P0 |
| HH-11 | Editorial (headline + reason line + 3 landscape cards, no full-bleed art) | `hero.style` | `…/mew/MewHeroEditorial.kt` | `MewHeroEditorialDataTest` (uses Concierge data; empty → tile "Needs Smart features", resolver → Classic) | P1 — **depends on FT-03 Concierge on Home** |
| HH-12 | Logo collapse (logo pins & shrinks into top bar on scroll; graphicsLayer on same node) | `hero.style` | `…/mew/MewHeroLogoCollapse.kt` | `[ui]` no recomposition per scroll frame (recomposition counter) | P0 |

Knobs (`studio.hero.*` unless legacy):

| ID | Knob | Type / values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| HK-01 | Artwork source | E legacy `heroArtworkSource` **Backdrop**/Poster | `HomeScreen.kt` (existing) | G-T3 | P0 |
| HK-02 | Ratings / Ratings above metadata | S/S legacy | existing | G-T3 | P0 |
| HK-03 | Overview | S legacy `showHeroOverview` | existing | G-T3 | P0 |
| HK-04 | View details button | S legacy `showHeroDetailsButton` | existing | G-T3 | P0 |
| HK-05 | Hero height | E **Variant default**/Short/Tall | `MewHomeHeroReservedSpace`, variant files | `MewHeroHeightTest` | P0 |
| HK-06 | Page indicator | E **Variant default**/Dots/Bars with progress/Counter/None | `HeroPageIndicator` wrapper | `[ui]` Counter semantics "2 of 8" | P0 |
| HK-07 | Call-to-action layout | E **Variant default**/Play + Info/Play only/Icon buttons | `HeroCtaButton` wrapper | `[ui]` | P1 |
| HK-08 | Title display | E **Logo when available**/Always text | `selectHomeHeroLogoUrl` caller | `MewHeroTitleDisplayTest` | P1 |
| HK-09 | Auto-advance interval (on/off stays upstream `heroAutoScrollEnabled`) | E nullable: **Classic (5.5 s)**/8 s/12 s | pager effect `MewHomeHeroSection` | `MewHeroAutoAdvanceTest` (null = 5.5 s; paused under TalkBack/RM/off-screen) | P0 |
| HK-10 | Video preview + sound (Showcase only) | S/S legacy | existing | G-T3 | P0 |
| HK-11 | Hero items count | E **All**/5/3 | hero item list (Mew block) | `MewHeroItemsCountTest` | P1 |
| HK-12 | Metadata layout (link to §5) | L | — | — | P0 |

Compat (G-T4): upstream hero Card or hero trailers on → all Mew hero variants inert + banner (existing
`useUpstreamHero`). Mosaic/Peek → meta Minimal, no overview. Filmstrip → page indicator A (thumbs). Logo stage →
CTA Play only. Mosaic/Editorial → auto-advance hidden. Marquee/Logo collapse ✕ M3 Depth stack → M3 A→Dissolve.
Editorial without Concierge data → resolved Classic + "Needs Smart features". Motion M3 is the transition for
every variant except Mosaic (instant crossfade, staggered tiles).

Cut / not in v1 (do not implement): Deck (B3), Reel (C3), Title card (C5), Ambient breathing (C6), Trailer loop
(C2 → covered by Showcase), Curtain (C1, P2 candidate only if root asks), Balanced/Cinematic/Info rich as separate tiles.

---

## 3. Cinematic header (details sub-picker, shown when DH-01) — `studio.details.cinematicLayout` (D)

| ID | Variant | Consumer | Test | Pri |
|---|---|---|---|---|
| CH-00 | **Classic** band + logo + productions row | `CinematicDetailHeader.kt` (unchanged) | G-T1 | P0 |
| CH-01 | Letterbox (2.39:1, copy in lower bar) | `features/details/components/mew/MewCinematicLetterbox.kt` | `[ui]` | P1 |
| CH-02 | Theatre (art ~85 %, content sheet overlaps on scroll) | `…/MewCinematicTheatre.kt` | `[ui]` scroll offset graphicsLayer | P1 |
| CH-03 | Logo spotlight (productions marquee; static under RM) | `…/MewCinematicLogoSpotlight.kt` | `MewMarqueeMotionTest` (RM → static) | P1 |
| CH-04 | Credits (typographic credit lines) | `…/MewCinematicCredits.kt` | `[ui]` reads cast/crew; missing → Classic | P1 |
| CH-05 | Poster inset | `…/MewCinematicPosterInset.kt` | `[ui]` | P1 |

Knobs: CK-01 content row legacy `cinematicHeaderContentMode` (applies 0/3/5; 1 A→Hidden; 4 n/a) · CK-02 band height
**Default**/Short/Tall (0/2/5) · CK-03 bottom fade **Default**/Soft/Hard · CK-04 logo size **Auto**/Large. Trailer =
upstream Detail Page setting (link). Test `MewCinematicKnobsTest`. Hard rule: Cinematic ⟂ Mew Read (existing).

---

## 4. Details hero — `studio.details.hero` (D)

| ID | Variant | Store | Consumer | Test | Pri |
|---|---|---|---|---|---|
| DH-00 | **Classic** (`DetailHero` / `TabletDetailHero`) | — | `MetaDetailsScreen.kt` (unchanged) | G-T1 | P0 |
| DH-01 | Cinematic header (+ §3) | legacy `cinematicDetailHeaderEnabled` | `CinematicDetailHeader` | G-T3 | P0 |
| DH-02 | Poster split | `details.hero` | `features/details/components/mew/MewDetailHeroPosterSplit.kt` | `[ui]`; M7 Poster morph targets the poster (2:3→2:3) | P0 |
| DH-03 | Immersive sheet (2 detents) | `details.hero` | `…/MewDetailHeroImmersive.kt` | `[ui]` detents + predictive back; resolver forces M7=Classic, M14 off for DetailRoute | P1 |
| DH-04 | Compact banner | `details.hero` | `…/MewDetailHeroCompact.kt` | `[ui]` | P0 |
| DH-05 | Centred logo | `details.hero` | `…/MewDetailHeroCentered.kt` | `[ui]` | P0 |
| DH-06 | Gallery (backdrop/stills pager + counter + viewer) | `details.hero` | `…/MewDetailHeroGallery.kt` | `MewDetailGalleryTest` (<2 images → Classic + note) | P1 |
| DH-07 | Fixed backdrop (Bingr: non-scrolling backdrop, dim 0→70 % over 400 dp, frosted lower 66 % API≥31, gradient fallback) — Mew layout only; never writes upstream background mode | `details.hero` | `…/MewDetailHeroFixedBackdrop.kt` | `MewBlurPolicyTest`; `[ui]` dim in graphicsLayer | P0 |
| DH-08 | Color field (no image; dominant-colour gradient via `rememberArtworkDominantColor`) | `details.hero` | `…/MewDetailHeroColorField.kt` | `[ui]`; upstream background-mode row shows "Managed by Color field" | P0 |

Knobs `details.heroKnobs`: DK-01 actions layout **Classic**/Icon row/Stacked full-width/Floating play · DK-02 hero
height **Default**/Short/Tall · DK-03 overview length **3 lines**/5/Full + More · DK-04 show genres S **on** ·
DK-05 title **Logo when available**/Text · DK-06 metadata layout (L → §5). Upstream links: background mode,
trailer, icon action row, poster transition. Test `MewDetailHeroKnobsTest`.

Compat: Immersive + upstream tab layout → A Compact banner. Tablet landscape: DH-03/DH-04 → A Poster split.
Floating play + AI FAB same corner → FAB moves to start. DH-07 + upstream background mode Cinematic → identical
look accepted; page note "Your Details background is already Cinematic". DH-02 + upstream poster transition → prefer
Mew shared element, hide upstream overlay (motion REVIEW D2). Only one live blur: DH-07 frosted half disables
other Mew blurs on the screen.

---

## 5. Metadata layout — `studio.meta` (D owns model/composables; H consumes in hero)

| ID | Variant | Consumer | Test | Pri |
|---|---|---|---|---|
| MT-00 | **Classic** (`HeroMetaGlassRail` / `DetailMetaInfo`) | unchanged | G-T1 | P0 |
| MT-01 | Dot line | `features/details/components/mew/MewMetaLine.kt` | `MewMetaFormatTest` (order, separators, tabular) | P0 |
| MT-02 | Chip row | same file | `[ui]` | P0 |
| MT-03 | Two-tier | same | `[ui]` | P1 |
| MT-04 | Icon rail | same | `[ui]` icons have no separate a11y node | P1 |
| MT-05 | Score-first | same | `MewMetaScoreTest` (ratings off → A Two-tier) | P1 |
| MT-06 | Minimal (year + runtime) | same | `MewMetaFormatTest` | P0 |

Knobs: MK-01 scope **Both**/Home only/Details only · MK-02 fields multi-select (default = today's set) · MK-03
separator **Dot**/Slash/Bar (MT-01/03) · MK-04 max genres **2**/1/3 · MK-05 age badge **Text**/Outlined. Ratings
visibility always from upstream (overall ratings, rating map) — never overridden. Ticker (E5) cut.
Ownership note: details writes `MewMetaLine.kt`; home calls it from hero variants (no edits to details files).

---

## 6. Details body — `studio.details.body` (D)

| ID | Variant | Consumer | Test | Pri |
|---|---|---|---|---|
| DB-00 | **Classic** stacked sections | unchanged | G-T1 | P0 |
| DB-01 | Grouped cards | `features/details/mew/MewDetailSectionFrame.kt` | `[ui]` | P0 |
| DB-02 | Magazine (large titles, portrait cast, pull-quote) — renamed from "Editorial" (§14) | same | `[ui]` | P1 |
| DB-03 | Accordion (state remembered per section) | same | `MewAccordionStateTest` | P0 |
| DB-04 | Two-pane (tablet/landscape; phone A→Grouped) | same | `[ui]` tablet | P1 |
| DB-05 | Episodes first (series; movies A→Classic) | same | `MewEpisodesFirstTest` | P0 |

Knobs: BK-01 section spacing **Default**/Tight/Airy · BK-02 section headers **Default**/Large/Small caps ·
BK-03 dividers S **off** · BK-04 remember expanded S **on** (DB-03) · BK-05 Season batch download (legacy
`seasonBatchDownloadEnabled`, moved from Downloads page) · BK-06 Mew Read (legacy `nuvioReadEnabled`).
Compat: upstream tab layout on → body A→Classic + banner; DB-04 ✕ DH-03 → Immersive wins, body A→Grouped.
Cut: F2 Segmented tabs, F5 route-level sheet (DH-03 replaces it).

---

## 7. Home cards & rows — `studio.cards`, `studio.rows` (H)

### Cards (`HomePosterCard` hook; scope = Home catalog rows)

| ID | Variant | Consumer | Test | Pri |
|---|---|---|---|---|
| HC-00 | **Classic** (`NuvioPosterCard`) | unchanged | G-T1 | P0 |
| HC-01 | Caption overlay | `features/home/components/mew/MewPosterCards.kt` | `[ui]` title in contentDescription | P0 |
| HC-02 | Caption strip (translucent solid, no blur) | same | `[ui]` | P0 |
| HC-03 | Art only + focus label | same | `[ui]` TalkBack reads title | P0 |
| HC-04 | Info card (poster + side panel) | same | `[ui]` | P1 |
| HC-05 | Ambient (dominant colour glow; cached colours only / once per URL off-main; off in Lite) | same | `MewAmbientCardCostTest` (no extraction when uncached + Lite) | P2 |
| HC-06 | Meta line (Bingr "★ 6.9 · 2026 · Movie", 11 sp 50 %, tabular) | same | `MewMetaFormatTest` | P0 |

No press behaviour in card variants (press = M4 only).

### Rows (`HomeCatalogRowSectionContent` hook wrapping `NuvioShelfSection`)

| ID | Variant | Consumer | Test | Pri |
|---|---|---|---|---|
| HR-00 | **Classic** LazyRow | unchanged | G-T1 | P0 |
| HR-01 | Spotlight first (2× landscape first item) | `features/home/components/mew/MewShelfVariants.kt` | `[ui]` | P0 |
| HR-02 | Centre peek (paged; neighbours 90 % in graphicsLayer; M5 ignored) | same | `[ui]` | P1 |
| HR-03 | Two-row grid | same | `[ui]` | P0 |
| HR-04 | Expand on tap (TalkBack action "Open details"; M7 morph disabled from expanded) | same | `[ui]` custom action | P2 |
| HR-05 | Wall (3-col grid of 6 + See all) | same | `[ui]` | P1 |
| HR-06 | Chip-filtered (genre chips from the catalog's `genre` extra; chip select issues a normal catalog request through the existing Home catalog loader; tile shows "Needs catalog genres" when the catalog has no genre extra) | same + `features/home/mew/MewChipRowLoader.kt` | `MewChipRowLoaderTest` (no extra → hidden; selection keyed per row; no request on default chip) | **P2 spike-only** — not committed scope (root ruling 3:18) |

Knobs (`studio.rows.*`):

| ID | Knob | Values | Test | Pri |
|---|---|---|---|---|
| RK-01 | Top 10 numerals (row treatment, any card except Info card) | **Off**/First row/Chosen rows (per-row map) | `MewTopTenTest` | P0 |
| RK-02 | Per-row overrides (style, numerals) keyed by `HomeCatalogSection.key` — never in upstream `HomeCatalogRowPlacement` | `rows.perRow: Map` | `MewPerRowOverrideTest` (removed catalog → entry ignored, not deleted) | P1 |
| RK-03 | Card title lines | **1**/2 | `[ui]` | P1 |
| RK-04 | Show year | S **today's** | `[ui]` | P1 |
| RK-05 | Progress on cards (existing watch progress) | S **off** | `[ui]` | P1 |
| RK-06 | "See all" end card | S **off** | `[ui]` | P1 |
| RK-07 | Row header style | **Classic**/Large/Compact with count | `[ui]` | P1 |
| RK-08 | Row item cap | **All**/10/20 | `MewRowCapTest` | P1 |
| RK-09 | Row spacing (gutter + section gap; K4) | **Classic**/Tight/Airy | `[ui]` | P1 |
| RK-10 | Apply cards to Library & Search | S **off** (phase 2, `NuvioPosterCard` hook) | — | P2 |

Compat: upstream landscape posters → HC-04 A→Caption overlay; upstream hide labels → Classic/Caption strip stay
art-only (upstream row reads "Forced by …" for HC-03); HR-03 ✕ HC-04 → card A→Classic; HR-02 ✕ RK-01 → numerals
under card; HR-02/HR-05 ignore M5; HC-05 → Lite A→Classic. Links: Poster Card Style, Continue Watching style.
Cut: Ranked card style (now RK-01), Bleed rail H1, Stacked fan H7, Pager shelf H5 (not in DECISIONS).

---

## 8. Navigation — `studio.nav` (H; `MainTabsDestination.kt:189` hook; files in `features/home/mew/nav/**`)

| ID | Variant | Consumer | Test | Pri |
|---|---|---|---|---|
| NV-00 | **Classic** (follow Navigation Bar settings) | `FloatingNavigationBar` untouched | G-T1 | P0 |
| NV-01 | Split search (pill + 56 dp Search circle) | `features/home/mew/nav/MewNavSplitSearch.kt` | `[ui]` | P0 |
| NV-02 | Icon dock (icons only, active enlarged + label tooltip) — must differ from upstream "Always Compact" by enlarged active icon + tooltip | `…/MewNavIconDock.kt` | `[ui]`; reviewer verifies difference on device | P1 |
| NV-03 | Minimal underline (no container) | `…/MewNavUnderline.kt` | `[ui]` contrast ≥ 3:1 on scrim | P1 |
| NV-04 | Orb (56 dp; tap fans the pill, M8 Radial spec) | `…/MewNavOrb.kt` | `[ui]`; resolver Orb ✕ M2 Minimize-to-orb → M2 A→Classic | P0 |
| NV-05 | Profile end (avatar button opens `ProfileSwitcherTab` behaviour; Profile tab removed from pill) | `…/MewNavProfileEnd.kt` | `[ui]` all destinations still reachable | P0 |
| NV-06 | Context stack (contextual sub-pill above main pill; sub-items only for destinations that already exist as in-screen filters/sections; tab without any → no sub-pill) | `…/MewNavContextStack.kt` | `MewNavContextStackTest` (no sub-item routes to a non-existent screen); reserved height ≤ `MewNavReservedHeight` | **P2 spike-only** — not committed scope; only if every sub-item maps to an existing in-screen destination (root ruling 3:18) |

Knobs: NK-01 search button side Start/**End** (NV-01) · NK-02 badge **Dot**/Count · NK-03 haptic on tab change S
**on** (event in M11 map; M11 Off silences). Labels = upstream nav style (link, no Mew knob). Hide on scroll = M2.
Compat: needs upstream floating style ≠ Classic, position Bottom, not iOS native tabs, not tablet top rail → tiles
"Needs bottom floating bar", resolved Classic. Glass params flow from upstream `backdrop`; < API 31 no blur.
Cut: Sliding thumb (= today), labels knob, Edge/side rail (gesture-exclusion 200 dp limit), Lens tabs, Dock rail.

---

## 9. Sheets & menus — `studio.sheets` (D; hooks `core/ui/BottomSheet.kt › NuvioModalBottomSheet` and `core/ui/PosterActionSheet.kt`)

D7 gap: `PosterActionSheet.kt` (core/ui) is not listed in D7; assigned to **details** here (same category).

| ID | Item | Values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| SH-00…05 | Sheet style | **Classic**/Floating card/Centred dialog (≤5 actions, no text fields, lists ≤6)/Side panel (tablet; phone A→Classic)/Compact list/Full-height large title | `features/details/mew/sheets/MewSheetChrome.kt` | `MewSheetStyleRulesTest` (dialog eligibility; player sheets excluded) + `[ui]` | P0 |
| QM-00…04 | Poster quick menu | **Classic**/Context menu/Action grid/Inline bar/Radial (always with tappable buttons) | `…/sheets/MewQuickMenu.kt` | `[ui]` every action reachable without hold-drag | P1 (Radial P2) |
| SK-01 | Scrim strength | **Classic**/Light/Strong | chrome | `[ui]` | P1 |
| SK-02 | Drag handle | S **on** | chrome | `[ui]` | P1 |
| SK-03 | Dismiss on scrim tap | S **on** | chrome | `[ui]` | P1 |
| SK-04 | Tablet max width | **Classic**/480/640 dp | chrome | `[ui]` | P1 |
| SK-05 | Poster header in quick menu | S **on** | quick menu | `[ui]` | P1 |

Animation = M6 (Spring sheet, Recede stack, Anchored pop, Fade-scale; "Floating card" removed from M6). Recede
never when the player is behind. Quick menu 4 variants + Classic: fewer than 5 justified (upstream has one sheet).

---

## 10. Player look — `studio.playerLook` (D; overlays only, `MewPlayerControlsExtras.kt` via existing hook)

| ID | Item | Values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| PL-00…05 | Status overlay | **Off** (legacy `playerStatusOverlayEnabled=false`)/Corner clock/Info pill/Top strip/Minimal dot clock/Progress hairline | `features/player/mew/MewPlayerStatusOverlay.kt` | `MewPlayerStatusTest` (copy "shown while controls are hidden"; legacy on → Corner clock) | P0 |
| SF-00…04 | Seek feedback | **Classic**/Side arcs (+30 s accumulate)/Centre pill/Ripple from tap/Minimal text | `features/player/mew/MewSeekFeedback.kt` | `MewSeekAccumulateTest` + `[ui]` liveRegion polite once per gesture | P1 |
| PK-01 | Overlay position | Top start/**Top end**/Bottom end | overlay | `[ui]` | P1 |
| PK-02 | Overlay opacity | **70 %**/50/90 | overlay | `[ui]` | P1 |
| PK-03 | Show battery | S **on** | overlay | `[a]` battery source | P1 |
| PK-04 | 24-hour clock | **System**/On/Off | overlay | `MewClockFormatTest` | P1 |
| PK-05 | Seek bar thickness | **Classic**/Thin/Thick | `MewSeekBar` via PlayerControls hook | `[ui]` touch target stays 48 dp | P1 |

Fewer than 5 structural variants justified (layouts/toolbar owned upstream). Cut: T1/T3/T4 layouts, T5 ambient bars.

---

## 11. Home extras — FAB, loading & empty, continue watching (H)

| ID | Item | Values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| FB-00…04 | Home quick button (Home has no FAB today) | **Off**/Back to top (after 1.5 viewports; `scrollToItem(min(i,4))` then animate)/Shuffle pick (opens random loaded item's details)/Search shortcut/Edge tab (slim edge handle, ≥24 dp inset) | `features/home/components/mew/MewHomeQuickButton.kt` | `MewBackToTopTest` (scroll sequence), `[ui]` 56 dp, hidden while scrolling down; not shown with NV-01 Search | P1 |
| SL-01 | Skeleton tint (dominant/accent tinted silhouettes) | **Classic**/Tinted | `features/home/components/mew/MewHomeSkeleton.kt` (wrap `HomeSkeletonLoading`) | `[ui]` | P1 |
| SL-02 | Progressive reveal (rows fade in 220–260 ms once per session) | S **off** | same | `MewRevealOnceTest` | P1 |
| SL-03 | Empty Home state | **Classic**/Mew guide (links to addons/catalog settings) | same | `[ui]` | P2 |
| SL-04 | Offline state | **Classic**/Mew offline card (cached rows + retry) | same | `[ui]` only real cached data | P2 |
| CW-01 | Ready badge on Continue Watching (fix AUDIT H4) | S legacy (existing field) | `HomeContinueWatchingSection` hook | `MewReadyBadgeTest` | P0 |

Skeleton motion = M10. FAB expand motion = M8. Continue Watching: no Mew style picker (upstream owns Card/Wide/
Poster; research I variants overlap) — justified per D5.

---

## 12. Global categories (W3)

### Typography & density — `studio.type` (F; app-wide switch via `Theme.kt` one-line hook, rest consumed by Mew variants)

| ID | Option | Values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| TY-01 | Respect system text size (Advanced) | S **off** (forced fontScale 1) / on = honour ≤1.3× | `Theme.kt` hook → `core/ui/mew/MewFontScale.kt` | `MewFontScaleTest` (cap 1.3) + `[dev]` at 1.3× no clipped hero copy | P0 |
| TY-02 | Mew density | **Comfortable**/Compact/Spacious | `LocalMewStudio.type` | `[ui]` | P1 |
| TY-03 | Display face for Mew heroes & numerals (Q re-scope; never body text) | **Classic**/Condensed caps/Light large/Serif display | Mew hero/RK-01 numerals/eyebrows | `[ui]` | P1 |
| TY-04 | Section header case | **As is**/Small caps tracked | Mew headers | `[ui]` | P1 |
| TY-05 | Tabular numerals in meta lines | S **off** | `MewMetaLine` | `MewMetaFormatTest` | P1 |
| TY-06 | Overview line clamp | **3**/4/5 | hero/details | `[ui]` | P1 |

### Effects — `studio.effects` (F model + resolver; consumers H/D)

| ID | Option | Values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| EF-01 | Hero vignette | **Off**/Soft/Strong | H hero variants, D heroes | `[ui]` | P1 |
| EF-02 | Film grain on heroes (static tiled bitmap, not animated) | S **off** | same | `MewEffectsLiteTest` (Lite → off) | P2 |
| EF-03 | Ambient glow behind details poster (K5) | S **off** | D heroes | `[ui]` | P1 |
| EF-04 | Text scrim behind hero copy (K6) | **Auto**/Always/Off/Progressive blur (API≥31, not Lite, intensity ≥ Standard; else Auto) | H/D heroes | `MewBlurPolicyTest` | P0 |
| EF-05 | Row edge fade | S **off** | H rows | `[ui]` | P2 |
| EF-06 | Accent source (K14) | **Theme**/Artwork | Mew pill/sheets/heroes | `[ui]` | P1 |
| EF-07 | Performance (one control = M13) | **Auto**/Full/Lite | `core/ui/mew/motion` | `MewPerformanceModeTest` (Auto: low-RAM / power-save → Lite) | P0 |

### Comfort & accessibility — `studio.comfort` (F; consumed via resolver precedence "Comfort first")

| ID | Option | Values | Test | Pri |
|---|---|---|---|---|
| CF-01 | No autoplay video previews (Showcase, cinematic, rows) | S **off** | `MewComfortResolverTest` | P0 |
| CF-02 | Previews start muted | S **off** | same | P0 |
| CF-03 | Reduce transparency (Mew surfaces solid) | S **off** | same + `[ui]` | P0 |
| CF-04 | Bigger touch targets in Mew controls (56 dp) | S **off** | `[ui]` sizes | P1 |
| CF-05 | High-contrast text on artwork (forces scrim, 4.5:1) | S **off** | `MewContrastTest` | P1 |
| CF-06 | Follow device motion settings (UI for the M1 resolver; off still honours Android animator scale 0) | S **on** | `MewMotionResolverTest` | P0 |
| CF-07 | Hold-to-confirm for destructive Mew actions | S **off** | `[ui]` | P2 |

### Motion — `studio.motion` (F model/tokens/page; consumers per column)

| ID | Setting | Values (default first) | Consumer owner | Test | Pri |
|---|---|---|---|---|---|
| MO-01 | M1 intensity | **Classic**/Off/Reduced/Standard/Expressive | F (scheme) | `MewMotionResolverTest` | P0 |
| MO-02 | M2 nav pill scroll | **Classic**/Scroll-linked shrink/Hide on scroll/Minimize to orb/Recede/Pinned | H nav | `[ui]` TalkBack: never hidden without affordance | P0 |
| MO-03 | M3 hero transition | **Classic**/Dissolve/Parallax depth/Wipe reveal/Depth stack/Ken Burns drift | H hero | `[ui]` + recomposition count | P0 |
| MO-04 | M4 card press | **Classic**/Sink/Lift/Tilt/Glow ring/Dim | H cards | `[ui]` interruptible | P0 |
| MO-05 | M5 carousel snap | **Classic**/Snap to start/Center + peek/Paged/Momentum projected | H rows | `[ui]` | P1 |
| MO-06 | M6 sheet presentation | **Classic**/Spring sheet/Recede stack/Anchored pop/Fade-scale | D sheets | `[ui]` no Recede over player | P0 |
| MO-07 | M7 details entrance | **Classic**/Poster morph/Rise/Curtain/Zoom from card/Fade | D (+F shared layout) | `[ui]` DH-03 forces Classic | P0 |
| MO-08 | M8 FAB expand | **Classic**/Speed dial/Radial arc/Morph to panel/Pill extend | D (AI FAB), H (FB, NV-04) | `[ui]` scale from ≥0.85 | P1 |
| MO-09 | M9 state transitions | **Classic**/Crossfade/Slide-fade/Blur-crossfade/Scale-fade/Instant | all Mew `AnimatedContent` | `[ui]` Blur-crossfade < API 31 → Crossfade | P1 |
| MO-10 | M10 skeleton | **Classic**/Pulse (per-item stagger)/Wave/Glint/Static | H skeleton, F `Skeleton.kt` wrapper | one shared infinite transition per screen (review) | P1 |
| MO-11 | M11 haptics | **Classic**/Off/Subtle/Standard/Rich | F (`MewHaptics`) | `MewHapticsMapTest` (no TextHandleMove; Rich = LongPress+SegmentTick) | P0 |
| MO-12 | M12 shared elements | S **on** (inert unless M7 Poster morph) | F | `[ui]` | P0 |
| MO-13 | M13 performance | = EF-07 | F | — | P0 |
| MO-14 | M14 nav transitions | **Classic**/Slide/Fade-through/Shared-axis Z/Lift | F (MainAppContent provider area) | `[ui]` player route excluded | P1 |

---

## 13. Search & features pages

### Search — `studio.search` (D; `features/search/**`, phase W2b)

| ID | Option | Values | Consumer | Test | Pri |
|---|---|---|---|---|---|
| SR-00 | Stable search result order (bug fix; results don't reshuffle as sources arrive) | S **on** — accepted exception to "default = today" (root ruling 3:18); off = today's ordering | `features/search/**` (details) | `MewSearchStableOrderTest` (same query + late-arriving source keeps already-shown items in place; off reproduces today) | P0 |
| SR-01 | Search bar placement | **Top**/Bottom reachable (imePadding)/Floating pill | `features/search/mew/MewSearchBar.kt` | `[ui]` IME | P1 |
| SR-02 | Results layout | **Grid**/List with meta/Mixed | `…/mew/MewSearchResults.kt` | `[ui]` | P1 |
| SR-03 | Recent searches | **List**/Chips | same | `[ui]` | P2 |
| SR-04 | Empty state | **Discover**/Recents only | same | `[ui]` | P2 |

CloudStream-inline option is cs3-only (not on this branch). Browse/Studios hubs (K/L) and filter sheet (J5) cut —
new routes/requests, not customization.

### Features pages (existing, cleaned) — F (settings rows) + H (library/home wiring)

| ID | Item | Action | Owner | Test | Pri |
|---|---|---|---|---|---|
| FT-01 | "Home & Concierge" → "Smart features"; master toggle label | rename strings | F | G-T5 | P0 |
| FT-02 | Concierge block note "Shown on Settings › Profile" (fix H1/H2) | copy | F | G-T5 | P0 |
| FT-03 | Concierge position **Profile page**/Top of Home (one Mew hook in HomeScreen) — unblocks HH-11 | wire | H | `MewConciergeHomeTest` | P1 |
| FT-04 | Release Radar row on Home (wire `libraryEnhancedSections`) / radar filters H12–14 | wire or hide | H | G-16 | P1 |
| FT-05 | Smart shelves on Home (wire `HomeSmartShelfComposerSection`) | wire or hide | H | G-16 | P1 |
| FT-06 | Quiet Home actually hides Concierge/Radar/Smart shelves (H10) | wire | H | `MewQuietHomeTest` | P0 |
| FT-07 | Digest (H9), Library health (H11) | wire if data, else hide with reason | H | G-16 | P0 |
| FT-08 | Hero refresh haptics (R13) | hide until pull progress exists | F | G-16 | P0 |
| FT-09 | Playback selectors P5/P6, Next Ep P8 | wire gate or hide | D (player) / F (row) | G-16 | P0 |
| FT-10 | Status overlay copy (P3) | → PL-00 | D | `MewPlayerStatusTest` | P0 |
| FT-11 | Downloads page removed; season batch → BK-05; link upstream Downloads | move | F | G-T3 | P1 |
| FT-12 | Interface page: status bar row Android-only | gate | F | `[a]` | P1 |

---

## 14. Renames & naming (D4, enforced by G-T5 review)

| Was | Now | Why |
|---|---|---|
| "Today"/"Default" no-op tile | **Classic** | D4 |
| Classic banner (upstream banner) | **Original banner** | collides with "Classic" |
| Balanced / Cinematic / Info rich hero tiles | **Mew banner** · Content: Balanced / **Artwork-led** / Info rich | D5; "Cinematic" reserved for details Cinematic header |
| Details body "Editorial" | **Magazine** | collides with hero Editorial |
| Preset Cinema / Showcase / Comfort | **Premiere / Spotlight / Easy view** | D4 |
| M6 "Floating card" | removed (layout = SH Floating card) | research 6.2 #8 |
| Rows "Spotlight first" vs preset "Spotlight" | keep (preset ≠ variant), reviewer to confirm with root | — |

## 15. Counts (D5 compliance)

| Category | Non-Classic variants | ≥5? |
|---|---|---|
| Home hero | 11 (HH-01…12 minus Classic; 7 new) | ✓ |
| Cinematic header | 5 | ✓ |
| Details hero | 8 (7 new) | ✓ |
| Metadata | 6 | ✓ |
| Details body | 5 | ✓ |
| Home cards | 6 | ✓ |
| Rows | 5 committed + Top-10 treatment (+HR-06 P2 spike) | ✓ |
| Navigation | 5 committed (+NV-06 P2 spike) | ✓ |
| Sheet style | 5 | ✓ |
| Quick menu | 4 | ✗ justified (§9) |
| Player status / seek feedback | 5 / 4 | ✗ justified (§10, D5) |
| Home quick button | 4 | ✗ justified (D5 FAB) |
| Continue watching | 0 (Ready badge only) | ✗ justified (D5) |
| Motion settings | 5–6 values each | ✓ |

## 16. Reviewer checklist per milestone diff

1. Every changed upstream file has only `// Mew hook` one-liners (diff `--stat` vs `origin/feature/mew-enhance`).
2. No `nuvio` identifier renamed; no CloudStream file touched; owner touches only D7 paths.
3. Row IDs in commit messages; each row's test exists and passes in CI; G-T1 still green.
4. Defaults: screenshot diff of Home/Details/Player with empty Studio blob == base branch.
5. a11y: picker semantics, 48 dp, TalkBack order, contrast on artwork, RM clamp, no lying toggle.
6. Perf: no scroll/pager/animation value read in composition; one live blur; Lite path exists.
