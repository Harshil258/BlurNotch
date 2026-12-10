with open(r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\MyAccesibilityService.java', 'r', encoding='utf-8', errors='ignore') as f:
    lines = f.readlines()

for idx, line in enumerate(lines):
    if 'setOnTouchListener' in line:
        print(f'Line {idx}: {line.strip()}')
        for j in range(max(0, idx - 5), min(idx + 45, len(lines))):
            print(f'{j}: {lines[j]}', end='')
        print('\n' + '='*50 + '\n')

