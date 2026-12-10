import os
import re

target_dir = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\app\src\main\java\com\blur\notch\notificationbar\ui\screens"

def inspect_screen(fname):
    fpath = os.path.join(target_dir, fname)
    with open(fpath, "r", encoding="utf-8") as f:
        content = f.read()
    titles = re.findall(r'title\s*=\s*"([^"]+)"', content)
    cards = re.findall(r'AppCard\s*\(', content)
    return {
        "file": fname,
        "lines": len(content.splitlines()),
        "titles": list(set(titles)),
        "card_count": len(cards)
    }

for f in sorted(os.listdir(target_dir)):
    if f.endswith(".kt"):
        info = inspect_screen(f)
        print(f"{info['file']} ({info['lines']} lines, {info['card_count']} cards): {info['titles'][:5]}")
