#!/usr/bin/env python3
"""Static checks after an upstream merge or cherry-pick (no JDK needed).

Run from the repo root on the integration branch:
  python3 scripts/upstream/postmerge_check.py --against origin/enhanced

Checks:
1. No conflict markers in tracked text files.
2. The number of `// Mew hook` lines did not drop compared with --against
   (a drop usually means a hook was lost while taking upstream's file).
3. `scripts/check_no_nuvio_branding.py` passes.
4. The Mew-disabled upstream workflow stub stays inert
   (`discontinue-legacy-main.yml` must only have `workflow_dispatch`).
5. Mew wordmark mapping is intact (`mew_brand_logo` still referenced by AppIconResources.kt).
Exit 1 on any failure.
"""
from __future__ import annotations

import argparse
import re
import subprocess
import sys
from pathlib import Path

# The checkout being checked is the current directory's repository, so this file can be
# run from another worktree (e.g. a sync branch that predates the script).
ROOT = Path(subprocess.run(["git", "rev-parse", "--show-toplevel"], text=True, capture_output=True,
                           check=True).stdout.strip())
MARKER = re.compile(r"^(<<<<<<< |>>>>>>> |\|\|\|\|\|\|\| )", re.M)
HOOK = "Mew hook"
TEXT_SUFFIXES = {".kt", ".kts", ".xml", ".json", ".md", ".yml", ".yaml", ".swift", ".py", ".properties", ".toml", ".pro"}


def git(*args: str) -> str:
    return subprocess.run(["git", *args], cwd=ROOT, check=True, text=True, capture_output=True).stdout


def hook_count(ref: str | None) -> int:
    args = ["grep", "-c", HOOK]
    if ref:
        args.append(ref)
    args += ["--", "composeApp/src"]
    proc = subprocess.run(["git", *args], cwd=ROOT, text=True, capture_output=True)
    return sum(int(line.rsplit(":", 1)[1]) for line in proc.stdout.splitlines() if line)


def main() -> int:
    ap = argparse.ArgumentParser()
    ap.add_argument("--against", default="origin/enhanced", help="ref whose Mew hook count must not drop")
    args = ap.parse_args()
    failures: list[str] = []

    for path in git("ls-files").splitlines():
        p = ROOT / path
        if p.suffix not in TEXT_SUFFIXES or not p.is_file() or "/archive/" in path:
            continue
        try:
            text = p.read_text(errors="ignore")
        except OSError:
            continue
        if MARKER.search(text):
            failures.append(f"conflict marker: {path}")

    before, after = hook_count(args.against), hook_count(None)
    print(f"Mew hooks: {args.against}={before} worktree={after}")
    if after < before:
        failures.append(f"Mew hook count dropped from {before} to {after}; diff with: "
                        f"git grep -n '{HOOK}' {args.against} -- composeApp/src")

    brand = subprocess.run([sys.executable, str(ROOT / "scripts/check_no_nuvio_branding.py")], cwd=ROOT, text=True, capture_output=True)
    print(brand.stdout.strip())
    if brand.returncode != 0:
        failures.append("branding check failed (see above)")

    stub = ROOT / ".github/workflows/discontinue-legacy-main.yml"
    if stub.exists():
        on_block = stub.read_text().split("\non:", 1)[-1].split("\njobs:", 1)[0]
        if re.search(r"^\s+(pull_request|pull_request_target|push|schedule|issues)\s*:", on_block, re.M):
            failures.append("discontinue-legacy-main.yml gained a real trigger; keep it workflow_dispatch only")

    icons = list(ROOT.glob("composeApp/src/commonMain/kotlin/**/AppIconResources.kt"))
    if icons and not any("mew_brand_logo" in f.read_text() or "mew_wordmark" in f.read_text() for f in icons):
        failures.append("AppIconResources.kt no longer maps to the Mew wordmark")

    for f in failures:
        print(f"FAIL: {f}")
    print("OK" if not failures else f"{len(failures)} failure(s)")
    return 1 if failures else 0


if __name__ == "__main__":
    sys.exit(main())
