import os
import re
import xml.etree.ElementTree as ET
import json

SOURCES_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources"
ACT_DIR = os.path.join(SOURCES_DIR, "com", "dynamicisland", "notchscreenview", "activity")
LAYOUT_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\resources\res\layout"

def get_layout_views(layout_name):
    path = os.path.join(LAYOUT_DIR, layout_name + ".xml")
    if not os.path.exists(path):
        return []
    views = []
    try:
        tree = ET.parse(path)
        for elem in tree.getroot().iter():
            elem_id = elem.attrib.get('{http://schemas.android.com/apk/res/android}id')
            tag = elem.tag.split('}')[-1]
            if elem_id:
                clean_id = elem_id.replace('@+id/', '').replace('@id/', '')
                text = elem.attrib.get('{http://schemas.android.com/apk/res/android}text', '')
                views.append({
                    "tag": tag,
                    "id": clean_id,
                    "text": text
                })
    except Exception as e:
        print(f"Error parsing layout {layout_name}: {e}")
    return views

def analyze_activity(fname):
    act_name = fname[:-5]
    fpath = os.path.join(ACT_DIR, fname)
    with open(fpath, "r", encoding="utf-8", errors="ignore") as f:
        src = f.read()

    # Find layouts
    layouts = re.findall(r'R\$layout\.([A-Za-z0-9_]+)', src)
    layouts += re.findall(r'R\.layout\.([A-Za-z0-9_]+)', src)
    layouts = sorted(list(set(layouts)))

    # Get views from layouts
    all_views = []
    for l in layouts:
        all_views.extend(get_layout_views(l))

    # Explicit intents
    explicit_intents = re.findall(r'new\s+Intent\s*\([^,]+,\s*(?:[A-Za-z0-9_]+\.)*([A-Za-z0-9_]+)\.class\)', src)
    explicit_intents = sorted(list(set(explicit_intents)))

    # Implicit intents / actions
    implicit_intents = re.findall(r'new\s+Intent\s*\(\s*"([^"]+)"\s*\)', src)
    implicit_intents += re.findall(r'Settings\.([A-Z_]+)', src)
    implicit_intents = sorted(list(set(implicit_intents)))

    # Click listeners and view IDs
    clicks = re.findall(r'([A-Za-z0-9_]+)\.setOnClickListener', src)
    
    # Dialogs
    dialogs = re.findall(r'new\s+([A-Za-z0-9_]*Dialog[A-Za-z0-9_]*)\s*\(', src)
    dialog_layouts = re.findall(r'setContentView\s*\(\s*R\$layout\.([A-Za-z0-9_]+)\s*\)', src)
    
    # Prefs
    mbe_calls = re.findall(r'mbe\.([A-Za-z0-9_]+)\s*\(', src)
    o0_calls = re.findall(r'da\.o0\.([A-Za-z0-9_]+)\s*\(', src)

    # onBackPressed
    has_back = "onBackPressed" in src

    return {
        "activity": act_name,
        "layouts": layouts,
        "views_count": len(all_views),
        "views": all_views,
        "explicit_destinations": explicit_intents,
        "implicit_destinations": implicit_intents,
        "clicks": sorted(list(set(clicks))),
        "dialogs": sorted(list(set(dialogs))),
        "dialog_layouts": sorted(list(set(dialog_layouts))),
        "prefs_calls": sorted(list(set(mbe_calls + o0_calls))),
        "has_back": has_back
    }

def main():
    act_files = [f for f in os.listdir(ACT_DIR) if f.endswith(".java")]
    act_files.sort()
    
    matrix = {}
    for f in act_files:
        data = analyze_activity(f)
        matrix[data["activity"]] = data
        
    out_file = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\reference_app_full_matrix.json"
    with open(out_file, "w", encoding="utf-8") as fp:
        json.dump(matrix, fp, indent=2)
        
    print(f"Audited {len(matrix)} activities. Saved full matrix to {out_file}")

if __name__ == "__main__":
    main()
