import subprocess, re

aapt2 = r'C:\Users\PC\AppData\Local\Android\Sdk\build-tools\35.0.0\aapt2.exe'
apk = r'referenceapp\DynamicNotch.apk'

res = subprocess.run([aapt2, 'dump', 'resources', apk], capture_output=True, text=True, errors='ignore')
id_map = {}
for line in res.stdout.splitlines():
    # resource 0x7f0a0826 id/layoutSmallReal
    m = re.search(r'resource (0x[0-9a-fA-F]+) ([\w/]+)', line)
    if m:
        id_map[m.group(1).lower()] = m.group(2)

print('Mapped resources:', len(id_map))

# Now check layout_floating_small_real.txt
with open(r'referenceapp\decoded_layouts\layout_floating_small_real.txt', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

ids = re.findall(r'res/android:id\(0x010100d0\)=@(0x[0-9a-fA-F]+)', text)
resolved = [id_map.get(x.lower(), x) for x in ids]
print('Resolved views in layout_floating_small_real:')
for r in resolved:
    if 'id/' in r and ('layout' in r.lower() or 'small' in r.lower() or 'container' in r.lower() or 'iv' in r.lower() or 'tv' in r.lower()):
        print(' -', r)

