import xml.etree.ElementTree as ET

strings_tree = ET.parse(r'referenceapp/decompiled/resources/res/values/strings.xml')
strings_map = {s.attrib.get('name'): (s.text or '') for s in strings_tree.iter('string')}

tree = ET.parse(r'referenceapp/decompiled/resources/res/layout/activity_dynamic_info.xml')
for node in tree.iter():
    tag = node.tag.split('}')[-1]
    attribs = {k.split('}')[-1]: v for k, v in node.attrib.items()}
    id_val = attribs.get('id', '').replace('@+id/', '').replace('@id/', '')
    text_val = attribs.get('text', '')
    if text_val.startswith('@string/'):
        text_val = strings_map.get(text_val.replace('@string/', ''), text_val)
    if id_val or text_val:
        print(f'[{tag:25}] {id_val:35} -> \"{text_val}\"')
