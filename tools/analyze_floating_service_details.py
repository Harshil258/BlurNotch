import os, re

filepath = r"referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\FloatingNotifService.java"

with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
    content = f.read()

lines = content.splitlines()
print(f"Total lines in FloatingNotifService: {len(lines)}")

methods = []
for i, line in enumerate(lines):
    line_s = line.strip()
    if ("(" in line_s and ")" in line_s and line_s.endswith("{")) or ("(" in line_s and "public " in line_s):
        if any(line_s.startswith(k) for k in ["public ", "private ", "protected ", "@Override"]):
            methods.append((i + 1, line_s))

print(f"\nTotal candidate methods found: {len(methods)}")
for lno, text in methods[:50]:
    print(f"L{lno}: {text}")

print("\n--- Notification / Lifecycle / Key methods ---")
for lno, text in methods:
    lower = text.lower()
    if any(k in lower for k in ["notification", "create", "destroy", "bind", "event", "posted", "removed", "active", "filter", "view", "media", "call"]):
        print(f"L{lno}: {text}")
