# Mew Studio — architecture decisions (root, binding)

Base spec = `ux/IA.md` + `ux/HOOKS.md` + `motion/SYSTEM.md`, amended by `research/REVIEW_NOTES.md`,
`motion/REVIEW_NOTES.md` and the rulings below. Where documents disagree, THIS file wins.
Concept details (dp, roles, visuals) come from `research/CONCEPTS.md`.

## D1 Storage
IA §7 option C: separate `MewStudioSettings` blob, key `mew_studio_payload`, lenient per-section decoding,
lenient enums with stable `@SerialName`s, `schemaVersion`. Motion settings live in `studio.motion`
(no flat motion fields on StoredNuvioEnhancedSettings). Legacy fields stay the source of truth for existing
looks (IA §7.3). Also add `coerceInputValues = true` (+ignoreUnknownKeys) to the existing enhanced Json and a
regression test (one unknown enum must not reset all Mew settings). No cloud sync in v1; backup superset +
preset share codes `mew1:`.

## D2 Defaults
Every enum default routes to today's code path. Motion intensity default = `Classic` (no-op). OS reduced
motion / animator scale 0 is a CLAMP applied by the resolver, not a level. A user who never opens Studio runs
no new visual code (guarded by `MewStudioDefaultsAreTodayTest`).

## D3 One provider
A single Mew hook in MainAppContent provides `LocalMewStudio` (resolved, immutable `MewStudioResolved`
incl. `MewMotionScheme`) via `staticCompositionLocalOf`-or-`compositionLocalOf` (resolver output is stable,
changes rarely). Mew composables read it; upstream composables only via one-line hooks.

## D4 Naming
Entry stays "Mew Enhanced"; hub header "Mew Studio". Presets: Classic (=Reset/default), Premiere (cinema),
Glass, Midnight (Bingr-faithful), Minimal, Gallery, Spotlight (showcase), Easy view (comfort), Lite (low-end).
No two variants share a name across categories; never "Netflix/Apple" in labels. "Today" -> "Classic".

## D5 Variants (amended counts)
Apply research REVIEW_NOTES §6.3 + motion REVIEW blockers: fold Balanced/Cinematic/Info-rich into the legacy
"Mew banner" tile with a Content knob; add Marquee (Bingr), Editorial, Logo collapse heroes; add Bingr
fixed-backdrop + frosted-half details hero and Color field; cut nav "Sliding thumb", labels knob (upstream
has it) and side-rail (gesture-exclusion limit); add nav Context stack; Top-10/Ranked is a ROW treatment;
add meta-line card + chip-filtered row. Expand-on-tap card = P2. Continue-watching, FAB, Player overlays may
ship fewer than 5 with justification.

## D6 Order of work (waves)
W0 (now, small, separate commits): lenient JSON; MewHomeHeroSection composition-read perf fix (motion AUDIT
#1–3); string placeholder fix (done 53ef2e3e2).
W1 Foundation: Studio blob/repo/resolver/registry/presets/share codes/snapshots; motion tokens + scheme +
expect/actual system signals; hub v2; page template (pinned preview, hold-compare, split, reset+undo);
variant picker component; backup superset; dead-option triage (wire where data exists, otherwise hide with a
recorded reason — never leave a lying toggle).
W2 Surfaces in parallel: (a) Home hero + rows/cards + skeletons + nav pill + FAB; (b) Details hero/metadata/
body/cinematic + sheets/menus + player look overlays + search/browse.
W3 Typography/density, Effects, Comfort & accessibility, Motion category page, presets wired end-to-end.
W4 QA loop on device (emulator harness), fixes, docs, before/after screenshots.

## D7 File ownership (no two agents edit the same file)
- foundation: `features/settings/**` (incl. new `features/settings/mew/studio/**`), `core/ui/mew/**` (new:
  tokens, motion, locals, shared studio components), storage actuals `NuvioEnhancedSettingsStorage.*`, backup
  files, `SettingsModels.kt` (one block of new SettingsPage entries), MainAppContent provider hook,
  `values/strings_mew_studio.xml`.
- home: `features/home/**`, nav/app-shell Mew files (`mew/MewAppShellCompat.kt`, new `core/ui/mew/nav/**`
  is NOT theirs — put nav variants in `features/home/mew/nav/**` or `mew/nav/**`), `MainTabsDestination`
  nav hook, catalog/card hooks named in HOOKS.md, library sections for dead options,
  `values/strings_mew_home.xml`.
- details: `features/details/**`, `features/player/**` Mew overlay files, `features/search/**`,
  `NuvioModalBottomSheet` hook, `values/strings_mew_details.xml`.
- Category pages: foundation provides the template + picker + row components; each surface agent writes
  ITS category pages' content in its own area (`features/home/mew/studio/*Page.kt`,
  `features/details/mew/studio/*Page.kt`) and its option-registry list; foundation's hub/router calls them
  through a small interface it defines first.
- Section models: foundation writes the initial section classes (one file per section under
  `features/settings/mew/studio/model/`), then ownership of `MewStudioHero.kt`, `MewStudioRows.kt`,
  `MewStudioNav.kt` passes to home and `MewStudioDetails*.kt`, `MewStudioSheets.kt`,
  `MewStudioPlayerLook.kt` to details. Root `MewStudioSettings.kt` stays foundation's; ask foundation for
  root changes.

## D8 Branches & CI
`feature/mew-enhance` = integration branch for design work (root merges into it). Agent branches:
`feature/mew-enhance-foundation`, `-home`, `-details` (worktrees /home/user/workspace/wt-<area>).
Push your branch, then `gh workflow run mew-cloudstream-build.yml --repo somilkhan/MewMobile --ref <branch>`
and watch it. Merge `origin/feature/mew-enhance` into your branch (never rebase) when root announces a new
integration point. CloudStream code lives on `cs3` only — don't touch CloudStream files.

## D9 Quality bars
Phase-correct animation (lambda modifiers / graphicsLayer, no per-frame recomposition); max one live blur
on screen, none per list item; API<31 fallbacks; 48dp targets; TalkBack semantics; reduced-motion clamp;
no mock data (previews use real loaded content or skeleton silhouettes); every option functional + persisted
+ tested; Robolectric/host tests where feasible; commit messages conventional with the Perplexity trailer.
