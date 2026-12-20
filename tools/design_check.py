"""Lede design floor check (docs/DESIGN-AUDIT.md). Run: python tools/design_check.py
Fails on text below 11 sp and on icon buttons whose icon has no screen-reader label.
Share pictures (brief/share) are drawn as images, not interface, and are skipped for text size."""
import os, re, sys

sys.stdout.reconfigure(encoding="utf-8")
ROOT = os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "java")
bad = []
for d, _, fs in os.walk(ROOT):
    for f in fs:
        if not f.endswith(".kt"):
            continue
        p = os.path.join(d, f)
        rel = os.path.relpath(p, ROOT).replace("\\", "/")
        lines = open(p, encoding="utf-8").read().split("\n")
        for i, l in enumerate(lines):
            m = re.search(r"fontSize = (\d+(?:\.\d+)?)\.sp", l)
            if m and float(m.group(1)) < 11 and "/brief/share/" not in rel:
                bad.append(f"{rel}:{i+1}: text {m.group(1)} sp is under the 11 sp floor")
            if re.search(r"\b(IconButton|FilledTonalIconButton|FilledIconButton|OutlinedIconButton)\(", l) and "fun " not in l:
                blk = "\n".join(lines[i:i + 4])
                if re.search(r"Icon\([^\n]*(, null\b|contentDescription = null)", blk):
                    bad.append(f"{rel}:{i+1}: icon button without a label")
print("\n".join(bad) if bad else "design floor: ok")
sys.exit(1 if bad else 0)
