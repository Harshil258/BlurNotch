import os
import re

helpers_dir = r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\helpers'
for f in os.listdir(helpers_dir):
    if f.endswith('.java'):
        p = os.path.join(helpers_dir, f)
        with open(p, 'r', encoding='utf-8', errors='ignore') as fp:
            c = fp.read()
            ads = re.findall(r'(interstitial|rewarded|banner|native|appopen|admob)', c, re.IGNORECASE)
            if ads:
                print(f"{f:15} -> {set(ads)} (size: {len(c)})")
