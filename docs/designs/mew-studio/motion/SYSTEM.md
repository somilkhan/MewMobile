# Mew Motion System — spec

Status: design spec for the opt-in "Motion" category of Mew Studio (Settings → System → Mew Enhanced).
Read with `AUDIT.md` (what exists) and `SNIPPETS.md` (reference code). Target: Compose Multiplatform 1.13.0,
material3 1.13.0, navigation3 1.2.0, Kotlin 2.4.10, minSdk 24 (from `gradle/libs.versions.toml`).

## 0. Principles (non-negotiable)

1. **Classic is the default and is a no-op.** Every Mew motion setting has a `Classic` value meaning "exactly
   today's behaviour". With all settings at default, no Mew motion code path runs and no upstream animation
   changes. Opt-in happens per setting; the intensity level only shapes *Mew* variants (and Mew hooks).
2. **Phase-correct by construction.** Animated values are read only in `graphicsLayer {}`, `drawBehind/
   drawWithCache {}`, `Modifier.offset { }` or `Modifier.layout {}` lambdas. Zero recompositions per animation
   frame is an acceptance criterion (Layout Inspector recomposition counts stay flat while an animation runs).
3. **Springs for anything touchable**, tweens only for non-interactive fades/loops. Every gesture release seeds
   the spring with release velocity. Nothing locks out input mid-animation.
4. **Frequency gate.** 100+/day surfaces (scroll chrome, card press, tab switch) get ≤160 ms or 1:1-tracked
   motion; delight only on rare moments.
5. **Reduced motion is gentler, not dead.** Reduced = opacity/colour cross-fades ≤150 ms, no translation >8 dp,
   no scale change >2 %, no parallax/Ken Burns/bounce. Off = snap (end state instantly), except 1:1 gesture
   tracking (the user is producing that motion) which always stays.
6. **Minimal upstream divergence.** All code in `mew/` files, upstream files only receive one-line
   `// Mew hook` calls (`.then(mewXxx(...))` modifiers or a provider wrapper).

### File placement (per MEW_INTEGRATION.md)

| File | Package | Contents |
| --- | --- | --- |
| `core/ui/mew/MewMotion.kt` | `com.nuvio.app.core.ui` | tokens, `MewMotionScheme`, `LocalMewMotion`, spec helpers |
| `core/ui/mew/MewMotionModifiers.kt` | same | `mewPressFeedback`, `mewPagerLayer`, `mewKenBurns`, `mewRecede`, shimmer variants |
| `core/ui/mew/MewScrollAwareChrome.kt` | same | nav pill scroll state |
| `core/ui/mew/MewHaptics.kt` | same | event→`HapticFeedbackType` map |
| `core/ui/mew/MewMotionPlatform.kt` | same | `expect fun rememberSystemMotionSignals(): State<SystemMotionSignals>` |
| `androidMain/.../core/ui/mew/MewMotionPlatform.android.kt`, `iosMain/...ios.kt`, `desktopMain/...desktop.kt` | same | actuals |
| `features/settings/mew/MewMotionSettings.kt` | `com.nuvio.app.features.settings` | enums, settings page section, live previews |
| `NuvioEnhancedSettingsRepository.kt` | upstream-shared | new fields on UiState + Stored with Classic defaults (one block, `// Mew motion`) |

---

## 1. Settings (Motion category) — all persisted, all default `Classic`

Stored in `studio.motion` (`MewMotionPrefs`) of the separate `MewStudioSettings` blob (key `mew_studio_payload`,
lenient per-section decoding, lenient enums with stable `@SerialName`s) — **binding per `spec/DECISIONS.md` D1**;
no flat motion fields on `StoredNuvioEnhancedSettings`. Unknown/invalid values decode to the default (`Classic`);
a bad motion value never resets other sections. User-facing name of the no-op value is "Classic" (D4).
The resolved `MewMotionScheme` is part of `MewStudioResolved` provided once via `LocalMewStudio` (D3);
`LocalMewMotion` in SNIPPETS is shorthand for `LocalMewStudio.current.motion`.

| # | Setting key | Values (first = default) | What it changes |
| --- | --- | --- | --- |
| M1 | `motionIntensity` | **Classic**, Off, Reduced, Standard, Expressive | Global shaping of all Mew variants (§3) |
| M2 | `navPillScrollBehavior` | **Classic**, Scroll-linked shrink, Hide on scroll, Minimize to orb, Recede, Pinned | Floating pill reaction to scroll (§5.1) |
| M3 | `heroTransitionStyle` | **Classic**, Dissolve, Parallax depth, Wipe reveal, Depth stack, Ken Burns drift | Home hero page change + idle (§5.2) |
| M4 | `cardPressFeedback` | **Classic**, Sink, Lift, Tilt, Glow ring, Dim | Poster/landscape card press & focus (§5.3) |
| M5 | `carouselSnap` | **Classic**, Snap to start, Center + peek, Paged, Momentum projected | Shelf fling landing (§5.4) |
| M6 | `sheetPresentation` | **Classic**, Spring sheet, Recede stack, Floating card, Anchored pop, Fade-scale | Bottom sheets & dialogs (§5.5) |
| M7 | `detailsEntrance` | **Classic**, Poster morph (shared element), Rise, Curtain, Zoom from card, Fade | Details page entrance (§5.7) |
| M8 | `fabExpandStyle` | **Classic**, Speed dial, Radial arc, Morph to panel, Pill extend | Mew FABs (AI assistant; CloudStream home FAB is cs3-only — same spec applies there later) (§5.6) |
| M9 | `stateTransitionStyle` | **Classic**, Crossfade, Slide-fade, Blur-crossfade, Scale-fade, Instant | Loading→content, tab content swaps, Mew `AnimatedContent`s (§5.9) |
| M10 | `skeletonStyle` | **Classic** (today's sweep), Pulse, Wave, Glint, Static | Loading placeholders (§5.8) |
| M11 | `hapticsLevel` | **Classic**, Off, Subtle, Standard, Rich | Mew haptic events (§6) |
| M12 | `sharedElementsEnabled` | **true** (inert unless M7 = Poster morph) | Master switch for Mew shared elements |
| M13 | `motionPerformanceMode` | **Auto**, Full, Lite | Low-end fallback override (§3.4) |
| M14 | `navTransitionStyle` | **Classic**, Slide (iOS push), Fade-through, Shared-axis Z, Lift | NavDisplay push/pop for non-player routes (§5.10) |

Every variant set has ≥5 non-Classic values that differ in *interaction or structure*, not colour. Live
preview: each row in the Motion section has a looping preview tile in `MewLivePreviewStage` with a
"Replay" chip; preview obeys the current intensity (Off shows end state + a static "motion off" badge).

---

## 2. Tokens

### 2.1 Springs (Compose `spring(dampingRatio, stiffness)`, mass 1)

Apple "response" → Compose stiffness: `k = (2π / response)²`.

| Token | dampingRatio | stiffness | ≈ response | Use |
| --- | --- | --- | --- | --- |
| `press` | 1.0 | 1500 | 0.16 s | press-down scale/tilt (fast, no overshoot) |
| `snappy` | 1.0 | 630 | 0.25 s | press release, toggles, chips, label fade, orb morph |
| `smooth` | 1.0 | 320 | 0.35 s | reposition, nav pill settle, carousel snap, content rise |
| `bouncy` | 0.78 | 440 | 0.30 s | ONLY after a gesture with momentum (fling release, drag-dismiss cancel) |
| `sheet` | 0.86 | 440 | 0.30 s | sheet open/close, drag release |
| `gentle` | 1.0 | 160 | 0.50 s | large surfaces: hero depth, recede, shared bounds |

Expressive intensity lowers damping one notch: 1.0→0.88, 0.86→0.8, 0.78→0.72 (never below 0.7), and only on
`smooth`/`sheet`/`bouncy` (never on `press`/`snappy` — micro-interactions must not wobble).
Reduced: every spring → `dampingRatio 1.0`, stiffness ×1.25 (shorter), and translations clamp to ≤8 dp.
Off: `snap()`.

### 2.2 Durations (ms) — for tweens only

| Token | Standard | Reduced | Expressive | Use |
| --- | --- | --- | --- | --- |
| `micro` | 100 | 80 | 100 | colour/opacity of pressed state |
| `fast` | 160 | 120 | 180 | exits, small fades, chip state |
| `standard` | 220 | 150 | 260 | crossfades, content swap enter |
| `emphasized` | 300 | 150 | 360 | hero dissolve, details rise |
| `sheetExit` | 240 | 150 | 260 | sheet close (tween fallback) |
| `cinematic` | 550 | 150 (fade only) | 600 | poster morph / zoom-from-card |
| `stagger` | 40 /item, max 6 items | 0 | 55 /item | rise entrance |
| `ambient` | 14 000 per half-cycle | — (disabled) | 11 000 | Ken Burns |
| `shimmer` | 2 400 loop | — (static) | 2 000 | skeleton |

Exits are ~25 % faster than enters. Nothing interactive exceeds 300 ms except sheets (spring) and the
cinematic route transition.

### 2.3 Easings

| Token | Curve | Use |
| --- | --- | --- |
| `outStrong` | `CubicBezierEasing(0.23f, 1f, 0.32f, 1f)` | default enter/exit for UI |
| `inOut` | `CubicBezierEasing(0.77f, 0f, 0.175f, 1f)` | on-screen morph that is not gesture-driven (wipe) |
| `drawer` | `CubicBezierEasing(0.32f, 0.72f, 0f, 1f)` | sheet tween fallback (Vaul / iOS sheet curve) |
| `standard` | existing `NuvioTokens.Motion.standard` (0.2,0,0,1) | when matching upstream feel |
| `linear` | `LinearEasing` | progress, shimmer, Ken Burns (time is linear) |

No ease-in token. `NuvioTokens.Motion.accelerate` is never used by Mew.

### 2.4 Distances & scales

| Token | Value |
| --- | --- |
| press scale (Sink) | 0.97 (Expressive 0.955) |
| lift scale | 1.03, shadowElevation 0→10 dp |
| tilt max | 4° rotationX/Y (Expressive 6°), cameraDistance 12·density |
| enter offset (rise / slide-fade) | 16 dp (Reduced 0, Expressive 24 dp) |
| enter scale (scale-fade, sheets, FAB) | 0.94 (never < 0.9) |
| parallax factor (hero bg / content) | 0.06 / 0.18 of page width |
| Ken Burns | scale 1.00→1.06, pan ≤ 2 % of width, half-cycle 14 s (≈0.036 Hz, far from the 0.2 Hz vestibular band) |
| recede (parent under sheet) | scale 0.94, translationY +8 dp, corner 0→16 dp, scrim 0→0.32 |

---

## 3. `MewMotion` object, intensity and system signals

### 3.1 Model

```
enum MewMotionIntensity { Classic, Off, Reduced, Standard, Expressive }
@Immutable data class MewMotionScheme(
    intensity: MewMotionIntensity,      // effective (after system cap)
    userIntensity: MewMotionIntensity,  // what the user picked
    lite: Boolean,                      // low-end / power-save
    variants: MewMotionVariants,        // M2..M14 values
    systemAnimatorScale: Float,         // for diagnostics + scaling custom clocks
)
val LocalMewMotion = staticCompositionLocalOf { MewMotionScheme.Classic }
```

- `staticCompositionLocalOf` because it changes only when settings / system signals change (rare); readers
  are not tracked individually, the providing subtree recomposes once on change.
- Provided once with a single `// Mew hook` in `MainAppContent.kt` around the `SharedTransitionLayout`
  content: `MewMotionProvider(nuvioEnhancedSettings) { … }`.
- Helpers on the scheme: `spring(token)`, `tween(token, easing)`, `enter(kind)`, `exit(kind)`,
  `isActive(variant)` (false when variant = Classic), `allowsAmbient` (Standard/Expressive && !lite &&
  !powerSave), `allowsBlur` (API ≥ 31 && !lite && intensity ≥ Standard).

### 3.2 Effective intensity resolution (pure function, unit-tested in commonTest)

```
effective = when {
  user == Classic                      -> Classic   // Mew variants still opt-in individually; they run at Standard,
                                                     // capped by system signals below
  system.animationsDisabled            -> Off       // animator scale 0 / "Remove animations"
  system.reduceMotion                  -> min(user, Reduced)   // iOS Reduce Motion
  system.animatorScale in (0, 0.5]     -> min(user, Reduced)
  else                                 -> user
}
if (lite) effective = min(effective, Standard)
```
Classic with an opted-in variant behaves as Standard-capped-by-system for that variant only.
`Off` never disables 1:1 drag/scroll tracking, hero swipe, sheet drag, or pager physics.

### 3.3 Reading system signals from commonMain (expect/actual)

```
data class SystemMotionSignals(animatorScale: Float, animationsDisabled: Boolean, reduceMotion: Boolean,
                               lowRam: Boolean, powerSave: Boolean, sdkInt: Int)
@Composable expect fun rememberSystemMotionSignals(): State<SystemMotionSignals>
```

- **Android** (`LocalContext`):
  - `Settings.Global.getFloat(cr, Settings.Global.ANIMATOR_DURATION_SCALE, 1f)`; `animationsDisabled =
    scale == 0f || (SDK ≥ 26 && !ValueAnimator.areAnimatorsEnabled())`. The accessibility "Remove
    animations" toggle sets all three scales to 0, so it is covered.
  - Live updates: `ContentObserver` on `Settings.Global.getUriFor(ANIMATOR_DURATION_SCALE)` registered in
    `DisposableEffect`; `PowerManager.ACTION_POWER_SAVE_MODE_CHANGED` receiver for `isPowerSaveMode`.
  - `lowRam = ActivityManager.isLowRamDevice || memoryInfo.totalMem < 3 GiB || SDK < 26` (same heuristic as
    `AiostreamsAssEngine.kt:414`).
  - Android has no separate "reduce motion" flag → `reduceMotion = false`; scale ≤ 0.5 maps to Reduced.
- **iOS**: `UIAccessibilityIsReduceMotionEnabled()` + `UIAccessibilityReduceMotionStatusDidChangeNotification`;
  `NSProcessInfo.lowPowerModeEnabled` → powerSave; scale = 1.
- **Desktop**: constant defaults (scale 1, nothing reduced).
- Note: Compose already multiplies `tween`/`spring` durations by the window `MotionDurationScale` on Android;
  Mew does **not** additionally divide durations. Custom clocks (Jelly springs, `withFrameNanos` loops) must
  multiply elapsed time by `1 / animatorScale` or snap when 0.

### 3.4 Low-end & power-save fallback ("Lite")

`lite = when (motionPerformanceMode) { Full -> false; Lite -> true; Auto -> lowRam || powerSave }`.
Lite disables: RenderEffect blur (blur-crossfade → crossfade, poster-open blur → none), Ken Burns, Depth
stack multi-layer, Tilt (→ Sink), Glow ring animation (static ring), Wave/Glint skeleton (→ Pulse),
parallax on more than one layer, liquid-glass re-sampling during pill morph (pill uses solid surface while
morphing, glass returns on settle). Lite caps intensity at Standard.

### 3.5 Performance budget (all patterns)

- Frame budget designed for 120 Hz: **8.3 ms** total; Mew animation work ≤ **2 ms/frame** on a mid-range
  reference (Snapdragon 7-series / Pixel 6a class); ≤ 4 ms on Lite devices at 60 Hz.
- 0 recompositions per frame during steady-state animation; layout-phase animation allowed only for: nav pill
  width/label height (≤ 1 small subtree), FAB Pill-extend width. Everything else draw-phase.
- Max simultaneously animating `graphicsLayer`s: 8 (hero layers 3 + chrome 2 + 3 spare).
- No animated blur during scroll or pager drag. Blur radius ≤ 16 dp, API ≥ 31 only.
- Infinite loops (Ken Burns, shimmer) stop when: screen inactive (`LocalScreenActive`), lifecycle < RESUMED,
  hero scrolled ≥ 60 % away, player route on top, intensity ≤ Reduced, or lite.
- Verification: Macrobenchmark `FrameTimingMetric` on Home scroll + hero swipe + details open (baselineprofile
  module exists), P90 frame duration must not regress > 5 % vs Classic; Layout Inspector recomposition counts.

---

## 4. Intensity × variant behaviour (applies to every pattern in §5)

| Intensity | Rule |
| --- | --- |
| Off | Variant's *end-state layout* applies (e.g. Hide-on-scroll still hides; Minimize still minimizes) but transitions snap. Gesture tracking stays 1:1. Loops disabled; skeleton static. Haptics unaffected (own setting). |
| Reduced | Variant degrades to its Reduced form listed in §5 (usually opacity-only ≤150 ms). No parallax, no Ken Burns, no tilt, no bounce, no shared-bounds travel (poster morph → fade). |
| Standard | Spec values as written. |
| Expressive | Spec + damping notch (§2.1), distances ×1.5 where noted, stagger on, secondary flourishes (glow pulse on FAB, focus scale in carousel). |

---

## 5. Patterns

### 5.1 Floating nav pill on scroll (M2)

Hook: `MainAppContent`/`MewAppShellCompat` passes `mewScrollAwareChrome.nestedScrollConnection` alongside the
existing `NuvioNavBarScrollState` (one-line hook on the Home/Library/Search list `Modifier.nestedScroll`), and
the pill modifier gets `.then(mewNavPillChrome(state))`. Applies to the pill (`NavigationBar.kt`) and the
Jelly bar (`FloatingNavigationBar.kt`); not when `LocalUseNativeNavigation` (iOS native tab bar) is true.

State: `progress: Float` 0 = expanded, 1 = fully collapsed. **Scroll-linked**: during a drag/fling,
`progress += -consumedY / collapseDistancePx` (collapseDistance = 72 dp), clamped; at list top
(`!canScrollBackward`) progress → 0. On `onPostFling` settle to 0 or 1 using projection
`projected = progress + (v/1000)·0.998/(1-0.998)/collapseDistance` (Apple, d=0.998), nearest end, spring
`smooth` seeded with velocity. Hysteresis 8 dp before any change (avoids twitch on tiny scrolls).

| Variant | Structure / interaction | Draw/Layout | Reduced | Expressive |
| --- | --- | --- | --- | --- |
| Classic | today (`NuvioNavBarScrollState`, 60 px threshold, 300 ms) | — | — | — |
| Scroll-linked shrink | labels fade (alpha 1→0 over progress 0→0.5), label height 14 dp→0 and pill horizontal inset 28→58 dp follow progress 1:1 | alpha: draw; width/height: `Modifier.layout` | threshold-snap, labels alpha only 150 ms, no width change | +2 % icon scale-up at full collapse |
| Hide on scroll | pill translationY = progress·(height + bottomInset + 16 dp); alpha 1→0.0 over last 30 %; returns on any up-scroll ≥ 24 dp or tap near bottom edge (48 dp strip) | draw | fade-out/in 150 ms, no slide | overshoot via `bouncy` on return only after a fling |
| Minimize to orb | iOS-26-style: pill morphs to a 56 dp circle holding only the selected tab icon (left-aligned) + optional search orb on the right; tapping orb expands (progress→0, `snappy`). Non-selected items alpha→0 & scale 0.85, become non-focusable at progress > 0.9 | width: layout; items: draw | crossfade between pill and orb (150 ms), no morph | 6 % squash on orb settle (bouncy) |
| Recede | pill stays but drops to scale 0.92, alpha 0.72, translationY +6 dp, glass → solid; full on scroll stop after 900 ms idle or up-scroll | draw | alpha 1↔0.8 only | — |
| Pinned | never changes on scroll (labels always visible) — for users who dislike moving chrome | none | same | same |

TalkBack: when hidden/minimized, the bar remains in the semantics tree with `contentDescription` of the orb
"Navigation, <tab>, double-tap to expand"; a11y focus entering the bar forces progress → 0. Minimum touch
target 48 dp for the orb.
Perf: ≤ 0.6 ms/frame; liquid glass backdrop resampling during width morph is the main cost → Lite and
API < 33 render a solid surface while `progress` is changing (`glassFrozen` flag), glass back on settle.

### 5.2 Home hero transitions (M3) + parallax + Ken Burns

Hook: `MewHomeHeroSection` (already Mew-owned) — fix AUDIT #1–#3 as part of this work. Upstream
`HomeHeroSection` untouched. All values below are read inside `graphicsLayer` per layer, from
`pageOffset = (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction` (draw-phase read).

| Variant | Behaviour on swipe / auto-advance | Reduced | Expressive |
| --- | --- | --- | --- |
| Classic | today (bg parallax 0.055, scale 1.14, content parallax 0.18) | — | — |
| Dissolve | no horizontal travel for artwork: layers stacked, alpha = 1-|offset| with `outStrong` mapping; content (title/logo/buttons) fades 0→1 over offset 0.5→0 and translates ≤ 12 dp | same (already low-motion), content no translate | logo scale 0.96→1 |
| Parallax depth | 3 planes: background ×0.06 page width, logo/title ×0.18, buttons ×0.30, giving depth; artwork scale 1.08 to hide edges | → Dissolve | factors ×1.5 |
| Wipe reveal | incoming artwork revealed by a clip rect from the swipe edge (`clipRect` in `drawWithContent`, inset = |offset|·width), outgoing static; auto-advance uses `inOut` 600 ms | → Dissolve | 1 dp soft edge via gradient mask |
| Depth stack | outgoing card recedes (scale 1→0.92, alpha→0.4, rounded corners 0→24 dp), incoming slides over at full scale — "cards on a deck" | → Dissolve | rotationZ ±1.5° on outgoing |
| Ken Burns drift | Dissolve + idle ambient: scale 1.00→1.06 and pan ≤ 2 % width, half-cycle 14 s, alternate pan direction per item (hash of id), restarts from current value on page change (no jump) | disabled (static frame) | half-cycle 11 s, scale to 1.08 |

Vertical scroll parallax (all non-Classic variants): bg translationY = scroll·0.3, scale up to 1.3 on
over-scroll (existing constants), content alpha 1→0 over first 60 % of hero height. Reduced: content alpha
only. Ken Burns and all hero motion pause when hero ≥ 60 % scrolled away, trailer playing, or screen inactive.
Pager release: keep pager's own snap physics (velocity threshold 300, distance 0.16 — existing constants).
Perf: ≤ 3 graphicsLayers, ≤ 1.2 ms/frame; Wipe uses `clipRect` (no offscreen layer); Depth stack rounded
corners via `graphicsLayer { shape; clip = true }` (RenderNode outline, cheap).
Haptics: `SegmentTick` on page settle only when user-initiated (not auto-advance), Rich level only.

### 5.3 Card press / focus feedback (M4)

Hook: one modifier line in `HomePosterCard.kt` and `ShelfComponents.kt` (and landscape/continue-watching
cards): `.then(mewCardPress(interactionSource))`, sharing the card's existing `interactionSource`.
Press begins on `PressInteraction.Press` (note: in scrollable containers Compose delays press by the tap
timeout ~100 ms to avoid flashing during scroll — correct, keep it). Release/cancel retargets from the
current value (Animatable). Asymmetric: down `press` spring, up `snappy`.

| Variant | Press (down) | Release | Focus (D-pad/keyboard) | Reduced | Expressive |
| --- | --- | --- | --- | --- | --- |
| Classic | ripple only | — | — | — | — |
| Sink | scale 0.97 | → 1.0 `snappy` | scale 1.0 + 2 dp accent outline | scale off, overlay dim 8 % | 0.955 |
| Lift | scale 1.03, shadowElevation 0→10 dp, translationY −2 dp | → rest `snappy` | same as press | overlay brighten 6 % | 1.05, −4 dp |
| Tilt | rotationX/Y toward press point (max 4°), scale 0.98, `transformOrigin` center | → 0 `smooth` (bouncy if released with drag velocity) | none | → Sink without scale (dim) | 6° |
| Glow ring | accent ring alpha 0→0.9, width 2 dp drawn in `drawWithContent`, scale 0.985 | ring fades 160 ms | ring at 0.9 | ring instant, no scale | soft outer glow 8 dp (non-blur gradient) |
| Dim | 12 % black overlay drawn over content, no transform | fade 100 ms | 2 dp ring | same | — |

Haptics: none on tap (frequency gate); `LongPress` on long-press (existing overlay) unchanged.
Perf: one `graphicsLayer` per pressed card, idle cards add no per-frame cost (Animatable at rest; modifier
has no snapshot reads while idle). Shadow elevation animates a RenderNode property, not a repaint.

### 5.4 Carousel snapping & peek (M5)

Hook: shelf `LazyRow(flingBehavior = mewShelfFling(listState) ?: default)` — one-line hook in
`ShelfComponents.kt`/home rows; `contentPadding` peek handled in Mew wrapper.

| Variant | Behaviour | Compose |
| --- | --- | --- |
| Classic | free fling (today) | default |
| Snap to start | lands with an item aligned to start padding | `rememberSnapFlingBehavior(listState, SnapPosition.Start)` |
| Center + peek | item centered; 24 dp peek of neighbours; Expressive: non-centered items scale 0.94 / alpha 0.7 via graphicsLayer reading `layoutInfo` in draw | `SnapPosition.Center` |
| Paged | one "page" (visible item count) per fling regardless of velocity | `rememberSnapFlingBehavior(SnapLayoutInfoProvider(listState) { … }` with approach limited to one page |
| Momentum projected | Apple projection `v/1000·d/(1−d)`, d = 0.998, then snap to nearest item to the projected point — long flings travel far but always land aligned | custom `SnapLayoutInfoProvider.calculateApproachOffset` |

Reduced: identical landing logic (it's user-driven), but Center+peek focus scale off. Off: same as Reduced.
Haptics: Rich only, `SegmentFrequentTick` on each snap settle (max 1 per 120 ms).

### 5.5 Sheets & dialogs (M6)

Material3 `ModalBottomSheet` animation specs are internal; Mew variants use a Mew sheet wrapper
(`MewSheetHost`) built on `AnchoredDraggableState` (foundation) only where the call site is Mew-owned or
routed through `core/ui/BottomSheet.kt` via a one-line hook (`if (mew.isActive(sheet)) MewSheet(...) else
<existing>`). Drag: 1:1 tracking; dismiss on distance ≥ 40 % OR velocity > 1 000 dp/s *in the dismiss
direction*; flick back cancels; rubber-band above top anchor (`overshoot·dim·0.55/(dim+0.55·|o|)`).
Release uses `sheet` spring seeded with velocity. Scrim alpha derived from offset (single source of truth).

| Variant | Structure / motion | Reduced |
| --- | --- | --- |
| Classic | today | — |
| Spring sheet | edge-attached, `sheet` spring (0.86/440) open, close spring w/o bounce, scrim 0→0.5 | fade 150 ms + 8 dp |
| Recede stack | Spring sheet + parent (app root) recedes: scale 0.94, +8 dp, corners 16 dp, scrim 0.32; nested sheet pushes previous sheet back too | scrim only |
| Floating card | inset 12 dp from edges, corner 28 dp, open `drawer` tween 220 ms, close 180 ms (small floating surface rule) | fade 150 ms |
| Anchored pop | originates from the trigger: `transformOrigin` = trigger centre, scale 0.94→1 + fade, `snappy`; used for action menus/dialogs launched from a card or button | fade only |
| Fade-scale | centred dialog-like: scale 0.96→1, fade, 200 ms in / 150 ms out `outStrong` | fade only |

Recede hook: one modifier on the root content box in `MainAppContent` — `.then(mewRecede())` reading
`MewSheetStack.progress` in `graphicsLayer`. Perf: recede animates one full-screen RenderNode (cheap, no
re-render); never combined with blur. Haptics: `GestureThresholdActivate` when drag crosses dismiss
threshold (Standard+), `GestureEnd` on dismiss commit (Rich).
TalkBack: sheet gets `paneTitle`, focus moves into sheet on open and back to trigger on close; scrim has
"Dismiss" action.

### 5.6 FAB expand menu (M8) — Mew FABs only (`MewAiAssistantFab`, `MewCloudStreamHomeFab`)

| Variant | Behaviour | Reduced |
| --- | --- | --- |
| Classic | today (fade + scale 0.85, 220/160) | — |
| Speed dial | actions stack upward, each enters scale 0.9→1 + 12 dp rise, stagger 30 ms (bottom-first), FAB icon rotates 45° (`snappy`); exit reverse order, no stagger | fade all at once |
| Radial arc | actions on a 90° arc radius 96 dp, positions sprung from FAB centre (`smooth`, Expressive `bouncy`) | fade at final positions |
| Morph to panel | FAB container-transforms into a 280 dp panel anchored to FAB corner (`sharedBounds` within a local `SharedTransitionLayout`, `gentle`), content crossfades at 40 % | crossfade FAB↔panel |
| Pill extend | FAB extends horizontally into a pill showing labelled primary action + overflow (width via `Modifier.layout`, label alpha draw) | instant width, label fade |

Scrim 0→0.24 for Speed dial / Radial / Morph. `ToggleOn`/`ToggleOff` haptics on open/close (Standard+).

### 5.7 Details entrance (M7) incl. shared element feasibility

**Feasibility verdict: available and proven in this codebase.** CMP 1.13 ships `SharedTransitionLayout`,
`Modifier.sharedElement`, `Modifier.sharedBounds` (still `@ExperimentalSharedTransitionApi`, already opted
in at `MainAppContent.kt:244`). `NavDisplay` (nav3 1.2.0) already receives `sharedTransitionScope =
this@SharedTransitionLayout` (`MainAppContent.kt:1724`) and `LocalNavAnimatedContentScope` is the
`AnimatedVisibilityScope` for each entry — the cast→person `sharedElement` already works on this path. So
poster→details needs no navigation re-architecture, only keys + two hooks.

Design of "Poster morph":
- Key: `"mew-poster-${type}-${id}-${originKey}"`. `originKey` disambiguates the same title in multiple shelves;
  it's captured by a Mew-side `MewSharedOrigin` holder when the card is clicked (reuse the existing
  `LocalPosterClickAnchor`/`posterNavigation::prepare` hook path, no `DetailRoute` field change). Details reads
  the holder for its route once, then clears it.
- Card: `Modifier.sharedBounds(rememberSharedContentState(key), animatedVisibilityScope,
  boundsTransform = { _, _ -> spring(1f, 320f) /* gentle 160 for Expressive */ }, resizeMode =
  ScaleToBounds(ContentScale.Crop), enter = fadeIn(tween(160)), exit = fadeOut(tween(160)))` on the poster
  image; details hero backdrop gets the same key. `sharedBounds` (not `sharedElement`) because 2:3 poster →
  16:9 backdrop are different content; content crossfades during the bounds spring.
- Attach the card-side modifier only when the item is on screen (skill guidance for lazy lists) and only when
  M7 = Poster morph && M12 on && intensity ≥ Standard; otherwise no modifier (zero cost).
- Mutually exclusive with upstream `posterTransitionEnabled` PosterOpenMotion: when Poster morph is active the
  Mew hook passes `LocalPosterClickAnchor provides null` so the bespoke overlay doesn't run.
- Back / predictive back: nav3 drives the same `AnimatedContent` transition with gesture progress, so the
  bounds return to the card on swipe-back; if the origin item scrolled off/was disposed, fall back to fade.
- Text/metadata: `renderInSharedTransitionScopeOverlay` not used; details content uses "Rise" after bounds
  reach 60 %.

| Variant | Entrance | Exit (back) | Reduced |
| --- | --- | --- | --- |
| Classic | today (PosterOpenMotion if enabled, else nav default + 350 ms reveal) | today | — |
| Poster morph | shared bounds poster→hero, `gentle`/`smooth` spring; content Rise starts at 60 % | reverse to card (predictive-back seekable) | fade 150 ms, no travel |
| Rise | hero fades 0→1 (220 ms); sections translate 16 dp→0 + fade, stagger 40 ms over first 6 sections, `outStrong` 300 ms | fade 160 ms | fade only, no stagger |
| Curtain | hero revealed by clip from top (0→100 % height) 360 ms `drawer` curve; content Rise after 200 ms | clip up 240 ms | fade |
| Zoom from card | existing `PosterOpenMotion` bounds path (container transform) but with Mew durations (450 ms), no background blur in Lite, content at 300 ms | reverse | fade |
| Fade | 220 ms crossfade, no transform — calm option for all intensities | 160 ms | same |

Perf: shared bounds uses lookahead layout for the two matched nodes only; the details screen must compose
within the first frame budget — content below the fold is composed lazily (it already uses LazyColumn).
Budget ≤ 2 dropped frames P90 on mid-range at open.

### 5.8 Skeleton shimmer (M10)

Reuse `SkeletonAnimationProvider` (one shared clock; already stops when no consumers / screen inactive).
Mew variants change only the draw function (all `drawWithCache` + `onDrawBehind`, progress read inside).

| Variant | Draw | Loop |
| --- | --- | --- |
| Classic | today's horizontal band sweep (2400 ms linear, root-aligned) | 2400 |
| Pulse | base↔highlight lerp 0→0.6 alpha, sine ease | 1600 reverse |
| Wave | sweep at 20° diagonal with a root-aligned phase so neighbouring placeholders form one wave | 2000 |
| Glint | thin 24 dp bright band only every 2nd cycle (calmer) | 2400 |
| Static | solid base colour, no clock subscription | none |

Reduced/Off/Lite: Static (Lite: Pulse is allowed). Skeleton → content uses M9 state transition.

### 5.9 State transitions (M9)

Applies to Mew-owned `AnimatedContent`/`Crossfade` sites and to loading→content swaps wrapped with
`MewStateSwap(targetState) { … }`.

| Variant | Enter / exit | Reduced |
| --- | --- | --- |
| Classic | per-site today | — |
| Crossfade | fade in 220 / out 160 `outStrong`, `SizeTransform(clip=false)` | 150 / 120 |
| Slide-fade | direction-aware (forward = from end, back = from start) 16 dp + fade, `smooth` | fade only |
| Blur-crossfade | crossfade + 0→6 dp blur on outgoing (API ≥ 31 RenderEffect, never Lite); else Crossfade | fade |
| Scale-fade | incoming 0.96→1 + fade, outgoing fade (no scale), `snappy` | fade |
| Instant | snap — for users who want zero lag | same |

### 5.10 Navigation transitions (M14) — non-player routes

Hook: entry `metadata = mewNavTransition()` merged into existing entry metadata (Player route untouched).
Slide (iOS push: incoming from 100 % width, outgoing −30 % + dim 0.1, `smooth`), Fade-through (out 90 ms
fade, in 210 ms fade + scale 0.92→1), Shared-axis Z (in scale 0.94→1 + fade; out scale 1→1.06 + fade),
Lift (incoming rises 24 dp + fade over a static outgoing). `predictivePopTransitionSpec` mirrors pop.
Reduced: Fade-through without scale. Mutually exclusive with Poster morph only for DetailRoute when the
shared key matched (shared transition wins; nav spec becomes fade).

---

## 6. Haptics map (M11)

Through `MewHaptics.perform(event)` → `LocalHapticFeedback.current.performHapticFeedback(type)` (CMP 1.13
`HapticFeedbackType` includes `Confirm`, `Reject`, `ContextClick`, `GestureEnd`, `GestureThresholdActivate`,
`KeyboardTap`, `LongPress`, `SegmentFrequentTick`, `SegmentTick`, `TextHandleMove`, `ToggleOn`, `ToggleOff`,
`VirtualKey`). Fire on the same frame as the visual commit (causality/harmony). Classic = upstream haptics
untouched and Mew events silent except existing `heroRefreshHapticsEnabled`.

| Event | Type | Subtle | Standard | Rich |
| --- | --- | --- | --- | --- |
| Long-press opens context menu (Mew sites) | `LongPress` | ✔ | ✔ | ✔ |
| Toggle a Mew setting / add to library | `ToggleOn` / `ToggleOff` | | ✔ | ✔ |
| Success commit (saved, rating submitted, download queued) | `Confirm` | ✔ | ✔ | ✔ |
| Failure / invalid PIN / action blocked | `Reject` | ✔ | ✔ | ✔ |
| Pull-to-refresh threshold crossed (hero refresh) | `GestureThresholdActivate` | ✔ | ✔ | ✔ |
| Sheet drag crosses dismiss threshold | `GestureThresholdActivate` | | ✔ | ✔ |
| Sheet/FAB dismissed by gesture | `GestureEnd` | | | ✔ |
| Segmented control / chip selection / tab reselect | `SegmentTick` | | ✔ | ✔ |
| Carousel snap settle, hero user swipe settle | `SegmentFrequentTick` (≤1/120 ms) | | | ✔ |
| Nav pill orb expand | `ContextClick` | | ✔ | ✔ |
| Seek scrub detents (player, Mew hooks only) | `SegmentFrequentTick` | | | ✔ |

Never on: plain taps, scroll, auto-advance, focus changes. Off = no Mew haptics (upstream ones unaffected).

---

## 7. Compatibility matrix

✔ = combines freely · ◐ = combines with the noted adaptation · ✖ = mutually exclusive (UI disables the other)

| | Intensity Off | Reduced | Lite | Native iOS tab bar | Poster morph (M7) | Recede sheet (M6) |
| --- | --- | --- | --- | --- | --- | --- |
| M2 Nav pill variants | ◐ end-state snaps | ◐ reduced forms | ◐ glass frozen while morphing | ✖ (pill not shown) | ✔ | ◐ pill recedes with root |
| M3 Hero variants | ◐ static/dissolve | ◐ → Dissolve | ◐ no Ken Burns/Depth stack | ✔ | ✔ | ✔ |
| M4 Card press | ◐ Dim only | ◐ dim/brighten | ◐ Tilt→Sink | ✔ | ◐ shared bounds starts from pressed (scaled) bounds — release spring is interrupted, which is fine | ✔ |
| M5 Carousel | ✔ (user-driven) | ✔ | ✔ | ✔ | ✔ | ✔ |
| M6 Sheets | ◐ snap open/close, drag kept | ◐ fade | ◐ no recede corners | ✔ | ✔ | — |
| M7 Details entrance | ◐ instant | ◐ fade | ◐ Zoom w/o blur | ✔ | — | ✔ |
| Upstream `posterTransitionEnabled` | — | — | — | — | ✖ (Mew disables overlay while Poster morph active) | ✔ |
| M9 Blur-crossfade | ◐ instant | ◐ fade | ✖ → Crossfade | ✔ | ✔ | ✔ |
| M10 Skeleton | ◐ Static | ◐ Static | ◐ Pulse max | ✔ | ✔ | ✔ |
| M14 Nav transition | ◐ instant | ◐ fade-through | ✔ | ✔ | ◐ DetailRoute → fade when shared key matched | ✔ |
| `heroMotionPreviewEnabled` (existing Ken Burns) | — | — | — | — | — | — |
| ↳ with M3 | M3 = Ken Burns supersedes; other M3 variants + toggle on ⇒ Ken Burns layered on top (Standard+ only) | | | | | |

---

## 8. Acceptance checklist (per variant, for QA)

Summary only — the runnable, per-variant test list with commands and thresholds is `motion/ACCEPTANCE.md`
(helper `motion/qa/mewqa.sh`).

1. Default install & upgraded install (old JSON): all Motion settings read Classic/Auto; app visually and
   behaviourally identical to the `feature/mew-enhance` base (`53ef2e3e2`) (screen-record diff of Home scroll, hero swipe, details open, sheets).
2. Toggling any setting updates live without restart; persisted after process death.
3. Developer options → Animator duration scale 0: Mew variants snap, loops stop, gestures still track.
4. Animator scale 0.5: effective intensity ≤ Reduced (Diagnostics row shows "Motion: Reduced (system)").
5. Recomposition counts flat during: pill morph, hero swipe, Ken Burns, card press, shimmer, sheet drag.
6. Macrobenchmark P90 frame time within +5 % of Classic on Home scroll / hero swipe / details open.
7. TalkBack: orb/hidden pill reachable; sheets announce pane title; no action requires a gesture only.
8. Touch targets ≥ 48 dp in every variant (orb 56 dp, FAB actions 48 dp).
9. Power-save on → Auto Lite engages (Ken Burns stops within one frame of the broadcast).
