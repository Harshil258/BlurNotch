import os
import xml.etree.ElementTree as ET

p = r'referenceapp\decompiled\resources\res\layout\layout_floating_small_real.xml'
tree = ET.parse(p)
root = tree.getroot()

print("Searching layout_floating_small_real for containers:")
for elem in root.iter():
    eid = elem.attrib.get('{http://schemas.android.com/apk/res/android}id', '')
    if eid:
        short_id = eid.split('/')[-1]
        tag = elem.tag.split('}')[-1]
        # print direct containers or major views
        if 'layout' in short_id.lower() or 'lin' in short_id.lower() or 'rel' in short_id.lower() or 'frame' in short_id.lower() or 'view' in short_id.lower():
            visibility = elem.attrib.get('{http://schemas.android.com/apk/res/android}visibility', 'visible')
            print(f"  {tag:25} : {short_id:35} (visibility: {visibility})")
