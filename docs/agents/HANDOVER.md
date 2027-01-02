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
| `release/1.3.0` | - | Integration branch for the one cycle-3 APK and emulator session (#106 + #108) | Head `fa9e6ffff` (code `ed0f8900f`): cycle-3 APK run 53238465521 and emulator session 53238513791 |
| `feature/cs3-addon-metadata` | #108 -> `enhanced` | CloudStream metadata engineer | Draft; not part of the design stack |
| `upstream/sync-20270101` | #104 -> `enhanced` | Upstream sync | Draft |
| `ci/remote-emulator` | - | Emulator harness workflow (`run.sh`); a push starts a session | Matrix mode, jobs `[ phone, phone2, small, tablet ]` |
| `ci/emu-cmd3` | - | Harness commands: `plib.sh`, `hlib.sh`, `pass/*.sh`, `auto.sh`, `matrix.env`, ad-hoc `cmd.sh` | Current |
| `ci/emu-out3` | - | Harness output: `design_<date>/<commit>/<device>/`, verdicts in `res_<device>/progress.txt` | Never merge |
| `notes/design-review` | - | Design reviewer verdicts (`docs/review/VERDICTS.md`) | Never merge |

Fix in the lowest branch that owns the code, then merge forward #103 -> #105 -> #106 with `merge:` commits.
Nothing in this stack is merged; merging and releases are the maintainer's call.

## Cycle 3 (VERDICTS_CYCLE2 "Cycle-3 list")

- Previous evidence: `ci/emu-out3` `design_20270102/75e79eaa4/{phone,small,tablet}/` (APK run 53210502292).
- Cycle-3 session: done on `release/1.3.0` `fa9e6ffff` (code `ed0f8900f`), APK run 53238465521, emulator run
  53238513791 (ci/remote-emulator `fbdd545aa`, harness `ci/emu-cmd3` `f1978aadd`, `-gpu guest`). Output is in
  `ci/emu-out3` `design_20270102/fa9e6ffff/{phone,small,tablet}/` and `res_{phone,phone2,small,tablet,meta}/`.
  The phone, phone2 and meta jobs all write to `phone/`. The run shows cancelled because the idle phone
  ad-hoc loop was stopped after every job printed MATRIX-DONE.
- Session verdicts: all ANR and app_fatal counts are 0. The design reviewer judges the screens; these are the harness verdicts only.
  - a11y FAIL on phone and small: `font130_hub`. At 130%, tostudio tapped "Mew Studio" at y=2279 under the
    floating nav, which opened Search (`wrong_font130_hub.png/.xml`). Tablet passed.
  - cards FAIL on small: `card_to_details_t2`, `t3` and `a0_done` captured about 11 KB near-blank frames.
    Also on small, METALINE-CHECK `card_meta_line_20s` FAIL (2 lines); `card_meta_line_end` PASS.
  - details FAIL on tablet: `cs_classic` has no "CloudStream" source line (`wrong_cs_classic.xml`).
  - play PARTIAL on phone and tablet: `NOTFOUND 'Sources'` in the player. Phone also logged `BACK-NAV not at Home`.
    Tablet has tool_fatal=1 (a non-app FATAL).
  - meta: meta_row2 and meta_swap PASS; meta_offon2, meta_prio and meta_miss FAIL; meta_play3 PARTIAL.
    These belong to the metadata engineer.
  - Everything else PASS.
- Showcase tablet truncation: inherited. `StreamingShowcaseHeroPage` and `streamingShowcaseHeroHeight` are
  layout-identical to 1.1.0 (`4d7aa5583`); Mew only changed lambda reads, the image model, a11y and the X8 sanitizer.
- Top 10 numerals: rank mode `first_row` numbers `MewHomeRowOrder.firstCatalogKey`, the first rendered catalog row,
  whatever it contains. In the session that row is the CloudStream "Home" row (`MewTopTen ... title="Home"
  mode=first_row ranked=true looksRanked=false`, `phone/log_rows.txt`, `row_top10_row.png`). `mewLooksRanked`
  is only logged, so a non-ranked provider row gets 1, 2, 3.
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

## Known gaps

- CloudStream details can take minutes on the emulator on first open; `details.sh` now warms the card up (300 s).
- Playback sources are provider-side (phone: `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED` on transfer.it).
- The 3 s red `android-full-debug` on #103 is a cancellation (push and pull_request runs share one concurrency group).
- #105/#106 get no automatic build: run `mew-cloudstream-build.yml` by workflow_dispatch with `build_apk=false` for
  host tests (APK builds only with /root approval).
- PR bodies follow `.github/PULL_REQUEST_TEMPLATE.md`.
- Upstream tracking and deferred upstream work: [docs/upstream/decisions.tsv](../upstream/decisions.tsv).
