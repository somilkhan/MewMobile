#!/usr/bin/env python3
"""Print the centre "x y" of the first UI node whose text or content-desc contains the query."""
import re
import sys
import xml.etree.ElementTree as ET

path, query = sys.argv[1], sys.argv[2].lower()
try:
    root = ET.parse(path).getroot()
except Exception:
    sys.exit(1)
for exact in (True, False):
    for node in root.iter("node"):
        label = ((node.get("text") or "") + "|" + (node.get("content-desc") or "")).lower()
        parts = [p for p in label.split("|") if p]
        hit = any(p == query for p in parts) if exact else query in label
        if hit:
            m = re.findall(r"\d+", node.get("bounds", ""))
            if len(m) == 4:
                x1, y1, x2, y2 = map(int, m)
                print((x1 + x2) // 2, (y1 + y2) // 2)
                sys.exit(0)
sys.exit(1)
