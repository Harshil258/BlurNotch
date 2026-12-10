import re

with open(r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\R$id.java', 'r', encoding='utf-8', errors='ignore') as f:
    text_r = f.read()

id_map = {}
for line in text_r.splitlines():
    m = re.search(r'public static (?:final )?int (\w+)\s*=\s*(0x[0-9a-fA-F]+);', line)
    if m:
        id_map[int(m.group(2), 16)] = m.group(1)

print('Loaded IDs in map:', len(id_map))

with open(r'referenceapp\decoded_layouts\layout_floating_small_real.txt', 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

ids = re.findall(r'res/android:id\(0x010100d0\)=@(0x[0-9a-fA-F]+)', text)
resolved = [id_map.get(int(x, 16), x) for x in ids]
print('First 40 resolved IDs:')
for r in resolved[:40]:
    print(' -', r)
