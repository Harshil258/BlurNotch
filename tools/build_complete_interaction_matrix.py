import os
import re
import xml.etree.ElementTree as ET
import json

SOURCES_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources"
BASE_PKG = os.path.join(SOURCES_DIR, "com", "dynamicisland", "notchscreenview")
LAYOUT_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\resources\res\layout"

def parse_xml_elements(layout_name):
    path = os.path.join(LAYOUT_DIR, layout_name + ".xml")
    if not os.path.exists(path):
        return {}
    elements = {}
    try:
        tree = ET.parse(path)
        for elem in tree.getroot().iter():
            elem_id = elem.attrib.get('{http://schemas.android.com/apk/res/android}id')
            if elem_id:
                clean_id = elem_id.replace('@+id/', '').replace('@id/', '')
                tag = elem.tag.split('}')[-1]
                text = elem.attrib.get('{http://schemas.android.com/apk/res/android}text', '')
                elements[clean_id] = {
                    "tag": tag,
                    "id": clean_id,
                    "text": text
                }
    except Exception as e:
        pass
    return elements

def extract_activity_interactions(act_file):
    with open(act_file, "r", encoding="utf-8", errors="ignore") as f:
        src = f.read()

    act_name = os.path.basename(act_file)[:-5]
    layouts = re.findall(r'R\$layout\.([A-Za-z0-9_]+)', src)
    layouts += re.findall(r'R\.layout\.([A-Za-z0-9_]+)', src)
    layouts = sorted(list(set(layouts)))

    layout_views = {}
    for l in layouts:
        layout_views.update(parse_xml_elements(l))

    # Clicks
    clicks = re.findall(r'([A-Za-z0-9_]+)\.setOnClickListener', src)
    
    # R$id references
    r_id_clicks = re.findall(r'R\$id\.([A-Za-z0-9_]+)', src)
    
    # Explicit intents
    explicit_intents = re.findall(r'new\s+Intent\s*\([^,]+,\s*(?:[A-Za-z0-9_]+\.)*([A-Za-z0-9_]+)\.class\)', src)
    
    return {
        "activity": act_name,
        "layouts": layouts,
        "views": layout_views,
        "clicks": sorted(list(set(clicks))),
        "r_id_refs": sorted(list(set(r_id_clicks))),
        "explicit_destinations": sorted(list(set(explicit_intents)))
    }

def main():
    act_dir = os.path.join(BASE_PKG, "activity")
    acts = [os.path.join(act_dir, f) for f in os.listdir(act_dir) if f.endswith(".java")]
    
    # Also include discountscreens and service activities
    disc_dir = os.path.join(BASE_PKG, "discountscreens")
    if os.path.exists(disc_dir):
        acts += [os.path.join(disc_dir, f) for f in os.listdir(disc_dir) if f.endswith(".java") and "Activity" in f]

    serv_dir = os.path.join(BASE_PKG, "service")
    if os.path.exists(serv_dir):
        acts += [os.path.join(serv_dir, f) for f in os.listdir(serv_dir) if f.endswith(".java") and ("Screen" in f or "Activity" in f)]

    summary = {}
    for a in acts:
        res = extract_activity_interactions(a)
        summary[res["activity"]] = res

    out = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\complete_activity_views.json"
    with open(out, "w", encoding="utf-8") as fp:
        json.dump(summary, fp, indent=2)

    print(f"Processed {len(summary)} activities into {out}")

if __name__ == "__main__":
    main()
