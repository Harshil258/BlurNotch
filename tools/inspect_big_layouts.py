import os, glob

layouts = glob.glob('referenceapp/decompiled/resources/res/layout/layout_notch_big_*.xml')
print(f"Total big layouts: {len(layouts)}")
for l in sorted(layouts):
    name = os.path.basename(l)
    with open(l, 'r', encoding='utf-8') as f:
        c = f.read()
    import re
    ids = re.findall(r'android:id="@\+id/([^"]+)"', c)
    print(f"\n=== {name} (ids: {len(ids)}) ===")
    for i in ids[:10]:
        print(f"  {i}")
