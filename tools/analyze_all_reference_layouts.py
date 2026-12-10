import os
import re
import xml.etree.ElementTree as ET

REFERENCE_RES_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\resources\res\layout"
REFERENCE_SRC_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources"
OUTPUT_REPORT = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\reference_island_layouts_audit.txt"

def analyze_layout(xml_path):
    try:
        tree = ET.parse(xml_path)
        root = tree.getroot()
    except Exception as e:
        return f"Error parsing {xml_path}: {e}"

    lines = []
    lines.append(f"Root: <{root.tag}>")
    for k, v in sorted(root.attrib.items()):
        short_k = k.split('}')[-1]
        lines.append(f"  {short_k} = {v}")

    def walk(node, depth=1):
        indent = "  " * depth
        for child in node:
            tag = child.tag.split('.')[-1]
            cid = child.attrib.get('{http://schemas.android.com/apk/res/android}id', '')
            cid = cid.split('/')[-1] if '/' in cid else cid
            w = child.attrib.get('{http://schemas.android.com/apk/res/android}layout_width', '')
            h = child.attrib.get('{http://schemas.android.com/apk/res/android}layout_height', '')
            grav = child.attrib.get('{http://schemas.android.com/apk/res/android}gravity', '')
            lgrav = child.attrib.get('{http://schemas.android.com/apk/res/android}layout_gravity', '')
            pad = child.attrib.get('{http://schemas.android.com/apk/res/android}padding', '')
            tsize = child.attrib.get('{http://schemas.android.com/apk/res/android}textSize', '')
            tcol = child.attrib.get('{http://schemas.android.com/apk/res/android}textColor', '')
            src = child.attrib.get('{http://schemas.android.com/apk/res/android}src', '')
            bg = child.attrib.get('{http://schemas.android.com/apk/res/android}background', '')
            tag_attr = child.attrib.get('{http://schemas.android.com/apk/res/android}tag', '')

            desc = f"{indent}<{tag}> id={cid} w={w} h={h}"
            if grav: desc += f" grav={grav}"
            if lgrav: desc += f" lgrav={lgrav}"
            if pad: desc += f" pad={pad}"
            if tsize: desc += f" tsize={tsize}"
            if tcol: desc += f" tcol={tcol}"
            if src: desc += f" src={src}"
            if bg: desc += f" bg={bg}"
            if tag_attr: desc += f" tag='{tag_attr}'"
            lines.append(desc)
            walk(child, depth + 1)

    walk(root)
    return "\n".join(lines)

def find_java_references(layout_name):
    # layout_name without .xml
    pattern = re.compile(rf'\bR\.layout\.{layout_name}\b')
    matched_files = []
    if os.path.exists(REFERENCE_SRC_DIR):
        for root, dirs, files in os.walk(REFERENCE_SRC_DIR):
            for f in files:
                if f.endswith('.java') or f.endswith('.kt'):
                    fpath = os.path.join(root, f)
                    try:
                        with open(fpath, 'r', encoding='utf-8', errors='ignore') as fp:
                            content = fp.read()
                            if pattern.search(content):
                                matched_files.append(os.path.relpath(fpath, REFERENCE_SRC_DIR))
                    except Exception:
                        pass
    return matched_files

def main():
    if not os.path.exists(REFERENCE_RES_DIR):
        print(f"Directory not found: {REFERENCE_RES_DIR}")
        return

    files = [f for f in os.listdir(REFERENCE_RES_DIR) if f.startswith("layout_notch_big_") or f.startswith("layout_floating_")]
    files.sort()

    with open(OUTPUT_REPORT, 'w', encoding='utf-8') as out:
        out.write(f"=== REFERENCE ISLAND LAYOUTS AUDIT ({len(files)} files) ===\n\n")
        for f in files:
            name_no_ext = os.path.splitext(f)[0]
            if "cric_score" in name_no_ext:
                continue # Rule 31: Zero Cricket
            out.write(f"================================================================================\n")
            out.write(f"FILE: {f}\n")
            java_refs = find_java_references(name_no_ext)
            out.write(f"JAVA/KOTLIN REFS: {', '.join(java_refs) if java_refs else 'None found'}\n")
            out.write(f"--------------------------------------------------------------------------------\n")
            xml_path = os.path.join(REFERENCE_RES_DIR, f)
            analysis = analyze_layout(xml_path)
            out.write(analysis + "\n\n")

    print(f"Audit completed: {len(files)} layouts analyzed. Written to {OUTPUT_REPORT}")

if __name__ == '__main__':
    main()
