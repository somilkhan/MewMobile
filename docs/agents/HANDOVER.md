# Handover

Persistent, short state for the next agent ([handover skill](../../.agents/skills/handover/SKILL.md), on branch
`tools/agent-skills`). Keep only current facts; history lives in commit messages, `docs/upstream-merges/` and the
`notes/` branch. Last updated: 2027-01-02 (1.3.0 release PR).

## State

- `release/1.3.0` is the single integration branch for Mew 1.3.0 (169). It holds every commit of #103, #104, #105,
  #106 and #108 (ancestry checked with `git merge-base --is-ancestor`; #106's last commit was handover-only and came in
  with the merge that carries this file). The release PR `release/1.3.0` -> `enhanced` is open for the maintainer;
  nothing is merged, tagged or published.
- #103, #104, #105, #106 and #108 are closed as superseded by the release PR, with a link comment on each.
- App code head `fa9e6ffff`; APK: Mew CloudStream Build 53238465521 (host tests + compile + Full debug APK green,
  artifact `mew-cloudstream-full-debug`, expires 2027-01-05). No app code changed after it, so no rebuild.
- Version: `iosApp/Configuration/Version.xcconfig` is the only source (Android reads it in
  `androidApp/build.gradle.kts`). `android-release.yml` needs the `## 1.3.0` heading in `CHANGELOG.md`.

## Device evidence (APK 53238465521, `ci/emu-out3` `design_20270102/fa9e6ffff/`)

Cycle-3 session 53238513791 (`phone/ small/ tablet/ meta`), targeted retests 53256835257, 53258436908,
53259739255 and 53263399701 (folders `<device>_r3/`; meta chunks write to `phone_r3/`). Verdict lines are
in `res_<device>/progress.txt`. Earlier FAILs on these checks were harness faults; see `ci/emu-cmd3` commit
messages and `pass/r_*.sh` headers for each cause.

| Check | Result |
| --- | --- |
| 130% font Studio hub, phone + small (`r_a11y`) | PASS (row scrolled clear of the floating nav; reviewer ACCEPT) |
| Card -> details, phone + tablet (`r_cards`), small (`r_cards2`, warmed card) | PASS (real details, Play/Resume present; reviewer ACCEPT). The transition frames are not evidenced from stills |
| Tablet Classic details (`r_details`) | PASS, the "via ... · CloudStream" badge sits below the hero and shows after one scroll (test fault, UI unchanged) |
| Playback phone + tablet (`r_play`) | PLAYED (phone 11->36 s, tablet 22->48 s incl. seek); Back reaches Home without the Exit-app dialog |
| Sources (`r_play2`, `r_play3`) | tablet: Sources opens the panel with the stream list. phone: the Sources button shows in the expanded "More controls" row (`r3b_pb_more_1.png`); the panel tap itself is not evidenced because uiautomator returns empty dumps over the phone player |
| Add-on metadata settings row tap + persistence | PASS in 53238513791 (not repeated) |
| Metadata on/off (`r_meta_offon` c2) | PASS: same Bollyflix title, off = no "Metadata:" line, on = "Metadata: Mew Fixture A" |
| Metadata priority (`r_meta_prio`, `r_meta_prio2`) | PASS 5/5: P1 [A,B]->A, P2 [B,A]->B, P3 [A off,B]->B, F1 [Dead,Slow,A]->A, F2 [Dead]->TMDB; fixture logs show requests in user order |
| Hero metadata swap (`r_meta_swap2`) | PASS with animations and reduced motion: raw name -> add-on title, one change, View Details / Continue Watching moved 0 px. The swap lands ~95 s after a cold start on the emulator |
| Missing metadata keeps CloudStream data | host tests (`MewCloudStreamAddonMetadataTest`); device run could not reach an unmatched title |
| TalkBack hero title | single content-desc in the fa9e6ffff hero dumps (phone/small/tablet); known issue removed |

Design: independent Cycle-3 verdicts in `notes/design-review` `docs/review/VERDICTS_CYCLE3.md` (`6138a33`, r3 rows
`c6450a3`). Release blockers: none. Non-blocking items are in the CHANGELOG 1.3.0 Known issues.

## Branches

| Branch | Keep until | Purpose |
| --- | --- | --- |
| `enhanced` | always | Mew default branch (release PR base) |
| `release/1.3.0` | merged by the maintainer | release PR head |
| `ci/remote-emulator`, `ci/emu-cmd3`, `ci/emu-out3` | harness is retired | emulator workflow, commands, evidence (never merge) |
| `notes/design-review` | verdicts are no longer needed | design verdicts (never merge) |
| `tools/agent-skills` | skills land in `enhanced` | `.agents/skills/` (impeccable, ui-ux-pro-max, mobile-android-design, handover, upstream-sync, ...); not in the release |

Deleted after the release PR was ready (all fully contained in `release/1.3.0`): `fix/hero-backdrop-a11y`,
`integrate/mew-studio-v2-polish`, and the closed PR heads `integrate/mew-studio-v2`, `upstream/sync-20270101`,
`design/premium-heroes`, `design/premium-surfaces`, `feature/cs3-addon-metadata`. `notes/cloudstream-repair`
(stale takeover notes) is kept as tag `archive/notes-cloudstream-repair`.

## Emulator harness

- Push `ci/remote-emulator` to start a session. The workflow device list is in `.github/workflows/remote-emulator.yml`
  (`dev:`), restore it to `[ phone, phone2, small, tablet ]` for a full matrix. Each job clones `ci/emu-cmd3` once at
  start, waits for the APK run in `matrix.env`, runs its chunks (`PHONE_CHUNKS`, `SMALL_CHUNKS`, `TABLET_CHUNKS`,
  `META_CHUNKS`, `CHUNKS`) and pushes after each chunk.
- The phone job then polls `ci/emu-cmd3` for ad-hoc `cmd.sh` (currently idle). Any push to `ci/emu-cmd3` re-runs it.
- Always `-gpu guest`. Verdict line: `SUMMARY PASS|PARTIAL|FAIL chunk= dev= commit= apk_run= ...`; PARTIAL = a tap
  target was not found, which is usually the harness, so read the log before calling it an app fault.
- Known harness limits: uiautomator dumps often miss the phone player overlay; Home shelf lookup (`shelfcard`) is
  unreliable once rows reorder, so open titles from Search; card-to-details must wait for Play/Resume (the first
  CloudStream load shows a spinner).

## Next

- Maintainer: review and merge the release PR, then run `android-release.yml` to publish 1.3.0.
- Follow-ups (non-blocking): CHANGELOG 1.3.0 Known issues; upstream decisions in
  [docs/upstream/decisions.tsv](../upstream/decisions.tsv).
