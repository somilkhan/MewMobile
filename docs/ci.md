# CI workflows

GitHub Actions is the build of record ([ADR 0004](adr/0004-ci-is-the-build-of-record.md)).
How to run and read it: [ci-verify skill](../.agents/skills/ci-verify/SKILL.md).
Scheduled workflows only run the version on the default branch (`enhanced`).

## Build and test

| Workflow | Triggers | What it does |
| --- | --- | --- |
| `mew-cloudstream-build.yml` (Mew CloudStream Build) | push to `enhanced`, `integrate/**`, `upstream/**`; PR to `enhanced`; dispatch | Branding grep on `strings.xml`, `:composeApp:testAndroidHostTest`, `:composeApp:compileAndroidMain` (full distribution). With `[build-apk]` in the commit message: Rust + `:androidApp:assembleFullDebug`, package-id + signing checks, APK artifact `mew-cloudstream-full-debug`. Test reports uploaded on failure as `android-host-test-reports-<run id>`. **The main gate.** |
| `repo-hygiene.yml` (Repo Hygiene) | push/PR touching docs, agent files, scripts or workflows; dispatch | No JDK: `scripts/check_repo_hygiene.py`, `scripts/check_no_nuvio_branding.py`, upstream tooling tests, actionlint. |
| `pr-full-debug-build.yml` + `pr-full-debug-build-comment.yml` | PR to `enhanced` / `workflow_run` | Full debug APK for a PR and a comment with the artifact link. |
| `pr-template-check.yml` | PR events | Fails when the PR body misses sections of `.github/PULL_REQUEST_TEMPLATE.md`. |
| `ios-test-build.yml` | dispatch | Unsigned test IPA. iOS is not a published Mew platform. |
| `build-cloudstream-aar.yml` | dispatch | Rebuilds the CloudStream runtime AAR. |

PRs and pushes made with the workflow `GITHUB_TOKEN` (for example the upstream-sync draft PR)
do not trigger other workflows; that is why `upstream-sync.yml` runs host tests itself.

## Upstream

| Workflow | Triggers | What it does |
| --- | --- | --- |
| `upstream-sync.yml` (Upstream Sync) | Mondays 03:00 UTC; dispatch (`upstream_ref`, `base_ref`, `create_branch`, `update_issue`) | `scripts/upstream/upstream_report.py` report (artifact + job summary) → opens/updates the `upstream-sync` tracking issue → merges the cleanly mergeable upstream slice onto `upstream/sync-<date>-<sha>` → host tests + compile on it → draft PR into `enhanced` (or, while Actions may not create PRs here, a compare link on the issue). Never pushes to protected branches. See [upstream/README.md](upstream/README.md). |

## Release

| Workflow | Triggers | What it does |
| --- | --- | --- |
| `android-release.yml` (Build Mew Release) | push to `enhanced`; dispatch | Mew release: full release APKs + unsigned sideload IPA, signing check, GitHub release (validates release metadata first). |
| `mobile-release.yml` (Build Mobile Release) | dispatch | Inherited multi-platform release pipeline (Android, iOS, store source). |
| `update-store-source.yml` | release published; `workflow_call` | Updates the sideload source JSON. |

## Issue hygiene and inert stubs

| Workflow | Triggers | What it does |
| --- | --- | --- |
| `triage-needs-info.yml` | issues; dispatch | Labels issues missing details (`.github/scripts/triage.js`). |
| `stale-needs-info.yml`, `close-stale-issues.yml` | daily schedule; dispatch | Close unanswered / inactive issues. |
| `discontinue-legacy-main.yml` | dispatch only | Inert stub kept so upstream's version does not come back on merge; `scripts/upstream/postmerge_check.py` checks it stays inert. |

## Not gated (yet)

No ktlint/detekt/Android Lint gate: the repo has no configuration or baseline for them, and
adding one would fail on existing code. Adding one needs a baseline file committed in the same
change (see ADR 0004).
