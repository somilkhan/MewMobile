# Mew motion — acceptance tests (QA, emulator-runnable)

Owner: motion reviewer. Spec under test: `motion/SYSTEM.md` (M1–M14), amended by `motion/REVIEW_NOTES.md` and
`spec/DECISIONS.md` (binding: motion prefs live in `studio.motion` of the `mew_studio_payload` blob; intensity
default **Classic**; OS reduced motion is a clamp). Helper script: `motion/qa/mewqa.sh` (all commands below).
Test IDs are stable: `G-*` global gates, `M<n>-<variant>` per setting variant, `S-*` surface variants with motion,
`X-*` cross-cutting. A release candidate needs every **G** and every shipped-variant row green.

---

## 0. Rig

### 0.1 Devices (AVDs)

| AVD | Image | Purpose |
|---|---|---|
| **MID** | Pixel 6, API 34, Google Play image, x86_64, 4 GB RAM, Graphics = Hardware (host GPU) | Main functional + perf runs |
| **LOW** | Pixel 4 size, API 26, 2 GB RAM, launched `emulator -avd LOW -memory 2048` | Lite "Auto" (heuristic: < 3 GiB or SDK < 26 → set SDK 26 *and* 2 GB so RAM triggers it) |
| **MIN** | API 24 (minSdk), 1.5 GB | Smoke: no crash, no RenderEffect paths, fallbacks render |
| **T33** | API 33+ | RuntimeShader-gated visuals (lens/liquid glass) |
| Physical (sign-off only) | mid-tier phone, 90/120 Hz | Final perf numbers (emulator timing is indicative only) |

Never test perf with Graphics = Software (SwiftShader) — numbers are meaningless.

### 0.2 Builds

- Functional: `./gradlew :androidApp:assembleFullDebug -Pnuvio.android.distribution=full` → `PKG=com.mew.mobile.debug`.
- Perf: debug builds are non-minified/debuggable and Compose runs 2–3× slower, so **perf thresholds are always
  relative to a Classic baseline on the same build + same AVD** (§0.4). Absolute sign-off numbers come from a
  release build (`assembleFullRelease`, `PKG=com.mew.mobile`) on a physical device, or from the Macrobenchmark
  run (§0.5).
- Baseline build for "looks like today": `feature/mew-enhance` @ `53ef2e3e2` (pre-Studio), same flavor.

### 0.3 State & toggles

```bash
export PKG=com.mew.mobile.debug; cd motion/qa
./mewqa.sh scale 0      # "Remove animations" equivalent (all three scales 0)
./mewqa.sh scale 0.5    # → effective intensity ≤ Reduced
./mewqa.sh scale 2      # Mew durations 2× (Compose MotionDurationScale)
./mewqa.sh powersave 1  # Auto → Lite
./mewqa.sh haptics 0    # system touch feedback off
./mewqa.sh talkback on
./mewqa.sh reset
```
All system toggles must take effect **without restarting the app** (live `ContentObserver` / broadcast). The
Diagnostics row "Motion" (SYSTEM §8.4) must show the resolved state, e.g. `Motion: Reduced (system)` /
`Lite (battery saver)` — QA reads it instead of guessing.

Haptics on emulator: there is no physical buzz; verify with `./mewqa.sh haptlog` (API 31+ lists recent
vibrations with timestamps/usage). If the emulator records nothing even for upstream long-press, verify haptic
rows on the physical device.

### 0.4 Perf protocol (gfxinfo)

1. Warm up: open the screen, scroll once end-to-end so images are cached, return to top.
2. `./mewqa.sh perf <name> <scenario…>` — resets `dumpsys gfxinfo $PKG`, runs the scripted gesture, appends
   `name,frames,janky,janky_pct,p50,p90,p99,slow_ui` to `results.csv`.
3. Run **3 reps**, take the median. Always run the **Classic** baseline in the same session.

Standard scenarios (MID, 1080×2400):

| ID | Scenario | Command |
|---|---|---|
| P-HOME | Home vertical scroll | `perf home-<v> scroll 12` then `scrollup 12` |
| P-HERO | Hero swipes | `perf hero-<v> hswipe 0.25 8` |
| P-ROW | Shelf flings | scroll so a row is at ~62 % height, `perf row-<v> hswipe 0.62 10 120` |
| P-DET | Details open/back ×5 | manual taps on 5 posters (or UIAutomator), recorded with `perf det-<v> idle 25` |
| P-SHEET | Sheet open/drag/dismiss ×5 | manual, `perf sheet-<v> idle 20` |
| P-IDLE | Ambient idle | `./mewqa.sh idle 10` with the screen untouched |

**Pass thresholds (emulator, relative):**
- `janky_pct` ≤ Classic + **3 pp** and ≤ **12 %** absolute (MID); ≤ Classic + 5 pp (LOW with Lite).
- `p90` ≤ Classic + **2 ms**; `p99` ≤ Classic + **8 ms**; `slow_ui` ≤ Classic × 1.2 (UI-thread regressions are
  almost always per-frame recomposition).
- **Idle loops (P-IDLE):** a screen with no running ambient motion renders ≈ 0 frames. Pass = `idle_frames ≤ 5`
  whenever the spec says a loop must be stopped (Off / Reduced / Lite / off-screen / backgrounded). When a loop
  *should* run (e.g. Ken Burns at Standard), frames ≈ 60/s and `janky_pct ≤ 5 %`.
- Physical release-build sign-off: `janky_pct ≤ 5 %` on P-HOME/P-HERO/P-ROW, P90 ≤ one frame budget.

### 0.5 Recomposition + Macrobenchmark

- **Recomposition (required for every row marked RC):** Android Studio Layout Inspector → *Show Recomposition
  Counts* on MID (debug build). Reset counts, perform the gesture for ~5 s, read the counter of the named
  composable. Pass = count increases only on discrete state changes (page settled, tab changed, open/close),
  **never ~1 per frame**. Rule of thumb: during a 5 s continuous gesture the count rises by ≤ 5.
- **Macrobenchmark (CI / sign-off):** `baselineprofile` module already depends on `benchmark-macro-junit4`
  1.5.0. Add `FrameTimingMetric` tests for P-HOME/P-HERO/P-DET with the Studio blob preset to each variant;
  pass = `frameDurationCpuMs` P90 within **+5 %** of Classic (SYSTEM §3.5).

### 0.6 Visual evidence

`./mewqa.sh record <id> 15` for every row with "REC". Review frame-by-frame (e.g. `ffmpeg -i rec/x.mp4
-vf fps=60 frames/%04d.png` or a video player with frame-step). Typical checks: no frame where an element
appears from scale 0, no single-frame jump at gesture release, no flash of the Classic layout.

---

## 1. Global gates (must all pass)

| ID | Do | Expect | Perf / evidence |
|---|---|---|---|
| G-1 Default = today | Fresh install of the Studio build and of the baseline build; same account/content. Record Home scroll, hero swipe ×3, open/close details, open a poster sheet. | Side-by-side recordings identical in layout, timing and easing. Studio motion page shows every setting at **Classic** (M12 on, M13 Auto). | REC both. P-HOME/P-HERO within noise (±1 pp) of baseline build. |
| G-2 Upgrade | Install baseline, change some upstream + Mew Enhanced settings, upgrade to Studio build. | All previous settings intact; Motion = Classic; no "reset" of Mew settings. | — |
| G-3 Persistence | Change every M-setting to a non-default, `adb shell am force-stop $PKG`, relaunch. | All values kept; behaviour applies on first frame (no Classic→variant flash). | REC first 3 s. |
| G-4 Live apply | Change intensity Standard ↔ Expressive ↔ Off while Home is open (split/pinned preview). | Takes effect immediately, no restart, no crash; running animations retarget, don't jump. | — |
| G-5 Lenient decode | (unit test `MewStudioSettingsSerializationTest`, QA verifies result) Backup import containing `"intensity":"turbo"`. | Intensity falls back to Classic; **all other** Studio and Mew Enhanced settings unaffected. | — |
| G-6 Scale 0 clamp | Set M1 = Expressive + several variants. `scale 0` (app open). | Diagnostics: `Off (system)`. Variants show **end states**, transitions snap; drags/scroll/pager still track 1:1; no loops (P-IDLE ≤ 5 frames). `scale 1` restores Expressive live. | P-IDLE. |
| G-7 Scale 0.5 | `scale 0.5`. | Diagnostics `Reduced (system)`; Reduced forms (§2) visible. | — |
| G-8 Scale 2 | `scale 2`, M1 Standard. | Mew transitions visibly ~2× slower (sheet, details entrance); custom clocks (nav jelly, Ken Burns) also slowed or snapped — none run at 1× (AUDIT #7). | REC sheet open at 1 and 2. |
| G-9 Follow device toggle | Comfort › "Follow device motion settings" **off**, `scale 0.5`. | Mew no longer clamps to Reduced for 0.5 (durations still scaled). With `scale 0` animations still snap (cannot be overridden). | — |
| G-10 Battery saver | M13 Auto, M3 Ken Burns, M1 Standard. `powersave 1`. | Within ~1 s: Diagnostics `Lite (battery saver)`; Ken Burns stops (P-IDLE ≤ 5); Tilt→Sink, Wave/Glint→Pulse, blur-crossfade→crossfade. `powersave 0` restores. M13 Full ignores battery saver; M13 Lite always Lite. | P-IDLE. |
| G-11 Low RAM | LOW AVD, M13 Auto. | Diagnostics shows Lite; intensity capped at Standard even if Expressive chosen. | P-HOME on LOW: Lite vs Classic ≤ +5 pp. |
| G-12 Haptics off (system) | `haptics 0`, M11 Rich, trigger events of §2 M11. | No vibrations recorded (`haptlog`). | — |
| G-13 TalkBack | `talkback on`, Home + details + sheets with motion variants. | Auto-advance (hero, E5 ticker, B2 strip) stops; hidden/minimized nav reachable and announced ("Navigation, Home, double-tap to expand"); sheets announce pane title; focus returns to trigger on close; no action is gesture-only. | — |
| G-14 Font 2.0 | `font 2.0`, nav variants + sheets. | No clipped labels mid-animation; orb/targets ≥ 48 dp; pill label collapse doesn't overlap icons. | Screenshot. |
| G-15 Preview isolation | Open Motion page; observe tiles and pinned preview. | Tiles are static (no loops, no haptics, P-IDLE with only tiles visible ≤ 5 frames); only the pinned preview animates; "Replay motion" replays entrance at the user's intensity (snaps at Off). | P-IDLE. |
| G-16 Rotation / process death mid-animation | Rotate during sheet open, details entrance, nav fold. | Ends in a correct settled state, no stuck half-collapsed pill or scaled root. | — |

---

## 2. Per-setting, per-variant tests

Common to every row unless stated: **Off** → end state, no animation; **Reduced** → the "Reduced" column;
**Expressive** → noted extras. "RC" = recomposition check (§0.5) required. "REC" = record and frame-review.

### M1 Motion intensity — `Classic / Off / Reduced / Standard / Expressive`

Test with a fixed bundle: M2 Hide on scroll, M3 Parallax depth, M4 Lift, M6 Spring sheet, M7 Rise.

| ID | Do | Expect |
|---|---|---|
| M1-Classic | Bundle set, intensity Classic. | Each opted-in variant runs at **Standard** values capped by system signals (SYSTEM §3.2); nothing not opted-in changes. |
| M1-Off | Intensity Off. | Pill hides/shows instantly on scroll direction; hero swipes still drag 1:1 but layers don't parallax-animate after release (snap to settled); sheet appears instantly, drag-to-dismiss still works. P-IDLE ≤ 5. |
| M1-Reduced | Intensity Reduced. | Opacity-only ≤ 150 ms everywhere; no parallax, tilt, bounce, Ken Burns; poster morph → fade. |
| M1-Standard | Intensity Standard. | Spec values (spot-check: sheet settles without visible overshoot; Lift ~1.03). |
| M1-Expressive | Intensity Expressive. | Visible extras: sheet/return springs overshoot slightly; card Lift ~1.05 / −4 dp; staggers on; carousel focus scale. On LOW (Lite) behaves as Standard. |

### M2 Nav pill scroll behaviour

Scenario: Home list; slow drag 3 cm, fast fling, reverse fling, scroll to top, tap near bottom edge.
Applies only with the floating pill (upstream style ≠ Classic, position Bottom, not iOS native tabs);
otherwise tiles show "Needs bottom floating bar" (verify).

| ID | Expect (Standard) | Reduced | Perf |
|---|---|---|---|
| M2-Classic | Identical to baseline (labels collapse at ~60 px, 300 ms). | — | Baseline row. |
| M2-Shrink | Labels fade and pill narrows **following the finger** (stop mid-drag → pill stays half); on release settles to nearest end using fling direction (fast short fling still collapses). Any upward scroll ≥ 8 dp starts expanding. At list top always expanded. | Threshold snap, labels alpha only, width unchanged. | RC (`NavigationBar`/pill ≤ 5 per 5 s drag). P-HOME ≤ +3 pp. REC. |
| M2-Hide | Pill slides down off-screen 1:1 with scroll (incl. bottom inset), fades over last 30 %; returns on up-scroll ≥ 24 dp or tap in bottom 48 dp strip. Content behind is tappable when hidden. | Fade 150 ms, no slide. | RC. REC. |
| M2-Orb | Pill folds into a 56 dp orb with **current tab icon** (two layers: pill fades/scales toward the orb, orb fades in from 0.6 — never a clipped half-tab, REVIEW A2). Tap orb → expands (`snappy`), haptic `ContextClick` (M11 Standard+). TalkBack: orb announced, focus into bar expands it. Disabled + caption when nav style = Orb (hard incompatibility). | Crossfade pill↔orb. | RC. REC (frame-check no clipped tab). Orb hit target ≥ 48 dp. |
| M2-Recede | While scrolling pill scales 0.92, alpha 0.72, +6 dp, glass→solid; restores 900 ms after scroll stops or on up-scroll. | Alpha 1↔0.8 only. | P-HOME. |
| M2-Pinned | Pill never changes on scroll; labels always visible. | Same. | — |
| M2-glass | (T33, Liquid glass on) any morphing variant. | Solid surface while moving, glass back on settle; no shimmering/resampling artifacts. On API < 33 always solid while moving. | P-HOME ≤ +3 pp. |

### M3 Home hero transition

Pre-req: AUDIT #1–#3 fixed (W0). Scenario: user swipe ×3 slow (stop at half), ×3 fast; wait for one
auto-advance (5.5 s); scroll hero 60 % away and back. Inert when upstream hero = Card or trailers on (banner
shown — verify).

| ID | Expect (Standard) | Reduced | Perf |
|---|---|---|---|
| M3-Classic | Identical to baseline. | — | Baseline. **RC on `MewHomeHeroSection`: ≤ pages settled + 2 during 5 s of swiping (regression test for AUDIT #3).** |
| M3-Dissolve | Artwork doesn't travel; crossfades with drag fraction (half-swipe = half blend); text fades in over the last half, ≤ 12 dp move. | Same, no text translate. | RC. P-HERO ≤ +3 pp. |
| M3-Parallax | Background, title/logo, buttons move at visibly different speeds (0.06/0.18/0.30); no edge gaps (artwork scaled 1.08). | → Dissolve. | RC. P-HERO. |
| M3-Wipe | Incoming art revealed by a hard edge from the swipe side, tracking the finger; auto-advance wipes over ~600 ms ease-in-out. | → Dissolve. | P-HERO (no offscreen layer → no extra jank). |
| M3-Depth | Outgoing recedes (0.92, alpha 0.4, corners → 24 dp) as incoming slides over. Lite → Dissolve. | → Dissolve. | P-HERO; LOW with Lite = Dissolve. |
| M3-KenBurns | Idle: slow zoom to 1.06 + small pan over ~14 s, direction alternates per title; page change continues from current scale (no jump). Stops when: hero ≥ 60 % scrolled away, details opened, app backgrounded, Off/Reduced/Lite. | Static frame. | **P-IDLE** on Home top: ~60 fps, janky ≤ 5 %; hero scrolled away: ≤ 5 frames. **RC: `MewHomeHeroSection` count flat during 10 s idle (AUDIT #1).** |
| M3-scroll | Any non-Classic variant: vertical scroll → bg translates 0.3×, content fades over first 60 % of hero. | Content alpha only. | RC (AUDIT #2): hero count flat during scroll. |
| M3-haptic | M11 Rich: user swipe settle → one `SegmentFrequentTick`; auto-advance → none. | — | haptlog. |

### M4 Card press / focus feedback

Scenario: tap-and-hold a poster 1 s, release; press then drag finger off (cancel); press while a row is
flinging; tap quickly ×5; keyboard/D-pad focus (`adb shell input keyevent KEYCODE_TAB` / DPAD) on MID.
Cards: Home poster, shelf, landscape/continue watching.

| ID | Expect (Standard) | Reduced | Perf |
|---|---|---|---|
| M4-Classic | Ripple only (baseline). | — | Baseline. |
| M4-Sink | Down → 0.97 quickly; release → 1.0 with no overshoot; cancel retargets from current scale (no jump). Starting a scroll on a card does **not** visibly press it (tap-timeout delay). | Dim 8 % instead of scale. | RC: row composable count flat while holding/releasing. P-ROW ≤ +2 pp. |
| M4-Lift | Scale 1.03, shadow grows, −2 dp; release returns. Expressive 1.05/−4 dp. | Brighten 6 %. | Same. |
| M4-Tilt | Tilts toward the press point (≤ 4°), returns with spring. Lite → Sink. | Dim, no tilt. | Same; LOW = Sink. |
| M4-Glow | 2 dp accent ring fades in, slight 0.985 scale; ring fades 160 ms on release; focus shows ring. Ring contrast visible on light and dark posters. | Ring instant, no scale. | Same. |
| M4-Dim | 12 % dark overlay, no transform; fade 100 ms. | Same. | Same. |
| M4-quick | Rapid taps ×5 on any variant. | Each tap navigates; animations never queue or lag behind input. | REC. |
| M4-morph | M4 any + M7 Poster morph. | Morph starts from the **pressed** bounds smoothly (no snap back to 1.0 first). | REC. |

### M5 Carousel snapping

Scenario: short fling, long fling, slow drag + release without velocity, fling to the end, RTL language
(`adb shell setprop persist.sys.locale ar` not required — use app language Arabic if available).

| ID | Expect | Perf |
|---|---|---|
| M5-Classic | Free fling (baseline). | Baseline. |
| M5-Start | Always lands with an item aligned to the start padding; RTL aligns to the right. | P-ROW ≤ +2 pp. |
| M5-Center | Lands centred with ~24 dp neighbour peek; Expressive: neighbours 0.94 / 0.7 alpha (RC: row count flat during fling). Reduced: no focus scale. | P-ROW; RC. |
| M5-Paged | Exactly one page per fling regardless of velocity; slow drag past 50 % moves one page. | P-ROW. |
| M5-Momentum | Long flings travel far but always stop item-aligned; no visible "correction hop" at the end. | P-ROW; REC (frame-check last 10 frames). |
| M5-haptic | M11 Rich: one tick per settle, never more than 1 per 120 ms. | haptlog. |
| M5-ignored | Row styles that define their own snapping (Centre peek row, Wall) ignore M5 (IA §5.6). | — |

### M6 Sheet presentation (animation only; sheet *layout* lives in Sheets category)

Scenario on poster quick menu + a settings sheet: open, drag down 30 % and release (returns), drag 45 %
(dismisses), quick flick down from 10 % (dismisses), flick up after dragging down (cancels), back gesture,
tap scrim. Player sheets must stay Classic (verify in player).

| ID | Expect (Standard) | Reduced | Perf |
|---|---|---|---|
| M6-Classic | Baseline Material sheet. | — | Baseline. |
| M6-Spring | Opens on `sheet` spring (no visible overshoot at Standard), scrim tied to position (dragging dims less); dismiss rules as scenario; rubber-band above top. M11 Standard: threshold tick when crossing dismiss point; Rich: `GestureEnd` on dismiss. | Fade 150 ms + 8 dp. | P-SHEET ≤ +3 pp. RC on sheet host during drag. |
| M6-Recede | Spring + app behind scales 0.94, +8 dp, corners 16 dp, scrim 0.32; nested sheet pushes the first back further; never when the player is behind. | Scrim only. | P-SHEET ≤ +3 pp (one full-screen layer); REC. |
| M6-Float | 12 dp inset, 28 dp corners, opens ~220 ms, closes ~180 ms. | Fade 150 ms. | P-SHEET. |
| M6-Anchored | Menus grow from the tapped card/button (origin visible in REC), 0.94→1 + fade. Falls back to Spring when origin unknown. | Fade. | REC. |
| M6-FadeScale | Centred 0.96→1 + fade, 200/150 ms. | Fade. | — |
| M6-a11y | Any variant with TalkBack. | Pane title announced; focus into sheet; scrim has "Dismiss" action; focus back to trigger. | — |

### M7 Details entrance

Scenario: open details from Home hero button, a shelf poster, search result, cast→person (existing shared
element must still work); back via button, system back, **predictive back** (MID API 34: enable in developer
options, swipe slowly, cancel half-way, then complete). Open the same title from two different shelves.

| ID | Expect (Standard) | Reduced | Perf |
|---|---|---|---|
| M7-Classic | Baseline (PosterOpenMotion if upstream poster transition on, else default). | — | Baseline P-DET. |
| M7-Morph | Poster grows into the details hero (bounds spring, content crossfades); morph starts from the shelf actually tapped (two-shelf test); details content rises at ~60 %. Back/predictive back returns to the card and tracks the swipe; cancel returns to details. If the origin card scrolled away → fade. Upstream poster-open overlay does **not** also play. M12 off → behaves as Fade. | Fade 150 ms. | P-DET: ≤ 2 dropped frames P90 per open on MID release; emulator ≤ Classic + 3 pp. REC. |
| M7-Rise | Hero fades in 220 ms; first 6 sections rise 16 dp with 40 ms stagger. | Fade, no stagger. | P-DET. RC on details root (no per-frame). |
| M7-Curtain | Hero revealed top→bottom ~360 ms, content rises after 200 ms; back clips up 240 ms. | Fade. | P-DET. |
| M7-Zoom | Container transform from card (existing path) at Mew timing ~450 ms; Lite: no background blur. | Fade. | P-DET; LOW. |
| M7-Fade | 220 ms crossfade in, 160 ms out at all intensities above Off. | Same. | — |
| M7-player | Play from details (any variant). | Player opens with today's transition; no morph into the player (REVIEW D3). | — |

### M8 FAB expand (Mew AI assistant FAB; CloudStream FAB is cs3-only — run there when merged)

Scenario: open, tap an action, reopen and close via scrim, open + back gesture, open with TalkBack.

| ID | Expect | Reduced |
|---|---|---|
| M8-Classic | Baseline. | — |
| M8-SpeedDial | Actions rise bottom-first, 30 ms stagger, icon rotates 45°; close reverses without stagger; scrim 0.24. | Fade all at once. |
| M8-Radial | Actions on 90° arc (radius 96 dp) spring out from the FAB; no action overlaps another's 48 dp target; arc opens away from screen edge. | Fade at final positions. |
| M8-Panel | FAB morphs into a 280 dp panel anchored to its corner; content crossfades at ~40 %. Back collapses into the FAB. | Crossfade. |
| M8-Pill | FAB widens into a labelled pill; label never clips mid-animation at font 2.0. | Instant width, label fade. |
| M8-haptic | M11 Standard+: `ToggleOn` open / `ToggleOff` close. | — |
| M8-perf | Open/close ×10: janky ≤ Classic + 3 pp; minimum entry scale ≥ 0.85 (frame-check). | — |

### M9 State transitions (loading→content, tab content swaps)

Scenario: cold-open Home with network throttled (`adb shell svc wifi disable` then enable after 3 s, or
emulator network speed "EDGE"), switch details tabs, toggle library filters.

| ID | Expect | Reduced |
|---|---|---|
| M9-Classic | Baseline per site. | — |
| M9-Crossfade | 220 in / 160 out; no size jump (container keeps size, `clip=false`). | 150/120. |
| M9-SlideFade | Forward from end, back from start, 16 dp; direction correct in RTL. | Fade. |
| M9-Blur | API ≥ 31: outgoing blurs slightly while fading; API < 31 and Lite → plain crossfade (verify on MIN/LOW). | Fade. |
| M9-ScaleFade | Incoming 0.96→1 + fade; outgoing fade only. | Fade. |
| M9-Instant | Content swaps with no animation at all intensities. | Same. |
| M9-perf | Tab switch ×10 on details: janky ≤ Classic + 3 pp; Blur variant only one blurred layer at a time. | — |

### M10 Skeleton style

Scenario: clear app cache (`adb shell pm clear $PKG` — **re-login needed**, or use a fresh profile), open
Home with throttled network, observe 10 s, then P-IDLE while still loading.

| ID | Expect | Perf |
|---|---|---|
| M10-Classic | Baseline sweep. | Baseline P-IDLE. |
| M10-Pulse | All placeholders breathe together (or with small per-card phase offset), 1.6 s. | P-IDLE janky ≤ 5 %; RC: placeholder composables flat (one shared clock). |
| M10-Wave | Diagonal sweep continuous across neighbouring placeholders (one wave, not each its own). Lite → Pulse. | Same. |
| M10-Glint | Thin band every 2nd cycle. Lite → Pulse. | Same. |
| M10-Static | No animation; P-IDLE ≤ 5 frames. | ≤ 5 frames. |
| M10-clamp | Any variant at Off/Reduced. | Static; ≤ 5 frames. |
| M10-handoff | Content arrives. | Uses M9 transition; skeleton never re-appears for already shown rows. |

### M11 Haptics level

Trigger each event of SYSTEM §6 at each level; read `haptlog`.

| ID | Expect |
|---|---|
| M11-Classic | Only upstream haptics (long-press, existing hero refresh). No Mew events. |
| M11-Off | No Mew haptics; upstream haptics unaffected. |
| M11-Subtle | Long-press, Confirm, Reject, refresh threshold only. |
| M11-Standard | + toggles, sheet threshold, segment/tab selection, orb expand. |
| M11-Rich | + gesture end, carousel/hero settle ticks (≤ 1 per 120 ms), seek detents; long-press "purr" = LongPress + SegmentTick. |
| M11-never | At Rich: plain taps, scrolling, auto-advance and focus changes produce **no** vibration. |
| M11-sync | REC + haptlog timestamps: vibration within one frame of the visual commit (sheet dismiss, toggle). |

### M12 Shared elements master switch

| ID | Do | Expect |
|---|---|---|
| M12-on | M7 Poster morph, M12 on. | Morph runs (M7-Morph). |
| M12-off | M12 off. | Details opens with Fade; cast→person upstream shared element **still works** (not Mew-owned). |
| M12-inert | M12 on, M7 ≠ Poster morph. | No difference from M12 off; RC/P-ROW show no cost on cards (modifier absent). |

### M13 Performance mode

| ID | Do | Expect |
|---|---|---|
| M13-Auto | MID: Full behaviour; LOW or battery saver: Lite (Diagnostics). | As G-10/G-11. |
| M13-Full | LOW AVD, Expressive. | No Lite downgrades (user override) but system scale clamps still apply. P-HOME may regress — informational only. |
| M13-Lite | MID. | All Lite downgrades (SYSTEM §3.4): no RenderEffect blur, no Ken Burns, Depth stack → Dissolve, Tilt → Sink, Wave/Glint → Pulse, single parallax layer, solid pill while morphing, Studio tiles render once to bitmap. Intensity capped at Standard. |

### M14 Navigation transitions (non-player routes)

Scenario: Home → Search → result details → person → back ×3, with predictive back slow swipe + cancel.

| ID | Expect | Reduced |
|---|---|---|
| M14-Classic | Baseline transitions. | — |
| M14-Slide | Incoming from right edge (left in RTL), outgoing moves −30 % and dims; predictive back drags it. | Fade-through without scale. |
| M14-FadeThrough | Out 90 ms, in 210 ms + scale 0.92→1. | No scale. |
| M14-AxisZ | In 0.94→1 + fade; out 1→1.06 + fade. | Fade-through. |
| M14-Lift | Incoming rises 24 dp + fade over static outgoing. | Fade-through. |
| M14-player | Opening the player keeps today's transition for all variants. | — |
| M14-morph | With M7 Poster morph and matching key, the details route uses fade (shared transition wins); no double animation. | — |
| M14-perf | Route change ×10: janky ≤ Classic + 3 pp. | — |

---

## 3. Surface variants with motion behaviour (from CONCEPTS/IA, as amended by DECISIONS D5)

Only the motion/perf aspects; look/layout acceptance belongs to the surface owners.

| ID | Variant | Do | Expect | Perf |
|---|---|---|---|---|
| S-NavOrb | Nav style "Orb" (resting orb, fans out) | Tap orb, choose tab; tap outside; back. | Fan-out uses Radial spec (25–30 ms stagger, from 0.85); M2 Minimize-to-orb greyed out with reason. | RC. |
| S-NavContext | Nav "Context stack" sub-pill | Switch tabs ×5. | Sub-pill rises ~260 ms / hides ~180 ms; remembered sub-filter per tab; no layout jump of content. | P-HOME. |
| S-NavDuo | Split search circle | Tap search circle. | With M12 on and ≥ Standard: circle morphs into the search field (shared bounds); else fade-through. | REC. |
| S-HeroMarquee | Hero "Marquee" | First launch only. | One-time 8 dp swipe nudge; never again after relaunch; skipped at Off/Reduced and with TalkBack. | — |
| S-HeroLogoCollapse | Hero "Logo collapse" | Scroll slowly. | Clear-logo scales/moves into the top bar following scroll 1:1 (no font-size animation, no relayout). | RC on hero/top bar flat during scroll. |
| S-HeroDeck | Deck (if shipped) | Throw cards left/right fast & slow, catch a card mid-flight. | 1:1 drag with rotation; release projects with velocity; card can be caught mid-animation; vertical drags scroll the list (tap = details). | P-HERO. |
| S-HeroMosaic | Mosaic | Idle 30 s. | Tile crossfades staggered (never all at once); none at Off/Reduced. | P-IDLE janky ≤ 5 %. |
| S-DetFixed | Details fixed backdrop + frosted half | Scroll details. | Backdrop fixed, dim follows scroll; blur only on API ≥ 31 and static (no re-blur during scroll); API < 31 gradient. | P-DET scroll ≤ Classic + 3 pp; RC. |
| S-DetColorField | Color field | Open 3 titles in a row. | Gradient colour transitions smoothly between titles, no flash. | — |
| S-RowCentrePeek | Row "Centre peek" | Fling. | Neighbours 0.9/dim computed per frame without recomposition. | RC; P-ROW. |
| S-CardPeek | Long-press peek (Tilt peek) | Long-press, move finger, release. | Peek grows from the card (≥ 0.92 start), tilt follows finger ≤ 6° with no lag, spring back on release; purr haptic at M11 Rich. Reduced: fade-in, no tilt. | REC. |
| S-BackToTop | Back-to-top orb | Scroll 6+ viewports, tap orb. | Instant jump near top then short animated scroll; no multi-second jank burst. | `perf b2t idle 5` janky ≤ 15 % (emulator). |
| S-Ticker | Meta ticker (E5, if shipped) | Watch 15 s; tap; TalkBack on. | Cycles every 3 s; tap pauses; stops off-screen, at Reduced/Off, with TalkBack (full text in one description, no re-announce). | P-IDLE. |
| S-Immersive | Immersive chrome hide (O4, if shipped) | Idle 2 s while scrolled; TalkBack on. | Chrome fades leaving the orb at ~30 % alpha; any touch restores; disabled with TalkBack. | — |
| S-Skel-Reveal | Progressive row reveal (N3) | Cold load Home. | Rows fade in ~240 ms; already-shown rows never re-fade on return to Home. | — |
| S-Player | Player overlay variants | Show/hide controls ×10. | 150–200 ms fades, video surface never scaled/animated; gesture map unchanged. | — |

---

## 4. Cross-cutting checks

| ID | Check | Pass |
|---|---|---|
| X-1 No scale-0 entries | Frame-review REC of FAB, menus, party chat, peek, orb. | No element starts below 0.85 scale (0.92 for large surfaces) — fix also AUDIT #8 `PartyChatContent` scaleIn() if touched by Mew. |
| X-2 Interruptibility | Reverse every gesture mid-animation (sheet, pill, FAB, card press, hero swipe). | Animation retargets from the current value with velocity; no jump, no queued replay. |
| X-3 One ambient clock | Ken Burns + skeleton + ticker visible together, P-IDLE. | ≤ 1 shared clock (RC flat); stopping conditions (off-screen, background, Reduced, Lite) stop **all** loops: P-IDLE ≤ 5. |
| X-4 Background | Ambient loop running → press Home key 10 s → return. | No catch-up burst (loop resumes from current value); `dumpsys gfxinfo` after return shows no long frame > 100 ms caused by animation. |
| X-5 One live blur | Screens with frosted hero + glass chrome. | At most one RenderEffect/backdrop blur animating at a time (GPU profile bars: `adb shell setprop debug.hwui.profile visual_bars`, then restart activity — no sustained tall bars while scrolling). |
| X-6 Overdraw | `adb shell setprop debug.hwui.overdraw show` on Home with Recede/Glow variants. | No full-screen red (4×) regions caused by Mew layers. Reset with `false`. |
| X-7 Single video | Hero trailer + any autoplay card visible. | Only one video plays; starting one pauses the other. |
| X-8 Durations | Spot-check REC of chrome animations. | UI chrome ≤ 300 ms, sheets settle ≤ 400 ms (hero/ambient exempt). |
| X-9 Low-end smoke | MIN AVD: every variant once. | No crash; no RenderEffect/RuntimeShader paths executed (fallback visible). |
| X-10 Default cost | Classic everything, P-HOME/P-HERO/P-ROW vs baseline build. | Within ±1 pp / ±1 ms — the Studio provider/resolver adds no measurable per-frame cost. |

---

## 5. Reporting

Per run, attach: `results.csv` (all perf rows incl. Classic baselines), `rec/*.mp4` for REC rows,
Layout Inspector screenshots for RC rows, and a table `ID | AVD | build sha | PASS/FAIL | note`. A FAIL on any
G-row or RC row blocks the motion feature for that release; perf FAILs within 1 pp of the threshold are re-run
on the physical device before blocking.
