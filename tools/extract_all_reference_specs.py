import subprocess, re, os, glob, json

aapt2 = r'C:\Users\PC\AppData\Local\Android\Sdk\build-tools\35.0.0\aapt2.exe'
apk = r'referenceapp\DynamicNotch.apk'
res = subprocess.run([aapt2, 'dump', 'resources', apk], capture_output=True, text=True, errors='ignore')

dimen_map = {}
id_map = {}
for line in res.stdout.splitlines():
    if 'dimen/' in line:
        m = re.search(r'resource (0x[0-9a-fA-F]+) dimen/([\w_]+)', line)
        if m:
            dimen_map[m.group(1).lower()] = m.group(2)
    elif 'id/' in line:
        m = re.search(r'resource (0x[0-9a-fA-F]+) id/([\w_]+)', line)
        if m:
            id_map[m.group(1).lower()] = m.group(2)

expanded_files = glob.glob('referenceapp/decoded_layouts/layout_notch_big_*.txt')
print('=== EXACT EXPANDED LAYOUT SPECS ===')
results = {}
for ef in sorted(expanded_files):
    name = os.path.basename(ef).replace('.txt', '')
    with open(ef, 'r', encoding='utf-8', errors='ignore') as fp:
        content = fp.read()
    
    heights = re.findall(r'layout_height\([^\)]+\)=@(0x[0-9a-fA-F]+)', content)
    resolved_h = [dimen_map.get(h.lower(), h) for h in heights]
    tags = re.findall(r'android:tag\([^\)]+\)="([^"]+)"', content)
    
    h_tag = [t for t in tags if 'height:' in t]
    corner_tag = [t for t in tags if 'styledBackgroundCorner' in t]
    
    h_display = h_tag[0] if h_tag else (resolved_h[0] if resolved_h else 'wrap_content')
    corner_display = corner_tag[0] if corner_tag else 'default (42dp)'
    
    # Extract IDs in this layout
    v_ids = re.findall(r'res/android:id\([^\)]+\)=@(0x[0-9a-fA-F]+)', content)
    res_v_ids = [id_map.get(x.lower(), x) for x in v_ids]
    
    results[name] = {
        'primary_height': h_display,
        'resolved_heights': resolved_h[:4],
        'corner_tag': corner_display,
        'view_ids': [v for v in res_v_ids if v.startswith('id/')]
    }
    print(f'{name}:')
    print(f'   Height: {h_display} | Heights: {resolved_h[:3]}')
    print(f'   Corners/Tags: {corner_display}')
    print(f'   Views: {len(results[name]["view_ids"])}')

with open('referenceapp/exact_reference_specs.json', 'w') as f:
    json.dump(results, f, indent=2)
print('\nSaved exact specs to referenceapp/exact_reference_specs.json')
