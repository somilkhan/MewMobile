# AGENTS.md — permanent instructions for agents working on MewMobile

Repo: somilkhan/MewMobile (KMP/Compose, Android primary). Upstream: luqmanfadlli/NuvioMobile-Enhanced.
GitHub is the source of truth. Read this file, then `STATUS.md` and `RECORD.md` on branch `notes/cloudstream-repair`.

## Branch rules
- `enhanced` = default/stable. Only receives reviewed PR merges. `main` protected. Never force-push.
- `cs3` = CloudStream work (PR #101 → enhanced). Merge into enhanced only after device E2E.
- `feature/mew-enhance` = Mew Studio integration; `feature/mew-enhance-{foundation,home,details}` agent branches.
- `upstream/sync-YYYYMMDD` = upstream integration branches (see docs/engineering/UPSTREAM.md on them).
- `ci/*` = emulator harness only. Never merge into product branches.
- Commit trailer: `Co-authored-by: Perplexity <noreply@perplexity.ai>`.

## Build / CI
- Workflow "Mew CloudStream Build" runs host tests + build on push. Put `[build-apk]` in the commit message to get an APK artifact.
- Manual: `gh workflow run mew-cloudstream-build.yml --ref <branch> -R somilkhan/MewMobile`.

## Device E2E (tunnel-free, proven)
1. Push any commit to `ci/remote-emulator` → workflow "Remote Emulator (debug harness)" boots API 34 pixel_6 and runs run.sh (~5.5 h).
2. run.sh polls `ci/emu-cmd3`; each new commit's `cmd.sh` runs on the runner (adb available, 900 s timeout).
3. Output (out.txt, screenshots, logcat you save into cwd) is pushed to `ci/emu-out3` as commit "out <cmd sha>".
4. Install APKs inside cmd.sh with `gh run download <id> -R somilkhan/MewMobile` (GH_TOKEN is set) then `adb install -r`.
Cloudflare/bore tunnels failed earlier — do not rebuild them.

## Verification standard
Launching the player is not proof. Playback = position advances + video frames (screenshots) + logcat READY. Classify provider-side failures (403/dead domains) separately from integration bugs.
