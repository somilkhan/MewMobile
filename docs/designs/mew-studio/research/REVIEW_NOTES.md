# Research review: UX (AUDIT, HOOKS) and Motion (AUDIT, SYSTEM, SNIPPETS) vs research/CONCEPTS.md

Reviewer: design researcher. Read: `ux/AUDIT.md`, `ux/HOOKS.md`, `motion/AUDIT.md` (§1–3), `motion/SYSTEM.md`,
`motion/SNIPPETS.md` (§1 persistence, §3–6), `ux/IA.md` (landed mid-review; reviewed in §6).

## 0. Branch check (owner change: worktree is now `feature/mew-enhance`)

- Both audits are pinned to `063c33023`, and **that commit is not an ancestor of the current `feature/mew-enhance` HEAD**
  (`53ef2e3e2`). UX and Motion should re-verify their line numbers on this branch. I spot-checked the paths that drive
  my concepts, and all of them exist on `feature/mew-enhance`:
  - Nav and glass: `FloatingNavigationBar`, `NavigationBar`, `glass/LiquidGlass`, `jelly/JellyMotion`.
  - Home hero: `HomeHeroSection`, `mew/MewHomeHeroSection` (the private `HomeHeroVisualStyle` enum is still at l.174).
  - Settings and cards: `HomeCatalogSettingsRepository`, `NuvioEnhancedSettingsRepository`, `PosterCardStyleRepository`,
    `PosterLift`, `ArtworkDominantColor`.
  - Details: `MetaScreenSettingsRepository`, `CinematicDetailHeader`, `DetailHero`, `DetailFloatingHeader`.
  - Concierge data: `HomePremiumModels`, `HomePremiumSections`, `MewProfileInsights`.
  - Settings UI and FABs: `MewSettingsHub`, `MewLivePreviewStage`, `MewCloudStreamHomeFab`, `MewAiAssistantFab`.
- **cs3-only in CONCEPTS.md:** none of the cited files. Anything that presumes the CloudStream hub/FAB/home-hero
  *fixes* is cs3-only. That covers M5 "Merge into Nav" when the merged action is the CloudStream action, and
  CloudStream thumbnails as the motivation for G3. The concepts still apply on this branch, but they must not
  depend on CloudStream behaviour until cs3 is merged.
- Device fact noted: the hub header showed a literal "%d new", fixed in `57a4d5bde` (the current HEAD subject
  `53ef2e3e2 fix(strings): positional placeholders…` is the same fix lineage). It's more evidence for UX AUDIT L4:
  no hard-coded or format-fragile summary strings in the new Studio hub.

## 1. Verdict in one paragraph

The three docs fit together better than I expected. UX HOOKS gives exactly the seams my variants need: one
`LocalMewStudioStyle`, wrap-don't-edit hooks and a zero-upstream-line hero. The Motion system is a better-grounded
version of my K2/K12 knobs and Signature 2/3. The main problems are (a) **duplication**: about a third of my
shared knobs and several variants re-expose options upstream already owns (UX AUDIT §7), (b) **two
selectors for the same thing** where my structure categories (O scroll chrome, P sheets, N skeletons, M FAB) collide with
Motion's M2/M6/M10/M8, and (c) **naming collisions** ("Cinematic", "Classic"). Fix those and the combined set
still clears the ≥5-variants-per-surface bar for the surfaces that matter.

## 2. Cuts and merges in my CONCEPTS.md (decisions, not suggestions)

### 2.1 Shared knobs (§2)

| Knob | Decision | Why |
|---|---|---|
| K1 Glass material | **Cut.** Mew variants inherit the app's Glass UI style. | Upstream owns Glass UI and glass style (Appearance) plus nav blur/refraction (UX AUDIT §7). |
| K2 Motion level | **Replace with Motion M1 `motionIntensity`** (Classic/Off/Reduced/Standard/Expressive). | Same concept. M1 also resolves system signals and has a unit-testable resolver (SYSTEM §3.2). |
| K3 Corner family | **Cut for cards and nav.** Each Mew variant owns its radii. | Poster radius and nav corner radius are upstream settings. A second radius control would be a relabel. |
| K4 Density | **Keep only as Mew row spacing** (gutter and section gap), not card size. | Card width and height are upstream (Poster Card Style). |
| K5 Ambient Glow | Keep. Mew-only, and the strongest "uniquely Mew" motif. | n/a |
| K6 Scrim style | Keep. "Progressive blur" is gated by Motion's `allowsBlur` (API ≥31, not Lite, intensity ≥ Standard). | n/a |
| K7 Trailer autoplay | **Cut.** Read upstream hero trailer playback/delay/sound plus the existing Mew showcase preview rows (R7/R8). | Upstream Home Layout and Detail Page already own trailer, delay and sound. |
| K8 Metadata chips | Keep. Items must respect the upstream Detail Page rating toggles (overall ratings, rating map). | n/a |
| K9 Title treatment | Keep. | n/a |
| K10 Auto-advance | **Change to an interval only** ("Default (5.5 s)" / 8 s / 12 s). The on/off stays upstream `heroAutoScrollEnabled` (R14). | My default of 8 s broke "default = today". The Mew hero advances every 5.5 s (Motion AUDIT §3). |
| K11 Parallax | **Merge into M3** (hero transition). Depth comes from Parallax depth / Expressive. | Two knobs on the same layers would fight. |
| K12 Haptics | **Replace with M11 `hapticsLevel`.** | M11 has a proper event map. |
| K13 Labels | **Cut.** | Poster labels are upstream "hide labels", and nav labels are upstream nav style Adaptive / Always Expanded / Always Compact (`NavBarStyle.kt`). |
| K14 Accent source | Keep. | n/a |

That leaves 7 Studio knobs (K4 spacing-only, K5, K6, K8, K9, K10, K14) plus Motion's M1/M11/M13 as global knobs.
The compatibility matrices in CONCEPTS.md should drop the K1/K2/K3/K7/K11/K12 rows. I'll regenerate them once IA
fixes the final names.

### 2.2 Variants

| Surface | Cut / merge | Replacement or note |
|---|---|---|
| A nav | **Cut A5 Lens Tabs.** The upstream nav sheet already has lens toggles, liquid selection and the Liquid Glass tab bar. **Cut A3 Dock Rail.** Upstream nav style "Classic" is a docked bar. **Move A2 Tuck Orb into Motion M2 "Minimize to orb"**, since it's a scroll behaviour, not a layout. | Keep A1 Duo, A4 Context Stack, A6 Edge Rail. **Add A7 Avatar Split**: profile avatar as a detached 56 dp circle at the left, tabs pill at the right (Bingr uses the avatar as the profile tab). **Add A8 Radial Orb**: always a 56 dp orb, and tap/drag fans the tabs on a 100° arc (radius 96 dp, 48 dp targets). That gives 5 structural variants, and every one combines with any M2 behaviour. A2's extras (scroll-progress ring, long-press radial) become Expressive flourishes on M2. |
| A4 / A6 | **Flag.** HOOKS §3 says Mew bars must not exceed the upstream reserved height. A4's sub-pill (+42 dp) and A6 (right edge, no bottom bar) need the `MewNavReservedHeight` read in the same hook. | Keep both, and add that to their cost notes. |
| B home hero | B3 Deck already *is* a transition, so **M3 is ignored when B3 is active**. Same for B6 Mosaic (it cross-fades tiles). | Matrix: B3/B6 × M3 = ✖. |
| C cinematic | **Cut C5 Title Card.** It animates letter-spacing (layout every frame, against the SYSTEM §0.2 phase rule) and is a vestibular-heavy cold-start effect. | C keeps C1, C2, C3, C4, C6 (5 variants). **Retune C2's** Ken Burns fallback to the M3 tokens (1.00→1.06, 14 s half-cycle) instead of my 1.08/12 s, and **C1's** curtain scale 0.92 to the shared `recede` token 0.94. |
| D details hero | **D2 Poster Lift ↔ M7 Poster morph.** When D2 is active, the morph target should be D2's *poster* (2:3→2:3, `sharedElement`), not the backdrop (`sharedBounds` 2:3→16:9). That's a much cleaner morph and the best pairing in the whole set. **D6 Color Field** overlaps upstream background mode "Dominant colour" in palette but not structure (no image hero). Keep it, but **when D6 is active, hide the upstream background mode row with "Managed by Color Field"**. | Ask Motion to add the D2 target rule to SYSTEM §5.7. |
| E metadata | E4 Score Badges must read upstream "overall ratings" and "rating map" visibility, never override them. | n/a |
| F details body | **Cut F2 Segmented Tabs.** It duplicates upstream `tabLayout`, and HOOKS §5 already forces Mew body = Default when tabs are on. F5 Bottom-Sheet Details *is* an entrance, so **F5 forces M7 = Classic and M14 off for DetailRoute**. | F keeps F1, F3, F4, F5, F6 (5). |
| G poster cards | **Remove all press behaviour from G variants.** G1's "translateY −4 dp" duplicates M4 Lift, and card press belongs to M4 only. **Keep G2 Clean** even though it overlaps upstream "hide labels": it is "art-only + inset progress", which upstream lacks. When G2 is on, the upstream row reads "Forced by Clean cards". | **Scope gap:** HOOKS §2 hooks `HomePosterCard` only, so Search, Library and "More like this" keep upstream cards. Users will see ringed cards on Home and classic cards in Search. Label the category **"Home cards"** in phase 1, or plan a phase-2 hook in `NuvioPosterCard` (risk H). |
| H rows | **Remove snapping from H variants.** Fling landing belongs to M5. H1 "snap to card start" becomes just "edge bleed + header", and the snap comes from M5 Snap to start. H5 Pager Shelf stays (it's 84%-width pages, a structure), but **M5 is ignored for H5** (it's a pager). | Matrix: H5 × M5 = ✖. |
| I continue watching | Upstream owns Card/Wide/Poster CW styles (HOOKS §2 "not to touch"). **I1 Progress Underline and I3 Still+Logo are too close to upstream Wide**, so merge them into one I1. | I becomes I1, I2 Resume Overlay, I4 Compact List, I5 Spotlight Resume: **4 variants**. That's honest: CW can't support 5 non-duplicate variants without restyling upstream. |
| M FAB | **Cut my M2 Speed Dial.** It's Motion M8 "Speed dial". My M variants are *what the FAB does* (Back-to-top, Shuffle, Edge Tab, Merge into Nav). M8 is *how it expands*. | Keep both axes, but put them on one settings page. |
| N skeleton | **Merge N1 Breathing Alpha into M10 "Pulse"**, plus add Bingr's per-item stagger (below). | N keeps N2 tinted, N3 progressive reveal, N4 empty, N5 offline, which are content behaviours. The skeleton *motion* has one selector: M10. |
| O scroll chrome | **Dissolve the category.** O1 and O4 are M2 Minimize-to-orb and Hide-on-scroll. O3 lives in C4, O5 moves into D (header tint), and O2 Scroll-edge fade becomes a K6-like knob for floating chrome. | One less category. That's fine, since two selectors for "what happens on scroll" would confuse users. |
| P sheets | **Merge with M6.** P2 = M6 Floating card, P3 = Anchored pop, P5 = Recede stack. | Keep a single "Sheets" selector driven by M6. P1's visual chrome (grabber 36×4, radius 24, eyebrow title, pill actions) becomes the *look* of M6's Spring sheet. Cut P4 Full-screen Glass (a full-screen blur over a picker, the kind of jank Motion AUDIT #14 warns about). |
| Q typography | **Q1–Q4 overlap the upstream App font.** Re-scope Q to **"Display face for Mew heroes and numerals"** (hero titles, Top-10 numerals, section eyebrows only), never body text. **Replace Q5 with UX's "Respect system text size"** (AUDIT §8, capped 1.0–1.3, Advanced). | It's a real WCAG 1.4.4 fix, not a font preset. |
| R effects | **R6 None (Performance) = Motion M13 `motionPerformanceMode` Lite + R off.** Use one "Performance" control with Auto (low-RAM / power-save), not two. R5 Depth Parallax = M3 Parallax depth, so cut it. | R keeps R1, R2, R3, R4 + Performance. |
| T player | HOOKS §8: only overlay, seek and feedback variants, no layout swaps (upstream has Legacy layout + toolbar editor). **Cut T1 Glass Island, T3 Big Centre and T4 Corner Cluster.** T5 frame sampling every 2 s is a decoder read-back cost, so P2 at best. | The Player surface drops below 5 structural variants. Say so in IA, and don't pad. Seek-bar looks (hairline / capsule / chapter-segmented) can be M-risk extras. |

### 2.3 Signature motifs (CONCEPTS §1)

- **Jelly physics as house spring (0.72/420) is wrong for chips and segmented controls.** It conflicts with SYSTEM
  §2.1 ("bouncy only after a gesture with momentum", press/snappy never wobble) and the frequency gate. Keep jelly
  for the existing nav thumb (it's drag-driven) and for drag-select. Chips and segmented controls use `snappy`
  (1.0/630).
- **Purr haptic (LongPress + TextHandleMove 60 ms later)** misuses `TextHandleMove` (Motion AUDIT #16). Redefine it
  as `LongPress` at every level, adding a second `SegmentTick` at 60 ms only at M11 = Rich.
- **Ambient Glow colour tween 600 ms** is fine (non-interactive), but name it as a Motion token: reuse `cinematic`
  (550) so we don't add a 41st duration literal.
- **Tuck, don't vanish** agrees with M2's TalkBack rule. Adopt Motion's **56 dp orb** (my 48 dp was Bingr's visual
  size; 56 dp matches FAB targets and SYSTEM §8.8) and Motion's thresholds: 8 dp hysteresis, 72 dp scroll-linked
  distance, and an Apple-projection settle in place of my 10 dp/6 dp.

## 3. Conflicts with the Motion system (for the motion designer)

1. **Data model convention.** Motion SNIPPETS §1 adds *flat* `motion*` String fields on
   `StoredNuvioEnhancedSettings`. I proposed a nested `studio` object. **IA §7 decides on a separate Studio blob
   (option C) with `motion` nested inside, and I withdraw my proposal in favour of it.** It's strictly better: old
   builds never rewrite it, so it survives a downgrade; it has per-section lenient decoding and its own
   `schemaVersion`. **Motion must move its SNIPPETS §1 fields into `MewStudioSettings.motion`.** Also adopt IA's
   lenient enum serializer, not `String.toMewEnum`.
2. **Provider placement.** HOOKS provides `LocalMewStudioStyle` in `SharedCardStylesProvider`. SYSTEM provides
   `LocalMewMotion` in `MainAppContent` around `SharedTransitionLayout`. That's two hooks and two collectors of the
   same repository. **Use one `MewStudioProvider` that provides both locals**, put where HOOKS puts it (it wraps
   previews too, which Motion's live previews need).
3. **"Classic" means three different things.** In Motion it means "today's behaviour". Upstream nav style `CLASSIC`
   is the docked bar, and the existing Mew row "Classic hero banner" is the *original* banner. My V0 was also
   "Classic". **User-facing label for the no-op value everywhere: "Default".** Keep `Classic` as the code enum name
   if Motion prefers it, but strings must say "Default" (UX AUDIT §3.2: one concept, one name).
4. **"Cinematic" is used four times** today: hero display mode Cinematic, details background mode Cinematic,
   Cinematic detail header, and the motion token `cinematic`. My category C and my preset "Cinema" add two more.
   **Rename my category C to "Immersive hero" and preset "Cinema" to "Premiere".**
5. **Pulse skeleton fidelity.** Bingr's `skel` is 1.8 s ease-in-out, opacity 1→0.42→1, with **+60–70 ms
   stagger per card and +40 ms per element** (`bingr/BINGR_NOTES.md`). M10 Pulse is 1600 ms with no stagger, so it
   reads as a synchronous blink across a full skeleton screen. Suggestion: Pulse keeps the single shared clock but
   offsets phase by `index·65 ms` inside `drawBehind`. Cost stays zero extra clocks.
6. **Rise curve.** Bingr's `rise-in` is 400 ms `cubic-bezier(.16,1,.3,1)`, 12 dp. Motion's Rise is 300 ms
   `outStrong`, 16 dp. Motion's is better for frequency, so keep it, and A4's sub-pill should use `outStrong` 300 ms,
   not my 400 ms ease-out-expo.
7. **Sheet curve.** Bingr `sheet-up` 340 ms (.32,.72,0,1) = Motion `drawer`. They match, so no conflict, just confirmation.
8. **Nav thumb.** Bingr moves the thumb with an overshoot (.34,1.35,.64,1) plus a 480 ms squash keyframe. The existing
   Mew jelly is already richer, so don't copy Bingr's keyframes (keyframes are not interruptible, Motion AUDIT
   "cleared").
9. **M2 × A-variants.** SYSTEM §5.1 defines behaviours for the existing pill/jelly bar only. Each of my structural
   variants needs a defined collapsed state:
   - A1 Duo: the search circle merges into the orb.
   - A4: the sub-pill hides first, at progress 0–0.3.
   - A6 Rail: the Hide behaviour slides it to the edge tab, and Minimize to orb = ✖.
   - A7: the avatar stays and the tabs pill minimizes.
   - A8: already an orb, so M2 is ignored.
   Please add an "M2 × Mew nav variant" row block to SYSTEM §7.
10. **M7 × B/C.** A C1 Curtain, C3 Reel or B3 Deck hero card is a large tap target. Poster morph from a hero
    (16:9→16:9 backdrop) is the most natural shared-bounds case and isn't specified. Add a "hero → details" key
    (`mew-hero-${id}`).
11. **Haptics on hero settle (Rich only) vs my B3 throw purr.** OK if the throw uses `GestureEnd`, which already
    exists in the map.

## 4. Design-fidelity gaps in UX/Motion (vs the research)

1. **Previews.** UX AUDIT L2 and L3 are the biggest risk to the whole "customization" pitch. Wireframe previews
   can't show the difference between B1 Marquee and B4 Spotlight Split, or G1 and G3. Requirements:
   - Render the *real* variant composable at 0.4–0.5 scale, using cached Home items (no mock data). If nothing is
     cached, show "Open Home once to preview".
   - Selector thumbnails of at least **96×60 dp**, not my 64×40 (that was below a comfortable 48 dp target width
     for labelled tiles), arranged in a horizontally snapping row with the name under each.
   - Pinned stage, using the one-line `stickyHeader` suppression in HOOKS §12.
2. **The hub needs a visual identity.** Make "Studio presets" the first hub row: 2-column tiles showing a
   real-artwork thumbnail per preset (Default, Premiere, Glass, Midnight, Minimal, Gallery, Lite), with a
   "Modified" pill. UX AUDIT §3.7 lists no presets, no reset and no "changed from default". My preset rule
   (write concrete values + `appliedPreset`) covers all three.
3. **Data paths my concepts assume are partly dead.**
   - B5 Editorial, E6 eyebrow and G4 "NEW EP" badges use Concierge / Release Radar data. UX AUDIT §2.1 shows
     Concierge renders only on *Profile Insights* and the library Release Radar paths have zero call sites (H9,
     H12–14 ❌).
   - `HomePremiumModels` computes the data, but nothing passes it to Home today.
   - Wiring it is a Mew-owned change in the HomeScreen hero block (HOOKS §1, risk L), but **B5/E6/G4 can't ship
     before H12–H14 are wired or removed**, or we repeat the "dead toggle" problem. Mark them as "blocked by the
     UX dead-option cleanup".
4. **Sound default.** UX recommends Studio presets default to sound off. All my presets already do that.
   Confirm every preset writes `streamingShowcaseVideoPreviewSoundEnabled=false`.
5. **Reduced motion and Bingr's model.** Bingr uses `motion-reduce:animate-none` on skeletons. That matches
   Motion's Reduced → Static. Good.
6. **Low-end.** Motion's Lite definition (§3.4) is more precise than my R6. Adopt it, and make the **Lite preset =
   M13 Lite + Default visuals** rather than my mixed list.
7. **Accessibility.**
   - Motion §8 and UX §8 cover targets and TalkBack.
   - Missing from both: **artwork-tinted text contrast** for K14 and D6 Color Field. Clamp to 4.5:1 via the existing
     `detailContrastRatio`/`readableDetailContentColor`.
   - Also missing: **Top-10 numerals semantics** (`clearAndSetSemantics { "Number 1, <title>" }`). These belong in the QA checklist.

## 5. Surviving variant counts (after cuts; the ADDENDUM bar is ≥5)

| Surface | Variants (excl. Default) | Count | Meets 5? |
|---|---|---|---|
| Nav (structure) | A1, A4, A6, A7*, A8* | 5 | ✓ (plus M2 behaviours ×5) |
| Home hero | B1–B6 | 6 | ✓ |
| Immersive hero | C1, C2, C3, C4, C6 | 5 | ✓ |
| Details hero | D1–D6 | 6 | ✓ |
| Metadata | E1–E6 | 6 | ✓ |
| Details body | F1, F3, F4, F5, F6 | 5 | ✓ |
| Home cards | G1–G6 (no press) | 6 | ✓ |
| Rows | H1–H7 (no snap) | 7 | ✓ (plus M5 ×4) |
| Continue watching | I1, I2, I4, I5 | 4 | ✗, honest (upstream owns 3 styles) |
| Search | J1–J5 | 5 | ✓ (phase 2 per HOOKS) |
| Browse / Studios | K1–K5 / L1–L5 | 5 / 5 | ✓ |
| FAB function | M1, M3, M4, M5 | 4 | ✗ alone; with M8 motion ×4 it's a rich page |
| Loading & empty | N2–N5 + M10 ×4 | 4 + 4 | ✓ combined |
| Sheets | M6 ×5 (P1 look) | 5 | ✓ |
| Display type | Q1–Q4 (heroes only) + system text size | 5 | ✓ |
| Effects | R1–R4 + Performance | 5 | ✓ |
| Section headers | S1–S5 | 5 | ✓ |
| Player overlay | T2, T5 + seek looks | ≤4 | ✗, honest (HOOKS §8) |

\* New in this review: A7 Avatar Split, A8 Radial Orb (specs in §2.2). They are P1 and P2 respectively.

## 6. `ux/IA.md` review

IA is now the source of truth for category, variant and option names. Where it conflicts with CONCEPTS.md, IA
wins, except for the points below, which I'm asking UX to change. Several of my §2 cuts already match IA (F2 tabs,
player layouts, typography scope, sheets split into layout + M6 motion, Orb ✕ M2 Minimize to orb, Centre peek
ignores M5).

### 6.1 Agreements (no action)
- **Data model §7 option C** (a separate Studio blob with lenient per-section decoding). I adopt it (see §3.1).
- **Picker §4**: real composables in 112×200 / 168×96 tiles, "Needs …" captions instead of hiding, a
  radio-list fallback for TalkBack. This supersedes my 64×40 and 96×60 thumbnails.
- **Legacy write-back §7.3**: existing looks write legacy fields. This is the right way to keep "default = today" and
  downgrade safety.
- **Comfort category §5.13** and **Respect system text size** in Typography: these cover my Q5 and a11y notes.

### 6.2 Changes requested from UX

1. **Home hero picker: Balanced / Cinematic / Info rich are not structural variants.** They are content-density
   modes of the same Mew layout (`heroDisplayMode`). Under the ADDENDUM they shouldn't take three of the 11 tiles.
   Collapse them into one tile, **"Mew banner"**, with a "Content" knob (Minimal / Balanced / Info rich), which writes
   `heroDisplayMode`. The freed slots should carry research variants missing from IA:
   - **Marquee** (my B1, P0). The owner's reference site's own hero (bottom-left copy, 48 dp solid Play circle +
     glass Details/+ pills, progressive-blur bottom 55% on API 31+, 3-stop gradient below). It's currently not
     represented at all, and that's the biggest Bingr fidelity gap in IA.
   - **Editorial** (my B5, P0). Headline + reason line + 3 landscape cards, no full-bleed image. It's the only hero
     that is cheap on low-end devices besides Mosaic. Blocked by Concierge data on Home (§4.3).
   - **Logo collapse** (my C4, P0). The clear-logo pins and shrinks into the top bar on scroll. It's scroll-linked
     `graphicsLayer` only, so it's cheap.
   - Optional: **Curtain** (my C1, P1).
   - Mappings: IA Filmstrip = my B2, IA Mosaic = my B6, IA Split spotlight ≠ my B4. Keep IA's version, because it
     has no blur and the text sits on a solid surface.
   - Cut my C2 (it merges into Showcase video preview), C3 Reel (vertical pager inside LazyColumn, high risk), C6
     and B3 Deck (its value comes from motion, which M3 Depth stack mostly gives).
2. **Navigation §5.7.**
   - **"Sliding thumb" duplicates today's default.** `FloatingNavigationBar.kt` already has jelly drag-to-select
     (l.103, l.231, l.659). Cut it.
   - The **labels knob** (Always/Active only/Never) duplicates upstream nav style Adaptive / Always Expanded /
     Always Compact (`NavBarStyle.kt`), so make it a "Managed in Navigation Bar" link.
   - Verify that **Icon dock** differs from "Always Compact" by more than the tooltip. If not, cut it too.
   - Replace with **Context stack** (my A4, Bingr's contextual sub-pill with per-tab sub-destinations: Home → Movies /
     Series; Library → Watchlist / History / Downloads). It needs the reserved-height hook note from HOOKS §3.
   - Also add **Edge rail** (my A6, P2) if a 5th is needed.
   - IA Split search = my A1, Orb = my A8, Profile end = my A7. They're consistent.
3. **Details hero §5.3.**
   - Add **Fixed backdrop + frosted half** (my D1, P0). It's Bingr's details page: a non-scrolling backdrop, content
     scrolling over a dimming layer, and a frosted lower 66% on API 31+ with a gradient fallback. This is the second
     big fidelity gap.
   - Add **Color field** (my D6, P0, no image, very cheap) as the 7th tile, or replace Gallery if a cap is needed.
     When it's active, the upstream background mode becomes the "Managed by Color field" link.
   - IA Poster split ≈ D2, Centred logo ≈ D3, Immersive sheet ≈ my F5/D4.
   - **Immersive sheet must also set Motion M7 → Default and M14 off for DetailRoute** (the sheet *is* the
     entrance). Add it to the §6 hard rules.
4. **Ranked belongs to rows, not cards (§5.6).** Card style is one global value for Home, so choosing "Ranked" as
   the card style forces numerals onto every row (or the knob silently limits them), and you can't combine Ranked
   Top rows with Caption overlay elsewhere. Make it an **independent row treatment**: "Top 10 numerals" with values
   Off / Rows named Top-Trending / First row. It works with any card style except Info card. Card style then gains
   a free slot. Use it for the **Bingr meta line under the card** ("★ 6.9 · 2026 · Movie", 11 sp @50%, tabular):
   that's the most faithful Bingr card detail, and IA only has "show year".
5. **Ambient card style (§5.6 #6): perf.** `ArtworkDominantColor` extraction per poster in every LazyRow is real
   CPU (bitmap sampling per item), not just a gradient. Requirements:
   - Only use colours already cached by the details/hero paths, or extract at most once per item, off the main
     thread, keyed by URL.
   - Disable it under Lite.
   - Otherwise drop it to P2.
6. **Expand on tap (row #4)** changes tap semantics (the first tap no longer opens), which breaks the muscle memory
   of the one surface used 100+ times a day. Keep it, but:
   - Offer a TalkBack custom action "Open details" so screen-reader users get one-step access.
   - Disable M7 Poster morph from an expanded card (the origin bounds change).
   - Mark it P2.
7. **Add the Bingr chip-filtered row** (my H3) as a row style, or as a knob on Today/Spotlight first, shown only when
   the catalog exposes genre extras. It's the other Bingr signature IA lacks.
8. **Naming collisions** (AUDIT §3.2 rule, IA §0.5):
   - "Cinematic" is now a hero variant, a details hero variant, a details background mode, the cinematic header and
     the preset "Cinema". Rename the hero mode via the "Mew banner · Content" knob, and rename the preset to
     **"Premiere"**.
   - "Showcase" is both a hero variant and a preset: rename the preset **"Spotlight"**.
   - "Comfort" is both a category and a preset: rename the preset **"Easy view"**.
   - "Floating card" is both a sheet layout (§5.8) and an M6 motion value: **remove it from M6** (motion owns only
     Spring / Recede / Anchored pop / Fade-scale).
   - The picker badge says "Today" while values say "Default". Use **"Default"** everywhere.
   - The hub header "Mew Studio" vs entry "Mew Enhanced" is one concept with two names. Pick one; I'd keep "Mew
     Studio" for both, since the entry string is Mew-owned.
9. **"Follow system reduced motion" (Comfort, default on) duplicates the Motion §3.2 resolver**, which already caps
   Mew motion by system signals. Keep one owner: the resolver, with the Comfort row as its UI. Make sure the resolver
   reads the switch, rather than having two code paths.
10. **Effects §5.12.** Add a **"Progressive blur (Android 12+)"** value to "Text scrim behind hero copy" (Bingr hero
    and details both use it). The resolver must fall back to Auto below API 31 or in Lite.
11. **Presets §7.6.** IA has no preset that reproduces the reference site. Add **"Midnight"** (Bingr-faithful):
    - Marquee hero, Split search nav.
    - Dot-line meta, Fixed backdrop + frosted half details.
    - Editorial body, Top 10 numerals on Top rows, Bingr meta line on cards.
    - M10 Pulse with stagger, M5 Snap to start.
    Add **"Lite"** too: Default visuals + M13 Lite + Effects off, the one-tap answer for low-end and battery users.
    My Glass and Gallery presets fold away (Glass depends on upstream glass settings; Gallery ≈ IA Dense).
12. **Concierge on Home** (IA §5.14 "Concierge position") is the data dependency for Editorial hero, the eyebrow meta
    and "NEW EP" badges. Sequence it in IA phase 1 (Foundation), not later, or those variants stay blocked.

### 6.3 Final variant counts (IA + requested changes)

| Surface | New variants (excl. Default and existing looks) |
|---|---|
| Home hero | Peek, Split spotlight, Logo stage, Filmstrip, Mosaic, **Marquee**, **Editorial**, **Logo collapse** = 8 |
| Cinematic header | Letterbox, Theatre, Logo spotlight, Credits, Poster inset = 5 |
| Details hero | Poster split, Immersive sheet, Compact banner, Centred logo, Gallery, **Fixed backdrop**, **Color field** = 7 |
| Metadata | Dot line, Chip row, Two-tier, Icon rail, Score-first, Minimal = 6 |
| Details body | Grouped, Editorial, Accordion, Two-pane, Episodes first = 5 |
| Cards | Caption overlay, Caption strip, Art only, Info card, Ambient, **Meta line** = 6 (Ranked moved to rows) |
| Rows | Spotlight first, Centre peek, Two-row grid, Expand on tap, Wall, **Chip-filtered** = 6, plus the Top-10 treatment |
| Navigation | Split search, Orb, Profile end, **Context stack**, Icon dock (if it survives verification) or **Edge rail** = 5 |
| Sheets / Quick menu | 5 / 4 (+Today) |
| Player look | status 5, seek feedback 4 (overlays only; honest) |
