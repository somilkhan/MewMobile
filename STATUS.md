# STATUS (central tracker) — updated 2026-12-31 by lead agent

## Recovered state (verified from git/CI on 2026-12-31 ~04:10 IST)
- cs3 tip b8bbb0535; CI green (PR Full Debug Build / Mew CloudStream Build success). APK run 52837193240 (= 063c33023) E2E-verified, see RECORD.md.
- Previous CloudStream engineer's fixes for open defects 1–5 were NOT pushed (lost with the old account). Reassigned.
- feature/mew-enhance 65662182c (docs + string fix). foundation 54dabe8ca, home 96eaf3326, details 5d2952149 pushed; all fail CI only on
  CloudStreamMatchTest (fixed on cs3); home additionally fails MewHomeStudioModelsTest x2. Home variants not yet wired; review rulings pending.
- Upstream: merge-base 54630d1a7 (2026-12-22); upstream tip 0df8c3320 (1.1.0) is 182 commits ahead. sync-20261230 branches unmerged.

## Harness quick reference
See AGENTS.md on cs3 (authoritative). Emulator: push to ci/remote-emulator boots API34; commit cmd.sh to ci/emu-cmd3; results land on ci/emu-out3. No tunnels.

## Active assignments
| Agent | Branch | Deliverable |
|---|---|---|
| cloudstream_engineer | cs3 | defects 1–5 (incremental links, All-extensions home, subtitle labels, double end time, posterHeaders) + tests |
| studio_engineer | feature/mew-enhance* | merge foundation/home/details per rulings, wire variants, fix tests |
| upstream_auditor | upstream/sync-20261231 | audited upstream merge to 0df8c3320, UPSTREAM.md, draft PR |
| lead | ci/emu-* | device E2E of each APK, reviews, merges, records |

## Pending (order)
1. cs3 fixes → CI → device E2E (multi-provider playback) → merge cs3 into enhanced (PR #101).
2. Merge enhanced into feature/mew-enhance; studio E2E + independent UX review → PR.
3. Upstream sync PR → E2E → merge.

## 2026-12-31 05:30 IST — lead device E2E, APK 52859817988 (cs3 96ac8486b, stable key, installed over existing data)
Note: "PR Full Debug Build" APKs use a different debug key and cannot update the installed app (INSTALL_FAILED_UPDATE_INCOMPATIBLE).
Use `gh workflow run mew-cloudstream-build.yml --ref <b> -f build_apk=true` (artifact mew-cloudstream-full-debug).
Download inside cmd.sh with `gh api .../actions/artifacts/<id>/zip > a.bin` (the artifact zip IS the apk; `gh run download` unpacks it).
Helpers: ci/emu-cmd3:lib.sh (tap/tapx/texts/shot via uiautomator).
- VERIFIED defect 1: CineStream Interstellar, Play → ExoPlayer init +10 s, READY +17 s via CineTmdb partial links (CineTmdb still hit 120 s timeout with 65 links in background). Frames advance 0:00→2:56 (screenshots).
- VERIFIED defect 4: only clock card "Ends at 2:24 AM".
- VERIFIED: multi-provider search (Bollyflix, CineStream, MoviesDrive), All-extensions Home has content, subtitle select loads OpenSubtitles VTT (1975 cues), back nav.
- PARTIAL defect 3: labels "CineStream / English / sub.vtt · #n" → follow-up 969cd91a8 ("OpenSubtitles · VTT · n"), APK run 52866056633, pending device check.
- Provider-side: Bollyflix GDFlix[CF] workers.dev HTTP 500; GDFlix[Direct] transfer.it returns non-media (UnrecognizedInputFormat); MoviesDrive workers.dev 403. CineStream stream has burned-in 1xBET ads (provider content).
- NEW integration gap (assigned): no automatic failover to the next link after pre-first-frame HTTP/format errors; engine fallback retries the same 403 URL; error screen offers only "Go back".
- Not verified yet: posterHeaders (no referer-protected art identified).

## Other tracks
- Upstream: PR #102 (upstream/sync-20261231, merge of upstream 0df8c3320). Returned for fixes: 7 tests @Ignored, decisions.tsv empty, UA check.
- Studio: feature/mew-enhance 9bc394624 (foundation+home+details merged, variants wired, presets). No APK yet (known test blocks); test-only branch integrate/mew-studio-e2e = studio + cs3 requested.

## 2026-12-31 05:50 IST — paused (owner credits exhausted)
In flight when paused (check `gh run view <id> -R somilkhan/MewMobile`):
- cs3 0f3d6e930 (source failover + subtitle labels 969cd91a8): stable-key APK run 52867917704. NEXT: install via harness, verify failover on Bollyflix/MoviesDrive Interstellar (links failing 500/403), labels "OpenSubtitles · VTT · n", error-screen Sources button. Code never compiled locally; CI is first check.
- integrate/mew-studio-e2e 890a1baf0 (test-only: feature/mew-enhance 9bc394624 + cs3): APK run 52866932902. NEXT: E2E every Studio page, presets, reset, default look unchanged; independent UX review.
- upstream/sync-20261231 PR #102: returned for fixes (un-ignore 6 ExoPlayer surface tests + TraktApiSyncRemoteTest decision, fill decisions.tsv, UA check, dead AddonPlatform helpers). Agent stopped mid-task; inspect branch tip for partial pushes.
Merge order after verification: PR #101 cs3 → enhanced; enhanced → feature/mew-enhance → PR; enhanced → upstream/sync-20261231 → PR #102.
Emulator harness run 52841591357 expires ~02:45 UTC; restart by pushing a commit to ci/remote-emulator.

## 2026-12-31 06:45 IST — resumed by new lead account (recovery verified from git/CI)
Branch tips: cs3 0f3d6e930 (APK run 52867917704 SUCCESS, untested on device); feature/mew-enhance 19a35a772;
integrate/mew-studio-e2e 66656a932 (APK run 52869864157 SUCCESS — the build the owner installed);
upstream/sync-20261231 6f7c43919 (PR #102 draft); upstream/probe-surface-tests 1a9ad3651 (CI failing, probe only).
No unpushed work from previous agents was found beyond what is listed above.
Skills: curated skills.sh skills on branch tools/agent-skills (.agents/skills/EXTERNAL_SKILLS.md).

### Owner feedback on Studio build (66656a932) — must be fixed before Studio PR
1. Live preview is glitchy/broken.
2. "Mew Enhance" and "Mew Hub" settings must become ONE entry (confusing).
3. Hero conflict: disabling upstream hero must not disable Mew hero styles. Model hero as one selector:
   Off / Default (upstream) / Mew styles...
4. Hero, card and other variants look too similar; each option must be visually distinct (layout, not just tweaks).

### Assignments
| Agent | Branch | Deliverable |
|---|---|---|
| cs_qa | cs3 + ci/emu-* (owns emulator) | device E2E of 0f3d6e930: failover, subtitle labels, multi-provider playback; fixes on cs3; then Studio E2E |
| studio_settings | feature/mew-studio-v2 (settings/mew/studio/** UI, hub merge, preview) | unified entry + stable preview |
| studio_designs | feature/mew-studio-v2 (home/details composables, studio/model/MewStudioHero.kt etc.) | distinct variants + hero selector |
| upstream_sync | upstream/sync-20261231 | PR #102 return items |

## 2026-12-31 09:00 IST — cs3 QA (cs_qa_engineer)
- cs3 d148ce7d0 (APK 52883417501 = 075eb7ca6 + docs). Two integration bugs fixed and device-verified: failover provider rotation, stale URL re-prepare after a switch. Details in RECORD.md.
- Verified: failover → playback (MoviesDrive), error-screen Sources, subtitle labels, series + next episode, CineStream + MoviesDrive playback with seek. Bollyflix/Moviesmod/VegaMovies have no playable own links from CI (provider-side).
- PR #101 ready for merge (not merged).

## 2026-12-31 09:25 IST — lead: PR #101 MERGED into enhanced (c7b5200a8)
Head d148ce7d0; CI build checks green (runs 52894164826, 52894164831); device-verified by cs_qa (APK 52883417501).
validate_pr_body waived by lead (template not applicable). Lead reviewed failover rotation diff (0f3d6e930..d148ce7d0).
Open CloudStream items: process-global registry on profile switch; low items in docs/architecture/cloudstream.md;
only 2 providers verified for playback (Bollyflix/Moviesmod/VegaMovies links failing provider-side from CI network).
Next: upstream merges enhanced into PR #102; Studio v2 branches (settings, designs) in progress.

## 2026-12-31 13:05 IST — lead takeover #3 (recovery verified from git/CI)
- No lost work. enhanced c7b5200a8 = PR #101 merged. Studio v2 work pushed on both branches:
  settings 77d829bbf (unified hub, stable previews, presets, saved looks, reset; already merged enhanced),
  designs 25217f5dc (one hero selector Off/Default/Mew styles, distinct hero/card/nav/details variants). Screenshots: ci/emu-out3 studio_designs/, studio_settings*/.
- NEW integrate/mew-studio-v2 = settings + designs (clean merge). APK run 52923845512. Test-only; the PR to enhanced comes after QA + UX review.
- PR #102: merging enhanced hits conflicts in player runtime files + docs/upstream. Assigned.
### Assignments
| Agent | Branch | Deliverable |
|---|---|---|
| qa_engineer (owns emulator) | integrate/mew-studio-v2, ci/emu-* | Studio v2 E2E (owner complaints a–f), then PR #102 APK smoke; RECORD.md |
| upstream_engineer | upstream/sync-20261231 | merge enhanced, keep Mew failover, CI green + APK |
Merge order: Studio v2 → PR to enhanced (after QA); PR #102 → enhanced (after smoke). Delete obsolete branches only after both merge
(candidates: integrate/mew-studio, integrate/mew-studio-e2e, integrate/mew-studio-v2-settings, integrate/cloudstream-repair, upstream/sync-20261230*).
## 2026-12-31 14:15 IST — upstream_engineer: enhanced merged into PR #102
upstream/sync-20261231 tip 2ead52202 = merge of enhanced c7b5200a8 (cs3 failover) + 2 fixes: Slovenian bare %d
(StringResourcePlaceholderTest), CloudStreamPlatformStorage.clearPackages no-op when uninitialised (CloudLibrarySessionTest).
Player: sports fallback then MewSourceFailover at every hook. CI green 52926761780 + Repo Hygiene; APK run 52927956327
(artifact 18316091294, mew-cloudstream-full-debug). Flakes seen: Robolectric jar fetch, TraktHistoryServiceTest (upstream). Next: qa E2E.

## 2026-12-31 16:45 IST — lead
- PR #102 (upstream 1.1.0) MERGED into enhanced → 4d7aa5583 (QA device PASS, RECORD c523589; template check waived).
- Studio v2: QA E2E PASS a–e (RECORD dc38ebd), fixes f7bc45ce4 + 60edc31d9. Then enhanced was merged in → integrate/mew-studio-v2 f4f6f13c2
  (conflict: SettingsModels.kt, DiscordRpc dropped as upstream removed it). APK run 52951807844. Draft PR #103 → enhanced.
- Open before #103 is ready: post-merge smoke, Mosaic hero crash triage (qa_engineer). Low: mini player overlaps page header.
- Harness gotcha: the artifact zip CONTAINS androidApp-full-debug.apk, so unzip before `adb install`.

## 2027-01-01 03:30 IST — lead takeover #4 (recovery verified from git/CI)
- enhanced 4d7aa5583 (PR #101 cs3 + PR #102 upstream 1.1.0 merged). PR #103 head integrate/mew-studio-v2 92d2663bb:
  CI green (Mew CloudStream Build 52963210651, PR Full Debug 52963218931, Repo Hygiene); failover fix verified on device
  (attempt 2/5→5/5 then "Playback error" + Sources). Lead reviewed 92d2663bb: chain URL carried across playReplacementSource; OK.
- Open before release: seek on latest APK, mini-player/header overlap, Studio UI consistency, upstream +16 commits after 0df8c3320.
- Release: MARKETING_VERSION 1.2.0 was bumped but never tagged/published (latest public 1.1.1). Next public release = 1.3.0
  via a final version-bump commit on enhanced (android-release.yml requires the bump to be the last app change).
### Branch cleanup (every deleted branch is preserved as tag archive/2027-01-01/<name>)
Deleted: cs3, integrate/cloudstream-repair, upstream/sync-20261231 (merged); upstream/sync-20261230 (all 16 picks are in upstream 1.1.0),
upstream/sync-20261230-812ba940f (superseded); feature/mew-enhance{,-details,-foundation,-home}, feature/mew-studio-v2-{designs,settings},
integrate/mew-studio, integrate/mew-studio-e2e, integrate/mew-studio-v2-settings (all contained in integrate/mew-studio-v2).
Kept: enhanced (default/protected), integrate/mew-studio-v2 (PR #103), notes/cloudstream-repair (tracker), tools/agent-skills (skills library, reference),
ci/remote-emulator, ci/emu-cmd3, ci/emu-out3 (emulator harness).
### Issues triage
#71 TV remote nav, #96 auto quality (upstream Smart Streams may cover), #97 selected-card colours, #98 per-gesture toggles: feature requests, not release blockers.
#99: upstream-sync bot tracker. No open app-bug issues.
### Assignments
| Agent | Branch | Deliverable |
|---|---|---|
| qa_engineer (owns emulator) | ci/emu-* | seek on 92d2663bb, mini-player overlap repro, screen sizes; then RC regression E2E |
| ui_engineer | integrate/mew-studio-v2-polish | overlap fix + Studio V2 consistency fixes, CI + APK |
| upstream_engineer | upstream/sync-20270101 | audited merge of upstream after 0df8c3320, draft PR |
Merge order: polish → integrate/mew-studio-v2 → PR #103 → enhanced; enhanced → upstream/sync-20270101 → PR → enhanced; release PR (CHANGELOG 1.3.0 + bump) last.
