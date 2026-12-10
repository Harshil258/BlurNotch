import re

with open('referenceapp/decompiled/resources/res/layout/layout_floating_small_real.xml', 'r', encoding='utf-8') as f:
    text = f.read()

tags = re.findall(r'android:id="@\+id/([^"]+)"', text)
print(f"Total elements: {len(tags)}")
for t in tags:
    print(t)
