import re

with open(r'referenceapp\decompiled\sources\pb\ha.java', 'r', encoding='utf-8', errors='ignore') as f:
    code = f.read()

animators = re.findall(r'(\w+Animator[^\(]*\([^\)]*\))', code)
print('Animators found:', len(animators))
for a in set(animators[:30]):
    print(' -', a)

# Check how views are made visible or hidden
vis = re.findall(r'(setDuration\([0-9]+\))', code)
print('Durations found:', set(vis))

# Check for interpolators
interp = re.findall(r'(\w+Interpolator\(\))', code)
print('Interpolators found:', set(interp))

