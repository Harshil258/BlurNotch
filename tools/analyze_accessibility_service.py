import os, re

filepath = r"referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\MyAccesibilityService.java"
with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
    content = f.read()

lines = content.splitlines()
print(f"Total lines in MyAccesibilityService: {len(lines)}")

# Look for key methods
methods = []
for i, line in enumerate(lines):
    line_s = line.strip()
    if ("(" in line_s and ")" in line_s and line_s.endswith("{")) or ("public " in line_s and "(" in line_s):
        if any(line_s.startswith(k) for k in ["public ", "private ", "protected ", "@Override"]):
            methods.append((i+1, line_s))

print(f"\nTotal candidate methods in MyAccesibilityService: {len(methods)}")
for lno, text in methods[:40]:
    print(f"L{lno}: {text}")

print("\n--- Key Touch, Gesture, Event, Window, GlobalAction methods ---")
for lno, text in methods:
    lower = text.lower()
    if any(k in lower for k in ["touch", "gesture", "event", "window", "global", "perform", "service", "key", "notch", "click", "broadcast", "receiver"]):
        print(f"L{lno}: {text}")
