import xml.etree.ElementTree as ET

strings_tree = ET.parse(r'referenceapp/decompiled/resources/res/values/strings.xml')
strings_map = {}
for s in strings_tree.iter('string'):
    name = s.attrib.get('name')
    val = s.text or ''
    strings_map[name] = val

notif_tree = ET.parse(r'referenceapp/decompiled/resources/res/layout/activity_notification.xml')
print('=== ALL SETTINGS IN NOTIFICATION ACTIVITY ===')
for node in notif_tree.iter():
    tag = node.tag.split('}')[-1]
    attribs = {k.split('}')[-1]: v for k, v in node.attrib.items()}
    id_val = attribs.get('id', '').replace('@+id/', '').replace('@id/', '')
    text_val = attribs.get('text', '')
    if text_val.startswith('@string/'):
        text_val = strings_map.get(text_val.replace('@string/', ''), text_val)
    if id_val or text_val:
        if text_val:
            print(f'[{tag:20}] id={id_val:35} -> \"{text_val}\"')
        elif id_val:
            print(f'[{tag:20}] id={id_val}')
