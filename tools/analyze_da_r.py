import re

with open(r'referenceapp\decompiled\sources\da\r.java', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

strings = set(re.findall(r'"([^"\\]{3,50})"', text))
print("Keywords in da/r.java:")
for s in sorted(strings):
    if any(k in s.lower() for k in ['reward', 'day', 'trial', 'ad', 'streak', 'premium', 'pass', 'free', 'hour', 'unlock', 'extend']):
        print("  -", s)
