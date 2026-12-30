#!/usr/bin/env python3
"""Upstream delta report for MewMobile.

Compares a Mew branch (default: HEAD) with the upstream fork
luqmanfadlli/NuvioMobile-Enhanced and writes a Markdown + JSON report:

- the recorded baseline (docs/upstream/BASELINE) and the live merge-base;
- ahead/behind counts;
- every upstream commit since the baseline, grouped by area, with:
  - whether an equivalent patch is already in the Mew branch (git cherry),
  - a recorded decision from docs/upstream/decisions.tsv, if any,
  - overlap with protected (active CloudStream work), Mew-custom and hybrid paths,
  - a cherry-pick conflict prediction (git merge-tree --write-tree --merge-base),
  - a suggested verdict (ADOPT / ADAPT / DEFER / SKIP) for the human/agent review;
- a whole-merge conflict prediction for the upstream tip.

Nothing is merged or pushed. Needs git >= 2.40 and Python 3.9+, no other deps.

Usage (repo root):
  python3 scripts/upstream/upstream_report.py --fetch
  python3 scripts/upstream/upstream_report.py --base origin/enhanced \
      --out docs/upstream/reports/latest.md --json /tmp/upstream.json
Exit code: 0 always on success (use --fail-on-pending to exit 3 when there
are pending, undecided upstream commits).
"""
from __future__ import annotations

import argparse
import datetime as _dt
import fnmatch
import json
import re
import subprocess
import sys
from collections import OrderedDict
from dataclasses import asdict, dataclass, field
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
DEFAULT_UPSTREAM_URL = "https://github.com/luqmanfadlli/NuvioMobile-Enhanced.git"
DEFAULT_REMOTE = "upstream"
DEFAULT_REF = "enhanced"
SCOPE_RE = re.compile(r"^(?P<type>[a-zA-Z]+)(?:\((?P<scope>[^)]+)\))?!?:\s")
RELEASE_SUBJECT_RE = re.compile(r"^(chore\(store(-beta)?\)|bump version\b)", re.I)
VALID_DECISIONS = {"adopted", "adapted", "skipped", "deferred"}


def git(*args: str, check: bool = True) -> subprocess.CompletedProcess:
    proc = subprocess.run(["git", *args], cwd=ROOT, text=True, capture_output=True)
    if check and proc.returncode != 0:
        raise SystemExit(f"git {' '.join(args)} failed ({proc.returncode}):\n{proc.stderr.strip()}")
    return proc


def out(*args: str) -> str:
    return git(*args).stdout.strip()


# --------------------------------------------------------------------------- config


def load_areas(path: Path) -> dict:
    data = json.loads(path.read_text())

    def globs(section: str) -> list[str]:
        return list(data.get(section, {}).get("globs", []))

    areas = OrderedDict((k, v) for k, v in data.get("areas", {}).items() if not k.startswith("_"))
    return {
        "protected": globs("protected"),
        "mew_custom": globs("mew_custom"),
        "hybrid": globs("hybrid"),
        "areas": areas,
    }


def match_any(path: str, patterns: list[str]) -> bool:
    return any(fnmatch.fnmatchcase(path, p) for p in patterns)


def read_baseline(path: Path) -> dict[str, str]:
    values: dict[str, str] = {}
    if not path.exists():
        return values
    for line in path.read_text().splitlines():
        line = line.strip()
        if not line or line.startswith("#") or "=" not in line:
            continue
        key, value = line.split("=", 1)
        values[key.strip()] = value.strip()
    return values


@dataclass
class Decision:
    sha: str
    decision: str
    date: str
    branch: str
    reason: str


def read_decisions(path: Path) -> list[Decision]:
    rows: list[Decision] = []
    if not path.exists():
        return rows
    for n, line in enumerate(path.read_text().splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        parts = line.split("\t")
        if len(parts) < 5:
            raise SystemExit(f"{path}:{n}: expected 5 tab-separated columns, got {len(parts)}")
        sha, decision, date, branch, reason = parts[0], parts[1].lower(), parts[2], parts[3], "\t".join(parts[4:])
        if decision not in VALID_DECISIONS:
            raise SystemExit(f"{path}:{n}: decision must be one of {sorted(VALID_DECISIONS)}")
        rows.append(Decision(sha.strip(), decision, date, branch, reason.strip()))
    return rows


def find_decision(sha: str, decisions: list[Decision]) -> Decision | None:
    for d in decisions:
        if len(d.sha) >= 7 and sha.startswith(d.sha):
            return d
    return None


# --------------------------------------------------------------------------- model


@dataclass
class Commit:
    sha: str
    short: str
    subject: str
    author: str
    date: str
    files: list[str]
    area: str
    in_base: bool = False
    decision: Decision | None = None
    protected: list[str] = field(default_factory=list)
    mew_custom: list[str] = field(default_factory=list)
    hybrid: list[str] = field(default_factory=list)
    pick_conflicts: list[str] | None = None  # None = not predicted
    risk: str = "low"
    verdict: str = "ADOPT?"
    why: str = ""


def classify_area(subject: str, files: list[str], areas: OrderedDict) -> str:
    m = SCOPE_RE.match(subject)
    if m and m.group("scope"):
        return m.group("scope").split(",")[0].strip().lower()
    counts: dict[str, int] = {}
    for f in files:
        for name, globs in areas.items():
            if match_any(f, globs):
                counts[name] = counts.get(name, 0) + 1
                break
    if counts:
        return max(counts.items(), key=lambda kv: kv[1])[0]
    if subject.lower().startswith(("i18n", "update", "add") ) and any("/values" in f for f in files):
        return "i18n"
    return "misc"


def predict_pick(base: str, sha: str) -> list[str]:
    """Return conflicting paths if `sha` were cherry-picked onto `base` ([] = clean)."""
    parents = out("rev-list", "--parents", "-n", "1", sha).split()
    if len(parents) < 2:
        return ["<root commit>"]
    proc = git("merge-tree", "--write-tree", "--name-only", "--no-messages",
               f"--merge-base={parents[1]}", base, sha, check=False)
    if proc.returncode == 0:
        return []
    if proc.returncode == 1:
        lines = proc.stdout.strip().splitlines()
        return lines[1:] or ["<unknown>"]
    raise SystemExit(f"merge-tree failed for {sha}: {proc.stderr.strip()}")


def predict_merge(base: str, tip: str) -> list[str]:
    proc = git("merge-tree", "--write-tree", "--name-only", "--no-messages", base, tip, check=False)
    if proc.returncode == 0:
        return []
    if proc.returncode == 1:
        return proc.stdout.strip().splitlines()[1:]
    raise SystemExit(f"merge-tree failed: {proc.stderr.strip()}")


def clean_prefix(base: str, start: str, tip: str) -> tuple[str, int]:
    """Newest first-parent upstream commit after `start` that merges into `base` cleanly.

    Walks forward and stops at the first conflicting commit, so the result is a
    contiguous, reviewable slice of upstream history. Returns ("", 0) if even the
    first new commit conflicts.
    """
    best, count = "", 0
    for n, sha in enumerate(out("rev-list", "--first-parent", "--reverse", f"{start}..{tip}").split(), 1):
        if predict_merge(base, sha):
            break
        best, count = sha, n
    return best, count


def assess(c: Commit) -> None:
    if c.in_base:
        c.risk, c.verdict, c.why = "none", "ALREADY-IN", "equivalent patch already on the Mew branch"
        return
    if c.decision:
        c.verdict = c.decision.decision.upper()
        c.why = f"recorded {c.decision.date} on {c.decision.branch}: {c.decision.reason}"
        c.risk = "recorded"
        return
    if RELEASE_SUBJECT_RE.match(c.subject):
        c.risk, c.verdict, c.why = "low", "SKIP?", "upstream release/version bookkeeping; Mew has its own release identity"
        return
    reasons = []
    if c.protected:
        c.risk, c.verdict = "high", "DEFER?"
        reasons.append(f"touches {len(c.protected)} protected CloudStream path(s)")
    if c.pick_conflicts:
        c.risk = "high"
        if c.verdict != "DEFER?":
            c.verdict = "ADAPT?"
        reasons.append(f"cherry-pick conflicts in {len(c.pick_conflicts)} file(s)")
    if c.risk != "high" and (c.mew_custom or c.hybrid):
        c.risk, c.verdict = "medium", "ADAPT?"
        reasons.append(f"overlaps {len(c.mew_custom)} Mew-custom / {len(c.hybrid)} hybrid path(s)")
    if not reasons:
        reasons.append("applies cleanly, no Mew-custom overlap")
    c.why = "; ".join(reasons)


# --------------------------------------------------------------------------- report


def md_escape(s: str) -> str:
    return s.replace("|", "\\|")


def render_markdown(meta: dict, commits: list[Commit], merge_conflicts: list[str]) -> str:
    pending = [c for c in commits if not c.in_base and not c.decision]
    deferred = [c for c in commits if not c.in_base and c.decision and c.decision.decision == "deferred"]
    lines = [
        "# Upstream delta report",
        "",
        "Generated by `scripts/upstream/upstream_report.py`. Do not edit by hand; rerun the script.",
        "Verdicts ending in `?` are heuristics. A reviewer confirms them with the",
        "[upstream-sync skill](../../../.agents/skills/upstream-sync/SKILL.md) and records them in",
        "[decisions.tsv](../decisions.tsv).",
        "",
        "## Summary",
        "",
        "| Item | Value |",
        "| --- | --- |",
        f"| Generated (UTC) | {meta['generated']} |",
        f"| Upstream | `{meta['upstream_repo']}` `{meta['upstream_ref']}` @ `{meta['upstream_tip'][:10]}` ({meta['upstream_tip_desc']}) |",
        f"| Mew branch | `{meta['base_ref']}` @ `{meta['base_sha'][:10]}` |",
        f"| Recorded baseline | `{meta['baseline'][:10] or 'none'}` |",
        f"| Live merge-base | `{meta['merge_base'][:10]}` ({meta['merge_base_desc']}) |",
        f"| Mew ahead / behind upstream | {meta['ahead']} / {meta['behind']} commits |",
        f"| Upstream non-merge commits since baseline | {len(commits)} |",
        f"| Already in Mew / decided / pending | {meta['already_in']} / {meta['decided']} / {len(pending)} |",
        f"| Open work (pending + deferred) | {len(pending) + len(deferred)} |",
        f"| Files changed upstream since baseline | {meta['upstream_files']} |",
        f"| Whole-merge prediction | {'clean' if not merge_conflicts else f'{len(merge_conflicts)} conflicted file(s)'} |",
        f"| Clean merge prefix | {meta['clean_prefix_count']} of {meta['first_parent_total']} first-parent commits"
        + (f" (up to `{meta['clean_prefix_tip'][:10]}`)" if meta['clean_prefix_tip'] else "") + " |",
        "",
    ]
    verdicts: dict[str, int] = {}
    for c in commits:
        verdicts[c.verdict] = verdicts.get(c.verdict, 0) + 1
    lines += ["Verdict counts: " + ", ".join(f"`{k}` {v}" for k, v in sorted(verdicts.items())), ""]

    if merge_conflicts:
        lines += ["## Whole-merge conflicts (`git merge-tree`)", ""]
        lines += [f"- `{p}`" for p in merge_conflicts] + [""]

    groups: "OrderedDict[str, list[Commit]]" = OrderedDict()
    for c in sorted(commits, key=lambda c: c.area):
        groups.setdefault(c.area, []).append(c)
    lines += ["## Commits by area", ""]
    for area, items in groups.items():
        lines += [f"### {area} ({len(items)})", "",
                  "| Commit | Subject | Risk | Verdict | Why |", "| --- | --- | --- | --- | --- |"]
        for c in items:
            lines.append(f"| `{c.short}` | {md_escape(c.subject)} | {c.risk} | {c.verdict} | {md_escape(c.why)} |")
        lines.append("")

    flagged = [c for c in commits if c.protected or c.pick_conflicts]
    if flagged:
        lines += ["## Overlap details", "", "Protected = active CloudStream files (`scripts/upstream/areas.json`).", ""]
        for c in flagged:
            lines.append(f"- `{c.short}` {md_escape(c.subject)}")
            if c.protected:
                lines.append("  - protected: " + ", ".join(f"`{p}`" for p in c.protected[:8]))
            if c.pick_conflicts:
                lines.append("  - pick conflicts: " + ", ".join(f"`{p}`" for p in c.pick_conflicts[:8]))
        lines.append("")

    candidates = [c for c in commits if c.verdict == "ADOPT?"]
    lines += ["## Low-risk adoption candidates", ""]
    if candidates:
        lines += ["Clean cherry-pick onto the Mew branch, no protected / Mew-custom / hybrid overlap.", ""]
        lines += [f"- `{c.short}` {md_escape(c.subject)}" for c in candidates]
    else:
        lines.append("None.")
    lines.append("")
    return "\n".join(lines)


def main(argv: list[str] | None = None) -> int:
    ap = argparse.ArgumentParser(description=__doc__, formatter_class=argparse.RawDescriptionHelpFormatter)
    ap.add_argument("--repo", default=None, help="repository root (default: this checkout)")
    ap.add_argument("--base", default="HEAD", help="Mew ref to compare (default HEAD)")
    ap.add_argument("--remote", default=DEFAULT_REMOTE)
    ap.add_argument("--remote-url", default=DEFAULT_UPSTREAM_URL)
    ap.add_argument("--upstream-ref", default=None, help="upstream branch (default: BASELINE upstream_ref or enhanced)")
    ap.add_argument("--fetch", action="store_true", help="add/refresh the upstream remote and fetch it")
    ap.add_argument("--baseline-file", default="docs/upstream/BASELINE")
    ap.add_argument("--decisions-file", default="docs/upstream/decisions.tsv")
    ap.add_argument("--areas-file", default="scripts/upstream/areas.json")
    ap.add_argument("--out", default=None, help="write Markdown here (default stdout)")
    ap.add_argument("--json", default=None, help="also write machine-readable JSON here")
    ap.add_argument("--no-predict", action="store_true", help="skip per-commit cherry-pick prediction")
    ap.add_argument("--fail-on-pending", action="store_true")
    args = ap.parse_args(argv)
    global ROOT
    if args.repo:
        ROOT = Path(args.repo).resolve()

    baseline_info = read_baseline(ROOT / args.baseline_file)
    upstream_ref = args.upstream_ref or baseline_info.get("upstream_ref", DEFAULT_REF)
    if args.fetch:
        if git("remote", "get-url", args.remote, check=False).returncode != 0:
            git("remote", "add", args.remote, args.remote_url)
        git("fetch", "--no-tags", "--quiet", args.remote, f"+refs/heads/{upstream_ref}:refs/remotes/{args.remote}/{upstream_ref}")
    tip_ref = f"{args.remote}/{upstream_ref}"
    tip = out("rev-parse", "--verify", f"{tip_ref}^{{commit}}")
    base_sha = out("rev-parse", "--verify", f"{args.base}^{{commit}}")
    merge_base = out("merge-base", base_sha, tip)
    baseline = baseline_info.get("baseline", "")
    if baseline:
        baseline = out("rev-parse", "--verify", f"{baseline}^{{commit}}")
        if git("merge-base", "--is-ancestor", baseline, tip, check=False).returncode != 0:
            raise SystemExit(f"baseline {baseline[:10]} is not an ancestor of {tip_ref}; upstream rewrote history?")
    start = baseline or merge_base
    behind, ahead = out("rev-list", "--left-right", "--count", f"{tip}...{base_sha}").split()

    areas = load_areas(ROOT / args.areas_file)
    decisions = read_decisions(ROOT / args.decisions_file)

    cherry_equiv = set()
    for line in out("cherry", base_sha, tip, start).splitlines():
        sign, sha = line.split()[:2]
        if sign == "-":
            cherry_equiv.add(sha)

    log = out("log", "--no-merges", "--reverse", "--format=%H%x1f%h%x1f%an%x1f%cs%x1f%s", f"{start}..{tip}")
    commits: list[Commit] = []
    for row in filter(None, log.splitlines()):
        sha, short, author, date, subject = row.split("\x1f")
        files = [f for f in out("diff-tree", "--no-commit-id", "--name-only", "-r", sha).splitlines() if f]
        c = Commit(sha, short, subject, author, date, files, classify_area(subject, files, areas["areas"]))
        c.in_base = sha in cherry_equiv
        c.decision = find_decision(sha, decisions)
        c.protected = [f for f in files if match_any(f, areas["protected"])]
        c.mew_custom = [f for f in files if match_any(f, areas["mew_custom"])]
        c.hybrid = [f for f in files if match_any(f, areas["hybrid"])]
        if not args.no_predict and not c.in_base and (not c.decision or c.decision.decision == "deferred"):
            c.pick_conflicts = predict_pick(base_sha, sha)
        assess(c)
        commits.append(c)

    merge_conflicts = predict_merge(base_sha, tip)
    prefix_sha, prefix_n = (tip, -1) if not merge_conflicts else clean_prefix(base_sha, start, tip)
    meta = {
        "generated": _dt.datetime.now(_dt.timezone.utc).strftime("%Y-%m-%d %H:%M"),
        "upstream_repo": baseline_info.get("upstream_repo", "luqmanfadlli/NuvioMobile-Enhanced"),
        "upstream_ref": upstream_ref,
        "upstream_tip": tip,
        "upstream_tip_desc": git("describe", "--tags", "--always", tip, check=False).stdout.strip() or tip[:10],
        "base_ref": args.base,
        "base_sha": base_sha,
        "baseline": baseline,
        "merge_base": merge_base,
        "merge_base_desc": git("describe", "--tags", "--always", merge_base, check=False).stdout.strip() or merge_base[:10],
        "ahead": int(ahead),
        "behind": int(behind),
        "already_in": sum(c.in_base for c in commits),
        "decided": sum(bool(c.decision) and not c.in_base for c in commits),
        "upstream_files": len([f for f in out("diff", "--name-only", start, tip).splitlines() if f]),
    }
    pending = [c for c in commits if not c.in_base and not c.decision]
    meta["pending"] = len(pending)
    meta["deferred"] = sum(1 for c in commits if not c.in_base and c.decision and c.decision.decision == "deferred")
    meta["open"] = meta["pending"] + meta["deferred"]
    meta["merge_clean"] = not merge_conflicts
    meta["first_parent_total"] = int(out("rev-list", "--first-parent", "--count", f"{start}..{tip}"))
    meta["clean_prefix_tip"] = prefix_sha
    meta["clean_prefix_count"] = meta["first_parent_total"] if prefix_n == -1 else prefix_n

    report = render_markdown(meta, commits, merge_conflicts)
    if args.out:
        Path(args.out).parent.mkdir(parents=True, exist_ok=True)
        Path(args.out).write_text(report + "\n")
    else:
        sys.stdout.write(report + "\n")
    if args.json:
        payload = {
            "meta": meta,
            "merge_conflicts": merge_conflicts,
            "commits": [{**asdict(c), "decision": asdict(c.decision) if c.decision else None} for c in commits],
        }
        Path(args.json).parent.mkdir(parents=True, exist_ok=True)
        Path(args.json).write_text(json.dumps(payload, indent=2) + "\n")
    print(f"upstream report: {len(commits)} commits since {start[:10]}, {len(pending)} pending, "
          f"merge {'clean' if not merge_conflicts else f'{len(merge_conflicts)} conflicts'}", file=sys.stderr)
    return 3 if args.fail_on_pending and pending else 0


if __name__ == "__main__":
    sys.exit(main())
