import os, re

filepath = r"referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\FloatingNotifService.java"

with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
    lines = f.readlines()

print(f"Reading FloatingNotifService lines 840 to 10300...")

# Search for strings, conditions, package names, keywords in this range
string_literals = set()
packages = set()
categories = set()
intent_actions = set()
extra_keys = set()
conditions = []

for i in range(839, min(10300, len(lines))):
    line = lines[i]
    
    # String literals
    strs = re.findall(r"\"([^\"]+)\"", line)
    for s in strs:
        if "." in s or "_" in s or any(k in s.lower() for k in ["call", "notif", "record", "timer", "alarm", "music", "media", "screen", "download", "battery"]):
            string_literals.add(s)
        if "." in s and "/" not in s and len(s.split(".")) >= 2 and not s.startswith("http"):
            packages.add(s)
            
    # Look for calls to state managers or notch controllers
    if any(k in line for k in ["setNotif", "updateNotif", "showNotif", "addNotif", "removeNotif", "SmallLayout", "BigLayout", "oe.", "ib.", "gb.", "cb."]):
        if len(conditions) < 80:
            conditions.append((i+1, line.strip()))

print(f"\n--- Discovered String Literals ({len(string_literals)}) ---")
for s in sorted(string_literals)[:60]:
    print(f"  {s}")

print(f"\n--- Discovered Controller / Layout Invocations ({len(conditions)}) ---")
for lno, c in conditions[:50]:
    print(f"  L{lno}: {c}")
