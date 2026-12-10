import os, glob, re

decoded_dir = r'referenceapp\decoded_layouts'
layouts = sorted(glob.glob(os.path.join(decoded_dir, '*.txt')))

print(f"Total decoded layouts: {len(layouts)}")

report = []
for p in layouts:
    fname = os.path.basename(p)
    with open(p, 'r', encoding='utf-8', errors='ignore') as f:
        content = f.read()
    
    views = re.findall(r'E: ([\w\.]+)', content)
    ids = re.findall(r'res/android:id\(0x010100d0\)=@(0x[0-9a-fA-F]+)', content)
    tags = re.findall(r'res/android:tag\(0x010100d1\)="([^"]+)"', content)
    
    report.append({
        'name': fname.replace('.txt', ''),
        'lines': len(content.splitlines()),
        'views_count': len(views),
        'views': views[:6],
        'ids_count': len(ids),
        'tags': tags
    })

print(f"{'Layout Name':42s} | {'Views':5s} | {'IDs':5s} | {'Tags':5s}")
print("-" * 65)
for r in report:
    if 'notch_big' in r['name'] or 'small' in r['name']:
        print(f"{r['name']:42s} | {r['views_count']:5d} | {r['ids_count']:5d} | {len(r['tags']):5d}")

