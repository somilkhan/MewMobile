#!/usr/bin/env python3
"""Fail if user-visible branding still says "Nuvio" (Mew fork check).

Scope: string resource text nodes (all locales), AndroidManifest labels,
drawable/SVG text, and the crash-diagnostics report headers. Internal
identifiers (packages, storage keys, User-Agents, class names) are ignored.
Run from the repo root: python3 scripts/check_no_nuvio_branding.py
"""
from __future__ import annotations

import re
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
BRAND = re.compile(r"Nuvio")
TEXT_NODE = re.compile(r">([^<]*)<")

# Whitelisted upstream attribution (MEW_INTEGRATION.md: "upstream Nuvio" is
# an intentional exception to the Mew-only user-visible branding rule).
ALLOWED_TEXT_NODES = {
    "Based on upstream Nuvio %1$s",
}

failures: list[str] = []


def check_text_nodes(path: Path) -> None:
    for node in TEXT_NODE.findall(path.read_text(errors="ignore")):
        if node.strip() in ALLOWED_TEXT_NODES:
            continue
        if BRAND.search(node):
            failures.append(f"{path.relative_to(ROOT)}: {node.strip()[:120]!r}")


def check_file_contains(path: Path, pattern: re.Pattern[str]) -> None:
    for i, line in enumerate(path.read_text(errors="ignore").splitlines(), 1):
        if pattern.search(line):
            failures.append(f"{path.relative_to(ROOT)}:{i}: {line.strip()[:160]}")


# 1. Localized strings: every text node in strings*.xml must be brand-clean.
for base in (
    ROOT / "composeApp/src/commonMain/composeResources",
    ROOT / "composeApp/src/androidMain/res",
    ROOT / "androidApp/src",
):
    if base.is_dir():
        for xml in base.rglob("strings*.xml"):
            check_text_nodes(xml)

# 2. Manifests: no literal "Nuvio" label (labels should be @string refs -> Mew).
for manifest in ROOT.rglob("AndroidManifest.xml"):
    if "build" in manifest.parts:
        continue
    check_file_contains(manifest, re.compile(r'android:label="[^"]*Nuvio'))

# 3. Drawables: no "Nuvio" text in vector/SVG drawables.
for base in (ROOT / "composeApp/src/androidMain/res", ROOT / "androidApp/src/main/res"):
    if base.is_dir():
        for drawable in list(base.rglob("drawable*/*.xml")) + list(base.rglob("*.svg")):
            check_file_contains(drawable, BRAND)
for svg in (ROOT / "composeApp/src/commonMain/composeResources/drawable").rglob("*.svg"):
    check_file_contains(svg, BRAND)

# 4. Diagnostics report headers in the platform crash reporters.
diag_pattern = re.compile(r'"[^"\n]*Nuvio[^"\n]*"')
for rel in (
    "composeApp/src/androidMain/kotlin/com/nuvio/app/core/diagnostics/CrashDiagnostics.android.kt",
    "composeApp/src/iosMain/kotlin/com/nuvio/app/core/diagnostics/CrashDiagnostics.ios.kt",
):
    path = ROOT / rel
    if path.is_file():
        check_file_contains(path, diag_pattern)

if failures:
    print(f"FAIL: {len(failures)} Nuvio branding leak(s):")
    for failure in failures[:50]:
        print(f"  {failure}")
    sys.exit(1)
print("OK: no Nuvio branding in user-visible strings, manifests, drawables, or diagnostics headers.")
