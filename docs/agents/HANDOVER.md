# Handover

Persistent, short state for the next agent. Update it when you stop with work open
([handover skill](../../.agents/skills/handover/SKILL.md)). Keep only current facts; move history
to commit messages, `docs/upstream-merges/` or a `notes/` branch. Last updated: 2027-01-02.

## Active branches and owners

| Branch | PR | Owner / purpose | State |
| --- | --- | --- | --- |
| `integrate/mew-studio-v2` | #103 -> `enhanced` | Studio engineer: Studio v2 hub, previews, Default hero parity, compare hold | Draft. Head `4b0e285a7`; Mew CloudStream Build 53194659922 and PR Full Debug 53194659940 green |
| `design/premium-heroes` | #105 -> #103 | Studio engineer: Home hero compositions, hero fact row | Draft. Head `27fa31d3d` (hero details use `fetchLightweight` first, like Default) |
| `design/premium-surfaces` | #106 -> #105 | Studio engineer: details heroes, cards, rows, nav, Studio hub | Draft. Tested code head `75e79eaa4` (APK run 53210502292, host tests green); later commits are docs only |
| `feature/cs3-addon-metadata` | #108 -> `enhanced` | CloudStream metadata engineer: opt-in add-on metadata for CS3 details + Home hero (issue #107) | Draft. Head `4ac94cf52` (hero presentation carries status/language/ageRating/lastAirDate for Default hero parity), Mew CloudStream Build 53233167810 green (attempt 2; attempt 1 = Robolectric artifact download IOException), PR Full Debug 53233167852 green; device evidence `ci/emu-out3` `design_20270102/81f6828ca/phone/` (meta_off/meta_on/meta_set/meta_play3); not part of the design stack |
| `upstream/sync-20270101` | #104 -> `enhanced` | Upstream sync | Draft |
| `release/1.3.0` | (draft PR -> `enhanced` only after /root says review + tests passed) | CloudStream metadata engineer = 1.3.0 release integrator. Owns only merge commits, `iosApp/Configuration/Version.xcconfig`, the `CHANGELOG.md` 1.3.0 section and this file on this branch | Integration branch, see "Release 1.3.0" below. No APK build until /root says go |
| `ci/remote-emulator` | - | Emulator harness workflow (`run.sh`); a push starts a session | Matrix mode, jobs `[ phone, phone2, small, tablet ]` |
| `ci/emu-cmd3` | - | Harness commands: `plib.sh`, `hlib.sh`, `pass/*.sh`, `auto.sh`, `matrix.env`, ad-hoc `cmd.sh` | Current |
| `ci/emu-out3` | - | Harness output: `design_<date>/<commit>/<device>/`, verdicts in `res_<device>/progress.txt` | Never merge |
| `notes/design-review` | - | Design reviewer verdicts (`docs/review/VERDICTS.md`) | Never merge |

Fix in the lowest branch that owns the code, then merge forward #103 -> #105 -> #106 with `merge:` commits.
Nothing in this stack is merged; merging and releases are the maintainer's call.

## Final matrix (75e79eaa4, APK run 53210502292, session 53210645461)

Output: `ci/emu-out3` `design_20270102/75e79eaa4/{phone,small,tablet}/`.

- phone (jobs phone + phone2): studio, heroes, heroes2, heroes3, facts, end, fs, dpair, cards, rows, play PASS;
  a11y PARTIAL (not_found=1); details FAIL wrong_screen=1 (`cs_magazine`: CloudStream details still loading at 90 s).
- small: studio, heroes, heroes2, heroes3, facts, fs, dpair, cards, rows, details, end PASS; a11y PARTIAL (Studio
  "Hero banner" pick not found: persistence only as stored value after force-stop); play PARTIAL (sources ERROR;
  Play/Sources not found at 720x1280, so seek/mini player not exercised).
- tablet: studio, a11y, heroes, heroes3, facts, fs, dpair, cards, rows, end PASS; heroes2 FAIL wrong_screen=1
  (`hero_editorial`: screen with only Back, no FATAL/ANR, unexplained); details FAIL wrong_screen=3 (CloudStream
  details loading >90 s; TMDB `tm_series_*` render); play PARTIAL (failover to source 2/5, played 88 s, mini player).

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
  `feature/cs3-addon-metadata` (`9ec1bd1da`, re-merged at `4ac94cf52` in `234268d94`). Conflict resolutions are in the merge commit messages:
  `HomeScreen.kt` (kept #104 sports row, then #106 Smart Shelves hook) and this file (kept #106 table).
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
- Next step: re-merge #106 when the Studio engineer sends the cycle-3 head, drop the TalkBack known issue if
  `fix/hero-backdrop-a11y` is in it, then give /root the final head for the single APK build.

## Known gaps

- CloudStream details have no status or language, so ONGOING / EN on heroes are covered by host tests only
  (`MewDefaultHeroMetaRowsTest`). CloudStream details can take >90 s on the emulator (details FAILs above).
- Fact row shows "IMDB · IMDb 7.4" when CloudStream's age field is "IMDB"; Default shows the same. Filter is a follow-up.
- Playback sources are provider-side: on phone every source failed with `ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED`
  (transfer.it); on tablet a later source played.
- Pending (not in a build yet): hero backdrop images carry the title as contentDescription as well as the logo, so
  TalkBack reads it twice. Fix on branch `fix/hero-backdrop-a11y` (`15db29686`, on #103 head; backdrops `null`, host test
  `MewHeroBackdropA11yTest`; not built yet). Fold it into #103 with the next necessary code change, then merge forward.
- The 3 s red `android-full-debug` on #103 (runs 53151181332, 53189670722) is a cancellation: push and
  pull_request runs of one head share the `mew-cloudstream-<ref>-<bool>` concurrency group with
  `cancel-in-progress`. Read the PR-event run.
- PR bodies follow `.github/PULL_REQUEST_TEMPLATE.md`; type "Approved larger or directional change" refers to the
  owner's direction and #65, with no separate approval issue.
- Upstream tracking and deferred upstream work: [docs/upstream/decisions.tsv](../upstream/decisions.tsv).
