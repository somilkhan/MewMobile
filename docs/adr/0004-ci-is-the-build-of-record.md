# 0004. GitHub Actions is the build of record; JDK-free local gates

- Status: Accepted (documents the 2026-12-11 decision in docs/cloudstream/STATUS.md)
- Date: 2026-12-30
- Deciders: maintainer

## Context

The Gradle build needs JDK 17, Android SDK 37 and a 12 GB heap. The founder works from a phone;
agent sandboxes usually have no JDK and ~8 GB RAM. There is no detekt/ktlint/Android Lint
configuration, and adding one would flag thousands of existing upstream lines.

## Decision

- `mew-cloudstream-build.yml` (host tests + compile, APK on `[build-apk]`) is the verification of
  record for every branch (`integrate/**`, `upstream/**` pushes, or `workflow_dispatch`).
- Local gates must run without a JDK: `scripts/check_no_nuvio_branding.py`,
  `scripts/check_repo_hygiene.py`, `scripts/upstream/test_upstream_report.py`.
- No Kotlin linter is added now. If one is added later it must start with a generated baseline
  and only fail on new findings (new ADR required).

## Consequences

Each verification round costs a CI run (~10-30 min). Batch related commits before pushing and
always quote the run id for the exact head SHA.
