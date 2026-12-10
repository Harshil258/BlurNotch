import re

with open('referenceapp/decoded_layouts/layout_floating_small_real.txt', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

tags = re.findall(r'android:tag\([^\)]+\)="([^"]+)"', text)
print('Total tags in layout_floating_small_real:', len(tags))
matching = set()
for t in set(tags):
    if any(k in t for k in ['width', 'height', 'margin', 'padding', 'styled', 'Corner']):
        matching.add(t)

for m in sorted(matching):
    print(' -', m)
