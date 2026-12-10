with open(r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\MyAccesibilityService.java', 'r', encoding='utf-8', errors='ignore') as f:
    lines = f.readlines()

for idx, line in enumerate(lines):
    if 'boolean j(View' in line or 'boolean e(View' in line:
        print(f'Method at {idx}: {line.strip()}')
        for j in range(idx, min(idx + 60, len(lines))):
            print(lines[j], end='')
        print('\n' + '='*50 + '\n')

