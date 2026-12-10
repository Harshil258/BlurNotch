with open(r'referenceapp\decompiled\sources\pb\ha.java', 'r', encoding='utf-8', errors='ignore') as f:
    for idx, line in enumerate(f):
        if 'f36667b' in line:
            print(f'{idx}: {line.strip()[:120]}')

