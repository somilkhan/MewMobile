# Handover

Persistent, short state for the next agent. Update it when you stop with work open
([handover skill](../../.agents/skills/handover/SKILL.md)). Keep only current facts; move history
to commit messages, `docs/upstream-merges/` or a `notes/` branch. Last updated: 2027-01-02 (cycle 3).

## Active branches and owners

| Branch | PR | Owner / purpose | State |
| --- | --- | --- | --- |
| `integrate/mew-studio-v2` | #103 -> `enhanced` | Studio engineer: Studio v2 hub, previews, Default hero parity, compare hold, metadata sanitizer, fontScale clamp | Draft. Head `0288d4b94` (cycle 3: `15db29686` a11y, `c71e24352` X8/X9 + Default parity, `0288d4b94` X10 clamp 1.3) |
| `design/premium-heroes` | #105 -> #103 | Studio engineer: Home hero compositions, hero fact row | Draft. Head `a2797eadd` (X7 title order, Cinematic dots, titled thumbnail placeholders, read-time X8/X9) |
| `design/premium-surfaces` | #106 -> #105 | Studio engineer: details heroes, cards, rows, nav, Studio hub | Draft. Cycle-3 code head `d98c9a31e` (merge `375f1970a`, cards `ad77c828b`, details `02c797f0a`, nav `d9b0c6814`, rows `1746c2249`, compile fix `d98c9a31e`) |
| `feature/cs3-addon-metadata` | #108 -> `enhanced` | CloudStream metadata engineer: opt-in add-on metadata for CS3 details + Home hero (issue #107) | Draft. Head `4ac94cf52` (hero presentation carries status/language/ageRating/lastAirDate for Default hero parity), Mew CloudStream Build 53233167810 green (attempt 2; attempt 1 = Robolectric artifact download IOException), PR Full Debug 53233167852 green; device evidence `ci/emu-out3` `design_20270102/81f6828ca/phone/` (meta_off/meta_on/meta_set/meta_play3); not part of the design stack |
| `upstream/sync-20270101` | #104 -> `enhanced` | Upstream sync | Draft |
| `release/1.3.0` | (draft PR -> `enhanced` only after /root says review + tests passed) | CloudStream metadata engineer = 1.3.0 release integrator. Owns only merge commits, `iosApp/Configuration/Version.xcconfig`, the `CHANGELOG.md` 1.3.0 section and this file on this branch | Integration branch, see "Release 1.3.0" below. Code head `ed0f8900f` (host tests 53237427842 green). No APK build until /root says go |
| `ci/remote-emulator` | - | Emulator harness workflow (`run.sh`); a push starts a session | Matrix mode, jobs `[ phone, phone2, small, tablet ]` |
| `ci/emu-cmd3` | - | Harness commands: `plib.sh`, `hlib.sh`, `pass/*.sh`, `auto.sh`, `matrix.env`, ad-hoc `cmd.sh` | Current |
| `ci/emu-out3` | - | Harness output: `design_<date>/<commit>/<device>/`, verdicts in `res_<device>/progress.txt` | Never merge |
| `notes/design-review` | - | Design reviewer verdicts (`docs/review/VERDICTS.md`) | Never merge |

Fix in the lowest branch that owns the code, then merge forward #103 -> #105 -> #106 with `merge:` commits.
Nothing in this stack is merged; merging and releases are the maintainer's call.

## Cycle 3 (VERDICTS_CYCLE2 "Cycle-3 list")

- Previous evidence: `ci/emu-out3` `design_20270102/75e79eaa4/{phone,small,tablet}/` (APK run 53210502292).
- Cycle-3 session: not run yet. One APK on `release/1.3.0`, one matrix session (phone, phone2, small, tablet, meta)
  with the harness at `ci/emu-cmd3` `e77316645` (chunks in `matrix.env`; COMMIT/RUN set when the APK exists).
- Showcase tablet truncation: inherited. `StreamingShowcaseHeroPage` and `streamingShowcaseHeroHeight` are
  layout-identical to 1.1.0 (`4d7aa5583`); Mew only changed lambda reads, the image model, a11y and the X8 sanitizer.
- Top 10 numerals: root cause not determined. `MewTopTen` logcat line (key, title, first row, mode, ranked) is in the
  build, and `rows.sh` logs `TOPTEN` / `TOPTEN-CHECK` with a shot at the top of Home.
- Removed: card Caption overlay and Glass (`caption_overlay`, `ambient`) -> Art only via `canonical()` and migration
  level 3 (`MewStudioMigrations.REVIEW_CYCLE_2`).

### Skills applied (cycle 3)

| Skill | Rule (file / section) | Change it caused |
| --- | --- | --- |
| impeccable | reference/android.md "48x48dp minimum touch target" | `MewHomeStudioNav.kt` labelled NavSlot `heightIn(min = 48.dp)`, `widthIn(min = 64.dp)`; Profile slot >= 64x48dp |
| impeccable | reference/android.md "sp units, never fixed px" | `MewNavLabel` 11.sp / lineHeight 16.sp, pill `MewLabelledNavBarHeight = 64.dp` |
| impeccable | reference/adapt.native.md "Restructure, don't stretch" | `mewDetailActionCaps(>=600dp)`: Play 360.dp, actions 480.dp, Magazine start-aligned |
| impeccable | reference/critique-rubric.md:52 "Minimal choices"; :47 "Single focus" | `MEW_STUDIO_CARD_STYLES` 4 -> 3 (Caption overlay removed); `mewHeroTitleMode` one title source per hero |
| ui-ux-pro-max | references/pro-rules.md "Scrim legibility: measure the composed result" | Caption overlay/CaptionScrim deleted; hero painted-title band check `mewPaintedTitleClear` (scrim 0.40, band 0.70-0.95) |
| ui-ux-pro-max | references/pro-rules.md "Scroll and fixed element coexistence" | `MewHidingHomeFab(visible = cloudStreamFabScroll.visible)` with Mew rows |
| ui-ux-pro-max | references/pro-rules.md "Safe-area / system bar clearance" | HomeScreen `MewStatusBarScrim` when Mew hero OR Mew rows |
| ui-ux-pro-max | references/pro-rules.md "8dp spacing rhythm"; "Readable text measure" | `MewMagazineTitleToPlay = 24.dp`; Cinematic dots 16dp under the CTA; row title `weight(1f)` minus `MewRowHeaderSeeAllGap = 16.dp` |
| design-taste-frontend | SKILL.md:39 "Remove empty slots" | `MewTitledThumbnail` placeholder (tint + 12sp title) in Filmstrip/Peek; Meta line second line never blank |
| apple-design | SKILL.md spring guidance (damping ~0.8-1.0); §14 reduced motion | Centre peek snap `spring(0.9f, 700f)`; reduced motion damping 1f |
| compose-animations | SKILL.md rule 3 "Defer frame-rate animated reads" | Centre peek scale/alpha read inside `Modifier.graphicsLayer { }` |
| mobile-android-design | SKILL.md Best Practices 4 (contentDescription) | Visible "Sports", semantics keep "SportsHub"; label `clearAndSetSemantics {}`; hero backdrops `contentDescription = null` |
| kotlin-patterns | SKILL.md §1 Null safety | `mewMetaLineCardLine` elvis chain (preview -> details -> name year -> type); `mewCertificationOrNull` |
| systematic-debugging | SKILL.md "No fixes without root cause"; defense-in-depth.md "Validate at every layer" | Play 1500px = `fillMaxWidth()` before `widthIn`; removed styles handled in `canonical()`, migration and picker; harness root causes per device |
| resolving-merge-conflicts | step 3 "Preserve both intents" | `375f1970a`: kept `mewPreviewImageModel(artworkUrl)` and `contentDescription = null` |

## Emulator harness

- Push `ci/remote-emulator` to start a session. With `MATRIX_DEV` set, each job clones `ci/emu-cmd3` once at
  start (later pushes do not reach running matrix jobs), waits for the APK run in `matrix.env`, runs its chunks
  (`PHONE_CHUNKS`, `PHONE2_CHUNKS`, `CHUNKS`) and pushes after each chunk with `pull --rebase`.
- Only the phone job then polls `ci/emu-cmd3` for ad-hoc `cmd.sh` (900 s limit). `cmd.sh` runs with cwd
  `/tmp/w/out/res`, and the loop's own push has no rebase, so it is rejected whenever matrix jobs pushed
  meanwhile. Push from `cmd.sh` yourself: `cd /tmp/w/out`, commit only your paths, and
  `git pull --rebase --autostash` before `git push` (a plain `pull --rebase` refused on the dirty `res/` tree and
  the meta_row output had to be recovered from the runner's local commit).
- Meta-only run (CloudStream metadata engineer): set `META_CHUNKS`, `META_COMMIT`, `META_RUN` in `matrix.env` and
  the workflow device list to `[ meta ]`; restore the list afterwards.
- Always `-gpu guest` (`plib.sh` relaunches on guest). `swiftshader_indirect` loses the emulator host under
  Studio preview load (repro: `design_20270102/repro_e5cd3eb5b_marquee`; app PSS stable, no app FATAL).
- Verdicts: `SUMMARY PASS|PARTIAL|FAIL chunk= dev= commit= apk_run= shots= zero_byte= failed= wrong_screen= anr=
  app_fatal= tool_fatal= not_found=`. FAIL on any failed or incomplete PNG (missing IEND), wrong screen (uiautomator
  pattern; `wrong_<name>.xml/.png` kept since `fa3597d4e`), ANR dialog (counted even though it is dismissed so the
  chunk can finish) or app FATAL. PARTIAL when a tap target was not found. Non-app FATALs (uiautomator's own NPE,
  e.g. the FATAL=1 in `ec5b577f5/phone/log_play.txt`, pid 27368 `AccessibilityNodeInfoDumper`) count as `tool_fatal`.
- The play chunk's `BACK-NAV not at Home` trips on the Exit-app dialog opened by its last Back; `pb_back3` shows Home.

## Release 1.3.0 (`release/1.3.0`)

- Cut from `enhanced` `4d7aa5583`; merge order with `--no-ff` `merge:` commits: #104 `upstream/sync-20270101` (`03d953dcf`)
  -> #106 `design/premium-surfaces` (`a05c3fd75`, contains #103 `4b0e285a7` and #105 `27fa31d3d`) -> #108
  `feature/cs3-addon-metadata` (`9ec1bd1da`, re-merged at `4ac94cf52` in `234268d94`). #106 cycle 3 re-merged at
  `0439d5c56` (code head `d98c9a31e`; #103 `0288d4b94`, #105 `a2797eadd`). Conflict resolutions are in the merge commit
  messages: `HomeScreen.kt` (kept #104 sports row, then #106 Smart Shelves hook) and this file (#106 rows for the design
  stack, #108 and release rows kept).
- Version: `iosApp/Configuration/Version.xcconfig` is the only source (Android `versionName`/`versionCode` read it
  in `androidApp/build.gradle.kts`): 1.3.0 (169). `android-release.yml` needs a `## 1.3.0` CHANGELOG heading.
- Studio cycle-3 fixes land by re-merging `origin/design/premium-surfaces` (merge commit, never force-push).
  Premium hero/surface CHANGELOG lines and the TalkBack double-title known issue are updated from the final session.
- One APK build of the final head only (`gh workflow run mew-cloudstream-build.yml --ref release/1.3.0 -f build_apk=true`);
  pushes to `release/**` start no workflow. Meta chunks for the shared session: `ci/emu-cmd3` `pass/meta_*.sh`.
- Meta chunks (`ci/emu-cmd3` @`1c2b1e314`): `meta_row2 meta_offon2 meta_swap meta_prio meta_miss meta_play3`, one phone job,
  ~45 min. `meta_prio`/`meta_swap` start fixture add-ons (`pass/metafix.py`, port 8765 via `adb reverse`, meta proxied
  from Cinemeta). The test profile has no meta add-ons, so without fixtures details always say "Metadata: TMDB".
  Every chunk ends with `mclean` (toggle off, add-ons removed, hero auto-scroll on, Default hero).
- Integration fix `ed0f8900f`: #108's hero presentation now passes ageRating/genres through #103's
  `mewCertificationOrNull`/`mewCleanGenres` (one sanitizer; upstream `HomeHeroMetaRows` printed the raw value).
  Host tests + compile green on `ed0f8900f`: Mew CloudStream Build 53237427842 (`build_apk=false`).
- TalkBack double title stays in CHANGELOG Known issues until the session's hero dumps show one content-desc per title.
- Next step: /root approves the single APK build of this head; the Studio engineer sets COMMIT/RUN/META_COMMIT/META_RUN
  in `ci/emu-cmd3` matrix.env and adds `meta` to the devices; CHANGELOG premium items come from that session.

## Known gaps

- CloudStream details can take minutes on the emulator on first open; `details.sh` now warms the card up (300 s).
- Playback sources are provider-side (phone: `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED` on transfer.it).
- The 3 s red `android-full-debug` on #103 is a cancellation (push and pull_request runs share one concurrency group).
- #105/#106 get no automatic build: run `mew-cloudstream-build.yml` by workflow_dispatch with `build_apk=false` for
  host tests (APK builds only with /root approval).
- PR bodies follow `.github/PULL_REQUEST_TEMPLATE.md`.
- Upstream tracking and deferred upstream work: [docs/upstream/decisions.tsv](../upstream/decisions.tsv).
