import glob, os, re

files = glob.glob(r'referenceapp\decoded_layouts\layout_notch_big_*.txt')
print(f'Analyzing {len(files)} big layouts:')
for f in sorted(files):
    name = os.path.basename(f).replace('.txt', '')
    with open(f, 'r', encoding='utf-8', errors='ignore') as fh:
        content = fh.read()
    
    # Extract IDs and raw tags
    views = re.findall(r'E: ([\w\.]+)', content)
    raw_tags = re.findall(r'res/android:tag\(.*?\)=.*?"(.*?[sdp|margin|width|height].*?)"', content)
    
    print(f'\n=== {name} ===')
    print(f'  Views ({len(views)}): {views[:8]}')
    if raw_tags:
        print(f'  Tags ({len(raw_tags)}): {raw_tags[:10]}')

