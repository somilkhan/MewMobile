---
name: ci-verify
description: Build and test MewMobile through GitHub Actions and report evidence. Use before claiming a change builds, passes tests or is done, and whenever a local JDK/Gradle run is not possible.
---

# CI verify

GitHub Actions is the build of record ([ADR 0004](../../../docs/adr/0004-ci-is-the-build-of-record.md));
every workflow is listed in [docs/ci.md](../../../docs/ci.md).

## Run

```bash
python3 scripts/check_repo_hygiene.py && python3 scripts/check_no_nuvio_branding.py   # no JDK needed
git push -u origin <branch>      # integrate/** and upstream/** run Mew CloudStream Build on push
gh workflow run mew-cloudstream-build.yml --repo somilkhan/MewMobile --ref <branch>   # other branches
gh run list --repo somilkhan/MewMobile --branch <branch> --limit 3 \
  --json databaseId,headSha,status,conclusion
gh run watch <run-id> --repo somilkhan/MewMobile --exit-status
```

`[build-apk]` in the head commit message also builds and uploads the debug APK.

## When it is red

```bash
gh run view <run-id> --repo somilkhan/MewMobile --log-failed | tail -200
gh run download <run-id> --repo somilkhan/MewMobile -n android-host-test-reports-<run-id>   # uploaded on failure
```

Fix the cause, push, and rerun. Do not mark tests `@Ignore` or loosen assertions to get green;
if a failure predates your change, prove it with a run on the base branch and say so.

## Report evidence

Before writing "done", "passes" or "fixed", check (superpowers verification-before-completion):

- The run's `headSha` equals your branch head (`git rev-parse HEAD`).
- Quote: workflow name, run id, conclusion, and which jobs ran (host tests, compile, APK).
- Anything not exercised by CI (device behavior, iOS, playback) is `NOT VERIFIED`.
