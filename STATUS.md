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
