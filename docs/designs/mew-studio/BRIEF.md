# Mew Studio — shared brief for all agents

## Mission (owner's words, condensed)
Expand **Mew Enhance** (Settings → System → "Mew Enhanced", code: `NuvioEnhanced*` + `features/settings/mew/`)
into a powerful, OPTIONAL customization system with a premium, Apple-level feel. Design reference:
https://bingr.st/home (inspiration only — never copy literally; translate into native Android/Compose).

Hard scope rules (non-negotiable):
- NOT a MewMobile-wide redesign. Default experience must look exactly like today unless the user opts in.
- New visual concepts (nav pill, hero designs, details-page variants, card styles, motion) are user-selectable
  options/presets inside Mew Enhance wherever practical.
- Minimum divergence from upstream (luqmanfadlli/NuvioMobile-Enhanced). Mew-only code goes in
  `features/<feature>/mew/*.kt` (upstream package); upstream files only get one-line `// Mew hook` calls
  (ADR 0003, MEW_INTEGRATION.md). Never rename `nuvio` identifiers. User-visible text says "Mew".
- Backward compatible: existing stored settings (`StoredNuvioEnhancedSettings`, kotlinx-serialization JSON)
  must keep loading; new fields need defaults; migrate safely.
- At least 5 genuinely useful new options per suitable existing category (Home, Hero, Details, Player, App,
  + new categories we discover such as Navigation, Cards, Motion, Sheets, Typography/Density, Effects).
  No filler toggles; every option must be functional and persisted. If a category can't support 5, say why.
- Respect performance (low-end devices), reduced-motion (system animator scale / a Mew setting), accessibility
  (48dp targets, contrast, TalkBack labels). Avoid expensive blur; Android <12 has no RenderEffect blur.
- No mock data / placeholder implementations. Don't break playback, navigation, saved prefs.

## Repo facts
- Repo: somilkhan/MewMobile (PUBLIC). Main clone: /home/user/workspace/mew (branch integrate/cloudstream-repair,
  DO NOT edit there). Design work branch + worktree: `feature/mew-enhance` (based on `enhanced`, NOT on the CloudStream branch) at /home/user/workspace/mew-studio. CloudStream work lives on `cs3` (checkout: /home/user/workspace/mew is on integrate/cloudstream-repair = same commit). Never mix the two; cs3 gets merged into the Mew Enhance integration branch only after both are verified.
- Read first: AGENTS.md, composeApp/AGENTS.md, MEW_INTEGRATION.md, docs/adr/0003-*, docs/designs/SITEMAP.md.
- Code: composeApp/src/commonMain/kotlin/com/nuvio/app/... (KMP + Compose Multiplatform, Android-first).
  - Settings model: features/settings/NuvioEnhancedSettingsRepository.kt (UiState + Stored + setters)
  - Settings page: features/settings/NuvioEnhancedSettingsPage.kt (1250 lines)
  - Mew hub/studio: features/settings/mew/ (MewSettingsHub, MewSettingsHost, MewLivePreviewStage,
    Mew*LivePreview, MewSettingsSearch, ...). Sections: Home, Hero, Details, Player, App, Downloads, Backup, Diagnostics.
  - Home hero: features/home/components/HomeHeroSection.kt + home/mew/* ; theme: core/ui (MaterialTheme.nuvio)
  - App shell / nav bar: mew/MewAppShellCompat.kt, App.kt; details: features/details/MetaDetailsScreen.kt + details/mew/*
- No JDK in this sandbox: GitHub Actions is the build of record (~20 min). Pushing to `integrate/**` auto-runs; for feature/mew-enhance use `gh workflow run mew-cloudstream-build.yml --repo somilkhan/MewMobile --ref feature/mew-enhance`. It runs
  "Mew CloudStream Build" (host tests + compile); add `[build-apk]` to the commit message for an APK.
- Commits: user "Zen" <81418397+somilkhan@users.noreply.github.com>, conventional subjects, explicit pathspecs,
  trailer `Co-authored-by: Perplexity <noreply@perplexity.ai>`. Never push to `enhanced`, never force-push.

## Specialist skills (read the SKILL.md files you need; they're local)
/tmp/dsk/pk/<name>/SKILL.md for: apple-hig-design, apple-fluid-motion, improve-animations,
gesture-interactions, design-motion-principles, microinteractions, jetpack-compose-audit,
accessibility-review, design-system-audit. Also /tmp/sk/ (android/chrisbanes Compose skills:
jetpack-compose-performance, compose-state-and-effects, compose-ui-testing-patterns, kotlin-concurrency-and-flow).
Web-centric skills: translate the principles to Compose (spring(), AnimatedContent, SharedTransitionLayout, etc.).

## Shared output folder
/home/user/workspace/design/ — each agent writes ONLY its own files:
- research/   (design researcher)   - ux/ (UX architect)   - motion/ (motion designer)
- spec/       (root, consolidated spec)   - qa/ (QA agent)

## ADDENDUM (owner, 2:57 AM) — Design variety requirement
- Not one new design per category: at least FIVE genuinely distinct, individually selectable variations for
  every suitable surface: home hero, cinematic hero, details-page hero, metadata layout, details-page design,
  floating navigation pill, poster cards, carousels/rows, and other existing Mew Enhance categories.
- Each variant must differ meaningfully in layout/visual structure or interaction — NOT just color/spacing.
- Each must be selectable, previewable (live preview) and configurable where practical; compatible options
  must combine without conflicts (define a compatibility matrix / which knobs apply to which variant).
- Explore beyond these examples; discover additional categories independently.
- Still: optional, modular, upstream-compatible; default users see no change.
