with open('referenceapp/decompiled/resources/res/layout/layout_floating_small_real.xml', 'r', encoding='utf-8') as f:
    text = f.read()

import re
m = re.search(r'(<com\.dynamicisland\.notchscreenview\.utils\.FlexibleRelativeLayout[^>]+id="@\+id/relSmallScreenRecordLayout"[^>]*>.*?</com\.dynamicisland\.notchscreenview\.utils\.FlexibleRelativeLayout>)', text, re.DOTALL)
if m:
    print(m.group(1))
else:
    print("Not found")
