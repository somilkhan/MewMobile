# Motion / performance review — research/CONCEPTS.md (and ux/IA.md, pending)

Reviewer: motion designer. Baseline: `feature/mew-enhance` @ `53ef2e3e2`. Reference specs: `motion/SYSTEM.md`
(tokens, intensity, settings M1–M14), `motion/SNIPPETS.md` (phase-correct primitives), `motion/AUDIT.md`
(findings #1–#17). Severity: **BLOCK** (must change before build) · **FIX** (change the spec) · **NOTE** (guidance).

Overall: CONCEPTS.md is motion-literate (graphicsLayer for scroll effects, one live blur, single trailer,
fallbacks under API 31/33, Reduced motion mentioned per variant). The issues below are mostly about
**reconciling two vocabularies** (CONCEPTS K-knobs vs SYSTEM M-settings) and a handful of variants whose
literal spec would animate in the layout phase, fight another gesture, or break a platform limit.

---

## 1. Reconciliation with SYSTEM.md (do these first — they are data-model decisions)

| # | Sev | CONCEPTS | SYSTEM | Decision |
|---|---|---|---|---|
| R1 | **BLOCK** | K2 Motion level `System / Full / Reduced / Off`, default **System** | M1 `motionIntensity` `Classic / Off / Reduced / Standard / Expressive`, default **Classic** | Use **M1** as the single stored value; K2 is just its UI name. "System" is not a level: the OS signal (animator scale 0, iOS Reduce Motion, power-save) is always applied as a *clamp* on top of whatever the user picked (SYSTEM §3.3). A default of "System" would also route every animation through Mew code — the BRIEF requires default = today = **Classic (no-op)**. Map "Full" → Expressive or Standard (show both). |
| R2 | FIX | K12 Haptics `On / Off` | M11 haptics `Classic / Off / Subtle / Standard / Rich` | K12 = M11. Keep "Classic" default (today's LongPress/TextHandleMove calls untouched). |
| R3 | FIX | Signature 2 jelly house spring `0.72 / 420` position, `0.55 / 600` squash | `bouncy 0.78 / 440`; no squash outside the nav pill | Selection indicators (segmented, chips, tab thumbs) use `MewMotion.springs.bouncy` at Expressive, `snappy` (1.0/630, no overshoot) at Standard, snap at Off/Reduced. Damping 0.55 squash is only acceptable on the existing nav pill (already upstream) — on generic controls it reads as wobble. Also: the existing `JellyMotion` clock ignores `MotionDurationScale` (AUDIT #7) — new Mew code must not copy that clock; use `Animatable` + token springs. |
| R4 | FIX | P1 Grabber sheet spring `0.86 / 380`; A2 fold `0.85 / 380` | `sheet 0.86 / 440` | Use the `sheet` token for both (one number to tune, one feel). 380 vs 440 is not a perceivable product difference; two literals is a maintenance one. |
| R5 | FIX | Signature 5 "Purr" = `LongPress` then `TextHandleMove` 60 ms later | Haptics map (SYSTEM §6) | `TextHandleMove` is semantically "text cursor tick" and is *silent* on many OEMs. Purr = `LongPress` + `SegmentTick` (CMP 1.13 `HapticFeedbackType`) at Rich only; Standard = single `LongPress`; Subtle = `SegmentFrequentTick`; Off = none. Never fire when system haptic feedback is disabled (`performHapticFeedback` already respects it — do not use `Vibrator` directly). |
| R6 | FIX | §6 single nested `studio: MewStudioPrefs` | SNIPPETS stores motion settings as String keys | Agree with nesting. Put motion under `studio.motion: MewMotionPrefs` (all fields defaulted, `toMewEnum(fallback = Classic)`), so preset application is one object copy. |
| R7 | FIX | §6 Reduced motion: "read `ANIMATOR_DURATION_SCALE` (0 ⇒ Off)" | SYSTEM §3.3 | Also read `ValueAnimator.areAnimatorsEnabled()` (API 26+), observe changes live with a `ContentObserver` (user toggles while app runs), iOS `UIAccessibilityIsReduceMotionEnabled` + `UIAccessibilityReduceMotionStatusDidChangeNotification`, and power-save → treat as Reduced for *ambient* loops only. Scale 0.5 / 2.0 must scale Mew durations, not be ignored. |
| R8 | FIX | Presets table "Motion" column | M1 | Classic → **Classic** (not "System"); Cinema → Expressive; Glass → Expressive; Midnight → Standard; Gallery → Standard; Minimal → Reduced; Lite → Reduced + `motionPerformanceMode = Lite` (M13). Presets must also set M2–M14 coherently (e.g. Cinema: hero Parallax depth, details Poster morph, sheet Spring). |
| R9 | NOTE | Variant ownership | — | Split responsibility cleanly: **CONCEPTS variants own layout/look; SYSTEM M-settings own motion**. Where a CONCEPTS variant hard-codes motion (G1 "press = translateY −4dp spring", A2 fold, P3 anchored 180 ms, P5 push-back, M2 speed dial) treat it as the variant's *recommended* M-setting value applied by its preset, not a second implementation. Mapping: G1 press → M4 *Lift*; A2 → M2 *Minimize to orb*; P3 → M6 *Anchored pop*; P5 → M6 *Recede stack*; P2 → M6 *Floating card*; M2 → M8 *Speed dial*; D2 poster → M7 *Poster morph*; N1 → M10 skeleton *Pulse*; O1 → M2. |

---

## 2. Per-surface findings

### A. Floating navigation pill
- **A2 Tuck Orb — FIX (phase + structure).** "Animated `clip` rounded-rect from full width → 48dp" via `graphicsLayer { clip; shape }` will *clip* the tab row, not turn it into an orb showing the current icon — you would see half of the Library tab inside the orb mid-fold. Spec instead: two layers in one Box, both draw-phase: (1) the pill scales X toward the orb anchor (`transformOrigin` = orb centre) + clip shape lerp + alpha 1→0 over progress 0.4→1.0; (2) the orb (always composed, current tab icon) alpha/scale 0.6→1 over progress 0.5→1.0. Progress is a scroll-linked `Float` state read only in the lambdas (SNIPPETS `MewScrollAwareChromeState`), tracking 1:1 and settling with velocity projection on fling end — not a 10 dp threshold toggle (threshold toggles are AUDIT #5). Shape lerp: create the `RoundedCornerShape` from progress inside the lambda (cheap object, no relayout). TalkBack/semantics change only when progress crosses 0.5 (one recomposition per fold, not per frame).
- **A2 progress ring** — read `LazyListState.firstVisibleItemIndex/offset` inside `drawWithContent`, never in composition. Approximate progress (index-based) is fine; don't compute total content height.
- **A2 radial quick-jump** — reuse the M8 *Radial* FAB spec (stagger 25 ms, `snappy` spring, scale from 0.85 not 0). 72° fan with 48 dp targets needs ≥ 96 dp radius to avoid overlapping hit areas — check on 360 dp-wide phones in the left corner (fan must open up/right only).
- **A1 Duo search → field morph — NOTE (feasible).** Cross-screen morph needs `sharedBounds` in the existing `SharedTransitionLayout` (MainAppContent.kt:1704), not `animateBounds` (that is same-screen, lookahead-only). Key `"mew-search-pill"`. Disabled when M12 sharedElementsEnabled = false or intensity ≤ Reduced → fade-through.
- **A4 sub-pill** — 400 ms ease-out-expo enter is long for chrome that appears on every tab switch; use 260 ms `outStrong` enter / 180 ms exit, translateY 12→0 via graphicsLayer.
- **A5 Lens** — RuntimeShader lens re-renders per drag frame; gate to Expressive + `motionPerformanceMode != Lite` + API 33, otherwise fall back to A0 thumb (already stated). Fine as P2.
- **A6 Side rail — BLOCK as specified.** Android caps `systemGestureExclusion` at **200 dp per vertical edge** (excess is silently ignored from the bottom of the rect). A 4-tab rail at 56 dp spacing is ≥ 224 dp, so part of the rail will trigger Back. Either cap the rail at 3 tabs / 48 dp spacing (≤ 200 dp), or inset the rail ≥ 24 dp from the edge and drop exclusion, or make scrub-along-rail require a long-press start. Also a back-gesture conflict on iOS (left edge swipe-back) → right edge only on iOS.

### B. Home hero
- **All B variants — BLOCK on the existing Mew hero bugs first.** AUDIT #1–#3 (Ken Burns value, scroll scale and pager offset all read in composition in `MewHomeHeroSection.kt`) must be fixed before new layouts are dispatched from that entry point, or every new variant inherits per-frame recomposition.
- **B1 swipe hint** — one-time 8 dp nudge: play once, after first idle frame, skipped at Reduced/Off and when TalkBack is on. Glow crossfade 600 ms is fine (draw-phase colour lerp, see K5 below).
- **B2 Filmstrip progress bars** — the auto-advance progress must be an `Animatable` read in `drawBehind` of the *active* thumb only; restart it on page change; pause it with the pager (interaction / TalkBack / Reduced). Active thumb scale 1.08 → graphicsLayer, not size.
- **B3 Deck — FIX (gesture conflict).** Horizontal throw is fine (1:1 drag, rotation = dragX × 8°/width, release projects with velocity, `Animatable.animateTo(target, initialVelocity)`, interruptible). But "swipe up on the card = open details" competes with the Home `LazyColumn`'s vertical scroll — users will open details when they meant to scroll. Use tap = details; reserve vertical drag for the list. Reduced → crossfade between cards, no rotation.
- **B4 Spotlight tilt** — `rotationY` from `pagerState.currentPageOffsetFraction` read *inside* `graphicsLayer`; set `cameraDistance = 12 * density`. Backdrop "scale 1.4, blur 40": don't live-blur a full-screen image on every pager frame. Cheapest correct approach on every API: load the `w300` backdrop and scale it up (bilinear upscaling *is* a blur), add a 20–30% dim; optionally apply `RenderEffect` blur once on API 31+ to a layer whose content is static (the layer is cached until the image changes).
- **B6 Mosaic** — stagger the four tiles' crossfades (e.g. +K10/4 each) so 4 image decodes + fades never land on the same frame.
- **K11 parallax / R5 depth** — agreed values (0.3 / 0.5). Must follow the upstream `HomeHeroSection.kt:476-531` pattern (scroll read inside `graphicsLayer`). R5 chips at 1.1× move *against* the content below; clamp their offset so they never overlap the first row.

### C. Cinematic hero
- **C1 Curtain — NOTE (feasible).** Hero trailer surface on Android is a **TextureView** (`HeroTrailerPlayerSurface.android.kt:272`), so scaling/rounding the hero via graphicsLayer will transform the video correctly (a SurfaceView would not). Cost: TextureView + scaled layer = one extra full-screen composite per frame while the curtain moves; acceptable on mid-tier, disable video in Lite (show the still).
- **C2 Living Poster — FIX (tap latency).** Tap = toggle sound *and* double-tap = add to list means every single tap waits for the double-tap timeout (~300 ms) — the sound toggle will feel broken. Drop double-tap (use the + action) or make sound a dedicated 48 dp button. Ken Burns fallback: use SYSTEM's Ken Burns spec on the shared `rememberMewAmbientClock` (one clock, paused off-screen/backgrounded/Reduced), not a new 12 s infinite transition.
- **C3 Reel** — a `VerticalPager` inside the Home `LazyColumn` needs a fixed height (infinite constraints crash) and a custom nested-scroll hand-off at the last page. Agree P2 + spike.
- **C4 Logo → title — NOTE.** Implement as graphicsLayer scale + translation of the *same* logo node computed from scroll (target rect measured once), not by changing its size/height per frame (layout-phase). Text-fallback titles: same approach; don't animate `fontSize`.
- **C5 Opening credits — FIX (layout-phase).** "Letter-spacing animating 0.2em → −0.01em" and "types in" both re-measure text every frame (layout phase, per glyph run). Replace with per-line alpha + translateY (and optional per-word reveal via a draw-phase clip). Also: 900 ms on every cold start conflicts with "time to content"; limit to pull-to-refresh or first launch of the day.
- **C6 Ambient breathing** — 6 s infinite alpha loop: draw-phase only, shared ambient clock, paused off-screen; Off at Reduced (already stated).

### D. Details hero
- **D1 Fixed backdrop + frosted half — NOTE.** Dim 0→70% over 400 dp: alpha in graphicsLayer reading scroll. Because the backdrop is fixed, its blur layer content is static — `RenderEffect` result is cached; the per-frame cost is just compositing. Good choice. Fallback gradient on API < 31 as specified.
- **D2 Poster lift** — this is the target for M7 *Poster morph* (shared bounds, key `mew-poster-${type}-${id}-${originKey}`). It must be **mutually exclusive** with upstream `posterTransitionEnabled` (SYSTEM §5.7): if both are on, prefer the shared element and hide the upstream overlay.
- **D3 "Play morphs into the player" — FIX.** The main player renders through SurfaceView / mpv surface (`PlayerEngine.android.kt`); a shared-bounds morph into it is not reliable and would delay first frame. Use a 200 ms fade-through (or M14 nav transition) into the player; the button can do a press-scale only.
- **D4 progressive reveal** — stagger by scroll distance is correct (no timers). Each line: alpha/translateY in graphicsLayer.
- **D6 colour field** — gradient brush via `drawWithCache` keyed on colour; animate colour change with a single `Animatable<Color>` read in draw.

### E. Metadata
- **E5 Ticker — FIX (a11y).** Auto-crossfade every 3 s must: pause when off-screen, stop at Reduced/Off and when TalkBack is enabled, and expose *all* groups in one `contentDescription` (no `liveRegion`, which would re-announce every 3 s). WCAG 2.2.2: anything moving > 5 s needs a pause — tap to pause.

### F. Details body
- **F2 Segmented tabs + swipe pager — FIX (gesture conflict).** Several tabs contain horizontal rails (Cast, More like this). A `HorizontalPager` around them means flinging a rail past its end switches tabs. Either `userScrollEnabled = false` on the pager (tabs by tap, jelly thumb animates) or only allow pager swipe from areas without horizontal scrollables. Jelly thumb position: draw-phase offset, `bouncy`/`snappy` per intensity.
- **F3 Collapsible cards** — chevron rotation in graphicsLayer; the expand itself is a layout change by nature — in a `LazyColumn` prefer `Modifier.animateItem()` + `AnimatedVisibility(expandVertically)` with `MewMotion` specs over `animateContentSize` on a large card (which re-measures the whole card every frame).
- **F5 Sheet details** — needs predictive back (Android 14+) and nav3 scene semantics; agree P2. Background scale 0.94 = M6 *Recede stack* spec.

### G. Poster cards
- **G1 ring colour states — FIX (per-item state).** Don't `animateColorAsState` per card in lazy rows (one animation state per visible card, recomposition on press). Read the `InteractionSource` press/focus as `State` and lerp ring alpha inside `drawWithContent` (SNIPPETS `mewCardPress` pattern).
- **G5 glass footer** — agree: Solid in lists; real glass only on ≤ 12 visible items and never on API < 31.
- **G6 Tilt peek** — tilt must track the finger 1:1 (no animation while dragging), clamp ±6°, release springs back with `smooth`; peek scale-in from the card's bounds (`transformOrigin` from `LocalPosterClickAnchor`), start at 0.92 not 0. Reduced → no tilt, fade-in peek.

### H. Rows
- **H4 autoplay at ≥ 70 % visible** — compute visibility from `LazyListState.layoutInfo` inside `snapshotFlow { … }.distinctUntilChanged().debounce(250)`, not `onGloballyPositioned` per card. Add a **global single-video arbiter** (hero C2/B1 trailer, H4 card, D trailer): starting one pauses the others.
- **H5 pager scale 0.92 / alpha 0.6** — compute from `pagerState.getOffsetDistanceInPages(page)` inside graphicsLayer (AUDIT #3 lesson).
- **H7 fan** — per-item rotation/scale from item offset relative to viewport centre, read from `layoutInfo` *inside the draw lambda*; reading `layoutInfo` in composition recomposes the row every frame.
- **Snap** — row snapping is M5 (*Snap start / Center + peek / Paged / Momentum projected*); H variants should request a default M5 value, not ship their own fling behaviour.

### I–L. Continue watching, search, browse, studios
- No motion risks beyond tokens. J1 segmented jelly → R3. J2 bottom search with `imePadding`: the IME animation already drives padding per frame (layout) — fine, it's the platform's inset animation; don't add a second animation on top. K5 A–Z bubble: `snappy` spring, draw-phase.

### M. FAB
- **M1 Back-to-top — FIX.** `animateScrollToItem(0)` from deep in Home composes every row it passes (dozens of image rows) → visible jank. Do `scrollToItem(min(index, 4))` instantly, then `animateScrollToItem(0)`. Orb appearance: fade + scale 0.85→1 (`snappy`), after 1.5 viewports, hide when scrolling down (M2 behaviour).
- **M2/M3** — stagger 30 ms OK (SYSTEM M8 uses 25 ms). M3 "1 s card shuffle" → ≤ 600 ms at Standard, skip at Reduced (go straight to details).

### N. Skeletons
- **N1 Breathing alpha — agree, it's cheaper than shimmer.** Implement as SYSTEM skeleton *Pulse*: **one** shared infinite transition per screen; per-card delay (+65 ms) and per-element (+40 ms) applied as a phase offset inside the draw lambda — not one `rememberInfiniteTransition` per placeholder. Static at Reduced/Off.
- **N3 Progressive reveal — FIX.** 600 ms row fade is slow for content the user is waiting for; use 220–260 ms `outStrong`, alpha only (no translate, since height is reserved). Never re-fade rows that were already shown (key on row id, remember "revealed" per session).

### O. Chrome
- **O1/O2** — O2 scroll-edge blur mask counts against the "one live blur" budget; on API < 31 / Lite it is a gradient. If R1 hero progressive blur and O2 are both visible at top of Home, that's two live blurs → use gradient for O2 while the hero is on screen.
- **O4 Immersive — FIX (a11y).** Auto-hiding all chrome after 2 s idle must be disabled when TalkBack / Switch Access is on, and must keep a visible affordance (Tuck principle: leave the orb at 30% alpha), else it violates CONCEPTS' own "don't hide navigation without an affordance" rule.
- **O5 header tint** — alpha from scroll in graphicsLayer; tint colour from an `Animatable<Color>` read in draw.

### P. Sheets
- P1/P2/P3/P5 map 1:1 to M6 *Spring / Floating card / Anchored pop / Recede stack*; use SYSTEM values. P5 push-back scales the whole NavDisplay layer behind the sheet — fine with graphicsLayer, but **never** when the player (SurfaceView) is behind; player sheets keep Classic.
- P4 full-screen glass: one live blur of the entire screen behind; API 31+ and not in Lite.

### Q. Typography & icons
- **Icon FILL 0→1 animated 200 ms — FIX.** The app uses vector `ImageVector` icons; animating a Material Symbols variable-font axis would require switching icons to a variable font. Crossfade outline→filled vectors (alpha, 150 ms) instead; snap at Reduced.

### R. Effects
- **R1 progressive blur** — during hero swipe / parallax the backdrop re-blurs every frame; budget it as the screen's one live blur and drop to gradient in Lite and while the hero video plays.
- **R3 grain** — static tiled bitmap: OK. Do **not** animate grain.
- **R6 auto-suggest on jank > 5 %** — measuring needs `androidx.metrics:metrics-performance` (JankStats), which is not in `gradle/libs.versions.toml`; alternative is a `Choreographer.FrameCallback` sampler in androidMain. Either way: only *suggest* (snackbar "Mew Lite might feel smoother"), never switch automatically, sample only for 10 s after Home is first shown, and never while video plays.

### T. Player chrome
- **T5 ambient bars — FIX.** The main player draws to SurfaceView/mpv; sampling frame colour needs `PixelCopy` on the surface every 2 s — fails on secure (DRM) surfaces and costs a GPU readback. Upstream already has `LetterboxSampler` for **TextureView** (trailers only). Either restrict T5 to trailer playback or drop it.
- T1–T4: control show/hide fade 150–200 ms, no scaling of the video surface, auto-hide timer unchanged from today.

### Cross-cutting
1. **One ambient clock.** CONCEPTS introduces ≥ 7 loops (C2 Ken Burns, C6 breathe, E5 ticker, N1 breathe, B2/K10 progress, A2 ring, R5). All must run off `rememberMewAmbientClock` (SNIPPETS §5) which stops when: off-screen, app backgrounded, intensity ≤ Reduced, power-save, TalkBack (for auto-advancing content).
2. **No `scaleIn()` from 0 / no entry from scale 0** (AUDIT #8). Minimum initial scale 0.85 (0.92 for large surfaces).
3. **Every press/drag animation interruptible** — `Animatable` with `animateTo` from current value + velocity; no `tween` on gesture release.
4. **Durations ceiling:** UI chrome ≤ 300 ms, sheets ≤ 400 ms (spring settle), hero/ambient exempt. CONCEPTS values over this: A4 400 ms, N3 600 ms, C5 900 ms, M3 1 s → adjusted above.
5. **Live preview** (`MewLivePreviewStage`) must run the same code path with the user's intensity, so "Off" previews as snaps — otherwise users can't judge it.

---

## 3. ux/IA.md

Overall: IA is aligned with the motion spec (Motion category delegates to SYSTEM M1–M14, nav hide-on-scroll and
sheet presentation correctly point to M2/M6 as the single source, Lite renders static tiles). Findings:

| # | Sev | IA location | Finding | Recommendation |
|---|---|---|---|---|
| I1 | **ACCEPT (motion side changes)** | §5.11, §7 `motion: MotionStudio` | IA recommends motion settings live in the nested Studio blob, not flat fields. | Agreed (same as R6). SYSTEM/SNIPPETS storage section to be read as `studio.motion`; field names and String-key enums unchanged. |
| I2 | FIX | §3 tiles "render the real variant composable … static frames" | Rendering real variants inside tiles will also start their ambient loops, haptics and shared-element keys. | Wrap every tile in `MewMotionProvider(override = Off)` + `LocalHapticFeedback provides NoOpHaptics` + no `SharedTransitionScope` (duplicate shared keys on screen would break M7). Only the big pinned preview gets the user's real intensity. |
| I3 | FIX | §3 "Swiping the big preview horizontally steps through variants" | Several previews are themselves horizontal gestures (hero pager, Deck throw, Centre-peek row, nav drag-across thumb, carousel snap M5). The preview swipe will steal or fight them. | Step variants with the tile row / ‹ › buttons; reserve horizontal drag inside the preview for the variant being previewed. If kept, only from a 24 dp edge strip. |
| I4 | NOTE | §3 Replay "plays motion once (respects reduced motion)" | Good. | Replay should re-run the *entrance* (hero transition M3, details entrance M7, sheet M6) with the user's intensity so "Off" visibly previews as a snap; label it "Replay motion". |
| I5 | FIX | §5.13 "Follow system reduced motion (S **on**)" | An opt-out is reasonable for iOS Reduce Motion / power-save, but Android animator scale 0 also makes Compose snap its own animations; turning the toggle off cannot (and must not) re-enable them. | Toggle text: "Follow device motion settings". When off, Mew ignores iOS Reduce Motion and power-save, but still honours Android "Remove animations" (scale 0) and still scales Mew durations by the animator scale. Feed this into `resolveMewIntensity(userLevel, signals, followSystem)`. |
| I6 | FIX | §6 `MewStudioContext(reducedMotion: Boolean, lowPerformance: Boolean)` | A boolean loses the 5-level intensity and the Auto/Full/Lite mode. | Pass the resolved `MewMotionScheme` (or `MewIntensity` + `MewPerformance`) from `LocalMewMotion`; derive "reduced" as `intensity <= Reduced`. One resolver for motion, not two. |
| I7 | NOTE | §6 precedence "Comfort > Upstream > Lite > Reduced motion > variant > knobs" | Correct order for motion. | Add: Off/Reduced never *disable* a layout variant, they only change its transitions (e.g. Mosaic hero stays Mosaic, its tile crossfades become instant). |
| I8 | FIX | §5.1 "Reduced motion → auto-advance off unless user explicitly set an interval" | Needs a stored "explicitly set" flag, otherwise defaults look explicit. | Store auto-advance as nullable (`null` = follow default). Also stop auto-advance while TalkBack is on and while the hero is off-screen (already the case upstream on interaction). |
| I9 | NOTE | §5.6 row 2 Centre peek, row 4 Expand on tap | Centre peek: neighbour 90 % scale/dim must be computed in `graphicsLayer` from list/pager offset (AUDIT #3 lesson). Expand on tap changes the item width inside a `LazyRow` → layout animation for one item + neighbours shift. | Expand: `Modifier.animateItem()` for neighbours + width spring `smooth` (one item, user-initiated — acceptable layout-phase), instant at Off. Make sure the first tap is not delaying navigation for TalkBack users (TalkBack double-tap = open details directly; expand via custom action). |
| I10 | NOTE | §5.7 nav style 5 Orb ✕ M2 "Minimize to orb" → M2 A→Classic | Agreed hard rule. | Orb fan-out uses the M8 *Radial* spec (stagger 25 ms, scale from 0.85, `snappy`), at Off a fade. Nav style 2 "Sliding thumb" must reuse the existing jelly engine but via `Animatable` so it honours animator scale (AUDIT #7). |
| I11 | NOTE | §5.8 quick menu Context menu / Inline bar / Radial | Motion owner = M6 (Anchored pop for Context menu, Spring for Inline bar). | Radial hold-drag: haptic `SegmentTick` on each sector change (M11 Standard+), `Confirm` on release-select, `Reject` on release outside. Always with tappable fallback (IA already says so). |
| I12 | FIX | §5.7 knob "haptic on tab change (motion M11)" | M11 is the haptics *level*; tab-change is an event in the haptics map. | Keep it as a per-event toggle stored with nav, gated by M11 (M11 = Off silences it). Fine as is if documented that way. |
| I13 | NOTE | §7.6 presets: Cinema "motion Standard", Comfort "motion Reduced", Default "everything default" | Default must leave M1 = **Classic** (not Standard) — IA's "everything default" satisfies it. | Cinema could reasonably be Expressive; Showcase/Dense should state a motion value (suggest Standard / Standard + M5 Paged). Presets touch only look fields per IA — then motion values in presets must be explicit to avoid a "Cinema" with Classic motion. |
| I14 | NOTE | §2 hub "Compare" press-and-hold shows Default composite | Motion of the swap is unspecified. | Swap with a 150 ms crossfade, instant at Off; don't animate layout between the two composites. |
| I15 | NOTE | §2 Lite: `GraphicsLayer.toImageBitmap` | Good low-end choice. | Available in CMP 1.13 (`rememberGraphicsLayer` + `toImageBitmap`, suspend). Capture once after first frame with content loaded; invalidate on content change; never capture per frame. |
