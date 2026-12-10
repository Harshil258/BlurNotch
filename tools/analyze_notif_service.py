import re

with open(r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\FloatingNotifService.java', 'r', encoding='utf-8', errors='ignore') as f:
    code = f.read()

methods = re.findall(r'public [^;\{\n]+\b(on[A-Z]\w+)\s*\([^\)]*\)', code)
print('Callback methods in FloatingNotifService:')
for m in sorted(set(methods)):
    print(' -', m)

extras = sorted(set(re.findall(r'"(android\.[a-zA-Z0-9_\.]+)"', code)))
print('\nNotification extras accessed:')
for e in extras:
    print(' -', e)

# Check how it routes notifications
print('\nKey package checks or categories in FloatingNotifService:')
pkgs = sorted(set(re.findall(r'"(com\.[a-zA-Z0-9_\.]+)"', code)))
for p in pkgs[:25]:
    print(' -', p)

