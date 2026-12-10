import os
import re

print("Analyzing ad placement logic across reference app activities...")

act_dir = r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\activity'
helpers_dir = r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\helpers'

results = {}
for act in sorted(os.listdir(act_dir)):
    if act.endswith('.java'):
        p = os.path.join(act_dir, act)
        with open(p, 'r', encoding='utf-8', errors='ignore') as fp:
            c = fp.read()
            ad_calls = []
            if 'helpers.i' in c or 'helpers.o' in c:
                ad_calls.append('Native/Banner')
            if 'helpers.g' in c or 'helpers.c' in c or 'helpers.h' in c or 'helpers.a' in c:
                ad_calls.append('Interstitial')
            if 'helpers.m' in c:
                ad_calls.append('Rewarded')
            if 'helpers.b' in c:
                ad_calls.append('AppOpen')
            if ad_calls:
                results[act] = ad_calls

print(f"Total activities showing ads: {len(results)}")
for act, ads in sorted(results.items()):
    print(f"  {act:35} -> {', '.join(ads)}")
