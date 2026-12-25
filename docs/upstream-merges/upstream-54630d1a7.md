# Upstream sync merge: luqmanfadlli/NuvioMobile-Enhanced `enhanced` @ `54630d1a7`

Branch: `integrate/upstream-sync-54630d1a7` (base MewMobile `enhanced` @ `c10501b79`).
Merge base: `a79847046`. Upstream tip merged: `54630d1a7`
("fix(watched): keep tracker history when a show gets a new episode", 2026-12-22).
`luq/HEAD` points at `luq/enhanced`, so that is the default branch merged.

Divergence at fetch time: **2 commits** on `luq/enhanced` not in `enhanced`
(`7cef7266b` chore(store-beta): publish 1.1.0-beta.10; `54630d1a7` fix(watched)),
1291 commits on `enhanced` not in `luq/enhanced`, merge-base `a79847046`.
Total upstream diff from merge-base: 2 files, +27/-5.

## Conflicts resolved

- `composeApp/src/commonMain/kotlin/com/nuvio/app/features/watched/WatchedRepository.kt`
  — **auto-merged, no conflict**: luq's `trackerHistorySync` plumbing (new param on
  `unmarkWatched`/`pushDeleteToServer`/`deleteWatchedFromTrackedProviders`-inner,
  `Skip` for the series-marker removal so tracker history survives a new episode,
  no `ServerWatched.mirror` on skip) combined with Mew's rebranded log lines
  ("Mew Sync" at the push/delete failure catches). Verified by reviewing the
  staged diff hunk by hunk; both Mew log lines are present.
- `store-beta.json` — **ours**: upstream only added its 1.1.0-beta.10 Nuvio IPA
  entry (luqmanfadlli download URL, "Nuvio Enhanced" notes). Same decision as
  the `a79847046` sync: Mew Beta identity, privacy wording and empty `versions`
  list are kept; no Nuvio build is listed in Mew's store source.

No other files were touched by the upstream side, so no other resolutions were
needed. No duplicate settings were introduced.

## Invariants checked after merge

- `.github/workflows/discontinue-legacy-main.yml` — **INERT STUB preserved**:
  the merge did not restore the upstream auto-close workflow. The file still
  triggers only on `workflow_dispatch` under the name "Mew PR intake policy"
  with the explanatory disabled-for-MewMobile header (stub from `3fc10d284`).
  No follow-up commit was needed.
- CloudStream 4.9.1 AAR wiring unchanged: `composeApp/build.gradle.kts` still
  references `libs/cloudstream-runtime-api-4.9.1-c92e0cf.aar`; proguard keeps
  (`proguard-cloudstream-full.pro`, `proguard-rules.pro`) untouched.
- `python3 scripts/check_no_nuvio_branding.py` — OK on the merged tree.
- `tools/upstream-merge/` static checks named in `MEW_INTEGRATION.md` do not
  exist in this tree; CI (`mew-cloudstream-build.yml`: host tests +
  `compileAndroidMain`) is the compile proof.
