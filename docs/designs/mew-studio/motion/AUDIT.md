# Mew Studio — Motion Audit (today's app)

Scope: `/home/user/workspace/mew-studio` @ `53ef2e3e2`, branch `feature/mew-enhance` (based on stable `enhanced`; CloudStream work lives on `cs3` and is out of scope — any CloudStream-specific surface is marked cs3-only). Read-only audit.
Method: `rg` sweep for `animate*AsState`, `AnimatedVisibility`, `AnimatedContent`, `Crossfade`, `tween`,
`spring`, `updateTransition`, `rememberInfiniteTransition`, `Animatable`, `graphicsLayer {`,
`performHapticFeedback`, `SharedTransitionLayout`/`sharedElement`, `animateContentSize`, `keyframes`, then
manual vetting of every finding at its file:line. The full raw inventory (see Appendix A totals) is in the
appendix at the bottom. Paths below are relative to `composeApp/src/commonMain/kotlin/com/nuvio/app/` unless
prefixed.

Lenses: improve-animations RULES/AUDIT/PERFORMANCE, apple-fluid-motion, gesture-interactions,
design-motion-principles (mobile app → Jakub primary, Emil secondary), jetpack-compose-performance
(phase deferral), jetpack-compose-audit.

---

## 1. Recon

| Item | Finding |
| --- | --- |
| Stack | Kotlin 2.4.10, Compose Multiplatform 1.13.0, material3 1.13.0, navigation3 1.2.0 (`NavDisplay`), backdrop 2.0.1 (liquid glass), compottie (Lottie). minSdk 24. |
| Motion tokens | `core/ui/Tokens.kt:102` `NuvioTokens.Motion`: instant 0 · fast 150 · normal 220 · sheetEnter 300 · sheetExit 250 · slow 400 · cinematic 700; easings `standard`=`emphasized`=(0.2,0,0,1), `decelerate`(0,0,0,1), `accelerate`(0.3,0,1,1). Mirrored into `MaterialTheme.nuvio.motion` (`NuvioMotionTokens`, `Tokens.kt:279`). **No spring tokens.** |
| Token adoption | Low. ~25 call sites use `tokens.motion.*`/`NuvioTokens.Motion.*`; >200 use hand-typed `tween(N)` — 40+ distinct duration literals (90,120,140,150,160,180,200,220,240,250,260,280,300,400,420,500,520,650,900,2000,2400,8200…). Springs: ~30 hand-typed `spring(dampingRatio, stiffness)` combos, none shared. |
| Custom physics | `core/ui/jelly/JellySpring.kt` analytic spring (own frame clock) for the floating Jelly nav bar (`JellyMotion.kt:32-42`: position 1000/1.0, velocity 300/0.5, scaleX 250/0.6, scaleY 250/0.7, panel 300/1.0). `core/ui/PosterOpenMotion.kt` hand-tuned container transform (550 ms, 5 bespoke cubic-beziers, blur 0→16dp). |
| Shared transitions | `MainAppContent.kt:1704` wraps `NavDisplay` in `SharedTransitionLayout` and passes `sharedTransitionScope` into `NavDisplay` (nav3 1.2 supports it). Used today only for cast avatar → person (`features/details/components/DetailCastSection.kt:130`, `features/details/PersonDetailScreen.kt:473/640/806`). Poster→details uses the bespoke `PosterNavigationMotion` (`navigation/PosterNavigationMotion.kt`), gated by `MetaScreenSettings.posterTransitionEnabled`. |
| Reduced motion | **No explicit handling anywhere.** No reads of `ANIMATOR_DURATION_SCALE`, `areAnimatorsEnabled`, `UIAccessibility.isReduceMotionEnabled`. Compose's own animations scale with the Android animator scale automatically (window `MotionDurationScale`), but hand-rolled clocks don't, and `SkipIntroButton.kt:64` deliberately pins `FixedMotionDurationScale = 1f`. |
| Haptics | ~45 `performHapticFeedback` calls, almost all `LongPress` or `TextHandleMove`. The richer Compose ≥1.8 types (`Confirm`, `Reject`, `ToggleOn/Off`, `SegmentTick`, `SegmentFrequentTick`, `GestureThresholdActivate`, `GestureEnd`, `ContextClick`) are unused. One user toggle exists: `heroRefreshHapticsEnabled` (NuvioEnhanced). |
| Existing motion settings | `HomeCatalogSettings.heroMotionPreviewEnabled` (Ken-Burns-like drift, default false), `heroAutoScrollEnabled`, `MetaScreenSettings.posterTransitionEnabled`, Jelly nav (`scrollBounceTrigger`), `livePreviewEnabled` (Mew). |
| Personality | Premium consumer media app ("cinematic"). Restraint on high-frequency surfaces (scroll, nav, cards), delight budget on rare moments (launch, PIN, rating, party). |

### Frequency map (drives severity)

| Tier | Surfaces |
| --- | --- |
| 100+/day | Home/list scroll (hero parallax, nav label collapse), card taps, tab switches, player controls show/hide, seek |
| Tens/day | Hero page swipe/auto-advance, details open/close, sheets (stream picker, episode, actions), chips/filters |
| Occasional | Dialogs, FAB menus, settings pages, skeleton loading |
| Rare | App launch (`AppShellComponents.kt:492-552` emblem), profile select/PIN, rating stars, party code, What's New |

---

## 2. Vetted findings (ordered by leverage)

Severity: HIGH = feel-breaking / dropped frames on a hot path; MEDIUM = noticeably off; LOW = polish.

| # | Sev | Category | Location | Finding | Fix summary |
| --- | --- | --- | --- | --- | --- |
| 1 | HIGH | Performance (phase) | `features/home/components/mew/MewHomeHeroSection.kt:425-438` | Ken Burns `cinematicPulse` = `rememberInfiniteTransition().animateFloat(...).value` read **in composition** and passed down as a `Float`. When `heroMotionPreviewEnabled` is on, the whole Mew hero (pager, metadata, buttons, 3 artwork layers) recomposes every frame, forever, while Home is visible. | Keep the `State<Float>` and read it only inside `graphicsLayer {}` (pass `() -> Float`). See SNIPPETS §5. Also pause when hero scrolled away / app backgrounded / Reduced. |
| 2 | HIGH | Performance (phase) | `MewHomeHeroSection.kt:288-298` | `scrollOffsetPx` is a `derivedStateOf`, but `heroScrollScale`/`heroScrollTranslationY` are computed **in composition** from it, so every scroll pixel while the hero is on screen recomposes the hero. Upstream `HomeHeroSection.kt:476-531` does it right (reads `scrollOffsetPx` inside the `graphicsLayer` lambda). | Move both calls into the `graphicsLayer` lambda; pass a provider to children. |
| 3 | HIGH | Performance (phase) | `MewHomeHeroSection.kt:309-326, 685-693` | `visiblePages` list rebuilt in composition from `pagerState.currentPageOffsetFraction` → recomposition every frame during a hero swipe and during the 5.5 s auto-advance `animateScrollToPage`. Upstream `HomeHeroSection.kt:342` keys on `currentPage` only. | Key the layer list on `currentPage`; compute `visibility`/`offset` inside `graphicsLayer` via `heroPageOffset(pagerState, page)` (draw-phase snapshot read). |
| 4 | MEDIUM | Performance (layout) | `core/ui/NavigationBar.kt:124-136, 371-380` | Pill nav label collapse animates `padding(horizontal = lerp)`, `height(14.dp * f)`, `Spacer(height * f)` and `.alpha(f)` with values read in composition → whole bar recomposes + re-measures for 300 ms on every collapse/expand (triggered by scroll, i.e. high-frequency). | Read `labelFraction` in `Modifier.layout {}` (width/height) and `graphicsLayer { alpha }`. Mew pill variants use `MewScrollAwareChromeState` (SNIPPETS §4). |
| 5 | MEDIUM | Interruptibility / feel | `core/ui/NavigationBar.kt:71-96` (`NuvioNavBarScrollState`) | Threshold-snap (60 px accumulated) then a fixed 300 ms tween. Not scroll-linked, not velocity-aware; a quick reverse mid-tween retargets but motion is disconnected from the finger. | Mew opt-in "Scroll-linked" pill: 1:1 progress during scroll, spring settle seeded with fling velocity + projection (SYSTEM §5.1). Default stays as today. |
| 6 | MEDIUM | Accessibility | app-wide | No reduced-motion path. Ken Burns, hero parallax (`HERO_BACKGROUND_PARALLAX 0.055`, `HERO_CONTENT_PARALLAX 0.18`, scroll zoom up to 1.3×), poster-open zoom+blur, launch emblem zoom to 3× (`AppShellComponents.kt:552`), infinite shimmer and loaders all run regardless of a user who set "Remove animations". | `MewMotion` intensity resolved from system signals + user choice (SYSTEM §3). Upstream code keeps Compose's automatic scale handling; Mew hooks gate Mew-owned motion. |
| 7 | MEDIUM | Accessibility / perf | `core/ui/jelly/JellyMotion.kt`, `JellySpring.kt` | Hand-rolled spring clock: does not observe `MotionDurationScale`, so animator scale 0 still animates the Jelly bar. | Mew hook: when intensity = Off, call `motion.snap(index)` instead of `select()`; bounce disabled at Reduced. |
| 8 | MEDIUM | Physicality | `features/party/PartyChatContent.kt:571-572` | `scaleIn()`/`scaleOut()` with default `initialScale = 0f` → scale(0) badge. | `scaleIn(initialScale = 0.9f)` + fade (upstream file; note only — not Mew scope unless touched). |
| 9 | MEDIUM | Physicality | `features/party/PartyDetails.kt:190-191` (0.4), `features/party/PartyCode.kt:153` (0.5), `features/player/seekpreview/SeekPreviewOverlay.kt:111/116` (0.6) | Very low initial scales with bouncy springs (`DampingRatioMediumBouncy`) on non-gesture state changes. PartyCode is a rare delight moment (acceptable); seek preview is high-frequency during scrubbing (0.78/600 spring, 0.6 scale → visible pop each scrub start). | Seek preview: `initialScale 0.92`, damping 1.0. Leave party as-is (rare). |
| 10 | MEDIUM | Purpose & frequency | `MainAppContent.kt:1993-2003` | Player route uses 220 ms crossfade on iOS only; Android uses nav3's library default transition for every route (no app-defined spec), so details/streams/settings push feel generic and inconsistent with the bespoke poster-open motion. | Mew "Navigation transition" option via `NavDisplay.transitionSpec` metadata per entry (Mew hook in entry metadata). Default unchanged. |
| 11 | LOW | Cohesion & tokens | 40+ duration literals; e.g. `tween(200)`×23, `tween(220)`×16, `tween(160)`×14, `tween(180)`×13 | Near-identical durations used interchangeably; bare `tween(N)` uses `FastOutSlowInEasing` default (fine), but `standard` and `emphasized` tokens are the **same** curve (`Tokens.kt:111-112`), so "emphasized" carries no emphasis. | Mew tokens (SYSTEM §2) define distinct curves; upstream literals untouched (divergence rule). |
| 12 | LOW | Easing | `Tokens.kt:114` `accelerate = (0.3,0,1,1)` | An ease-in token exists. Currently unused in feature code (0 call sites) — good; flagged so Mew never adopts it for UI. | Mew tokens omit ease-in; exits use strong ease-out at shorter duration. |
| 13 | LOW | Easing | `features/details/DetailsContentReveal.kt:20` | Content reveal 350 ms with (0.5,0,0.14,1): slow first ~100 ms delays the moment the user is watching. Paired with 400 ms `ContentDelayMillis` → details content becomes visible ~750 ms after tap. | Mew "Rise" entrance: 240 ms, `outStrong`, starts at 280 ms. |
| 14 | LOW | Performance | `core/ui/PosterOpenMotion.kt:43-46` + nav overlay | Background blur sigma up to 16 dp during the 550 ms poster open. On API < 31 no RenderEffect; on low-end GPUs a full-screen blur during a navigation that is also composing the details screen is the classic "busy main thread" jank case. | Lite mode: skip blur, keep scale/alpha (SYSTEM §3.4). |
| 15 | LOW | Perf (layout) | `features/settings/PosterCustomizationSettingsPage.kt:851-861`, `features/settings/mew/MewHeroLivePreview.kt:82` | `animateDpAsState` width/height/corner read in composition for previews. Settings-only, low frequency. | Acceptable; Mew previews built new should use `Modifier.layout`. |
| 16 | LOW | Haptics | `DetailActionButtons.kt:193-274`, `ProfilePinEntry.kt:133-139`, `UserRatingStars.kt:179`, etc. | `LongPress` used for success/commit and `TextHandleMove` for ticks/toggles — semantically wrong types; Android maps them to different primitives (`TextHandleMove` is a very light tick on many OEMs, `LongPress` heavy). | Mew haptics map with `Confirm`/`Reject`/`ToggleOn/Off`/`SegmentTick` (SYSTEM §6), applied only through Mew hooks. |
| 17 | LOW | Cohesion | `features/ratings/UserRatingStars.kt:273-314` | Very bouncy springs (damping 0.38–0.52). Rare delight moment → acceptable per frequency gate; noted so Reduced/Off can clamp damping to 1.0 if ever hooked. | none (out of Mew scope). |

### Cleared categories (explicitly checked)

- **Shimmer** `core/ui/Shimmer.kt`: already phase-correct — one shared `Animatable` per provider, progress read in `drawWithCache.onDrawBehind`, loop stops when no consumer or screen inactive (`LocalScreenActive`). 2400 ms linear sweep is a good duration. Only gap: no reduced-motion/static variant.
- **Hero stretch** `core/ui/HeroStretchOverscroll.kt:133-147`: lambda-based `layout{}`/`graphicsLayer{}` — correct.
- **Upstream hero** `features/home/components/HomeHeroSection.kt:476-531`: scroll parallax read in `graphicsLayer` — correct.
- **Poster open** `navigation/PosterNavigationMotion.kt`: driven by `transition.animateFloat` (scales with animator scale), read through `request.clock` — correct phase usage.
- **Media action overlay** `core/ui/MediaActionOverlay.kt:48-126`: scale 0.985→1 + scrim via `graphicsLayer` — correct, subtle.
- **Interruptibility**: no `keyframes` on gesture-driven UI found; hero swipe uses pager physics; Jelly bar uses springs with velocity.
- **`transition: all` analogue** (`animateContentSize` on large containers): 21 uses, all on small cards/rows; none on lists > 1 screen. OK.

### Missed opportunities (additive, max 4)

1. **Card press feedback** — `HomePosterCard.kt` / `ShelfComponents.kt` posters have only ripple + long-press zoom overlay; no on-press-down response. High-frequency surface → a subtle `scale 0.97` on press (draw-phase) is the single biggest "feels alive" win. (SYSTEM §5.3)
2. **Carousel snapping** — shelves fling freely and stop mid-card; no snap/peek. (SYSTEM §5.4)
3. **Sheets** — Material3 `ModalBottomSheet` default motion everywhere; no parent recede/dim-to-focus, no spatial link to trigger. (SYSTEM §5.5)
4. **Details entrance without poster-open** — when `posterTransitionEnabled` is off, details simply appears under the nav default transition; a short staggered rise would give hierarchy. (SYSTEM §5.7)

---

## 3. Per-surface inventory (high-traffic, curated)

| Surface | File:line | Driver | Spec | Phase | Notes |
| --- | --- | --- | --- | --- | --- |
| Pill nav labels | `core/ui/NavigationBar.kt:124` | `animateFloatAsState` | tween 300, (0.2,0,0,1) | composition+layout | #4 |
| Pill nav colors | `NavigationBar.kt:233-476` | `animateColorAsState` ×8 | default spring | composition (color) | fine (short, low area) |
| Jelly nav | `core/ui/FloatingNavigationBar.kt:123,140,277-370`, `core/ui/jelly/*` | custom spring + `graphicsLayer` | see Recon | draw | glow 420 ms tween; labels 300 ms; #7 |
| Upstream hero | `features/home/components/HomeHeroSection.kt:476-531, 513` | pager + graphicsLayer; trailer alpha tween 300 | parallax 0.055 / scale 1.14 | draw | correct |
| Mew hero | `features/home/components/mew/MewHomeHeroSection.kt:426, 519-555, 943, 2001` | infinite 8200 ms linear reverse (Ken Burns), trailer alpha 420, motion preview alpha 650 linear | pan 34 px, scale +5.5% | **composition** | #1 #2 #3 |
| Hero auto-advance | `MewHomeHeroSection.kt:226-230` | `animateScrollToPage` | pager default spring, every 5.5 s | — | pauses on interaction ✔ |
| Poster → details | `core/ui/PosterOpenMotion.kt`, `navigation/PosterNavigationMotion.kt:31` | transition.animateFloat linear 550 + 5 curves | bounds lerp, bg scale 1→0.9, blur ≤16 dp | draw | #14 |
| Details content reveal | `features/details/DetailsContentReveal.kt:20` | Animatable | 350 ms (0.5,0,0.14,1) | draw | #13 |
| Details floating header | `features/details/MetaDetailsScreen.kt:2407` | `animateFloatAsState` | 150 in / 100 out, LinearOutSlowIn | composition (gated `<=0.05f` branch) | OK, asymmetric ✔ |
| Details backdrop color | `MetaDetailsScreen.kt:1337` | `animateColorAsState` | tween | composition | OK |
| Details hero trailer | `features/details/components/DetailHero.kt:93,219-224` | alpha 300; mute icon AnimatedContent 120/160 in, 90/100 out | — | draw | OK |
| Cast → person | `DetailCastSection.kt:130`, `PersonDetailScreen.kt:473` | `sharedElement` | default `BoundsTransform` | layout (lookahead) | works; proves feasibility |
| App gate | `AppGate.kt:575-581` | AnimatedContent | in 400 fade+scale 0.94, out 250 fade | draw | OK (rare) |
| Launch emblem | `AppShellComponents.kt:492-552` | Animatables | ring 900, travel `FastOutSlowIn`, springs, zoom to 3× | draw | rare; vestibular on reduced (#6) |
| Launch overlay | `MainAppContent.kt:2609-2612` | AnimatedVisibility | fadeOut 400 | draw | OK |
| AI FAB | `features/details/components/mew/MewAiAssistantFab.kt:81-117` | AnimatedVisibility | in 220 fade+scale 0.85, out 160; label expandHorizontally 220/shrink 200 | layout (expand) | OK; small |
| Skeleton | `core/ui/Shimmer.kt:52-56` | shared Animatable infinite | 2400 linear | draw | cleared |
| Loader | `core/ui/LoadingIndicator.kt:81` | infinite | 2000 linear | draw | OK |
| Media action overlay | `core/ui/MediaActionOverlay.kt:48-126` | animateFloatAsState ×2 | — | draw | cleared |
| Poster zoom overlay | `core/ui/PosterZoomActionOverlay.kt` (23 hits) | Animatables + haptic LongPress | — | draw | OK |
| Player controls | `features/player/PlayerControls.kt:1313`, `PlayerTimeline.kt:151-155` | press state, `animateDpAsState` track thickness | — | composition (small) | OK |
| Seek preview | `features/player/seekpreview/SeekPreviewOverlay.kt:79-116` | spring 0.78/600, scale 0.6 | haptic TextHandleMove/LongPress | draw | #9 |
| Sheets | `core/ui/BottomSheet.kt`, `NativeBottomSheet.kt`, `features/details/components/EpisodeDownloadFlowSheet.kt:155` (`SHEET_ANIMATION_MS = 240`) | M3 ModalBottomSheet + local tweens | — | — | opportunity #3 |
| Reorderable lists | `core/ui/NuvioReorderableList.kt:93-138`, settings pages `animateDpAsState(elevation)` | reorderable 3.0 + haptics | — | composition (elevation) | OK |

---

## Appendix A — raw inventory (file:line, every hit)

Generated on `feature/mew-enhance` @ `53ef2e3e2` with:
`rg -n 'animate\w*AsState\(|AnimatedVisibility\(|AnimatedContent\(|Crossfade\(|tween\(|spring\(|updateTransition\(|rememberInfiniteTransition\(|performHapticFeedback\(|SharedTransitionLayout \{|sharedElement\(|sharedBounds\(|Animatable\(|animateItem\(|animateContentSize\(|keyframes \{|infiniteRepeatable\(|\.animateFloat\(|graphicsLayer \{' composeApp/src` (imports and tests excluded).
Prefix `commonMain:` = `commonMain/kotlin/com/nuvio/app/`.

Total hits: 762 across 132 files.

#### `androidMain:features/details/components/HeroTrailerPlayerSurface.android.kt` (3)

- L101: `val letterboxZoomState = animateFloatAsState(`
- L103: `animationSpec = tween(durationMillis = 400),`
- L249: `.graphicsLayer {`

#### `commonMain:AppGate.kt` (12)

- L575: `AnimatedContent(`
- L579: `(fadeIn(tween(400)) + scaleIn(tween(400), initialScale = 0.94f))`
- L580: `.togetherWith(fadeOut(tween(250)))`
- L672: `androidx.compose.animation.AnimatedVisibility(`
- L674: `enter = fadeIn(tween(400)),`
- L675: `exit = fadeOut(tween(400)),`
- L684: `androidx.compose.animation.AnimatedVisibility(`
- L689: `fadeIn(tween(400))`
- L691: `exit = fadeOut(tween(400)),`
- L763: `androidx.compose.animation.AnimatedVisibility(`
- L765: `enter = fadeIn(tween(180)),`
- L766: `exit = fadeOut(tween(450)),`

#### `commonMain:AppIntroContent.kt` (11)

- L53: `val wordmarkAlpha = remember { Animatable(0f) }`
- L54: `val wordmarkScale = remember { Animatable(0.55f) }`
- L55: `val glowAlpha = remember { Animatable(0f) }`
- L57: `val driftAngle by rememberInfiniteTransition(label = "intro_glow_drift").animateFloat(`
- L60: `animationSpec = infiniteRepeatable(`
- L61: `animation = tween(durationMillis = 7000, easing = LinearEasing),`
- L71: `glowAlpha.animateTo(1f, tween(durationMillis = 600, easing = FastOutSlowInEasing))`
- L74: `wordmarkAlpha.animateTo(1f, tween(durationMillis = 350, easing = FastOutSlowInEasing))`
- L78: `animationSpec = spring(`
- L95: `.graphicsLayer {`
- L114: `.graphicsLayer {`

#### `commonMain:AppShellComponents.kt` (23)

- L480: `val emblemScale = remember { Animatable(1.7f) }`
- L481: `val emblemAlpha = remember { Animatable(0f) }`
- L482: `val emblemOffsetX = remember { Animatable(0f) }`
- L483: `val emblemOffsetY = remember { Animatable(-36f) }`
- L484: `val haloAlpha = remember { Animatable(0f) }`
- L485: `val ringScale = remember { Animatable(0.7f) }`
- L486: `val ringAlpha = remember { Animatable(0f) }`
- L492: `launch { ringScale.animateTo(1.9f, animationSpec = tween(900, easing = LinearOutSlowInEasing)) }`
- L493: `ringAlpha.animateTo(0f, animationSpec = tween(900))`
- L511: `launch { emblemOffsetX.animateTo(0f, animationSpec = tween(travelDuration, easing = FastOutSlowInEasing)) }`
- L512: `launch { haloAlpha.animateTo(1f, animationSpec = tween(260, delayMillis = travelDuration - 160, easing = FastOutSlowI...`
- L513: `emblemOffsetY.animateTo(0f, animationSpec = tween(travelDuration, easing = FastOutSlowInEasing))`
- L516: `launch { emblemAlpha.animateTo(1f, animationSpec = tween(220, easing = FastOutSlowInEasing)) }`
- L517: `launch { haloAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing)) }`
- L524: `animationSpec = spring(`
- L533: `animationSpec = spring(`
- L547: `launch { haloAlpha.animateTo(0f, animationSpec = tween(220)) }`
- L548: `launch { ringAlpha.animateTo(0f, animationSpec = tween(200)) }`
- L550: `emblemAlpha.animateTo(0f, animationSpec = tween(zoomDuration, easing = FastOutSlowInEasing))`
- L552: `emblemScale.animateTo(3f, animationSpec = tween(zoomDuration, easing = FastOutSlowInEasing))`
- L566: `.graphicsLayer { alpha = haloAlpha.value }`
- L580: `.graphicsLayer {`
- L588: `.graphicsLayer {`

#### `commonMain:LaunchAnimation.kt` (2)

- L54: `val progress = remember { Animatable(0f) }`
- L61: `progress.animateTo(1f, tween(animation.duration.inWholeMilliseconds.toInt(), easing = LinearEasing))`

#### `commonMain:MainAppContent.kt` (9)

- L367: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L1610: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L1704: `SharedTransitionLayout {`
- L1995: `fadeIn(animationSpec = tween(220)) togetherWith`
- L1996: `fadeOut(animationSpec = tween(220))`
- L1998: `fadeIn(animationSpec = tween(220)) togetherWith`
- L1999: `fadeOut(animationSpec = tween(220))`
- L2609: `androidx.compose.animation.AnimatedVisibility(`
- L2612: `exit = fadeOut(androidx.compose.animation.core.tween(400)),`

#### `commonMain:core/ui/ArtworkBackdrop.kt` (3)

- L90: `Crossfade(`
- L92: `animationSpec = tween(320, easing = FastOutSlowInEasing),`
- L111: `): Modifier = graphicsLayer {`

#### `commonMain:core/ui/Components.kt` (3)

- L257: `AnimatedContent(`
- L407: `AnimatedContent(`
- L577: `AnimatedVisibility(`

#### `commonMain:core/ui/DisintegrationEffect.kt` (2)

- L43: `val progress = remember { Animatable(0f) }`
- L62: `animationSpec = tween(durationMillis = durationMillis, easing = FastOutSlowInEasing),`

#### `commonMain:core/ui/DynamicArtworkBackground.kt` (2)

- L65: `val washColor = animateColorAsState(`
- L67: `animationSpec = tween(durationMillis = COLOR_TRANSITION_MS, easing = LinearOutSlowInEasing),`

#### `commonMain:core/ui/FloatingNavigationBar.kt` (9)

- L123: `val glowStrength by animateFloatAsState(`
- L125: `animationSpec = tween(420, easing = NuvioTokens.Motion.standard),`
- L140: `val labelFraction by animateFloatAsState(`
- L142: `animationSpec = tween(NuvioTokens.Motion.sheetEnterMillis, easing = NuvioTokens.Motion.standard),`
- L277: `.graphicsLayer {`
- L286: `.graphicsLayer {`
- L299: `.graphicsLayer { translationX = motion.frame.panelOffset * density.density },`
- L329: `.graphicsLayer { alpha = 0f }`
- L370: `.graphicsLayer { alpha = 0f }`

#### `commonMain:core/ui/FloatingPrompt.kt` (11)

- L80: `val dragOffsetY = remember { Animatable(0f) }`
- L84: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L93: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L106: `animationSpec = tween(durationMillis = tokens.motion.normalMillis),`
- L116: `AnimatedVisibility(`
- L119: `enter = fadeIn(tween(tokens.motion.slowMillis)) + slideInVertically(tween(tokens.motion.slowMillis)) { it },`
- L120: `exit = fadeOut(tween(tokens.motion.sheetEnterMillis)) + slideOutVertically(tween(tokens.motion.sheetEnterMillis)) { i...`
- L134: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L141: `animationSpec = tween(durationMillis = tokens.motion.normalMillis),`
- L147: `animationSpec = tween(durationMillis = tokens.motion.fastMillis),`
- L156: `animationSpec = tween(durationMillis = tokens.motion.fastMillis),`

#### `commonMain:core/ui/HeroStretchOverscroll.kt` (2)

- L47: `private val stretchAnim = Animatable(0f)`
- L142: `fun Modifier.heroStretchZoom(stretchPx: () -> Float): Modifier = graphicsLayer {`

#### `commonMain:core/ui/LoadingIndicator.kt` (2)

- L78: `rememberInfiniteTransition(label = "loading_indicator").animateFloat(`
- L81: `animationSpec = infiniteRepeatable(tween(durationMillis = 2000, easing = LinearEasing)),`

#### `commonMain:core/ui/MediaActionOverlay.kt` (6)

- L48: `val scrimProgress by animateFloatAsState(`
- L50: `animationSpec = tween(durationMillis = 140, easing = FastOutSlowInEasing),`
- L53: `val contentProgress by animateFloatAsState(`
- L55: `animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),`
- L75: `.graphicsLayer {`
- L123: `.graphicsLayer {`

#### `commonMain:core/ui/NavigationBar.kt` (10)

- L124: `val labelFraction by animateFloatAsState(`
- L126: `animationSpec = tween(`
- L233: `val iconColor by animateColorAsState(`
- L238: `val selectedBgColor by animateColorAsState(`
- L283: `val iconColor by animateColorAsState(`
- L287: `val selectedBgColor by animateColorAsState(`
- L330: `val selectedBgColor by animateColorAsState(`
- L335: `val iconColor by animateColorAsState(`
- L438: `val iconColor by animateColorAsState(`
- L476: `val iconColor by animateColorAsState(`

#### `commonMain:core/ui/NuvioReorderableList.kt` (3)

- L100: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L135: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L138: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`

#### `commonMain:core/ui/PosterActionSheet.kt` (3)

- L81: `AnimatedVisibility(`
- L128: `AnimatedVisibility(`
- L152: `AnimatedVisibility(`

#### `commonMain:core/ui/PosterZoomActionOverlay.kt` (18)

- L167: `val zoom = remember { Animatable(0f) }`
- L168: `val scrim = remember { Animatable(0f) }`
- L169: `val menu = remember { Animatable(0f) }`
- L170: `val shadowFade = remember { Animatable(1f) }`
- L188: `launch { scrim.animateTo(1f, tween(durationMillis = 260, easing = NuvioTokens.Motion.standard)) }`
- L202: `launch { menu.animateTo(0f, tween(durationMillis = 140)) }`
- L205: `scrim.animateTo(0f, tween(durationMillis = 260, easing = NuvioTokens.Motion.standard))`
- L219: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L221: `launch { menu.animateTo(0f, tween(durationMillis = 160)) }`
- L222: `launch { shadowFade.animateTo(0f, tween(durationMillis = 350)) }`
- L288: `.graphicsLayer {`
- L324: `.graphicsLayer {`
- L333: `.graphicsLayer {`
- L352: `modifier = Modifier.graphicsLayer {`
- L369: `.graphicsLayer {`
- L409: `scrim.animateTo(0f, tween(durationMillis = 300, easing = NuvioTokens.Motion.standard))`
- L425: `.graphicsLayer {`
- L466: `modifier = Modifier.graphicsLayer {`

#### `commonMain:core/ui/ProfileMeshBackground.kt` (2)

- L22: `val animatedProfileColor by animateColorAsState(`
- L24: `animationSpec = tween(durationMillis = 520),`

#### `commonMain:core/ui/ScreenActivity.kt` (1)

- L33: `rememberInfiniteTransition(label = label).animateFloat(`

#### `commonMain:core/ui/ShelfComponents.kt` (2)

- L107: `Box(modifier = Modifier.animateItem()) { itemContent(keyedEntry.value) }`
- L115: `Box(modifier = Modifier.animateItem()) { itemContent(entry) }`

#### `commonMain:core/ui/Shimmer.kt` (3)

- L40: `val progress = Animatable(0f)`
- L55: `animationSpec = infiniteRepeatable(tween(2400, easing = LinearEasing)),`
- L124: `return graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }`

#### `commonMain:core/ui/Slider.kt` (1)

- L84: `.graphicsLayer {`

#### `commonMain:core/ui/ThemeAccent.kt` (1)

- L31: `graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }`

#### `commonMain:core/ui/glass/LiquidGlass.kt` (3)

- L99: `val offset = offsetBetween(source, target)`
- L105: `private fun offsetBetween(source: LayoutCoordinates, target: LayoutCoordinates): Offset {`
- L319: `graphicsLayer { alpha = alphaProvider() }`

#### `commonMain:core/ui/jelly/JellyTabs.kt` (5)

- L103: `Modifier.weight(1f).fillMaxHeight().graphicsLayer {`
- L123: `Box(Modifier.size(iconSize).graphicsLayer { translationY = 2.dp.toPx() * labelFraction }) {`
- L186: `modifier = Modifier.graphicsLayer {`
- L204: `modifier = Modifier.graphicsLayer {`
- L216: `.graphicsLayer { translationY = 2.dp.toPx() * labelFraction },`

#### `commonMain:features/auth/AuthScreen.kt` (4)

- L676: `AnimatedContent(`
- L688: `AnimatedContent(`
- L1069: `AnimatedContent(`
- L1089: `AnimatedContent(`

#### `commonMain:features/autosync/AutoSyncSyncedLabel.kt` (3)

- L262: `val angle by rememberInfiniteTransition(label = "autosync_status").animateFloat(`
- L265: `animationSpec = infiniteRepeatable(tween(durationMillis = 1_200, easing = LinearEasing)),`
- L274: `.graphicsLayer { rotationZ = angle },`

#### `commonMain:features/calendar/CalendarMonthCollapse.kt` (1)

- L51: `animationSpec = tween(NuvioTokens.Motion.normalMillis, easing = NuvioTokens.Motion.standard),`

#### `commonMain:features/collection/CollectionEditorScreen.kt` (4)

- L504: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L516: `val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp)`
- L592: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L595: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`

#### `commonMain:features/collection/CollectionManagementScreen.kt` (4)

- L241: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L254: `val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp)`
- L321: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L324: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`

#### `commonMain:features/details/DetailsContentReveal.kt` (3)

- L17: `val opacity = remember { Animatable(0f) }`
- L20: `opacity.animateTo(1f, tween(350, easing = CubicBezierEasing(0.5f, 0f, 0.14f, 1f)))`
- L22: `return graphicsLayer {`

#### `commonMain:features/details/MetaDetailsScreen.kt` (7)

- L1337: `val dominantBackdropColor by animateColorAsState(`
- L1339: `animationSpec = tween(`
- L1698: `.graphicsLayer {`
- L2407: `val headerProgress by animateFloatAsState(`
- L2409: `animationSpec = tween(`
- L3100: `Crossfade(`
- L3102: `animationSpec = tween(durationMillis = 200),`

#### `commonMain:features/details/PersonDetailScreen.kt` (6)

- L250: `haptic.performHapticFeedback(HapticFeedbackType.LongPress)`
- L279: `AnimatedVisibility(`
- L473: `Modifier.sharedElement(`
- L640: `Modifier.sharedElement(`
- L655: `.graphicsLayer {`
- L806: `Modifier.sharedElement(`

#### `commonMain:features/details/TmdbEntityBrowseScreen.kt` (1)

- L119: `Crossfade(`

#### `commonMain:features/details/components/CinematicDetailHeader.kt` (6)

- L373: `val centerControlAlpha by animateFloatAsState(`
- L375: `animationSpec = tween(durationMillis = if (centerControlVisible) 140 else 180),`
- L432: `.graphicsLayer { clip = true },`
- L442: `.graphicsLayer {`
- L471: `.graphicsLayer { alpha = if (trailerReady) 1f else 0f },`
- L535: `.graphicsLayer { alpha = centerControlAlpha }`

#### `commonMain:features/details/components/CommentDetailSheet.kt` (2)

- L77: `.animateContentSize(`
- L78: `animationSpec = spring(`

#### `commonMain:features/details/components/DetailActionButtons.kt` (9)

- L117: `val menuProgress by animateFloatAsState(`
- L119: `animationSpec = tween(durationMillis = 240, easing = FastOutSlowInEasing),`
- L193: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L206: `.graphicsLayer {`
- L220: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L225: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L274: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L284: `.graphicsLayer {`
- L657: `.graphicsLayer {`

#### `commonMain:features/details/components/DetailCastSection.kt` (1)

- L130: `Modifier.sharedElement(`

#### `commonMain:features/details/components/DetailEpisodeNavigator.kt` (1)

- L734: `.graphicsLayer {`

#### `commonMain:features/details/components/DetailFloatingHeader.kt` (2)

- L113: `.graphicsLayer {`
- L149: `.graphicsLayer { alpha = progress },`

#### `commonMain:features/details/components/DetailHero.kt` (11)

- L93: `val trailerAlpha by animateFloatAsState(`
- L95: `animationSpec = tween(durationMillis = 300),`
- L122: `.graphicsLayer {`
- L146: `.graphicsLayer {`
- L183: `.graphicsLayer {`
- L206: `AnimatedContent(`
- L215: `.graphicsLayer {`
- L219: `(fadeIn(animationSpec = tween(120)) + scaleIn(`
- L221: `animationSpec = tween(160),`
- L222: `)) togetherWith (fadeOut(animationSpec = tween(90)) + scaleOut(`
- L224: `animationSpec = tween(100),`

#### `commonMain:features/details/components/DetailMetaInfo.kt` (3)

- L93: `.animateContentSize(),`
- L199: `AnimatedVisibility(`
- L580: `AnimatedVisibility(`

#### `commonMain:features/details/components/DetailSeriesContent.kt` (6)

- L229: `AnimatedContent(`
- L235: `(fadeIn(tween(220)) + slideInHorizontally(tween(220)) { dir * it / 5 })`
- L237: `fadeOut(tween(170)) + slideOutHorizontally(tween(170)) { -dir * it / 5 },`
- L544: `modifier = Modifier.animateContentSize(animationSpec = tween(280)),`
- L574: `Crossfade(`
- L576: `animationSpec = tween(280),`

#### `commonMain:features/details/components/EpisodeDownloadFlowSheet.kt` (31)

- L386: `AnimatedVisibility(`
- L388: `enter = fadeIn(animationSpec = tween(SHEET_ANIMATION_MS)),`
- L389: `exit = fadeOut(animationSpec = tween(SHEET_ANIMATION_MS / 2)),`
- L398: `AnimatedVisibility(`
- L401: `animationSpec = tween(SHEET_ANIMATION_MS),`
- L403: `) + fadeIn(animationSpec = tween(SHEET_ANIMATION_MS)),`
- L405: `animationSpec = tween(SHEET_ANIMATION_MS),`
- L407: `) + fadeOut(animationSpec = tween(SHEET_ANIMATION_MS / 2)),`
- L442: `AnimatedContent(`
- L444: `transitionSpec = { fadeIn(tween(180)) togetherWith fadeOut(tween(120)) },`
- L1187: `val containerColor by animateColorAsState(`
- L1189: `animationSpec = tween(180),`
- L1251: `val color by animateColorAsState(`
- L1279: `val scale by animateFloatAsState(`
- L1281: `animationSpec = spring(`
- L1295: `val transition = rememberInfiniteTransition(label = "still_searching")`
- L1296: `val alpha by transition.animateFloat(`
- L1299: `animationSpec = infiniteRepeatable(`
- L1300: `animation = tween(durationMillis = 700),`
- L1309: `.graphicsLayer { this.alpha = alpha },`
- L1343: `modifier = modifier.graphicsLayer {`
- L1378: `.graphicsLayer {`
- L1412: `.graphicsLayer {`
- L1561: `val trackColor by animateColorAsState(`
- L1567: `animationSpec = tween(180),`
- L1599: `val containerColor by animateColorAsState(`
- L1605: `animationSpec = tween(180),`
- L1608: `val contentColor by animateColorAsState(`
- L1614: `animationSpec = tween(180),`
- L1682: `val backgroundColor by animateColorAsState(`
- L1689: `animationSpec = tween(300),`

#### `commonMain:features/details/components/ExpandableDescription.kt` (1)

- L50: `.animateContentSize()`

#### `commonMain:features/details/components/TabletDetailHero.kt` (11)

- L115: `Modifier.graphicsLayer { alpha = 1f - scrollProgress() }`
- L131: `.graphicsLayer { alpha = scrollProgress() * if (cinematic) 0.36f else 0.86f }`
- L155: `val trailerAlpha by animateFloatAsState(`
- L157: `animationSpec = tween(durationMillis = NuvioTokens.Motion.sheetEnterMillis),`
- L160: `val gradientIntensity by animateFloatAsState(`
- L162: `animationSpec = tween(durationMillis = NuvioTokens.Motion.sheetEnterMillis),`
- L215: `modifier = artworkModifier.graphicsLayer {`
- L293: `val trailerAlpha by animateFloatAsState(`
- L295: `animationSpec = tween(durationMillis = NuvioTokens.Motion.sheetEnterMillis),`
- L349: `AnimatedVisibility(`
- L427: `.graphicsLayer { alpha = trailerAlpha },`

#### `commonMain:features/details/components/mew/MewAiAssistantFab.kt` (6)

- L81: `AnimatedVisibility(`
- L83: `enter = fadeIn(tween(220)) + scaleIn(tween(220), initialScale = 0.85f),`
- L84: `exit = fadeOut(tween(160)) + scaleOut(tween(160), targetScale = 0.85f),`
- L114: `AnimatedVisibility(`
- L116: `enter = fadeIn(tween(180)) + expandHorizontally(tween(220)),`
- L117: `exit = fadeOut(tween(120)) + shrinkHorizontally(tween(200)),`

#### `commonMain:features/downloads/DownloadComponents.kt` (2)

- L49: `val animated by animateFloatAsState(`
- L51: `animationSpec = tween(durationMillis = PROGRESS_ANIMATION_MS),`

#### `commonMain:features/downloads/DownloadRows.kt` (1)

- L70: `val progress by animateFloatAsState(targetValue = item.progressFraction, label = "downloadProgress")`

#### `commonMain:features/home/HomeScreen.kt` (5)

- L1270: `Crossfade(`
- L1273: `animationSpec = tween(320),`
- L1608: `AnimatedVisibility(`
- L1611: `enter = fadeIn(tween(180)) + slideInVertically(tween(180)) { it / 2 },`
- L1612: `exit = fadeOut(tween(140)) + slideOutVertically(tween(140)) { it / 2 },`

#### `commonMain:features/home/components/HomeHeroSection.kt` (8)

- L451: `.graphicsLayer { alpha = 0.01f },`
- L476: `.graphicsLayer {`
- L511: `val trailerReadyAlpha by animateFloatAsState(`
- L513: `animationSpec = tween(durationMillis = 300),`
- L526: `.graphicsLayer {`
- L628: `modifier = Modifier.graphicsLayer {`
- L728: `.graphicsLayer {`
- L837: `.animateContentSize(),`

#### `commonMain:features/home/components/HomeSkeletonLoading.kt` (2)

- L56: `animationSpec = infiniteRepeatable(`
- L57: `animation = tween(durationMillis = 1200, easing = LinearEasing),`

#### `commonMain:features/home/components/mew/MewHomeHeroSection.kt` (17)

- L426: `val cinematicMotion = rememberInfiniteTransition(label = "heroCinematicMotion")`
- L427: `cinematicMotion.animateFloat(`
- L430: `animationSpec = infiniteRepeatable(`
- L431: `animation = tween(durationMillis = 8200, easing = LinearEasing),`
- L455: `.graphicsLayer { alpha = 0.01f },`
- L536: `.graphicsLayer {`
- L610: `modifier = Modifier.graphicsLayer {`
- L943: `val trailerAlpha by animateFloatAsState(`
- L945: `animationSpec = tween(durationMillis = 420),`
- L1032: `.graphicsLayer {`
- L1057: `.graphicsLayer {`
- L1159: `.graphicsLayer {`
- L2001: `val motionPreviewAlpha by animateFloatAsState(`
- L2003: `animationSpec = tween(durationMillis = 650, easing = LinearEasing),`
- L2049: `.graphicsLayer {`
- L2238: `.graphicsLayer { this.alpha = alpha.coerceIn(0f, 1f) },`
- L2246: `.graphicsLayer {`

#### `commonMain:features/library/LibraryDownloadsButton.kt` (2)

- L63: `animationSpec = infiniteRepeatable(tween(durationMillis = 1600, easing = LinearEasing)),`
- L68: `.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }`

#### `commonMain:features/library/LibrarySavedContent.kt` (4)

- L304: `Modifier.animateItem(`
- L305: `fadeInSpec = tween(durationMillis = 160),`
- L306: `placementSpec = tween(durationMillis = 180),`
- L307: `fadeOutSpec = tween(durationMillis = 90),`

#### `commonMain:features/library/LibraryScreen.kt` (7)

- L578: `Crossfade(`
- L580: `animationSpec = tween(durationMillis = 140),`
- L1105: `AnimatedVisibility(`
- L1788: `animationSpec = infiniteRepeatable(`
- L1789: `animation = tween(durationMillis = 1200, easing = LinearEasing),`
- L1933: `AnimatedContent(`
- L1997: `AnimatedContent(`

#### `commonMain:features/livetv/LiveTvScreen.kt` (5)

- L436: `val refreshSpin = remember { Animatable(0f) }`
- L442: `animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),`
- L570: `modifier = Modifier.graphicsLayer { rotationZ = refreshRotation() },`
- L654: `AnimatedVisibility(visible = isSearchVisible) {`
- L1104: `AnimatedVisibility(visible = searchVisible) {`

#### `commonMain:features/mdblist/MdbListEpisodeMappingService.kt` (2)

- L157: `return MdbListEpisodeMapping.between(addon, tmdbEpisodes)`
- L188: `fun between(addonEpisodes: List<EpisodeMappingEntry>, tmdbEpisodes: List<EpisodeMappingEntry>): MdbListEpisodeMapping {`

#### `commonMain:features/p2p/P2pPlayerOverlays.kt` (1)

- L38: `AnimatedVisibility(`

#### `commonMain:features/party/PartyChatContent.kt` (11)

- L199: `modifier = Modifier.animateItem(),`
- L290: `val alpha by animateFloatAsState(if (message.status == PartyChatStatus.Sent) 1f else 0.55f)`
- L302: `.graphicsLayer { this.alpha = alpha }`
- L319: `AnimatedVisibility(`
- L362: `haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)`
- L425: `val background by animateColorAsState(if (enabled) tokens.colors.accent else tokens.colors.surfaceCard)`
- L426: `val tint by animateColorAsState(if (enabled) tokens.colors.onAccent else tokens.colors.textMuted)`
- L500: `val offset by animateDpAsState(`
- L502: `animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),`
- L537: `val color by animateColorAsState(if (selected) tokens.colors.textPrimary else tokens.colors.textSecondary)`
- L569: `AnimatedVisibility(`

#### `commonMain:features/party/PartyCode.kt` (9)

- L131: `val lineColor by animateColorAsState(`
- L137: `animationSpec = tween(180),`
- L139: `val lineHeight by animateDpAsState(if (active) 3.dp else 2.dp, tween(180))`
- L150: `AnimatedContent(`
- L153: `(fadeIn(tween(120)) + scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), initialScale = 0.5f)) ...`
- L154: `fadeOut(tween(90))`
- L182: `val transition = rememberInfiniteTransition()`
- L183: `val alpha by transition.animateFloat(`
- L186: `animationSpec = infiniteRepeatable(tween(520), RepeatMode.Reverse),`

#### `commonMain:features/party/PartyDetails.kt` (17)

- L117: `haptic.performHapticFeedback(HapticFeedbackType.Confirm)`
- L162: `AnimatedContent(`
- L164: `transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },`
- L187: `AnimatedContent(`
- L190: `(scaleIn(spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessMedium), initialScale = 0.4f) + fadeIn()) togetherWith`
- L234: `AnimatedVisibility(`
- L236: `enter = fadeIn(tween(240)) + expandVertically(tween(280)),`
- L313: `AnimatedContent(`
- L316: `(fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 }) togetherWith`
- L317: `(fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 2 })`
- L365: `val color by animateColorAsState(`
- L367: `animationSpec = tween(300),`
- L382: `val transition = rememberInfiniteTransition()`
- L383: `val alpha by transition.animateFloat(`
- L386: `animationSpec = infiniteRepeatable(tween(700), RepeatMode.Reverse),`
- L436: `haptic.performHapticFeedback(if (value) HapticFeedbackType.ToggleOn else HapticFeedbackType.ToggleOff)`
- L523: `haptic.performHapticFeedback(HapticFeedbackType.LongPress)`

#### `commonMain:features/party/PartyPanel.kt` (7)

- L111: `if (partyId != null && lastPartyId == null && visible) haptic.performHapticFeedback(HapticFeedbackType.Confirm)`
- L134: `AnimatedVisibility(`
- L157: `AnimatedContent(`
- L160: `transitionSpec = { fadeIn(tween(200, delayMillis = 90)) togetherWith fadeOut(tween(90)) },`
- L270: `AnimatedVisibility(`
- L303: `AnimatedVisibility(`
- L310: `AnimatedVisibility(`

#### `commonMain:features/party/PartyScreen.kt` (21)

- L102: `AnimatedContent(`
- L104: `transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },`
- L140: `AnimatedContent(`
- L142: `transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(150)) },`
- L161: `AnimatedContent(`
- L164: `(fadeIn(tween(260, delayMillis = 60)) + scaleIn(tween(320), initialScale = 0.96f)) togetherWith fadeOut(tween(140))`
- L206: `AnimatedContent(`
- L208: `transitionSpec = { fadeIn(tween(200, delayMillis = 90)) togetherWith fadeOut(tween(90)) },`
- L272: `val shake = remember { Animatable(0f) }`
- L289: `haptic.performHapticFeedback(HapticFeedbackType.Reject)`
- L293: `animationSpec = keyframes {`
- L311: `haptic.performHapticFeedback(HapticFeedbackType.Confirm)`
- L373: `AnimatedContent(`
- L377: `(fadeIn(tween(240, delayMillis = 60)) + slideInVertically(tween(300)) { it / 10 }) togetherWith fadeOut(tween(140))`
- L413: `if (value.length > code.length) haptic.performHapticFeedback(HapticFeedbackType.SegmentTick)`
- L426: `.graphicsLayer { translationX = shake.value.dp.toPx() },`
- L428: `AnimatedContent(`
- L431: `(fadeIn(tween(180)) + slideInVertically(tween(220)) { -it / 2 }) togetherWith fadeOut(tween(120))`
- L455: `AnimatedVisibility(`
- L457: `enter = fadeIn(tween(180)),`
- L458: `exit = fadeOut(tween(120)),`

#### `commonMain:features/party/PartyUi.kt` (7)

- L159: `val transition = rememberInfiniteTransition()`
- L160: `val pulse by transition.animateFloat(`
- L163: `animationSpec = infiniteRepeatable(tween(1100), RepeatMode.Restart),`
- L168: `.graphicsLayer {`
- L248: `val scale = remember { Animatable(if (animateIn) 0f else 1f) }`
- L252: `scale.animateTo(1f, spring(Spring.DampingRatioMediumBouncy, Spring.StiffnessLow))`
- L259: `.graphicsLayer {`

#### `commonMain:features/player/FoldControls.kt` (3)

- L149: `val contentAlpha by animateFloatAsState(`
- L151: `animationSpec = tween(durationMillis = if (dimmed) 700 else 150),`
- L202: `.graphicsLayer { alpha = contentAlpha }`

#### `commonMain:features/player/MiniPlayer.kt` (3)

- L243: `val offsetX = remember { Animatable(maxX) }`
- L244: `val offsetY = remember { Animatable(maxY) }`
- L258: `offsetX.animateTo(if (dockedToEnd) maxX else minX, tween(durationMillis = 220))`

#### `commonMain:features/player/OpeningOverlay.kt` (13)

- L74: `val contentAlpha by animateFloatAsState(`
- L76: `animationSpec = tween(durationMillis = 700, delayMillis = 400, easing = LinearEasing),`
- L79: `val pulse = rememberInfiniteTransition(label = "openingOverlayContentPulse")`
- L80: `val contentScale by pulse.animateFloat(`
- L83: `animationSpec = infiniteRepeatable(`
- L84: `animation = tween(durationMillis = 2000, easing = LinearEasing),`
- L139: `val animatedProgress by animateFloatAsState(`
- L141: `animationSpec = tween(`
- L165: `.graphicsLayer {`
- L202: `.graphicsLayer {`
- L217: `Crossfade(`
- L219: `animationSpec = tween(260),`
- L240: `AnimatedVisibility(visible = networkSpeed != null, enter = fadeIn(), exit = fadeOut()) {`

#### `commonMain:features/player/ParentalGuideOverlay.kt` (9)

- L54: `val containerAlpha = remember { Animatable(0f) }`
- L55: `val lineHeightFraction = remember { Animatable(0f) }`
- L56: `val itemAlphas = remember(count) { List(count) { Animatable(0f) } }`
- L63: `containerAlpha.animateTo(1f, tween(300))`
- L64: `lineHeightFraction.animateTo(1f, tween(400, easing = FastOutSlowInEasing))`
- L68: `itemAlphas[i].animateTo(1f, tween(200))`
- L75: `itemAlphas[i].animateTo(0f, tween(150))`
- L79: `lineHeightFraction.animateTo(0f, tween(300, easing = FastOutSlowInEasing))`
- L82: `containerAlpha.animateTo(0f, tween(200))`

#### `commonMain:features/player/PlaybackInfoModal.kt` (6)

- L72: `AnimatedVisibility(`
- L74: `enter = fadeIn(tween(200)),`
- L75: `exit = fadeOut(tween(200)),`
- L88: `AnimatedVisibility(`
- L90: `enter = slideInVertically(tween(300)) { it / 3 } + fadeIn(tween(300)),`
- L91: `exit = slideOutVertically(tween(250)) { it / 3 } + fadeOut(tween(250)),`

#### `commonMain:features/player/PlayerChaptersPanel.kt` (6)

- L81: `AnimatedVisibility(`
- L83: `enter = fadeIn(tween(200)),`
- L84: `exit = fadeOut(tween(160)),`
- L101: `AnimatedVisibility(`
- L103: `enter = slideInHorizontally(tween(250)) { it },`
- L104: `exit = slideOutHorizontally(tween(200)) { it },`

#### `commonMain:features/player/PlayerControls.kt` (8)

- L387: `val scrubFadeAlpha by animateFloatAsState(`
- L389: `animationSpec = tween(150),`
- L417: `.graphicsLayer { alpha = scrubFadeAlpha },`
- L468: `Box(Modifier.graphicsLayer { alpha = scrubFadeAlpha }) {`
- L600: `val metadataAlpha by animateFloatAsState(`
- L602: `animationSpec = tween(durationMillis = if (!showParentalGuide && showActions) 260 else 160),`
- L615: `modifier = Modifier.graphicsLayer { alpha = metadataAlpha },`
- L967: `.graphicsLayer { if (forward) scaleX = -1f },`

#### `commonMain:features/player/PlayerDiscTitlesPanel.kt` (6)

- L75: `AnimatedVisibility(`
- L77: `enter = fadeIn(tween(200)),`
- L78: `exit = fadeOut(tween(160)),`
- L95: `AnimatedVisibility(`
- L97: `enter = slideInHorizontally(tween(250)) { it },`
- L98: `exit = slideOutHorizontally(tween(200)) { it },`

#### `commonMain:features/player/PlayerGestureOverlay.kt` (2)

- L68: `AnimatedVisibility(`
- L114: `val animatedLevel by animateFloatAsState(level, tween(80), label = "playerGestureLevel")`

#### `commonMain:features/player/PlayerLiveChannelsPanel.kt` (6)

- L169: `AnimatedVisibility(`
- L171: `enter = fadeIn(tween(200)),`
- L172: `exit = fadeOut(tween(200)),`
- L185: `AnimatedVisibility(`
- L187: `enter = slideInVertically(tween(300)) { it / 3 } + fadeIn(tween(300)),`
- L188: `exit = slideOutVertically(tween(250)) { it / 3 } + fadeOut(tween(250)),`

#### `commonMain:features/player/PlayerOverlayScaffold.kt` (3)

- L33: `AnimatedVisibility(`
- L35: `enter = fadeIn(tween(250)),`
- L36: `exit = fadeOut(tween(200)),`

#### `commonMain:features/player/PlayerPlaybackOverlays.kt` (2)

- L97: `AnimatedVisibility(`
- L114: `AnimatedVisibility(`

#### `commonMain:features/player/PlayerQualityPanel.kt` (8)

- L56: `AnimatedVisibility(`
- L58: `enter = fadeIn(tween(NuvioTokens.Motion.normalMillis)),`
- L59: `exit = fadeOut(tween(NuvioTokens.Motion.normalMillis)),`
- L72: `AnimatedVisibility(`
- L74: `enter = slideInVertically(tween(NuvioTokens.Motion.sheetEnterMillis)) { it / 3 } +`
- L75: `fadeIn(tween(NuvioTokens.Motion.sheetEnterMillis)),`
- L76: `exit = slideOutVertically(tween(NuvioTokens.Motion.sheetExitMillis)) { it / 3 } +`
- L77: `fadeOut(tween(NuvioTokens.Motion.sheetExitMillis)),`

#### `commonMain:features/player/PlayerScreenContent.kt` (2)

- L124: `val animatedPartyPanelInset by animateDpAsState(`
- L126: `animationSpec = tween(if (runtime.showPartyPanel) 250 else 200),`

#### `commonMain:features/player/PlayerScreenRuntimeGestureActions.kt` (1)

- L398: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`

#### `commonMain:features/player/PlayerScreenRuntimeParty.kt` (5)

- L616: `AnimatedVisibility(`
- L626: `.animateContentSize()`
- L637: `AnimatedContent(`
- L640: `(fadeIn(tween(200)) + slideInVertically(tween(240)) { it / 2 }) togetherWith`
- L641: `(fadeOut(tween(120)) + slideOutVertically(tween(160)) { -it / 2 })`

#### `commonMain:features/player/PlayerScreenRuntimeUi.kt` (7)

- L439: `AnimatedVisibility(`
- L441: `enter = fadeIn(animationSpec = tween(durationMillis = 220)),`
- L442: `exit = fadeOut(animationSpec = tween(durationMillis = 180)),`
- L630: `AnimatedVisibility(`
- L642: `val scrubDim by androidx.compose.animation.core.animateFloatAsState(`
- L644: `animationSpec = androidx.compose.animation.core.tween(180),`
- L948: `AnimatedVisibility(`

#### `commonMain:features/player/PlayerSidePanel.kt` (6)

- L85: `AnimatedVisibility(`
- L87: `enter = fadeIn(tween(200)),`
- L88: `exit = fadeOut(tween(160)),`
- L115: `enter = slideInHorizontally(tween(250)) { it * slideDirection },`
- L116: `exit = slideOutHorizontally(tween(200)) { it * slideDirection },`
- L239: `iconModifier = Modifier.graphicsLayer { rotationZ = rotation.value },`

#### `commonMain:features/player/PlayerTimeline.kt` (2)

- L155: `val trackThickness by animateDpAsState(`
- L157: `animationSpec = tween(durationMillis = if (isInteracting) 140 else 180),`

#### `commonMain:features/player/PlayerTitleArtwork.kt` (1)

- L85: `modifier = modifier.fillMaxWidth().animateContentSize(),`

#### `commonMain:features/player/StyledSubtitle.kt` (2)

- L57: `val animatedControlsLiftState = androidx.compose.animation.core.animateDpAsState(`
- L59: `animationSpec = androidx.compose.animation.core.tween(durationMillis = 200),`

#### `commonMain:features/player/SubtitleModal.kt` (1)

- L294: `AnimatedVisibility(`

#### `commonMain:features/player/SubtitleSyncByEarCard.kt` (1)

- L65: `AnimatedVisibility(`

#### `commonMain:features/player/seekpreview/SeekPreviewLanding.kt` (3)

- L71: `AnimatedVisibility(`
- L73: `enter = fadeIn(tween(120)),`
- L74: `exit = fadeOut(tween(220)),`

#### `commonMain:features/player/seekpreview/SeekPreviewOverlay.kt` (9)

- L81: `if (visible) haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.TextHandleMove)`
- L86: `haptics.performHapticFeedback(androidx.compose.ui.hapticfeedback.HapticFeedbackType.LongPress)`
- L107: `AnimatedVisibility(`
- L110: `enter = fadeIn(tween(120)) + scaleIn(`
- L113: `animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.78f, stiffness = 600f),`
- L115: `exit = fadeOut(tween(160)) + scaleOut(`
- L118: `animationSpec = tween(160),`
- L267: `androidx.compose.animation.Crossfade(`
- L269: `animationSpec = tween(80),`

#### `commonMain:features/player/skip/MovieRecommendationCard.kt` (5)

- L88: `AnimatedVisibility(`
- L90: `enter = slideInHorizontally(animationSpec = tween(260), initialOffsetX = { it / 2 }) +`
- L91: `fadeIn(animationSpec = tween(220)),`
- L92: `exit = slideOutHorizontally(animationSpec = tween(200), targetOffsetX = { it / 2 }) +`
- L93: `fadeOut(animationSpec = tween(160)),`

#### `commonMain:features/player/skip/NextEpisodeCard.kt` (8)

- L92: `val animatedOffsetX by animateFloatAsState(`
- L94: `animationSpec = if (dragging) snap() else tween(160),`
- L107: `AnimatedVisibility(`
- L109: `enter = slideInHorizontally(animationSpec = tween(260), initialOffsetX = { it / 2 }) +`
- L110: `fadeIn(animationSpec = tween(220)),`
- L111: `exit = slideOutHorizontally(animationSpec = tween(200), targetOffsetX = { it / 2 }) +`
- L112: `fadeOut(animationSpec = tween(160)),`
- L119: `.graphicsLayer { translationX = animatedOffsetX }`

#### `commonMain:features/player/skip/SkipIntroButton.kt` (12)

- L89: `val progress = remember { Animatable(0f) }`
- L116: `animationSpec = tween(`
- L130: `val animatedOffsetX by animateFloatAsState(`
- L132: `animationSpec = if (dragging) snap() else tween(160),`
- L139: `val containerColor by animateColorAsState(`
- L143: `val contentColor by animateColorAsState(`
- L155: `AnimatedVisibility(`
- L157: `enter = scaleIn(tween(300), initialScale = 0.8f),`
- L158: `exit = scaleOut(tween(200), targetScale = 0.8f),`
- L161: `val contentAlpha by transition.animateFloat(`
- L162: `transitionSpec = { tween(if (targetState == EnterExitState.Visible) 300 else 200) },`
- L169: `.graphicsLayer {`

#### `commonMain:features/profiles/PinEntryDialog.kt` (7)

- L99: `AnimatedVisibility(`
- L120: `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L128: `haptic.performHapticFeedback(HapticFeedbackType.LongPress)`
- L148: `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L177: `val dotScale = remember { Animatable(1f) }`
- L183: `spring(`
- L192: `.graphicsLayer {`

#### `commonMain:features/profiles/ProfileBackgroundBackdrop.kt` (2)

- L72: `Crossfade(`
- L74: `animationSpec = tween(NuvioTokens.Motion.slowMillis),`

#### `commonMain:features/profiles/ProfilePinEntry.kt` (6)

- L78: `val dotScale = remember { Animatable(1f) }`
- L84: `spring(`
- L99: `.graphicsLayer {`
- L113: `AnimatedVisibility(`
- L133: `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L139: `haptic.performHapticFeedback(HapticFeedbackType.LongPress)`

#### `commonMain:features/profiles/ProfilePopupContent.kt` (6)

- L122: `AnimatedContent(`
- L125: `(fadeIn(tween(180, delayMillis = 20, easing = LinearOutSlowInEasing)) togetherWith`
- L126: `fadeOut(tween(120, easing = FastOutSlowInEasing)))`
- L128: `tween(220, easing = FastOutSlowInEasing)`
- L209: `val scale by animateFloatAsState(if (isHovered) 1.04f else 1f, tween(90), label = "profile_hover")`
- L211: `modifier.graphicsLayer { scaleX = scale; scaleY = scale }`

#### `commonMain:features/profiles/ProfileSelectionScreen.kt` (28)

- L98: `val titleAlpha = remember { Animatable(0f) }`
- L99: `val titleOffset = remember { Animatable(20f) }`
- L100: `val manageAlpha = remember { Animatable(0f) }`
- L105: `val contentFadeAlpha = remember { Animatable(1f) }`
- L175: `launch { titleAlpha.animateTo(1f, tween(600, easing = FastOutSlowInEasing)) }`
- L176: `launch { titleOffset.animateTo(0f, tween(600, easing = FastOutSlowInEasing)) }`
- L178: `manageAlpha.animateTo(1f, tween(500))`
- L182: `contentFadeAlpha.animateTo(if (contentVisible) 1f else 0f, tween(180))`
- L223: `.graphicsLayer {`
- L230: `modifier = Modifier.graphicsLayer {`
- L242: `.graphicsLayer { alpha = contentFadeAlpha.value },`
- L253: `modifier = Modifier.graphicsLayer {`
- L346: `.graphicsLayer { alpha = manageAlpha.value }`
- L382: `.graphicsLayer { alpha = manageAlpha.value }`
- L441: `val animAlpha = remember { Animatable(0f) }`
- L442: `val animScale = remember { Animatable(0.85f) }`
- L443: `val animOffset = remember { Animatable(30f) }`
- L447: `launch { animAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }`
- L448: `launch { animScale.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }`
- L449: `launch { animOffset.animateTo(0f, tween(500, easing = FastOutSlowInEasing)) }`
- L464: `.graphicsLayer {`
- L613: `val animAlpha = remember { Animatable(0f) }`
- L614: `val animScale = remember { Animatable(0.85f) }`
- L615: `val animOffset = remember { Animatable(30f) }`
- L619: `launch { animAlpha.animateTo(1f, tween(450, easing = FastOutSlowInEasing)) }`
- L620: `launch { animScale.animateTo(1f, tween(500, easing = FastOutSlowInEasing)) }`
- L621: `launch { animOffset.animateTo(0f, tween(500, easing = FastOutSlowInEasing)) }`
- L632: `.graphicsLayer {`

#### `commonMain:features/profiles/ProfileSwitcherTab.kt` (36)

- L128: `haptic.performHapticFeedback(HapticFeedbackType.LongPress)`
- L135: `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L220: `val popupAlpha = remember { Animatable(0f) }`
- L221: `val popupScale = remember { Animatable(0.96f) }`
- L226: `launch { popupAlpha.animateTo(1f, tween(180, easing = FastOutSlowInEasing)) }`
- L230: `tween(180, easing = FastOutSlowInEasing),`
- L236: `launch { popupAlpha.animateTo(0f, tween(140, easing = FastOutSlowInEasing)) }`
- L238: `popupScale.animateTo(0.96f, tween(160, easing = FastOutSlowInEasing))`
- L324: `modifier = Modifier.graphicsLayer {`
- L386: `haptic.performHapticFeedback(HapticFeedbackType.LongPress)`
- L459: `val popupAlpha = remember { Animatable(0f) }`
- L460: `val popupScale = remember { Animatable(0.5f) }`
- L461: `val popupTranslateY = remember { Animatable(40f) }`
- L466: `launch { popupAlpha.animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }`
- L470: `spring(`
- L479: `spring(`
- L486: `launch { popupAlpha.animateTo(0f, tween(180, easing = FastOutSlowInEasing)) }`
- L487: `launch { popupScale.animateTo(0.85f, tween(200, easing = FastOutSlowInEasing)) }`
- L489: `popupTranslateY.animateTo(30f, tween(200, easing = FastOutSlowInEasing))`
- L514: `.graphicsLayer {`
- L560: `AnimatedVisibility(`
- L563: `animationSpec = spring(`
- L567: `) + fadeIn(tween(200)),`
- L568: `exit = shrinkVertically(tween(150)) + fadeOut(tween(100)),`
- L601: `val itemAlpha = remember { Animatable(0f) }`
- L602: `val itemScale = remember { Animatable(0.4f) }`
- L606: `launch { itemAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }`
- L610: `spring(`
- L621: `.graphicsLayer {`
- L684: `val itemAlpha = remember { Animatable(0f) }`
- L685: `val itemScale = remember { Animatable(0.4f) }`
- L688: `launch { itemAlpha.animateTo(1f, tween(200, easing = FastOutSlowInEasing)) }`
- L692: `spring(`
- L700: `val pressScale by animateFloatAsState(`
- L702: `animationSpec = spring(`
- L715: `.graphicsLayer {`

#### `commonMain:features/ratings/UserRatingSheet.kt` (7)

- L248: `AnimatedContent(`
- L251: `(fadeIn(tween(NuvioTokens.Motion.fastMillis)) +`
- L252: `scaleIn(initialScale = 0.86f, animationSpec = tween(NuvioTokens.Motion.fastMillis))) togetherWith`
- L253: `(fadeOut(tween(120)) + scaleOut(targetScale = 0.92f, animationSpec = tween(120)))`
- L370: `val scale by animateFloatAsState(`
- L372: `animationSpec = spring(dampingRatio = 0.52f, stiffness = 520f),`
- L379: `.graphicsLayer {`

#### `commonMain:features/ratings/UserRatingStars.kt` (20)

- L103: `val pressScale by animateFloatAsState(`
- L105: `animationSpec = spring(dampingRatio = 0.72f, stiffness = 700f),`
- L117: `.graphicsLayer {`
- L179: `haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L258: `val fillAnim = remember { Animatable(fill) }`
- L259: `val scale = remember { Animatable(if (enterStagger) 0.52f else 1f) }`
- L260: `val rotation = remember { Animatable(0f) }`
- L261: `val enter = remember { Animatable(if (enterStagger) 0f else 1f) }`
- L262: `val burst = remember { Animatable(0f) }`
- L263: `val twinkle = remember { Animatable(0f) }`
- L273: `spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),`
- L277: `scale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = 380f))`
- L285: `scale.animateTo(1.18f, spring(dampingRatio = 0.48f, stiffness = 520f))`
- L286: `scale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = 380f))`
- L301: `tween(`
- L310: `scale.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 560f))`
- L314: `rotation.animateTo(0f, spring(dampingRatio = 0.48f, stiffness = 420f))`
- L318: `burst.animateTo(1f, tween(durationMillis = 540, easing = NuvioTokens.Motion.standard))`
- L330: `twinkle.animateTo(1f, tween(durationMillis = 2600, easing = LinearEasing))`
- L344: `.graphicsLayer {`

#### `commonMain:features/search/SearchScreen.kt` (1)

- L291: `AnimatedVisibility(`

#### `commonMain:features/settings/AppearanceThemePicker.kt` (2)

- L69: `val chevronRotation by animateFloatAsState(if (expanded) 90f else 0f, label = "themeChevron")`
- L70: `Column(modifier = Modifier.fillMaxWidth().animateContentSize()) {`

#### `commonMain:features/settings/HomescreenSettingsPage.kt` (5)

- L292: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L339: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L498: `AnimatedVisibility(visible = expanded) {`
- L594: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L610: `val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp)`

#### `commonMain:features/settings/MemberBrandWordmark.kt` (8)

- L111: `AnimatedVisibility(`
- L113: `enter = fadeIn(tween(360)) +`
- L114: `expandHorizontally(tween(420), expandFrom = Alignment.Start) +`
- L115: `scaleIn(tween(420), initialScale = 0.94f),`
- L161: `val gradientTransition = rememberInfiniteTransition(label = "memberBadgeGradient")`
- L162: `val progress by gradientTransition.animateFloat(`
- L165: `animationSpec = infiniteRepeatable(`
- L166: `animation = tween(`

#### `commonMain:features/settings/MetaScreenSettingsPage.kt` (5)

- L298: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L316: `val elevation by animateDpAsState(if (isDragging) 4.dp else 0.dp)`
- L426: `hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)`
- L429: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L444: `AnimatedVisibility(`

#### `commonMain:features/settings/NavigationBarSettingsSheet.kt` (8)

- L166: `AnimatedVisibility(selectedStyle != NavBarStyle.CLASSIC) {`
- L195: `AnimatedVisibility(selectedStyle != NavBarStyle.CLASSIC) {`
- L212: `AnimatedVisibility(`
- L248: `AnimatedVisibility(visible = defaultIconColorExpanded) {`
- L260: `AnimatedVisibility(floatingNavigationGlowSupported && selectedStyle != NavBarStyle.CLASSIC) {`
- L274: `AnimatedVisibility(isLiquidGlassSupported() && selectedStyle != NavBarStyle.CLASSIC) {`
- L354: `AnimatedVisibility(style.usesBackdrop) {`
- L402: `AnimatedVisibility(style.selectionLens) {`

#### `commonMain:features/settings/PlaybackStreamSettings.kt` (1)

- L228: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`

#### `commonMain:features/settings/PlaybackUpNextSettings.kt` (2)

- L186: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L235: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`

#### `commonMain:features/settings/PosterCustomizationSettingsPage.kt` (6)

- L851: `val animatedWidth = animateDpAsState(`
- L853: `animationSpec = tween(durationMillis = 280),`
- L856: `val animatedHeight = animateDpAsState(`
- L858: `animationSpec = tween(durationMillis = 280),`
- L861: `val animatedCornerRadius = animateDpAsState(`
- L863: `animationSpec = tween(durationMillis = 220),`

#### `commonMain:features/settings/ProfileInsightsSettingsPage.kt` (2)

- L926: `.graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }`
- L1508: `modifier = modifier.animateContentSize(),`

#### `commonMain:features/settings/SettingsComponents.kt` (1)

- L695: `AnimatedVisibility(visible = expanded) {`

#### `commonMain:features/settings/SettingsScreen.kt` (2)

- L668: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`
- L1175: `hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)`

#### `commonMain:features/settings/SettingsSearch.kt` (4)

- L1322: `AnimatedVisibility(`
- L1325: `animationSpec = tween(durationMillis = NuvioTokens.Motion.normalMillis),`
- L1328: `animationSpec = tween(durationMillis = NuvioTokens.Motion.fastMillis),`
- L1330: `animationSpec = tween(durationMillis = NuvioTokens.Motion.normalMillis),`

#### `commonMain:features/settings/TrackingProviderCards.kt` (7)

- L444: `val chevronRotation by animateFloatAsState(`
- L446: `animationSpec = tween(tokens.motion.normalMillis, easing = tokens.motion.standard),`
- L529: `AnimatedVisibility(`
- L532: `animationSpec = tween(tokens.motion.normalMillis, easing = tokens.motion.standard),`
- L534: `) + fadeIn(tween(tokens.motion.fastMillis)),`
- L536: `animationSpec = tween(tokens.motion.normalMillis, easing = tokens.motion.standard),`
- L538: `) + fadeOut(tween(tokens.motion.fastMillis)),`

#### `commonMain:features/settings/mew/MewDetailsLivePreview.kt` (2)

- L47: `AnimatedContent(`
- L251: `AnimatedContent(`

#### `commonMain:features/settings/mew/MewHeroLivePreview.kt` (2)

- L82: `val height by animateDpAsState(`
- L84: `animationSpec = tween(durationMillis = tokens.motion.normalMillis, easing = tokens.motion.standard),`

#### `commonMain:features/settings/mew/MewLivePreviewStage.kt` (6)

- L145: `val wellBorderColor by animateColorAsState(`
- L147: `animationSpec = tween(`
- L219: `AnimatedVisibility(`
- L221: `enter = expandVertically(tween(tokens.motion.normalMillis)) + fadeIn(tween(tokens.motion.fastMillis)),`
- L222: `exit = shrinkVertically(tween(tokens.motion.normalMillis)) + fadeOut(tween(tokens.motion.fastMillis)),`
- L237: `AnimatedContent(`

#### `commonMain:features/settings/mew/MewPlayerLivePreview.kt` (1)

- L62: `AnimatedVisibility(`

#### `commonMain:features/streams/ProviderFilterRow.kt` (10)

- L237: `val rotation = remember { Animatable(0f) }`
- L246: `rotation.animateTo(360f, infiniteRepeatable(tween(durationMillis = 1000, easing = LinearEasing)))`
- L270: `iconModifier = Modifier.graphicsLayer { rotationZ = rotation.value },`
- L289: `val scale by animateFloatAsState(`
- L291: `animationSpec = tween(durationMillis = 140),`
- L294: `val containerColor by animateColorAsState(`
- L300: `animationSpec = tween(durationMillis = 180),`
- L303: `val contentColor by animateColorAsState(`
- L309: `animationSpec = tween(durationMillis = 180),`
- L314: `.graphicsLayer {`

#### `commonMain:features/streams/StreamCard.kt` (5)

- L317: `AnimatedVisibility(`
- L319: `enter = fadeIn(animationSpec = tween(durationMillis = 260)) +`
- L321: `animationSpec = tween(durationMillis = 260),`
- L324: `exit = fadeOut(animationSpec = tween(durationMillis = 120)) +`
- L326: `animationSpec = tween(durationMillis = 120),`

#### `commonMain:features/streams/StreamsScreen.kt` (1)

- L1280: `AnimatedVisibility(visible = isLoading, enter = fadeIn(), exit = fadeOut()) {`

#### `commonMain:features/streams/StreamsTabletLayout.kt` (5)

- L100: `val backdropAlpha by animateFloatAsState(`
- L102: `animationSpec = tween(durationMillis = 520),`
- L105: `val backdropScale by animateFloatAsState(`
- L107: `animationSpec = tween(durationMillis = 620),`
- L123: `.graphicsLayer {`

#### `commonMain:features/streams/mew/MewStreamsScreenExtras.kt` (3)

- L77: `AnimatedVisibility(`
- L79: `enter = fadeIn(animationSpec = tween(250)),`
- L80: `exit = fadeOut(animationSpec = tween(200)),`

#### `commonMain:features/trailer/TrailerPlayerControls.kt` (1)

- L80: `AnimatedVisibility(`

#### `commonMain:features/updater/AppUpdaterBanner.kt` (7)

- L109: `AnimatedVisibility(`
- L113: `animationSpec = tween(durationMillis = 300),`
- L114: `) + fadeIn(animationSpec = tween(durationMillis = 180)),`
- L117: `animationSpec = tween(durationMillis = 240),`
- L118: `) + fadeOut(animationSpec = tween(durationMillis = 150)),`
- L186: `val progress by animateFloatAsState(`
- L188: `animationSpec = tween(durationMillis = 180),`

#### `commonMain:features/whatsnew/WhatsNewScreen.kt` (6)

- L577: `modifier = modifier.animateContentSize(`
- L578: `animationSpec = tween(`
- L644: `val chevronRotation by animateFloatAsState(`
- L646: `animationSpec = tween(`
- L653: `modifier = modifier.animateContentSize(`
- L654: `animationSpec = tween(`

#### `commonMain:navigation/PosterNavigationArtwork.kt` (1)

- L33: `.graphicsLayer {`

#### `commonMain:navigation/PosterNavigationMotion.kt` (2)

- L31: `val elapsed = transition.animateFloat(`
- L32: `transitionSpec = { tween(PosterOpenMotion.DurationMillis, easing = LinearEasing) },`

#### `commonMain:navigation/PosterNavigationTransition.kt` (1)

- L71: `modifier = Modifier.fillMaxSize().graphicsLayer {`
