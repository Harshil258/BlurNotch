import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\components\BlurNotchPill.kt', 'r', encoding='utf-8') as f:
    text = f.read()

# find enum IslandDemoState
m = re.search(r'enum class IslandDemoState\s*\{([^}]+)\}', text)
if m:
    states = [s.strip() for s in m.group(1).split(',') if s.strip()]
    print(f"Total IslandDemoStates ({len(states)}):")
    for s in states:
        print("  -", s)

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\screens\PlaygroundCatalog.kt', 'r', encoding='utf-8') as f:
    catalog_text = f.read()

categories = re.findall(r'PlaygroundCategory\(\s*id\s*=\s*"([^"]+)",\s*title\s*=\s*"([^"]+)"', catalog_text)
print(f"\nPlayground Categories ({len(categories)}):")
for cid, ctitle in categories:
    print(f"  - [{cid}] {ctitle}")
