with open(r'referenceapp\decompiled\sources\pb\ha.java', 'r', encoding='utf-8', errors='ignore') as f:
    lines = f.readlines()

for idx, line in enumerate(lines):
    if 'transitionToEnd' in line or 'transitionToStart' in line or 'motionLayout' in line.lower() and 'transition' in line.lower():
        print(f'{idx}: {line.strip()[:100]}')

