# Mew Studio — customization hook map

Goal: for every surface we may make user-selectable, name the exact composables, who owns them
(upstream-shared = synced from Nuvio/luq, conflicts on every upstream merge; Mew-owned = file
lives in `mew/` or is already a Mew hybrid), the existing `// Mew hook` points, and the **single
least-disruptive injection point**. Branch: `feature/mew-enhance` @ 53ef2e3e2 (re-verified; cs3-only files marked). Paths relative to `composeApp/src/commonMain/kotlin/com/nuvio/app/`.

Risk scale: **L** = Mew-owned code only · **M** = one new hook line in an upstream file that changes rarely ·
**H** = hook in a hot upstream file (frequent upstream churn, many call sites, or perf-critical path).

---

## 0. The shared mechanism (applies to every row below)

1. **One CompositionLocal, provided once.** `LocalMewStudioStyle = staticCompositionLocalOf { MewStudioStyle.Default }`
   in a new `core/ui/mew/MewStudioStyle.kt` (package `com.nuvio.app.core.ui`). Provided by a Mew-owned
   `MewStudioStyleProvider { }` that collects `MewStudioSettingsRepository.uiState` **once** and exposes a
   *resolved, normalized* immutable snapshot (`@Immutable data class`, after compatibility rules — IA.md §6).
   - Injection: one line inside upstream `core/ui/SharedCardStyles.kt › SharedCardStylesProvider`
     (`MewStudioStyleProvider { CompositionLocalProvider(…) }`) — it is already the "global style locals"
     provider wrapped by `NuvioTheme`, so every screen (incl. previews) gets it. **Risk M** (file is 40 lines, rarely touched).
   - `staticCompositionLocalOf` + `State<…>` holder pattern (as `LocalPosterCardStyleState` already does) so a
     change only recomposes readers, not the whole tree.
2. **Swap hooks are `if (style.x != Default) MewVariant(...) else <upstream call unchanged>`** — the upstream call
   is never edited, only wrapped, so a merge conflict is always trivially resolvable and Default is byte-identical
   behaviour.
3. **Variant implementations live in `features/<feature>/mew/` or `…/components/mew/`** in the same package so they
   can reuse `internal` helpers; they receive the **same parameters** the upstream composable receives (no new data
   plumbing through upstream files).
4. **Token overrides** (density, motion, type) are applied by Mew-owned composables reading `LocalMewStudioStyle`;
   we do *not* re-provide `LocalNuvioThemeTokens` app-wide by default (that would restyle upstream screens). The
   one exception is the opt-in "apply to whole app" knobs in Typography/Motion, which re-provide tokens inside
   `NuvioThemeContent` via one hook (**Risk M-H**, opt-in only).

---

## 1. Home hero

| | |
|---|---|
| Files | `features/home/HomeScreen.kt` (hybrid, 2706 l.) hero item 1238–1370; `features/home/components/mew/MewHomeHeroSection.kt` (Mew, 3300 l.); upstream `features/home/components/HomeHeroSection.kt` (verbatim luq, CARD style + trailers) |
| Existing hooks | HomeScreen.kt:1238 "effective Mew hero style", :1314–1316 Mew hero call; `useUpstreamHero` gate |
| Internal seams | `private enum HomeHeroVisualStyle {Default, PosterArt, StreamingShowcase}` (l.174); page composables `StreamingShowcaseHeroPage` (815), `PosterArtHeroPage` (1915), default page → `HeroContentBlock` (2385); metadata `HeroMetaGlassRail` (2731), `StreamingShowcaseMetaRail` (1303), `HeroRatingsRail` (2590); pager gesture `Modifier.homeHeroPagerGesture`; heights `posterArtHeroHeight`/`streamingShowcaseHeroHeight`/`mobileHeroHeight` |
| Injection | **No new upstream line.** Replace the private enum with the public `MewHeroStyle` (IA.md) resolved in HomeScreen's existing Mew hook block; add new page composables in new files `home/components/mew/MewHeroVariants*.kt`; `MewHomeHeroReservedSpace` must learn each variant's height (it already switches per style). |
| Shared vs Mew | Mew-only (HomeScreen hero block is Mew-owned hybrid code) |
| Risk | **L** (perf watch: each variant must keep the single `HorizontalPager` + image prefetch; no per-page video players) |

## 2. Home rows & poster cards

| | |
|---|---|
| Files | upstream `features/home/components/HomeCatalogSection.kt` (`HomeCatalogRowSection` l.23 → `HomeCatalogRowSectionContent` l.64 → `NuvioShelfSection` + `HomePosterCard`); upstream `features/home/components/HomePosterCard.kt` → `core/ui/ShelfComponents.kt` `NuvioPosterCard` (l.126) / `NuvioShelfSection` (`LazyRow` l.94); `HomeContinueWatchingSection.kt` (1344 l., upstream, has own styles Card/Wide/Poster) ; `core/ui/PosterLift.kt` (Mew hook l.96), `PosterOpenMotion.kt` |
| Existing hooks | PosterLift.kt:96 focus ring only |
| Injection A (cards) | **One line at the top of `HomePosterCard`**: `if (LocalMewStudioStyle.current.cards.style != Default) return MewHomePosterCard(item, modifier, useLandscapeBackdropMode, isWatched, isInLibrary, onClick, onLongClick, showLandscapeOverlay)`. Scope = Home catalog rows only (Library/Search/Catalog keep upstream `NuvioPosterCard`). Variant reads `rememberPosterCardStyleUiState()` so upstream width/height/radius/landscape still apply. **Risk M**. |
| Injection B (rows/carousels) | **One line in `HomeCatalogRowSectionContent`** wrapping the `NuvioShelfSection(...)` call: `if (rows.style != Default) MewShelfSection(section, entries, rowState, …, card = { HomePosterCard(...) }) else NuvioShelfSection(...)`. Keep the same `rowState` so `PosterRowImagePrefetchEffect` keeps working. **Risk M**. Do **not** hook `NuvioShelfSection` itself (core, used by Search/Library/Details "More like this" → H). |
| Not to touch | Continue Watching styles (upstream owns 3) — Mew variants only add things upstream lacks (see IA). |

## 3. Bottom navigation / app shell (floating pill)

| | |
|---|---|
| Files | upstream `MainTabsDestination.kt` (`when (navBarStyleSetting)` l.184; `MainFloatingNavigationBar(...)` call l.189, impl l.218); `core/ui/FloatingNavigationBar.kt` (696 l.), `core/ui/NavigationBar.kt`, `NavBarStyle.kt`, `core/ui/jelly/*`, `TabletFloatingTopBar`; `mew/MewAppShellCompat.kt` (3 lines) |
| Existing hooks | none in the nav bar |
| Injection | One line at l.189: `if (mewNav.style != MewNavStyle.FollowSystem) MewFloatingNavigationBar(modifier, navBarScrollState, navBarBackdrop, contentPadding, floatingNavigationItems, …) else MainFloatingNavigationBar(...)`. The Mew variant reuses `FloatingNavigationItem` list (already contains tabs, selection, badges, click lambdas), `NuvioNavBarScrollState` (collapse-on-scroll) and `floatingNavigationBarPadding()`. Content padding for tabs is computed from the bar height elsewhere → Mew variants must not exceed the upstream bar's reserved height (or expose `MewNavReservedHeight` read in the same hook). |
| Constraints | Only active when upstream style ≠ CLASSIC, `!useNativeBottomTabs` (iOS native tabs), and position BOTTOM (TOP falls back). Liquid-glass backdrop: reuse the given `backdrop`; never add RenderEffect blur < API 31. |
| Risk | **M-H** (shell is hot upstream code; one line but every frame passes through it; keyboard/IME and inset regressions possible) |

## 4. FAB / quick actions

| | |
|---|---|
| Files | `HomeScreen.kt` CloudStream provider pill (`CloudStreamHomeProviderPicker` from `home/mew/MewCloudStreamHomeScreenSupport.kt`, visibility at ~l.1609); `features/home/mew/MewCloudStreamHomeFab.kt` (scroll-collapse logic, used at HomeScreen.kt:208–220); `features/details/components/mew/MewAiAssistantFab.kt` (called MetaDetailsScreen.kt:2058) |
| Injection | Inside the Mew files (style param from `LocalMewStudioStyle`). |
| Risk | **L** |

## 5. Details screen (movie + series)

| | |
|---|---|
| Files | `features/details/MetaDetailsScreen.kt` (Mew-owned hybrid, 3162 l.) hero branch l.1428–1515: `TabletDetailHero` / `CinematicDetailHeader` / `DetailHero`; body sections rendered by `MetaScreenSectionKey` loop (upstream order/visibility); components `DetailHero.kt` (307), `TabletDetailHero.kt` (499), `CinematicDetailHeader.kt` (958), `DetailActionButtons.kt` (808), `DetailMetaInfo.kt` (666), `DetailSeriesContent.kt` (1947, episodes), `DetailFloatingHeader.kt` (267); Mew Read at l.1570 |
| Injection hero | Extend the existing `if/else if/else` (Mew code) into `when (detailsHero.style)`; new variants in `details/components/mew/MewDetailHeroVariants.kt` taking the same params as `DetailHero`. **Risk L**. |
| Injection metadata | `DetailMetaInfo` is shared by all hero variants → add `MewDetailMetaLine(style)` in mew/ and call it from each Mew variant; Default variants keep `DetailMetaInfo`. **Risk L**. |
| Injection body ("details design") | Body loop stays upstream-driven (section order/visibility is upstream `MetaScreenSettings`). Mew layout variants wrap **each section item** (`MewDetailSectionFrame(style) { existingSection() }`) — grouped cards, dividers, two-pane on tablet. One wrapper call in the loop of MetaDetailsScreen (Mew-owned) → **L-M**. Must yield to upstream `tabLayout` (if tabs on → Mew body style forced Default). |
| Series vs movie | Episodes (`DetailSeriesContent`, upstream episode card styles) untouched except optional Mew "season picker style" wrapper. |

## 6. Search

| | |
|---|---|
| Files | upstream `features/search/SearchScreen.kt` (595, `SearchScreen` l.103), `SearchDiscoverContent.kt`; Mew `features/search/mew/MewCloudStreamSearchSupport.kt` |
| Injection | (a) results grid density/card style come for free from §2 if Search used `HomePosterCard` — it does not (uses `NuvioPosterCard`) → leave cards upstream. (b) One hook for the search field container: `MewSearchBar` variant (pill/top, bottom-reachable). (c) Recent/empty state Mew component. |
| Risk | **M**; recommend **phase 2** (fewer wins, upstream churns search). |

## 7. Sheets, dialogs, menus

| | |
|---|---|
| Files | upstream `core/ui/BottomSheet.kt` (`NuvioModalBottomSheet` l.98, drag handle l.250, `NuvioBottomSheetActionRow` l.186), `NativeBottomSheet.kt`, `Dialog.kt` (233), `Menu.kt`, `PosterActionSheet.kt`, `MediaActionOverlay.kt`, `PosterZoomActionOverlay.kt` (551) |
| Injection | Inside `NuvioModalBottomSheet` (all sheets) wrapping the inner `ModalBottomSheet(...)` with `MewSheetChrome(style)` that supplies `shape`, `containerColor`, scrim alpha, drag handle and horizontal inset (floating card). Material3 `ModalBottomSheet` already accepts these params → the hook passes Mew values only when non-default. Poster long-press: one hook in `PosterActionSheet` to pick `MewPosterQuickMenu` (context menu / radial / grid). |
| Risk | **M-H** (all sheets app-wide; IME + nested scroll interplay; must test player sheets which are separate `PlayerSheets`) |

## 8. Player controls

| | |
|---|---|
| Files | `features/player/PlayerControls.kt` (hybrid, 1683; Mew hooks l.195, 372 `MewPlayerControlsOverlays`, 533), `PlayerControlActions.kt` (Mew hooks 207, 305 toolbar), `PlayerScreenRuntimeUi.kt` 661–702 (status overlay), `player/mew/MewPlayerControlsExtras.kt` (390) |
| Injection | Use existing hook at l.372 for overlays (status/clock/seek feedback). Seek-bar style: one hook where the slider is drawn → `MewSeekBar(style)`. Full layout variants (Minimal/Cinema) would mean a parallel `MewPlayerControlsLayout` replacing the controls Box → **H**, and upstream already offers Legacy/modern layout + toolbar editor → **only overlay/seek/feedback variants**, not full layouts. |
| Risk | **M** for overlays/seek bar, **H** for layout swap (not proposed) |

## 9. Skeletons & empty states

| | |
|---|---|
| Files | `core/ui/Skeleton.kt`, `Shimmer.kt` (`SkeletonAnimationProvider` in theme), `features/home/components/HomeSkeletonLoading.kt` (`HomeSkeletonHero` 70, `HomeSkeletonRow` 224), `HomeStateCards.kt`, `core/ui/LoadingIndicator.kt` |
| Injection | Shimmer style/speed via `SkeletonAnimationProvider` params (one hook in Theme) — or Mew-owned only: hero skeleton must match the selected Mew hero variant's shape (`MewHomeHeroReservedSpace` already Mew). Home skeleton rows: one hook in `HomeSkeletonRow` reading card style for correct aspect. |
| Risk | **L** (hero) / **M** (rows, shimmer) |

## 10. Typography & density

| | |
|---|---|
| Files | `core/ui/Theme.kt` `NuvioThemeContent` (provides `LocalNuvioThemeTokens`, `LocalNuvioTypeScale`, forces `fontScale = 1f`), `core/ui/Tokens.kt` (`NuvioThemeTokens`: spacing, shapes, motion, opacity…), `TypeScale.kt` |
| Injection | Mew-owned surfaces read `LocalMewStudioStyle.typography` directly (L). App-wide opt-ins ("Respect system text size", "Density") = one hook in `NuvioThemeContent` that, *only if non-default*, wraps content in `CompositionLocalProvider(LocalDensity provides Density(density, fontScale = system.coerceIn(1f, 1.3f)))` / scaled tokens. |
| Risk | **M-H** (app-wide layout overflow; must cap and QA hero/nav/player). Ship behind "Advanced". |

## 11. Theme & effects

| | |
|---|---|
| Files | `core/ui/DynamicArtworkBackground.kt`, `ArtworkDominantColor.kt`, `HeroStretchOverscroll.kt`, `appGlassBackdrop`, `PosterLift.kt`, `PosterOpenMotion.kt`, card depth (`CardDepthStyleRepository`, upstream) |
| Injection | Effects applied inside Mew variants (hero vignette/grain/ambient glow, details ambient). App-wide items (theme, glass, dynamic background, depth) are **upstream-owned → deep-link only**. |
| Risk | **L** inside Mew; anything else excluded |

## 12. Settings chrome (Mew Studio itself)

| | |
|---|---|
| Files | upstream `features/settings/SettingsScreen.kt` (stickyHeader title l.~727; `mewSettingsPageContent` at 968/1455), Mew `mew/MewSettingsHost.kt`, `MewSettingsHub.kt`, `MewLivePreviewStage.kt`, `MewSettingsSearch.kt` (hooked from `SettingsSearch.kt:1187`) |
| Pinned preview | `LazyListScope` allows one sticky at a time, so a Mew `stickyHeader` would push the page title away. Least invasive: the Mew page emits **its own** `stickyHeader` containing a compact title + back + collapsible preview, and the upstream title is suppressed for Mew pages via a one-line condition in SettingsScreen (`if (!page.isMewStudioPage) stickyHeader {…}`) → **M**. Alternative with zero upstream edits: preview as an overlay `Box` drawn by the host above the list using `LazyListState.firstVisibleItemIndex` → more complex, less accessible. Prefer the one-liner. |
| Search deep-links | `SettingsSearchTarget` only supports pages; add `MewSettingsSearchTarget.Row(page, rowKey)` handled inside Mew host (scroll-to + highlight) — no upstream change if the Mew entry still reports `Page` and passes `rowKey` via a Mew-side pending-focus holder. **L** |

---

## Summary table

| Surface | Owner | Hook point | New upstream lines | Risk |
|---|---|---|---|---|
| Global style local | upstream `SharedCardStyles.kt` | wrap provider | 1 | M |
| Home hero | Mew (HomeScreen hero block, MewHomeHeroSection) | existing hook | 0 | L |
| Home poster cards | upstream `HomePosterCard.kt` | early return to Mew variant | 1 | M |
| Home rows | upstream `HomeCatalogSection.kt` | wrap `NuvioShelfSection` call | 1 | M |
| Nav pill | upstream `MainTabsDestination.kt` | wrap `MainFloatingNavigationBar` call | 1 | M-H |
| FAB | Mew | — | 0 | L |
| Details hero/meta/body | Mew hybrid `MetaDetailsScreen.kt` | existing branch | 0 | L-M |
| Search | upstream | search bar wrapper | 1–2 | M (phase 2) |
| Sheets | upstream `BottomSheet.kt`, `PosterActionSheet.kt` | chrome params / menu swap | 2 | M-H |
| Player | hybrid `PlayerControls.kt` | existing l.372 + seek bar | 1 | M |
| Skeletons | Mew + `HomeSkeletonLoading.kt` | variant-aware hero placeholder | 0–1 | L-M |
| Type/density (app-wide opt-in) | upstream `Theme.kt` | conditional provider | 1 | M-H |
| Settings chrome | upstream `SettingsScreen.kt` | suppress title for Mew pages | 1 | M |

Total new upstream touch points for the full Studio: **≈ 9 one-line hooks**, each marked `// Mew hook`, each a no-op when the Mew value is Default.
