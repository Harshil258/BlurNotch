import xml.etree.ElementTree as ET

tree = ET.parse('referenceapp/decompiled/resources/res/layout/layout_notch_big_expanded.xml')
root = tree.getroot()

def print_tree(elem, indent=0):
    elem_id = elem.attrib.get('{http://schemas.android.com/apk/res/android}id', '').replace('@+id/', '')
    tag_attr = elem.attrib.get('{http://schemas.android.com/apk/res/android}tag', '')
    w = elem.attrib.get('{http://schemas.android.com/apk/res/android}layout_width', '')
    h = elem.attrib.get('{http://schemas.android.com/apk/res/android}layout_height', '')
    print('  ' * indent + f'<{elem.tag.split(".")[-1]}> id={elem_id} tag={tag_attr} w={w} h={h}')
    for child in elem:
        print_tree(child, indent + 1)

print_tree(root)
