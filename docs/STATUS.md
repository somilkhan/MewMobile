# MewMobile status

Updated 2026-12-25.

## Current state
- `enhanced` builds and passes Android host tests.
- Built-in sources (Phase 1): engine, Internet Archive source and Settings page merged (PR #85).
- Emulator testing: `Mew Emulator Test` workflow (manual) installs a PR APK, runs scripted taps, returns screenshots and logcat.

## Done (with evidence)
- PR #78: compile fix and stale tests. CI 51459994229 green.
- PR #79: plugin network guard. CI 51462478246 green.
- PR #80: audit, roadmap, risks and decisions docs.
- PR #82, #83, #86, #87: emulator workflow. Run 51665124143: APK installed, Mew splash and Mew sign-in screen rendered, no crash (emulator, not a physical phone).
- PR #85: built-in sources. 14 unit tests pass locally; live archive.org check returns streams for public-domain films and none for a 2023 film.
- Emulator run 51669286907 (PR #85 APK, emulator not phone): Content & Discovery shows Built-in sources; page renders; Test reports "Working · 5 results". Toggle run: master switch off greys out the list and persists after relaunch.

## Not verified
- Internet Archive streams on a title's stream list and actual playback: needs physical device.
- Per-source switch while master is on: NOT VERIFIED.
- iOS: nothing in this mission is verified on iOS.

## Next
1. Owner phone test: open a public-domain film (e.g. Night of the Living Dead 1968) and play an Internet Archive stream.
2. Phase 2 Sources Hub: one page per source type over the existing add-on, plugin, CloudStream and built-in pages.
3. Phase 3 conflict detection and de-duplication across sources.
4. iOS plugin redirect/DNS parity (R1/R2) and restoring `tools/upstream-merge` (R7).
