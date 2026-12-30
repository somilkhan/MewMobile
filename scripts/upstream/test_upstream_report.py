#!/usr/bin/env python3
"""Self-test for upstream_report.py on a throwaway git repository.

Run: python3 scripts/upstream/test_upstream_report.py   (no network, no Gradle)
"""
from __future__ import annotations

import json
import shutil
import subprocess
import sys
import tempfile
import unittest
from pathlib import Path

HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import upstream_report  # noqa: E402


def sh(repo: Path, *args: str) -> str:
    return subprocess.run(["git", *args], cwd=repo, check=True, text=True, capture_output=True).stdout.strip()


def commit(repo: Path, path: str, text: str, msg: str) -> str:
    f = repo / path
    f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text(text)
    sh(repo, "add", path)
    sh(repo, "commit", "-q", "-m", msg)
    return sh(repo, "rev-parse", "HEAD")


class UpstreamReportTest(unittest.TestCase):
    def setUp(self) -> None:
        self.tmp = Path(tempfile.mkdtemp())
        r = self.repo = self.tmp / "repo"
        r.mkdir()
        sh(r, "init", "-q", "-b", "main")
        sh(r, "config", "user.email", "t@example.com")
        sh(r, "config", "user.name", "t")
        shutil.copy(HERE / "areas.json", self.tmp / "areas.json")
        commit(r, "composeApp/src/commonMain/kotlin/a/player/Player.kt", "v1\n", "base")
        commit(r, "composeApp/src/commonMain/kotlin/a/home/HomeScreen.kt", "home v1\n", "base home")
        base = sh(r, "rev-parse", "HEAD")
        sh(r, "switch", "-q", "-c", "up")
        self.clean = commit(r, "composeApp/src/commonMain/kotlin/a/trakt/Trakt.kt", "t\n", "fix(trakt): retry")
        self.conflict = commit(r, "composeApp/src/commonMain/kotlin/a/home/HomeScreen.kt", "home upstream\n", "fix(home): change")
        self.protected = commit(r, "composeApp/src/commonMain/kotlin/a/cloudstream/X.kt", "x\n", "feat(cs): x")
        self.release = commit(r, "store.json", "{}\n", "chore(store): publish 9")
        sh(r, "update-ref", "refs/remotes/upstream/enhanced", "HEAD")
        sh(r, "switch", "-q", "main")
        commit(r, "composeApp/src/commonMain/kotlin/a/home/HomeScreen.kt", "home mew\n", "mew home")
        (self.tmp / "BASELINE").write_text(f"upstream_ref=enhanced\nbaseline={base}\n")
        (self.tmp / "decisions.tsv").write_text(f"# header\n{self.release[:9]}\tskipped\t2026-01-01\tmain\tMew release identity\n")

    def tearDown(self) -> None:
        shutil.rmtree(self.tmp)

    def run_report(self) -> dict:
        out = self.tmp / "r.json"
        rc = upstream_report.main([
            "--repo", str(self.repo), "--base", "main",
            "--baseline-file", str(self.tmp / "BASELINE"),
            "--decisions-file", str(self.tmp / "decisions.tsv"),
            "--areas-file", str(self.tmp / "areas.json"),
            "--out", str(self.tmp / "r.md"), "--json", str(out),
        ])
        self.assertEqual(rc, 0)
        return json.loads(out.read_text())

    def test_verdicts_and_predictions(self) -> None:
        data = self.run_report()
        by = {c["sha"]: c for c in data["commits"]}
        self.assertEqual(by[self.clean]["verdict"], "ADOPT?")
        self.assertEqual(by[self.clean]["pick_conflicts"], [])
        self.assertEqual(by[self.conflict]["risk"], "high")
        self.assertIn("composeApp/src/commonMain/kotlin/a/home/HomeScreen.kt", by[self.conflict]["pick_conflicts"])
        self.assertEqual(by[self.protected]["verdict"], "DEFER?")
        self.assertEqual(by[self.release]["verdict"], "SKIPPED")
        meta = data["meta"]
        self.assertFalse(meta["merge_clean"])
        self.assertEqual(meta["clean_prefix_tip"], self.clean)
        self.assertEqual(meta["clean_prefix_count"], 1)
        self.assertEqual(meta["pending"], 3)
        self.assertIn("## Commits by area", (self.tmp / "r.md").read_text())

    def test_cherry_picked_commit_is_already_in(self) -> None:
        sh(self.repo, "cherry-pick", self.clean)
        data = self.run_report()
        by = {c["sha"]: c for c in data["commits"]}
        self.assertEqual(by[self.clean]["verdict"], "ALREADY-IN")


if __name__ == "__main__":
    unittest.main(verbosity=2)
