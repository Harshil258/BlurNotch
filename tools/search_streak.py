import os
import re

sources_dir = r'referenceapp\decompiled\sources'

print("Searching for 7-day streak, calendar, daily checkin, rewarded pass in sources...")
matches = []
for root, dirs, files in os.walk(sources_dir):
    for f in files:
        if f.endswith('.java'):
            p = os.path.join(root, f)
            with open(p, 'r', encoding='utf-8', errors='ignore') as fp:
                c = fp.read()
                # look for streak, calendar, day_1, day_2, reward, pass
                m = re.findall(r'(day_?[1-7]|streak|reward.*pass|pass.*hour|free.*pass|claim.*day)', c, re.IGNORECASE)
                if len(m) > 3:
                    matches.append((p, set(m)))

print(f"Found {len(matches)} files with streak/pass keywords:")
for p, keywords in matches[:20]:
    print(f"  {p} -> {keywords}")
