import glob, os, re

files = glob.glob(r'referenceapp\decoded_layouts\layout_notch_big_*.txt') + \
        glob.glob(r'referenceapp\decoded_layouts\*small*.txt')

out = {}
for f in sorted(files):
    name = os.path.basename(f).replace('.txt', '')
    with open(f, 'r', encoding='utf-8', errors='ignore') as fh:
        text = fh.read()
    
    # Extract all elements with IDs
    # Pattern: E: ViewType ... A: android:id ...
    # Let's find pairs of E: type and following A: http://schemas.android.com/apk/res/android:id(0x010100d0)=@0x7f0a...
    blocks = re.findall(r'E: ([\w\.]+).*?(?:A: http://schemas.android.com/apk/res/android:id\(0x010100d0\)=@0x7f0a([0-9a-fA-F]+))?', text, re.DOTALL)
    out[name] = len(text.splitlines())

print(f'Processed {len(out)} layout files')
for k, v in sorted(out.items()):
    print(f'{k:40s}: {v:4d} lines')

