# UX review of `research/CONCEPTS.md` — feasibility against the code

Reviewer: UX architect. Branch checked: `feature/mew-enhance` @ 53ef2e3e2 (paths relative to
`composeApp/src/commonMain/kotlin/com/nuvio/app/`). I also read `research/REVIEW_NOTES.md` (the researcher's own
cuts after reading AUDIT/HOOKS/motion). **I agree with every cut in REVIEW_NOTES §2** (K1/K3/K7/K11/K12 knobs,
A3/A5, C5, F2, P4, T1/T3/T4, I1+I3 merge, N1→M10, O dissolved, P→M6) and do not repeat them. This review adds what
only the code can tell: things that are more expensive, already exist, or are blocked.

Verdict scale: **✅ feasible as written** · **🟡 feasible with a change** (stated) · **🔴 not feasible in the
"Mew-owned + one-line hook" model / duplicates upstream / blocked** — with the reason.

---

## 1. Cross-cutting findings

| # | Finding (code evidence) | Impact on CONCEPTS |
|---|---|---|
| X1 | **Two names in CONCEPTS don't exist on this branch:** `BrightDominantColor` and `DetailEpisodeNavigator` (`rg -w` returns nothing). Available: `rememberArtworkDominantColor(url, enabled)` (`core/ui/ArtworkDominantColor.kt:53`), `readableDetailContentColor`/`detailContrastRatio` (`details/components/CinematicDetailHeader.kt:145–151`), season UI inside `DetailSeriesContent.kt`. | K5 Ambient Glow, K14, D6, F6 must be specced against these. No blocker. |
| X2 | `HomeHeroStyle.fromStorageValue` is `internal` in upstream `HomeCatalogSettingsRepository.kt:112` — fine as a *pattern*, but Studio must not import that enum for its own variants. | Use Mew-owned enums with lenient decoding (IA §7.2). |
| X3 | **Per-row override "extends `HomeCatalogRowPlacement`" (§H) is not possible**: that enum is upstream row *pinning* (`NORMAL/PINNED_TOP/…`, `HomeCatalogSettingsRepository.kt:40`) and lives in upstream settings; extending it = upstream model change + duplicate-option test violation. | 🟡 Store per-row overrides in the Studio blob as `Map<sectionKey, MewRowStyle>` keyed by `HomeCatalogSection.key` (`HomeModels.kt:41`); edited from a Mew "Row styles" list, not from upstream Home Layout. |
| X4 | **"Trending/popular row" detection (H2, G4)**: `HomeCatalogSection` has only `key, title, subtitle, addonName, target, items` — no semantic "trending" flag. | 🟡 Ranked rows = user-chosen (per-row map from X3) with a heuristic *suggestion* (title contains top/trending/popular, localized), never automatic-only. |
| X5 | **Video on Home**: the only hero video path is `HeroTrailerPlayerSurface` + YouTube resolution (`MewHomeHeroSection.kt:925,1049`), one player for the showcase page. | C2 9:16 crop, H4 autoplay-in-row and B1 trailer button each need *one* shared player instance + lifecycle/visibility pausing; never one per item. C3 Reel + video = 🔴 for P0/P1. |
| X6 | **Blur**: kyant `drawBackdrop { blur() }` is used in `core/ui/glass/LiquidGlass.kt:287–323`, and the app already uses `Modifier.blur` in a few places (`MediaActionOverlay.kt:80`, `PosterZoomActionOverlay.kt:449`, `DetailSeriesContent.kt:1038`) — `Modifier.blur` is a no-op below API 31. A *masked/progressive* blur (K6 "Progressive blur", R1, D1 frosted half) is not something LiquidGlass exposes today; it needs a gradient-masked second layer (blurred copy + `drawWithContent` alpha mask). | 🟡 R1/K6 progressive: API 31+ only, one instance on screen, behind Motion's `allowsBlur`; < 31 = gradient. Budget a spike. |
| X7 | **Upstream already owns "fixed backdrop + glass content" on Details**: `MetaScreenBackgroundMode.Cinematic` renders `ArtworkBackdrop` behind the list and turns on `nuvioBackdropSource` glass for content (`MetaDetailsScreen.kt:1320–1410`). | D1 "Fixed Backdrop + Frosted Half" is largely a relabel of upstream *Cinematic background* → see D below. |
| X8 | **Nav items**: `floatingNavigationItems` = Home, Search, Library, (Live TV), Profile, where Profile is already a `ProfileSwitcherTab` with avatar + switcher (`MainTabsDestination.kt:256–300`). | A1 Duo/A7 Avatar Split only *re-arrange* existing `FloatingNavigationItem`s → feasible in a Mew bar that receives the same list (HOOKS §3). A4 Context Stack needs sub-destinations that **don't exist** as routes (see A4). |
| X9 | **Home list**: `NuvioScreen` (LazyColumn) + `rememberHeroStretchState` nested-scroll (`HomeScreen.kt:1247–1261`); hero is a list item; the pager is a single `HorizontalPager` (`MewHomeHeroSection.kt:450`). | Anything that keeps the hero *pinned while content scrolls over it* (C1 Curtain, D1-like Home) requires moving the hero out of the list into a background layer + spacer item — a structural change to the Mew-owned hero block, not a variant swap. 🟡 medium-high, P1 at best. |
| X10 | **Data that CONCEPTS assumes on Home is not plumbed**: Concierge/Release Radar models (`HomePremiumModels`) only reach the Profile Insights page; library radar paths have zero call sites (AUDIT H9, H12–H14). `MetaPreview` (hero/cards) has `genres, runtime, ageRating, language, imdbRating, externalRatings, status`, but **no studio/network, no quality, no seasons count** — those need `MetaDetails`, which the hero fetches lazily per page and rows never fetch. | B5, E6, G4 blocked by dead-option cleanup (agree with REVIEW_NOTES §4.3). K8 items "studio, quality, seasons" are 🟡 *hero/details only*; on cards K8 must be limited to MetaPreview fields. "Quality" has no source at all on Home → drop from K8. |
| X11 | **Shared elements**: `SharedTransitionLayout` exists in `MainAppContent.kt`; `animateBounds` is not used anywhere. | A1 "circle expands into the search field" (cross-route shared bounds between the nav bar and SearchScreen) = 🟡 needs Motion's shared-element scope to cover the nav bar *and* the Search route — confirm with motion spec (M12); fall back to a plain cross-fade. |
| X12 | **Fonts** (Q2–Q4): no bundled display/serif families exist; upstream `AppFont` + `LocalCustomAppFontFamily` own app font selection. | Agree with REVIEW_NOTES: display face only for Mew hero titles/numerals; each family +150–300 KB APK — limit to **one** bundled OFL display family in phase 1. |

## 2. Surface-by-surface feasibility

### A. Navigation pill (surviving: A1, A4, A6, A7, A8)

| Variant | Verdict | Notes |
|---|---|---|
| A1 Split Search | ✅ | Mew bar takes `floatingNavigationItems`, renders Search item as separate circle. Reserved height unchanged. Shared-element expand = X11 (optional). P0 agreed. |
| A4 Context Stack | 🔴 for now | No "Movies/Series/Anime/Live" Home sub-routes and no Library sub-tabs exposed as navigation; inventing filters would be fake routes (brief: no mock). Also +42 dp reserved height (HOOKS §3). Re-scope to P2 *after* a real Home type filter exists, or cut. **Without A4 the nav still has 5 (A1, A6, A7, A8 + IA's Sliding thumb / Minimal underline / Icon dock)** — see §3 merge. |
| A6 Edge side-rail | 🟡 | Content bottom padding is computed for a bottom bar across tabs (`floatingNavigationBarPadding()` / tab hosts); with no bottom bar, Home/Library get a dead 80 dp gap unless the hook also returns a reserved-height of 0 and an end inset. `systemGestureExclusion` limited to 200 dp per edge on Android 10+ — a 56×(5×56) rail fits. P2. |
| A7 Avatar Split | ✅ | `ProfileSwitcherTab` is already a self-contained composable; place it as a detached circle. Keep its switcher popup anchoring. |
| A8 Radial Orb | 🟡 | Needs non-radial accessible fallback (tap = vertical list) and must not collide with Mew AI FAB / CloudStream pill (both bottom-end). Resolver rule: orb at bottom-start when a FAB is present. |

### B. Home hero (B1–B6)

| Variant | Verdict | Notes |
|---|---|---|
| B1 Marquee | ✅ | Closest to Mew Default page; mostly a `HeroContentBlock` alignment variant. "+" watchlist action needs the library toggle callback that the hero does not receive today → pass through existing `onPosterLongClick`/library repo in Mew code (Mew-owned). |
| B2 Filmstrip | ✅ | Same as IA hero #10. Extra thumbs = `w300` images for ≤10 items; prefetch only ±2. |
| B3 Deck | 🟡 | Custom gesture on top of the existing pager gesture (`homeHeroPagerGesture`) — implement as a separate page composable that *replaces* the pager for this variant, not layered on it. TalkBack: custom actions "Next/Previous title". |
| B4 Spotlight Split (poster over blurred self) | 🟡 | Blur 40 on a full-screen image every page change is the heaviest effect in the set; < API 31 fallback (dominant colour wash) is fine. Note name clash: IA's "Split spotlight" is a *different* layout (text column + art) → rename CONCEPTS B4 to **"Poster stage"**. |
| B5 Editorial Headline | 🔴 blocked | Needs Concierge/Radar data on Home (X10). Unblock = wire `HomeSmartShelfComposerSection`/radar first. |
| B6 Mosaic | ✅ | Same as IA hero #11; static by default (good low-end option) — CONCEPTS' auto cross-fade every K10 should be opt-in. |

### C. Immersive hero (C1, C2, C3, C4, C6)

| Variant | Verdict | Notes |
|---|---|---|
| C1 Curtain | 🟡 | Requires X9 restructure (hero as background layer). P1, spike first. |
| C2 Trailer Loop | 🟡 | One player (X5); YouTube streams are 16:9 → 9:16 crop shows ~32 % of the frame; make "Fill" vs "Fit with ambient bars" a knob, default Fit. Double-tap = add to list is a hidden gesture → also a visible button. Battery-saver/data-saver gates needed (no existing Mew API for data saver; add `expect` helper). |
| C3 Reel | 🔴 for P0/P1 | `VerticalPager` inside the Home `LazyColumn` competes with the list's vertical scroll and `HeroStretchState` nested-scroll; hand-off is fragile and TalkBack-hostile. Keep P2 only as a *separate full-screen route* ("Browse reel"), not a Home hero. |
| C4 Spotlight Fade / logo-to-title | ✅ | Scroll-linked `graphicsLayer` on the hero item + a Mew top bar; Home has no top bar today, so the collapsed logo bar is a new Mew overlay — keep it ≤ 56 dp and not covering status bar when `statusBarVisible`. |
| C6 Ambient Stage | ✅ | Cheap with dominant-colour fallback (`rememberArtworkDominantColor`). Breathing alpha must stop under reduced motion. |

Rule "C active ⇒ B greyed" — agree; in IA this is one picker with two groups (Feed heroes / Immersive heroes), one stored enum. That is simpler than two enums + a disable rule.

### D. Details hero (D1–D6)

| Variant | Verdict | Notes |
|---|---|---|
| D1 Fixed Backdrop + Frosted Half | 🔴 as specced (X7) | Upstream *Background: Cinematic* already provides the fixed backdrop + glass. Re-scope D1 to **"Bottom-left copy"**: a hero *layout* (logo, meta, genres as links, actions) that renders over whatever upstream background mode is set; recommend pairing with upstream Cinematic in presets; never change background mode from Mew. |
| D2 Poster Lift | ✅ | = IA "Poster inset"/"Poster split" family. Pairs with existing `posterTransitionEnabled`; morph-to-poster rule (REVIEW_NOTES) is a good call. |
| D3 Centered Theatre | ✅ | = IA "Centred logo" + 16:9 card. Trailer in card must reuse the upstream detail trailer pipeline (`HeroTrailerPlayerSurface`) and upstream trailer toggles. |
| D4 Immersive Scrub | 🟡 | Scroll-fraction reveal is fine; "drag copy block upward" is a second gesture on top of list scroll → use scroll only. |
| D5 Split Panel | ✅ tablet / 🟡 phone | `TabletDetailHero` already splits on tablets — D5 should be a variant of the tablet path, phones degrade (as written). |
| D6 Color Field | ✅ | Uses `rememberArtworkDominantColor`; overlaps upstream background *Dominant colour* in palette only. Contrast clamp via `readableDetailContentColor` is mandatory (dominant colours are often mid-luminance). |

### E. Metadata (E1–E6) — ✅ all, with X10 limits: on Home cards only MetaPreview fields; E4 requires ≥ 2 rating sources in `externalRatings`; E6 eyebrow text from Release Radar is blocked (X10) → until unblocked, eyebrow = type + season count only (`heroSeasonCountLabel` already exists in `MewHomeHeroSection`).

### F. Details body (F1, F3, F4, F5, F6)

| Variant | Verdict | Notes |
|---|---|---|
| F1 Rail Stack | 🟡 | Cast/collection sections are upstream composables (`DetailProductionSection`, cast rows in `DetailSeriesContent`/`MetaDetailsScreen`). Re-skinning their *internals* (112 dp portrait cast cards) means forking upstream section composables. Feasible part: container (title style, spacing, rails) via `MewDetailSectionFrame`; card internals only where Mew already owns them. |
| F3 Card Stack | ✅ | = IA "Grouped cards"/"Accordion". |
| F4 Story Scroll | 🟡 | Inserting image blocks *between* upstream sections is possible in the Mew-owned section loop; images from `meta` backdrops list — verify availability per add-on (often 1 image) → hide when < 3. |
| F5 Bottom-sheet details | 🔴 | It is a navigation/route change (DetailRoute presentation in `MainAppContent`/`DetailsDestinations.kt`), back handling, predictive back, deep links — far beyond a one-line hook. P2 at most, as a separate ADR. (IA's "Immersive sheet" hero is the in-page version: sheet inside the details route — feasible.) |
| F6 Season Hub | 🟡 | Reorders upstream sections dynamically (episodes first, others folded) — allowed only as a *presentation* of the upstream order; must yield to upstream section enable/disable. |

### G. Poster cards (G1–G6; press removed)

✅ G1, G2, G3, G4 (G4 badges limited to data in `MetaPreview.status`/`releaseInfo` until X10), 🟡 G5 (solid strip only in lists, agreed), 🟡 G6 Tilt Peek: upstream already has `PosterZoomActionOverlay.kt` (551 lines, long-press zoom with actions) — G6 must be a *style of that overlay* (hook in `PosterZoomActionOverlay`), not a second long-press handler, otherwise two overlays fight for the gesture. **Scope**: Home rows only in phase 1 (HOOKS §2) — label "Home cards" (agree).

### H. Rows (H1–H7; snap removed)

✅ H1, H2 (with X4 per-row choice), H5, H6. 🔴 **H3 Chip-Filtered Row**: each chip = a new catalog request with a genre `extra`; that's `HomeRepository`/`CatalogRepository` work (upstream) and multiplies network calls per row — not a presentation variant. 🟡 H4 (one shared player, X5; default no autoplay). 🟡 H7 Stacked Fan (overlapping items break LazyRow hit-testing order; needs `zIndex` per item and careful TalkBack order).

### I. Continue watching — note upstream `ContinueWatchingClickAction.STREAM` already makes one tap resume (`WatchProgressModels.kt:38`) → **I2 "Resume Overlay"'s behaviour duplicates upstream**; only its visual (centre play glyph + time-left chip) is new. With upstream owning 3 styles, I agree CW stays < 5; I'd ship at most I2-visual + I4 Compact list, and only after a hook in upstream `HomeContinueWatchingSection.kt` (1344 lines, risk M-H).

### J. Search — J1 segmented type filter: upstream discover already has a type selector (`SearchDiscoverContent.kt:130`, `state.selectedType`) → J1 is 🟡 (restyle existing selector, not a new filter). J2 bottom search 🟡 (IME + nav overlap). J3 ✅. J4 ✅. J5 Filter sheet 🔴 for phase 1 — filters must map to add-on `extra` support per catalog (`SearchRepository`), upstream logic.

### K. Browse / L. Studios — 🔴 **K1, K3, K4, K5 need new routes** (a Browse screen) registered in upstream navigation (`MainAppContent.kt`/`DetailsDestinations.kt`) and new data fetches (genre backdrops, language filter "Home in Tamil" changes Home catalog requests). That is a feature, not customization of an existing surface → out of Mew Studio scope (brief: "not an app-wide redesign"). K2 Colour blocks could restyle the existing genre entry points only. L1/L2 ✅ restyle existing `HomeCollectionRowSection`/collection section (upstream files → one hook each, risk M). L3–L5 🔴 (new screens). `TmdbEntityBrowseScreen` exists and could host L5 later.

### M. FAB — M1 Back-to-top ✅ (Mew overlay on Home, reuse `homeListState`). M3 Shuffle ✅ (needs only visible catalog items). M4 Edge tab 🟡 (edge gesture conflicts with system back). M5 Merge into nav 🟡 (cs3 dependency for CloudStream action — REVIEW_NOTES).

### N. Loading & empty — ✅ N3, N4 (Mew empty state; existing `HomeStateCards.kt`), N5 (`core/ui/NetworkOfflineCard.kt` exists). 🟡 N2: TMDB gives no dominant colour; computing it requires the image (defeats the purpose) → use title-hash hue only. Skeletons that "mirror the chosen variant" ✅ for the hero (`MewHomeHeroReservedSpace`, Mew), 🟡 for rows (`HomeSkeletonRow` upstream, one hook).

### Q / R / S / T — agree with REVIEW_NOTES scoping. S section headers: `NuvioShelfSectionHeader` is **private** in upstream `core/ui/ShelfComponents.kt:273` → S1–S5 only reachable for Home rows through the Mew row wrapper (`MewShelfSection` renders its own header). R3 grain ✅ (static tiled bitmap). R4 specular rim ✅.

## 3. Reconciliation with `ux/IA.md` (what I changed / propose as the single source)

1. **Naming**: no-op value label = **"Default"** everywhere (adopted from REVIEW_NOTES §3.3; IA updated). CONCEPTS category C → "Immersive hero"; preset "Cinema" → "Premiere"; CONCEPTS B4 → "Poster stage" (avoids clash with IA "Split spotlight").
2. **Home hero picker** = one enum with two groups (Feed / Immersive). Combined list: Default, Classic banner, Balanced, Cinematic, Info rich, Poster art, Showcase (existing) + Peek carousel, Split spotlight, Logo stage, Filmstrip (=B2), Mosaic (=B6), Marquee (B1), Deck (B3, P1), Poster stage (B4, P1) | Immersive: Spotlight fade (C4), Ambient stage (C6), Curtain (C1, P1), Trailer loop (C2, P1).
3. **Details hero**: IA list + D1 re-scoped "Bottom-left copy" + D6 Color field. Immersive sheet (IA) replaces F5.
4. **Nav**: IA {Split search=A1, Sliding thumb, Icon dock, Minimal underline, Orb=A8, Profile end≈A7} + A6 Edge rail (P2). A4 dropped until real sub-destinations exist. Still ≥ 5 without A4.
5. **Rows**: IA {Spotlight first≈H4 without autoplay, Centre peek≈H5, Two-row grid=H6, Expand on tap, Wall} + H1 Bleed rail, H7 Stacked fan (P2). Ranked numerals = card style (IA) driven by per-row map (X3/X4).
6. **Data model — the one open disagreement.** CONCEPTS/REVIEW_NOTES propose nested `studio` + `motion` objects *inside* `StoredNuvioEnhancedSettings`; motion SNIPPETS proposes flat fields; IA §7 proposes a **separate `mew_studio_payload` key**. Code facts that decide it:
   - The existing `Json` has no `coerceInputValues` and decodes the whole payload with one `runCatching` → any field-level failure inside a nested `studio` object still resets **all** Mew settings (AUDIT §1). A separate key isolates that.
   - A downgraded build decodes with `ignoreUnknownKeys` and then **re-persists its own shape on the next toggle** (`persist()` encodes `StoredNuvioEnhancedSettings`) → nested or flat Studio data inside the same payload is silently deleted on downgrade/side-grade (users do switch between Mew builds: cs3 vs enhanced). A separate key is never written by old builds.
   - `publish()` cost: separate key = 0 lines in the 583-line repo; nested = +2; flat = +80.
   - Backup stays one file either way (IA §7.5 superset with `"mew_studio"` top-level key).
   → **Keep IA §7 (separate key) and put motion inside it as `studio.motion`.** I'll message motion + researcher.
7. **Provider**: one `MewStudioProvider` providing both `LocalMewStudioStyle` and `LocalMewMotion` from `SharedCardStylesProvider` (agree with REVIEW_NOTES §3.2).

## 4. Risks to track in QA

- Every 🟡 that adds video (C2, H4, B1 trailer) → one-player rule, pause on scroll-out/lifecycle/battery saver, muted default in presets.
- Every blur (B4, K6/R1) → API ≥ 31 + one instance + Lite off; screenshot test < 31 fallback.
- Gesture conflicts: B3 Deck vs pager, G6 vs `PosterZoomActionOverlay`, A6/M4 vs system back edge, A8 vs FABs.
- Contrast: D6, K14 artwork accent, G3 text over art — 4.5:1 clamp via `readableDetailContentColor`.
- TalkBack: H2 numerals semantics, B3/A8 custom actions, Orb state descriptions.

## 5. Summary counts after feasibility (phase 1–2, excluding Default)

| Surface | Feasible variants (✅/🟡) | ≥ 5? |
|---|---|---|
| Home hero (feed + immersive) | 6 existing + 9 new feasible (C3, B5 out) | ✓ |
| Details hero | 6 IA/merged + D6 + D1-rescoped | ✓ |
| Metadata | 6 | ✓ |
| Details body | Grouped/Accordion(F3), Editorial, Two-pane(D5-like), Episodes first(F6), F1 container-only, F4 | ✓ |
| Nav | A1, A7, A8, Sliding thumb, Icon dock, Minimal underline (+A6 P2) | ✓ |
| Cards (Home) | 6–7 | ✓ |
| Rows (Home) | 7 | ✓ |
| Sheets/menus | M6 ×5 + quick-menu styles | ✓ |
| CW, Player, FAB, Search (phase 1), Browse | < 5 or out of scope — justified above | ✗ (honest) |
