import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\screens\LiveActivitiesScreen.kt', 'r', encoding='utf-8') as f:
    text = f.read()

titles = re.findall(r'AppSectionTitle\("([^"]+)"\)', text)
print("Section titles in LiveActivitiesScreen.kt:")
for t in titles:
    print("  -", t)

# Also check functions/composables in LiveActivitiesScreen.kt
funcs = re.findall(r'fun ([a-zA-Z0-9_]+)\(', text)
print("\nComposables / Functions:")
for fn in funcs:
    print("  -", fn)
