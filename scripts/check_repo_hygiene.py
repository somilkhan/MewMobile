#!/usr/bin/env python3
"""Repository hygiene gate for agent docs and tooling (no JDK needed).

Run from anywhere inside the checkout:
  python3 scripts/check_repo_hygiene.py

Checks (exit 1 on any failure):
1. Relative Markdown links resolve in the maintained docs: every AGENTS.md, the
   pointer files, README/CONTRIBUTING/MEW_INTEGRATION, docs/** (except docs/archive
   and docs/reference, which are historical/vendored), .agents/** and specs/**.
2. Pointer files (CLAUDE.md, GEMINI.md, .github/copilot-instructions.md) stay thin:
   at most 40 lines and they reference AGENTS.md.
3. Every .agents/skills/<name>/SKILL.md has YAML frontmatter with `name` equal to the
   directory name (lowercase, digits, hyphens; max 64 chars) and a non-empty
   `description` (max 1024 chars), per https://agentskills.io/specification.
4. .claude/skills is a symlink to ../.agents/skills.
5. docs/upstream/decisions.tsv rows have 5 tab-separated columns and a valid decision.
6. No merge-conflict markers in the checked files.
"""
from __future__ import annotations

import re
import subprocess
import sys
from pathlib import Path
from urllib.parse import unquote

ROOT = Path(subprocess.run(["git", "rev-parse", "--show-toplevel"], text=True,
                           capture_output=True, check=True).stdout.strip())

POINTERS = ["CLAUDE.md", "GEMINI.md", ".github/copilot-instructions.md"]
ROOT_DOCS = ["README.md", "CONTRIBUTING.md", "MEW_INTEGRATION.md"] + POINTERS
DOC_DIRS = ["docs", ".agents", "specs"]
EXCLUDED_PREFIXES = ("docs/archive/", "docs/reference/")
LINK = re.compile(r"(?<!!)\[[^\]]*\]\(([^)\s]+)(?:\s+\"[^\"]*\")?\)")
FENCE = re.compile(r"^(```|~~~)")
MARKER = re.compile(r"^(<<<<<<< |>>>>>>> |=======$)", re.M)
SKILL_NAME = re.compile(r"^[a-z0-9]+(-[a-z0-9]+)*$")
DECISIONS = {"adopted", "adapted", "skipped", "deferred"}


def tracked_or_present(rel: str) -> bool:
    return (ROOT / rel).exists()


def markdown_files() -> list[Path]:
    files: set[Path] = set()
    for rel in ROOT_DOCS:
        if tracked_or_present(rel):
            files.add(ROOT / rel)
    for p in ROOT.rglob("AGENTS.md"):
        if not any(part in {"node_modules", "build", ".gradle"} for part in p.parts):
            files.add(p)
    for d in DOC_DIRS:
        base = ROOT / d
        if base.is_dir():
            for p in base.rglob("*.md"):
                rel = p.relative_to(ROOT).as_posix()
                if not rel.startswith(EXCLUDED_PREFIXES):
                    files.add(p)
    return sorted(files)


def strip_code(text: str) -> str:
    out, in_fence = [], False
    for line in text.splitlines():
        if FENCE.match(line.strip()):
            in_fence = not in_fence
            out.append("")
            continue
        out.append("" if in_fence else re.sub(r"`[^`]*`", "", line))
    return "\n".join(out)


def check_links(errors: list[str]) -> int:
    count = 0
    for md in markdown_files():
        text = md.read_text(encoding="utf-8", errors="replace")
        if MARKER.search(text):
            errors.append(f"{md.relative_to(ROOT)}: merge-conflict marker")
        for target in LINK.findall(strip_code(text)):
            if re.match(r"^[a-z][a-z0-9+.-]*:", target, re.I) or target.startswith("#"):
                continue
            path = unquote(target.split("#", 1)[0])
            if not path:
                continue
            resolved = (ROOT / path.lstrip("/")) if path.startswith("/") else (md.parent / path)
            count += 1
            if not resolved.exists():
                errors.append(f"{md.relative_to(ROOT)}: broken link -> {target}")
    return count


def check_pointers(errors: list[str]) -> None:
    for rel in POINTERS:
        p = ROOT / rel
        if not p.exists():
            errors.append(f"{rel}: missing pointer file")
            continue
        text = p.read_text(encoding="utf-8")
        if "AGENTS.md" not in text:
            errors.append(f"{rel}: must reference AGENTS.md")
        if len(text.splitlines()) > 40:
            errors.append(f"{rel}: pointer file grew past 40 lines; put content in AGENTS.md")
    if not (ROOT / "AGENTS.md").exists():
        errors.append("AGENTS.md: missing")


def parse_frontmatter(text: str) -> dict[str, str] | None:
    if not text.startswith("---\n"):
        return None
    end = text.find("\n---", 4)
    if end == -1:
        return None
    data: dict[str, str] = {}
    for line in text[4:end].splitlines():
        if not line.strip() or line.startswith((" ", "\t", "#")):
            continue
        key, sep, value = line.partition(":")
        if sep:
            data[key.strip()] = value.strip().strip("'\"")
    return data


def check_skills(errors: list[str]) -> int:
    skills = ROOT / ".agents" / "skills"
    if not skills.is_dir():
        errors.append(".agents/skills: missing")
        return 0
    n = 0
    for d in sorted(p for p in skills.iterdir() if p.is_dir()):
        n += 1
        f = d / "SKILL.md"
        rel = f.relative_to(ROOT)
        if not f.exists():
            errors.append(f"{rel}: missing")
            continue
        fm = parse_frontmatter(f.read_text(encoding="utf-8"))
        if fm is None:
            errors.append(f"{rel}: missing YAML frontmatter")
            continue
        name, desc = fm.get("name", ""), fm.get("description", "")
        if name != d.name or not SKILL_NAME.match(name) or len(name) > 64:
            errors.append(f"{rel}: name '{name}' must equal directory '{d.name}' (a-z, 0-9, hyphens)")
        if not desc or len(desc) > 1024:
            errors.append(f"{rel}: description must be 1-1024 characters")
    link = ROOT / ".claude" / "skills"
    if not link.is_symlink() or Path(link.readlink()).as_posix() != "../.agents/skills":
        errors.append(".claude/skills: must be a symlink to ../.agents/skills")
    return n


def check_decisions(errors: list[str]) -> int:
    p = ROOT / "docs" / "upstream" / "decisions.tsv"
    if not p.exists():
        return 0
    rows = 0
    for n, line in enumerate(p.read_text(encoding="utf-8").splitlines(), 1):
        if not line.strip() or line.startswith("#"):
            continue
        parts = line.split("\t")
        if len(parts) < 5:
            errors.append(f"docs/upstream/decisions.tsv:{n}: expected 5 tab-separated columns")
        elif not re.fullmatch(r"[0-9a-f]{7,40}", parts[0]) or parts[1] not in DECISIONS:
            errors.append(f"docs/upstream/decisions.tsv:{n}: bad sha or decision '{parts[1]}'")
        rows += 1
    return rows


def main() -> int:
    errors: list[str] = []
    links = check_links(errors)
    check_pointers(errors)
    skills = check_skills(errors)
    rows = check_decisions(errors)
    if errors:
        print("repo hygiene: FAILED")
        for e in errors:
            print(f"  - {e}")
        return 1
    print(f"repo hygiene: OK ({links} relative links, {skills} skills, {rows} upstream decisions)")
    return 0


if __name__ == "__main__":
    sys.exit(main())
