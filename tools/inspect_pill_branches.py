import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\components\BlurNotchPill.kt', 'r', encoding='utf-8') as f:
    text = f.read()

# Find when (state) branches
branches = re.findall(r'IslandDemoState\.([a-zA-Z0-9_]+)\s*->', text)
print(f"Total handled IslandDemoState branches in DynamicIslandPill.kt: {len(branches)}")
for b in set(branches):
    print("  -", b)
