import re

with open(r'referenceapp\decompiled\sources\da\o0.java', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

# Find strings
strings = set(re.findall(r'"([^"\\]{3,50})"', text))
print("Keywords in da/o0.java:")
for s in sorted(strings):
    if any(k in s.lower() for k in ['reward', 'day', 'trial', 'ad', 'streak', 'premium', 'pass', 'free', 'hour', 'unlock', 'extend']):
        print("  -", s)

# Find methods
methods = re.findall(r'public (?:static )?(?:final )?[a-zA-Z0-9_<>, ?]+\s+([a-zA-Z0-9_]+)\(', text)
print("\nMethods in da/o0.java:")
for m in set(methods):
    print("  -", m)
