with open(r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\FloatingNotifService.java', 'r', encoding='utf-8', errors='ignore') as f:
    lines = f.readlines()

for idx, line in enumerate(lines):
    if 'void onNotificationPosted(' in line:
        print(f'onNotificationPosted found at line {idx}')
        for j in range(idx, min(idx + 120, len(lines))):
            print(lines[j], end='')
        break

