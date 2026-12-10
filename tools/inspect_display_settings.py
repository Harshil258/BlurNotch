import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\screens\DisplaySettingsScreen.kt', 'r', encoding='utf-8') as f:
    text = f.read()

titles = re.findall(r'AppSectionTitle\("([^"]+)"\)', text)
print("Section titles in DisplaySettingsScreen.kt:")
for t in titles:
    print("  -", t)

# Also check preferences collected
prefs = re.findall(r'val ([a-zA-Z0-9_]+) by preferences\.([a-zA-Z0-9_]+)\.collectAsState', text)
print("\nPreferences collected:")
for v, p in prefs:
    print(f"  {v} -> {p}")
