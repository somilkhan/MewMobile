# AGENTS.md — MewMobile

Instructions for AI coding agents (and humans) working in this repository. This is the
single source of truth; `CLAUDE.md`, `GEMINI.md` and `.github/copilot-instructions.md` only
point here. The closest `AGENTS.md` to the file you edit adds module-specific rules
([composeApp/AGENTS.md](composeApp/AGENTS.md)).

## What this is

Mew is an Android-first Kotlin Multiplatform + Compose Multiplatform media client. It is a fork
chain: [NuvioMedia/NuvioMobile](https://github.com/NuvioMedia/NuvioMobile) `cmp-rewrite` →
[luqmanfadlli/NuvioMobile-Enhanced](https://github.com/luqmanfadlli/NuvioMobile-Enhanced)
`enhanced` ("upstream", "luq") → this repo `somilkhan/MewMobile` `enhanced`. Mew adds an
embedded CloudStream extension runtime, Mew branding/players/downloads and more on top.
Upstream tracking is automated: see [docs/upstream/README.md](docs/upstream/README.md).

## Build and test

Gradle needs JDK 17, an Android SDK (compile API 37) and ~12 GB heap
(`gradle.properties`). Most agent sandboxes and the founder's phone cannot run it, so
**GitHub Actions is the build of record**. Commands (from the repo root):

| Purpose | Command | Where verified |
| --- | --- | --- |
| Android host tests (the main suite; ~540 `*Test.kt` files across source sets) | `./gradlew :composeApp:testAndroidHostTest -Pnuvio.android.distribution=full` | CI `mew-cloudstream-build.yml` |
| Compile Android sources (no APK) | `./gradlew :composeApp:compileAndroidMain -Pnuvio.android.distribution=full` | CI, same workflow |
| Debug APK (`com.mew.mobile.debug`) | `./gradlew :androidApp:assembleFullDebug -Pnuvio.android.distribution=full` (needs Rust + cargo-ndk for native libs) | CI when the commit message contains `[build-apk]` |
| One test class | add `--tests 'com.nuvio.app.features.trakt.TraktSyncRepositoryTest'` to the host-test command | standard Gradle `Test` filter; not separately verified in CI |
| Branding gate (no JDK) | `python3 scripts/check_no_nuvio_branding.py` | local + CI |
| Agent-docs / hygiene gate (no JDK) | `python3 scripts/check_repo_hygiene.py` | local + CI `repo-hygiene.yml` |
| Upstream report (no JDK) | `python3 scripts/upstream/upstream_report.py --fetch` | local + CI `upstream-sync.yml` |

Run CI on your branch:

```bash
git push -u origin <branch>                 # integrate/** and upstream/** pushes run the build automatically
gh workflow run mew-cloudstream-build.yml --repo somilkhan/MewMobile --ref <branch>   # any other branch
gh run list --repo somilkhan/MewMobile --branch <branch> --limit 3
gh run watch <run-id> --repo somilkhan/MewMobile --exit-status
```

Always pass `--repo somilkhan/MewMobile` (or run `gh repo set-default somilkhan/MewMobile` once):
with a git remote named `upstream`, `gh` otherwise targets luqman's repository.
Add `[build-apk]` to a commit message only when you need an installable APK (adds ~20 min).

## Repository map

| Path | Contents |
| --- | --- |
| `composeApp/` | All app code, one KMP module. Source sets and rules: [composeApp/AGENTS.md](composeApp/AGENTS.md) |
| `androidApp/` | Android packaging, flavors (`full`, `playstore`), signing |
| `iosApp/`, `MPVKit/`, `libass-android/`, `native/` | iOS app, native player/subtitle/usenet engines |
| `.github/workflows/` | CI ([docs/ci.md](docs/ci.md) lists every workflow) |
| `scripts/` | Build, release, branding and upstream tooling (`scripts/upstream/`) |
| `docs/` | Architecture, ADRs, upstream records, designs. Index: [docs/README.md](docs/README.md) |
| `specs/` | Spec-driven change proposals: [specs/README.md](specs/README.md) |
| `.agents/skills/` | Repo Agent Skills (`SKILL.md` format). `.claude/skills` is a symlink to it |

## CloudStream pipeline (where to look)

Read [docs/architecture/cloudstream.md](docs/architecture/cloudstream.md) before touching it.
Short version: repository manifest → `CloudStreamRepositoryParser` → `.cs3` install with
SHA-256 + `CloudStreamPackageInspector` → `CloudStreamPlatformRuntime.android.kt` loads the
DEX with `PathClassLoader` through the `com.lagradost.cloudstream3` shims → `MainAPI`
calls via `CloudStreamRepository` (`getMainPage`/`search`/`load`/`loadLinks`) → Mew surfaces
in `*/mew/MewCloudStream*Support.kt` → `CloudStreamNuvioAdapter` → `StreamItem` → player.

## Rules that are not negotiable

1. **Branding.** User-visible text says Mew. Never take upstream Nuvio artwork, wordmarks or
   splash assets. Gates: `scripts/check_no_nuvio_branding.py`, the CI string lint, and
   `AppIconOptionTest`. Details: [MEW_INTEGRATION.md](MEW_INTEGRATION.md).
2. **Upstream-friendly code.** Mew-only code goes in `features/<feature>/mew/*.kt` with the
   upstream package; upstream files only get one-line `// Mew hook` calls. Do not rename
   `nuvio` identifiers. See [ADR 0003](docs/adr/0003-mew-folder-convention.md).
3. **Merge, never rebase, upstream.** Long-lived fork; see [ADR 0002](docs/adr/0002-upstream-merge-not-rebase.md).
4. **Protected branches.** Never push to, force-push, or reset `enhanced` or any release branch.
   Work on `integrate/<topic>`, `upstream/sync-<yyyymmdd>`, `feature/<topic>` or `notes/<topic>`.
5. **Commits.** Explicit pathspecs (`git add <paths>`), never `git add -A` in a shared tree.
   Conventional subjects (`fix(player): …`). If an AI wrote the change, end the message with
   `Co-authored-by: Perplexity <noreply@perplexity.ai>` exactly once.
6. **Evidence labels.** Claim `VERIFIED` only with a CI run id, test name or device log. Otherwise
   write `NOT VERIFIED` / `NOT RUN`. "Compiles" is not "works".
7. **CONTRIBUTING.md applies to agents too.** No cosmetic UI changes, unrequested features,
   dependency additions or broad refactors without an approved issue.

## Parallel agents

Several agents often work at once. Follow [docs/agents/PARALLEL_WORK.md](docs/agents/PARALLEL_WORK.md):
one `git worktree` per agent, one branch per task, declared file ownership, and merges only by the
coordinating agent. Check [docs/agents/HANDOVER.md](docs/agents/HANDOVER.md) for who owns what
right now, and update it when you stop.

## Skills in this repo

| Skill | Use it when |
| --- | --- |
| [upstream-sync](.agents/skills/upstream-sync/SKILL.md) | Evaluating or integrating upstream commits |
| [ci-verify](.agents/skills/ci-verify/SKILL.md) | Building/testing through GitHub Actions and reporting evidence |
| [parallel-worktrees](.agents/skills/parallel-worktrees/SKILL.md) | Starting, coordinating or merging parallel agent work |
| [cloudstream-change](.agents/skills/cloudstream-change/SKILL.md) | Any change to the CloudStream runtime, shims or surfaces |
| [handover](.agents/skills/handover/SKILL.md) | Ending a session or picking up someone else's work |

## Definition of done

- Host tests and compile green in CI for the exact head SHA (quote the run id).
- New behavior has a host test where it is testable without a device.
- `python3 scripts/check_repo_hygiene.py` and `python3 scripts/check_no_nuvio_branding.py` pass.
- Durable decisions recorded (ADR, `docs/upstream/decisions.tsv`, or the relevant doc);
  transient logs stay out of the repo (use a `notes/<topic>` branch).
- [docs/agents/HANDOVER.md](docs/agents/HANDOVER.md) updated if work is left open.
