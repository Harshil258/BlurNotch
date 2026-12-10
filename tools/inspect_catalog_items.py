import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\screens\PlaygroundCatalog.kt', 'r', encoding='utf-8') as f:
    text = f.read()

items = re.findall(r'PlaygroundStateItem\(\s*label\s*=\s*"([^"]+)",.*?category\s*=\s*"([^"]+)"', text, re.DOTALL)
print(f"Total catalog items: {len(items)}")
cats = {}
for lbl, cat in items:
    cats.setdefault(cat, []).append(lbl)

for cat, lbls in cats.items():
    print(f"=== Category: {cat} ({len(lbls)} items) ===")
    for l in lbls:
        print(f"  - {l}")
