import os
import xml.etree.ElementTree as ET

res_layout = r'referenceapp\decompiled\resources\res\layout'
files = sorted([f for f in os.listdir(res_layout) if f.startswith('layout_notch_big_') or f == 'layout_floating_big.xml'])

print(f"Total Big Notch Layouts: {len(files)}")
for f in files:
    p = os.path.join(res_layout, f)
    tree = ET.parse(p)
    root = tree.getroot()
    ids = []
    for elem in root.iter():
        eid = elem.attrib.get('{http://schemas.android.com/apk/res/android}id', '')
        if eid:
            ids.append(eid.split('/')[-1])
    print(f"\n=== {f} ({len(ids)} ids) ===")
    print("  Key elements:", ", ".join(ids[:10]))
