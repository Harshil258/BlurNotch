import os, re

filepath = r"referenceapp\decompiled\sources\pb\oe.java"
with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
    content = f.read()

lines = content.splitlines()
print(f"Total lines in pb/oe.java: {len(lines)}")

methods = []
for i, line in enumerate(lines):
    line_s = line.strip()
    if ("public " in line_s or "private " in line_s) and "(" in line_s and ")" in line_s:
        methods.append((i+1, line_s))

print(f"\nTotal methods found in pb/oe.java: {len(methods)}")
for lno, m in methods[:60]:
    print(f"L{lno}: {m}")
