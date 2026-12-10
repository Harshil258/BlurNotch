import os
import re

res_layout = r'referenceapp\decompiled\resources\res\layout'

print("Scanning layouts for reward, day, calendar, streak, pass...")
matches = []
for f in os.listdir(res_layout):
    p = os.path.join(res_layout, f)
    with open(p, 'r', encoding='utf-8', errors='ignore') as fp:
        c = fp.read()
        m = re.findall(r'(day[1-7]|day_[1-7]|txtDay[1-7]|cardDay[1-7]|checkDay[1-7]|reward.*pass|streak|pass.*24|7.*day)', c, re.IGNORECASE)
        if m:
            matches.append((f, set(m)))

print(f"Found {len(matches)} matching layouts:")
for f, m in matches:
    print(f"  {f} -> {m}")
