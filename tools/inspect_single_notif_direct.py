import os, re, subprocess

aapt2 = r'C:\Users\PC\AppData\Local\Android\Sdk\build-tools\35.0.0\aapt2.exe'
apk = r'referenceapp\DynamicNotch.apk'

res = subprocess.run([aapt2, 'dump', 'resources', apk], capture_output=True, text=True, errors='ignore')
id_map = {}
for line in res.stdout.splitlines():
    m = re.search(r'resource (0x[0-9a-fA-F]+) ([\w/]+)', line)
    if m:
        id_map[m.group(1).lower()] = m.group(2)

with open(r'referenceapp\decoded_layouts\layout_notch_big_single_notification.txt', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

lines = text.splitlines()
for line in lines:
    line_s = line.strip()
    if line_s.startswith('E: '):
        vtype = line_s[3:].split()[0]
    elif 'res/android:id' in line_s:
        m = re.search(r'=@(0x[0-9a-fA-F]+)', line_s)
        if m:
            print(f"  {vtype:30s} id={id_map.get(m.group(1).lower(), m.group(1))}")
    elif 'res/android:tag' in line_s:
        m = re.search(r'="([^"]+)"', line_s)
        if m:
            print(f"    tag: {m.group(1)}")

