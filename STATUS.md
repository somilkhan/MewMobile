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
