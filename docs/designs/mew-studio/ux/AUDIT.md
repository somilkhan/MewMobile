# Mew Enhanced — UX & functional audit (as of `feature/mew-enhance` @ 53ef2e3e2, based on stable `enhanced`)

> Branch note: first drafted against `integrate/mew-studio`; re-verified on `feature/mew-enhance`. Files that exist
> only on the CloudStream branch are tagged **cs3-only**. Line numbers below are from `feature/mew-enhance`.

Scope: Settings → System → **Mew Enhanced** (code: `NuvioEnhanced*`, `features/settings/mew/*`).
Paths are relative to `composeApp/src/commonMain/kotlin/com/nuvio/app/` unless stated.
Method: read every row in `features/settings/NuvioEnhancedSettingsPage.kt`, traced every
`NuvioEnhancedSettingsUiState` field with `rg -w` outside the settings/preview files, and checked
call sites of the consuming composables (a composable that is never called = dead even if it reads the field).

Legend for **Status**: ✅ functional · ⚠️ partially functional / label lies · ❌ dead (persisted, never affects the app) · 👻 stored, no UI.

---

## 1. Architecture snapshot

| Piece | File | Notes |
|---|---|---|
| Model | `features/settings/NuvioEnhancedSettingsRepository.kt` (583 l.) | `NuvioEnhancedSettingsUiState` (44 fields) + private `@Serializable StoredNuvioEnhancedSettings` (45 fields; extra `heroOverviewUserConfigured`). Manual 1:1 copy in `publish()`. `Json { ignoreUnknownKeys = true; encodeDefaults = true }` — **no `coerceInputValues`**: one unknown enum value (e.g. after a downgrade, or a renamed constant) makes `decodeFromString` throw → `getOrDefault(Stored())` → **every Mew setting silently resets**. |
| Storage | `NuvioEnhancedSettingsStorage` (expect) → Android `SharedPreferences("nuvio_enhanced_settings")`, key `ProfileScopedKey.of("enhanced_settings_payload")` | One JSON string per profile. `commit()` (sync write on main thread) on every toggle. |
| Feature "New" badges | `NuvioEnhancedFeature` enum (33 ids, 9 hidden) + `seenFeatureIds` | |
| Hub | `features/settings/mew/MewSettingsHub.kt` | `MewSettingsSection` enum (Hub, Home, Hero, Details, Player, App, Downloads, Backup, Diagnostics) → `SettingsPage.Mew*`. Pure `MewHubModel` + summaries (tested in `MewHubModelTest`). |
| Pages | `NuvioEnhancedSettingsPage.kt` (1250 l.) | **One** composable `NuvioEnhancedSettingsPageContent` renders every section with `if (section == …)` blocks; whole page = one `LazyColumn` item (no item-level recomposition / keys). |
| Host / routing | `mew/MewSettingsHost.kt` (`mewSettingsPageContent`) called from one `else ->` branch in upstream `SettingsScreen.kt` (968 phone, 1455 tablet) | Upstream draws a `stickyHeader` page title (SettingsScreen.kt:727). |
| Search | `mew/MewSettingsSearch.kt`, appended by one line in upstream `SettingsSearch.kt` | |
| Live preview | `mew/MewLivePreviewStage.kt` + `MewHero/Home/Details/Player/AppLivePreview.kt` | Wireframe miniatures. |
| Backup | Backup page → `ProfileSettingsSync.exportBackupJson()` = `NuvioEnhancedSettingsRepository.exportPayload()` | See §6. |

---

## 2. Option inventory (every row on every page)

Columns: UI label (current English) · control · stored field (`Stored`/`UiState` share the name unless noted) · consumer · status.

### 2.1 Home & Concierge (`MewSettingsSection.Home`, page lines 171–341 and 810–871)

Section "Smart home"

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| H1 | Smart home features | switch (master) | `enhancedHomeFeaturesEnabled` (def true) | `settings/mew/MewProfileInsights.kt:232` (Concierge on **Profile Insights** page), `library/LibraryEnhancedSections.kt:102` (dead, see H11) | ⚠️ Gates Concierge only. Nothing on Home reads it. |
| H2 | Mew Concierge | switch, requires H1 | `nuvioConciergeEnabled` (true) | `MewProfileInsights.kt:232` → `HomeConciergeSection` | ⚠️ Works, but lives on **Settings › Profile**, not Home. Page name "Home & Concierge" misleads. |
| H3 | Smart Resume 2.1 | switch, requires H1+H2 | `smartResumeEnabled` (true) | `MewProfileInsights.kt:242` → `HomePremiumModels.kt:118` | ✅ (Concierge ranking) |
| H4 | Show Ready Badge | switch | `showContinueWatchingReadyBadge` (true) | **none** outside preview/hub | ❌ |
| H5 | CloudStream on Home | segmented Always/Auto/Off | `cloudStreamOnHome` (Auto) | `HomeScreen.kt:191,1180` (+ provider picker pill ~1609), `HomeRepository.kt:77–121` (`CloudStreamHubModel.kt` is **cs3-only**) | ✅ |
| H6 | Release Radar signals in Concierge | switch | `releaseRadarHomeSignalsEnabled` (true) | `MewProfileInsights.kt:215,243` | ✅ |
| H7 | Concierge profile stats | switch | `profileStatsEnabled` (true) | `MewProfileInsights.kt:244` → `HomePremiumModels.kt:206` | ✅ |

Section "Home extras"

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| H8 | Smart Shelf Composer | switch | `smartShelvesEnabled` (false) | none; `HomeSmartShelfComposerSection` (`home/components/HomePremiumSections.kt:578`) has **zero call sites** | ❌ |
| H9 | Release Radar Digest | switch | `releaseRadarDigestEnabled` (false) | `LibraryEnhancedSections.kt:116` — but `libraryEnhancedSections()` / `rememberLibraryEnhancedContent()` have **zero call sites** | ❌ |
| H10 | Quiet Home Mode | switch | `quietHomeModeEnabled` (false) | `HomeScreen.kt:1340` only hides the hero overview card | ⚠️ Desc promises "hiding extra intelligence surfaces"; only one effect. |
| H11 | Library Health | switch | `libraryHealthEnabled` (false) | `LibraryEnhancedSections.kt:102` (never called) | ❌ |

Section "Release Radar"

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| H12 | Library-only radar | switch | `releaseRadarLibraryOnly` (true) | `filteredByNuvioEnhancedReleaseRadar` ← only `LibraryEnhancedSections.kt:89` (never called) | ❌ |
| H13 | Radar window | chips 7/30 (coerced 7..45) | `releaseRadarWindowDays` (30) | same | ❌ |
| H14 | Radar content | chips All/Episodes/Movies | `releaseRadarContentFilter` (All) | same | ❌ |

### 2.2 Hero banner (`Hero`, lines 343–596) — Section "Layout & motion"

`upstreamHeroActive = HomeCatalogSettings.heroStyle == CARD || heroTrailerPlaybackEnabled` disables every Mew row (HomeScreen.kt:1240 switches to upstream `HomeHeroSection`).

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| R1 | Classic hero banner | switch | `originalNuvioHeroBannerEnabled` (false) | `HomeScreen.kt:1242,1316` → `MewHomeHeroSection` | ✅ disables R2–R11 |
| R2 | Show View Details Button | switch | `showHeroDetailsButton` (true) | `HomeScreen.kt:1342` | ✅ |
| R3 | Hero display mode | segmented Cinematic/Balanced/Info Rich | `heroDisplayMode` (Balanced) | `HomeScreen.kt:1326` | ✅ (Default visual style only) |
| R4 | Hero artwork source | segmented Backdrop/Poster | `heroArtworkSource` (Backdrop) | `HomeScreen.kt:1327` | ✅ |
| R5 | Poster-art hero design | switch (exclusive w/ R6) | `posterArtHeroEnabled` (false) | `HomeScreen.kt:1243` | ✅ |
| R6 | Streaming showcase hero design | switch (exclusive w/ R5) | `streamingShowcaseHeroEnabled` (false) | `HomeScreen.kt:1244` | ✅ ("Netflix-style" in desc — third-party brand in copy) |
| R7 | Hero video preview | switch | `streamingShowcaseVideoPreviewEnabled` (true) | `HomeScreen.kt:1330` | ✅ only for R6 |
| R8 | Hero preview starts with sound | switch | `streamingShowcaseVideoPreviewSoundEnabled` (true) | `HomeScreen.kt:1332` + hero mute button writes it back | ✅ (default **sound on** = autoplay audio, a11y/etiquette concern) |
| R9 | Compact hero metadata | switch | `compactHeroMetadata` (true) | `HomeScreen.kt:1334` | ✅ |
| R10 | Hero ratings | switch | `showHeroRatings` (true) | `HomeScreen.kt:1335` | ✅ |
| R11 | Ratings Above Metadata | switch, requires R10 | `ratingsAboveMetadata` (false) | `HomeScreen.kt:1336` | ✅ (disabled-reason string is **hard-coded English** in page line ~524) |
| R12 | Hero overview card | switch | `showHeroOverview` (false; forced false on load until `heroOverviewUserConfigured`) | `HomeScreen.kt:1338–1340` (forced true for Showcase, false in Quiet Home) | ✅ |
| R13 | Hero refresh haptics | switch | `heroRefreshHapticsEnabled` (true) | none (HomeScreen.kt:1314: "haptics/pull progress … are not ported; refreshPullProgress stays 0f") | ❌ |
| R14 | Auto-Scroll Hero Carousel | switch | upstream `HomeCatalogSettingsRepository.heroAutoScrollEnabled` | `HomeScreen.kt:1323` | ✅ (upstream-owned value surfaced only here) |
| R15 | Hero Motion Preview | switch | upstream `HomeCatalogSettingsRepository.heroMotionPreviewEnabled` | `HomeScreen.kt:1325` | ✅ |

### 2.3 Details page (`Details`, lines 753–808) — Section "Layout"

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| D1 | Cinematic detail header | switch (exclusive w/ D3) | `cinematicDetailHeaderEnabled` (false) | `details/MetaDetailsScreen.kt:772,1470` → `details/components/CinematicDetailHeader.kt` | ✅ |
| D2 | Cinematic header content | segmented Productions/Where to Watch/Hidden | `cinematicHeaderContentMode` (Productions) | `MetaDetailsScreen.kt:773` (header can also write it back) | ✅ disabled-reason hard-coded English, and says "Widescreen detail header" — a name used nowhere else |
| D3 | Mew Read | switch | `nuvioReadEnabled` (false) | `MetaDetailsScreen.kt:1570` | ✅ |

Hub description promises "Cinematic header, episode layout, trailers and ratings" — the last three moved to upstream Settings › Layout › Detail Page (`NuvioEnhancedFeature.DetailExperienceControls` hidden). Details is the thinnest page (3 rows).

### 2.4 Player & subtitles (`Player`, lines 619–751) — Section "Playback tools"

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| P1 | Background stream prefetch | switch | `backgroundStreamPrefetchEnabled` (false) | `MetaDetailsScreen.kt:776,786` | ✅ |
| P2 | Auto-play CloudStream streams | switch | `cloudStreamAutoPlayEnabled` (true) | `streams/StreamsRepository.kt:141`, `StreamAutoPlayPolicy.kt` | ✅ |
| P3 | Player status overlay | switch | `playerStatusOverlayEnabled` (false) | `player/PlayerScreenRuntimeUi.kt:665` → `player/mew/MewPlayerControlsExtras.kt:333` | ⚠️ Desc says "while player controls are **visible**"; code shows it only while controls are **hidden** (`!showPlaybackControls`). Preview also shows it unconditionally. |
| P4 | Subtitle sync | switch | upstream `PlayerSettingsRepository.subtitleSyncMenuEnabled` | `PlayerScreenRuntimeUi.kt` | ✅ |
| P5 | Subtitle selector (Mew/Standard) | segmented | `subtitleSelectorStyle` (Enhanced) | **none** | ❌ |
| P6 | Audio selector (Mew/Standard) | segmented | `audioSelectorStyle` (Enhanced) | **none** | ❌ |
| P7 | Random next episode | switch | upstream `PlayerSettingsRepository.randomNextEpisodeEnabled` | `PlayerScreenRuntimeEffects.kt`, `…RuntimeUi.kt` | ✅ |
| P8 | Next Ep button | switch | `nextEpisodeButtonEnabled` (false) | **none** (upstream `onNextEpisodeClick` path is ungated) | ❌ |
| P9 | Memory-safe ExoPlayer buffer (Android) | switch | upstream `PlayerSettingsRepository.androidMemorySafeBufferEnabled` | `androidMain/.../PlayerEngine.android.kt` | ✅ |

Hub desc mentions "clock" — `PlayerTimeOverlay` feature is hidden (`showInEnhancedSettings=false`); the end-time lives in upstream Interface page.
Also Mew rows injected into upstream pages (`mew/MewPlaybackSettingsExtras.kt`): Remember brightness (Player), Liquid-glass player (Interface), Addon subtitle startup mode (Subtitles) — ✅, all upstream `PlayerSettingsRepository` fields; not part of Mew Enhanced IA but appear under a "Mew Enhanced" section title inside upstream pages.

### 2.5 Interface (`App`, lines 598–617, 962–1011)

| # | Label | Control | Field | Consumer | Status |
|---|---|---|---|---|---|
| A1 | Status bar | switch | `statusBarVisible` (true) | `androidMain/.../AppSystemUiController.android.kt` | ✅ Android only (row shown on iOS too?) |
| A2 | Highlight new Mew settings | switch | `featureHighlightsEnabled` (true) | hub/badges | ✅ |
| A3 | Live preview stage | switch | `livePreviewEnabled` (true) | `MewLivePreviewStage` | ✅ |
| A4 | App tour / A5 CloudStream tour | action rows | `MewTutorialStorage` | tutorial engine | ✅ |

Section titled "Navigation & status bar" contains no navigation option (Live TV tab moved to Integrations; `liveTvEnabled` 👻). Hub desc "Status bar, Live TV tab and setting highlights" is stale.

### 2.6 Downloads (`Downloads`, 945–960)

| # | Label | Field | Consumer | Status |
|---|---|---|---|---|
| W1 | Season batch download | `seasonBatchDownloadEnabled` (false) | `MetaDetailsScreen.kt:1116,1892` | ✅ |

Hub desc promises "Wi-Fi only, season batches and download folder" — only one row exists. A single-row page is an IA smell (should be a row on another page or link to upstream Downloads).

### 2.7 Backup & restore (`Backup`, 873–943) — Download backup / Import file / Copy JSON / Paste JSON. ✅ mechanically, ⚠️ semantically (see §6).
### 2.8 Diagnostics (`Diagnostics`, 1013+) — Copy current diagnostics / Copy last crash. ✅ (hidden when `CrashDiagnostics.reportsSupported` is false).

### 2.9 Stored but no UI (👻)
`liveTvEnabled` (comment says legacy), `streamSourcePinningEnabled` (no consumer at all), `discordWelcomeSeen` (Discord removed; CI forbids the word in strings), `heroOverviewUserConfigured` (migration flag).

### 2.10 Score
39 user-facing rows. **11 dead (❌)**, **3 misleading (⚠️ H1/H2 location, H10, P3)**, 4 stored-without-UI. Before adding ≥60 new options we must fix or remove the dead ones — they directly contradict the brief's "every option must be functional".

Recommended disposition: H4 wire into `HomeContinueWatchingSection` badge or remove; H8/H9/H11–H14 either wire `libraryEnhancedSections()` into `LibraryScreen` (one Mew hook) and `HomeSmartShelfComposerSection` into `HomeScreen`, or hide behind `showInEnhancedSettings=false` and drop rows; R13 remove until pull-progress is ported; P5/P6/P8 remove or wire (P8 gate `onNextEpisodeClick`). Keep the stored fields (never delete JSON fields — old payloads must decode).

---

## 3. Hub audit (`MewSettingsHub.kt`)

Structure: 3 groups — Experience (Home, Hero, Details, Player), App & data (Interface, Downloads, Backup), Help & community (GitHub, Telegram, two donation links, Diagnostics).

Problems
1. **Summaries count dead toggles.** Hero "x of 7 on" includes `heroRefreshHapticsEnabled` (dead) and `streamingShowcaseVideoPreviewEnabled` (irrelevant unless showcase). Home "x of 8 on" includes 4 dead toggles. A summary should name the *visible result* ("Showcase · ratings · overview"), not a toggle count — counts are meaningless to users (HIG: "describe the outcome").
2. **Naming drift between hub, page and rows** (design-system lens — one concept, one name):
   - Classic hero banner (row) / "Original banner" (hub) / "Original Banner" (preview).
   - Cinematic detail header (row) / "Widescreen header" (hub + disabled text).
   - Mew Read (row) / "Reader mode" (hub).
   - Smart home features (row) / "Enhanced Home & Library" (dependent-row disabled text) / "Enhanced home off" (hub).
   - Quiet Home Mode (row) / "Minimal Home layout" (disabled text) / "Quiet Mode" (preview).
   - Mew Concierge (row) / "Profile summary card" (disabled text).
   - Selector "Mew/Standard" (rows) / "Enhanced/Nuvio" (preview summary prints enum `.name` → **"Subs: Nuvio"**, a branding-rule violation).
3. Stale page descriptions (Details, Player, Interface, Downloads — see §2).
4. No visual identity: every row is the same `SettingsNavigationRow` with a 24dp glyph. No thumbnail of the current look, so the hub does not sell "customization" at all.
5. "Mark all seen" only exists in the Experience group header and only when something is new; group "N new" counters are plain text (no TalkBack grouping/semantics).
6. Donation links sit in the same group as Diagnostics — support/help and money mixed.
7. No global reset, no presets, no "what changed from default" indicator.

## 4. Search audit (`MewSettingsSearch.kt`)

- Indexes only **15 rows** + 8 page entries. Missing from search: Hero display mode, artwork source, poster-art hero, compact metadata, ratings, ratings-above, overview, details button, classic banner, Mew Read, status bar, status overlay, selectors, Next Ep, season batch, every Home toggle except two, backup actions, highlights, live preview.
- Every row target is `SettingsSearchTarget.Page(page)` → lands at the top of the page; **no scroll-to-row and no highlight pulse**, so on the long Hero page the user must hunt.
- Keywords = title + description only; no synonyms ("netflix", "banner", "carousel", "clock", "battery").
- All rows use the same `AutoAwesome` icon.
- Hand-maintained list will drift; should be generated from the same option registry that renders the page (see IA.md §7).

## 5. Live preview stage audit (`MewLivePreviewStage.kt`, `Mew*LivePreview.kt`)

| # | Problem | Evidence | Lens |
|---|---|---|---|
| L1 | **Not pinned.** Emitted as a normal lazy `item` above one giant page item → scrolls away exactly when the user scrolls down to the option they're changing. | `nuvioEnhancedSettingsContent` item(key=`mew_live_preview_…`) | HIG feedback/continuity |
| L2 | **Wireframe, not the product.** Gradients and bars; no real artwork, no real typography of the hero. Users can't judge "cinematic vs balanced" from grey blocks. | `HeroPreviewArtwork` uses `Brush.linearGradient(surfaceCard, primary…)` | |
| L3 | **Drifts from real behaviour.** Showcase preview uses `showHeroOverview` but the real hero forces overview on for Showcase (`HomeScreen.kt:1338`); status-overlay preview shows while controls are visible (real: hidden); dead toggles (smart shelves, ready badge, selectors, Next Ep) visibly change the preview → preview *lies* about features that do nothing. | `MewHomeLivePreview.kt:80,151`, `MewPlayerLivePreview.kt:63,96–103,156` | trust |
| L4 | Summary line is **hard-coded English** and prints enum names ("InfoRich · Backdrop", "Cinematic (WhereToWatch)", "Subs: Nuvio · Audio: Enhanced", "Horizontal Episodes"). Not localizable, breaks branding. | `sectionPreviewSummary` | i18n |
| L5 | Collapse control: whole header row is `clickable(Role.Button)` **and** contains a 40dp `IconButton` doing the same → two focus stops, 40dp < 48dp target; collapsed state is per-section `rememberSaveable` and forgotten on leaving the page. | lines ~165–205 | a11y (2.5.5, 4.1.2) |
| L6 | No before/after, no "default" comparison, no reset, no "apply preset". | — | |
| L7 | Change feedback = 480 ms border-colour pulse only; no announcement for TalkBack (`liveRegion`). | `pulseActive` | microinteractions (feedback must be perceivable) |
| L8 | Stage is a `Surface` with `appGlassBackdrop` on every page — glass cost on low-end devices for a settings chrome. | | perf |
| L9 | Tablet: preview max 560dp centered **above** content rather than in a side column; wastes the landscape split. | `widthIn(max = 560.dp)` | layout |
| L10 | No preview for Downloads/Backup (fine) but App preview shows the Live TV tab, an upstream (Integrations) setting the user can't change on that page. | `MewAppLivePreview.kt:85` | |

## 6. Persistence, sync & backup findings

1. **Mew settings are not profile-synced.** `ProfileSettingsSync.exportSettingsBlob()` has no Mew field; the blob goes to `api.nuvio.tv` (upstream backend, shared with other Nuvio clients). Mew options are local per profile.
2. **Mew backup ≠ full backup.** "Download backup — Save a portable JSON backup of profile settings, playback preferences and Mew options" but `exportBackupJson()` returns *only* the `StoredNuvioEnhancedSettings` JSON. Upstream's real full backup is `SettingsConfigTransfer` (`SettingsConfigBackupSection.kt`), which in turn contains **no** Mew payload. Neither backup covers both. Copy lies; and upstream-owned values surfaced on Mew pages (R14, R15, P4, P7, P9) are in neither Mew backup.
3. Import path `importPayload` skips the `heroOverviewUserConfigured` normalization that `ensureLoaded` applies (inconsistent).
4. Decode fragility (no `coerceInputValues`) — see §1.
5. `commit()` on each toggle; sliders/steppers added later would thrash disk → debounce or `apply()`.

## 7. Overlaps with upstream settings (must not duplicate — `MewUpstreamDuplicateOptionTest`)

The test (androidHostTest) fails if `NuvioEnhancedSettingsPage.kt` calls a `*Repository.set*` that any non-`mew/` settings file also calls. Note it **only scans `NuvioEnhancedSettingsPage.kt`**; new Mew Studio pages in `settings/mew/*.kt` must be added to the scan (`mewFile` → all `mew/` files + Studio files) or they escape the guard.

Upstream already owns (do **not** re-expose; at most deep-link with "Managed in Settings › …"):

| Upstream page | Options already there |
|---|---|
| Appearance (`AppearanceSettingsPage.kt`, `AppBackgroundSettingsSection.kt`, `AppFontSettingsRow.kt`) | Theme + custom colours, AMOLED, app language, app icon, app font, background image/URL, Glass UI + glass style, liquid-glass effects |
| Navigation bar sheet (`NavigationBarSettingsSheet.kt`, `NavBarStyle.kt`) | Style Adaptive/Expanded/Compact/Classic, Position Top/Bottom, default icon colour, glass glow, liquid selection, blur/refraction/chromatic/corner radius/tint/shadow/vibrancy/edge highlight/depth, lens toggles, Liquid Glass tab bar |
| Home Layout (`HomescreenSettingsPage.kt`) | Show hero, hero style Full-bleed/Card, hero trailer playback + delay + sound, show catalog type, hide unreleased, follow add-on order, row visibility/order |
| Layout (`LayoutSettingsPage.kt`) | Catalog accent underline, dynamic background colour, entry to CW/Detail/Poster/Streams/Nav |
| Poster Card Style (`PosterCustomizationSettingsPage.kt`, `PosterCardStyleRepository`, `CardDepthStyleRepository`) | Width, height, corner radius, landscape posters, hide labels, backdrop+logo for landscape, In-library badge, depth effect (edge glow, coverage, top sheen), custom poster source |
| Detail Page (`MetaScreenSettingsPage.kt`, `MetaScreenSettingsUiState`) | Section order/visibility, background mode Normal/Cinematic/Dominant colour, hero trailer + delay + sound, icon action row, **tab layout**, episode card style, blur unwatched, poster transition, overall ratings, episode ratings, rating map, shuffle |
| Continue Watching | Visibility, section style Card/Wide/Poster, sort, on-select action, next-up behaviour, premieres, resume prompt |
| Playback › Interface/Player/Subtitles | Legacy layout, toolbar buttons, glass control backgrounds, title logo, loading overlay/status, pause overlay, skip buttons, hold-to-speed, skip seconds, gestures, swipe-to-seek, seek thumbnails, end time, chapters, mini player, subtitle appearance (size, colours, outline, shadow, offset, font) |

Implication for IA: Mew Studio options must be **structural variants and Mew-only behaviours**, not re-labelled versions of the above (e.g. no "corner radius" for posters, no "nav bar glass blur", no "detail tabs").

## 8. Accessibility & platform notes (lenses: accessibility-review, apple-hig-design, microinteractions)

- `NuvioThemeContent` (core/ui/Theme.kt) forces `Density(fontScale = 1f)` — **system font size is ignored app-wide** (WCAG 1.4.4). Upstream choice; Mew can offer an opt-in "Respect system text size" (Typography category) rather than change the default.
- `SettingsSwitchRow` (upstream): Row `.clickable` + `Switch(onCheckedChange=…)` = two TalkBack stops, row lacks `Role.Switch`/`toggleable`. Mew Studio rows should use `Modifier.toggleable(role = Role.Switch)` with `Switch(onCheckedChange = null)` in Mew-owned row components.
- Disabled rows only drop alpha and swap description text; no reason announced in semantics (`stateDescription`).
- Segmented `EnhancedChoiceRow` uses `Chip`s in a `FlowRow`; no `selectableGroup()`/`Role.RadioButton`.
- Autoplay sound default on (R8) conflicts with "no auto-playing media with sound" guidance; keep default (backward compat) but Studio presets should default sound off.
- Preview pulses ignore a Mew reduced-motion preference (none exists yet); Compose honours system animator scale for `tween`, but `delay(480)` logic does not.
