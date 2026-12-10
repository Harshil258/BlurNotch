import os
import xml.etree.ElementTree as ET
import json

strings_tree = ET.parse(r'referenceapp/decompiled/resources/res/values/strings.xml')
strings_map = {}
for s in strings_tree.iter('string'):
    name = s.attrib.get('name')
    val = s.text or ''
    strings_map[name] = val

layouts_to_audit = [
    ('Notification', 'activity_notification.xml'),
    ('Display & Notch Calibration', 'activity_display.xml'),
    ('Music & Media', 'activity_music.xml'),
    ('Calls & Phone', 'activity_dynamic_call.xml'),
    ('Battery & Charging', 'activity_battery_info.xml'),
    ('Small Charging Animations', 'activity_small_charging_notch_anim.xml'),
    ('Bluetooth & Earbuds', 'activity_bluetooth.xml'),
    ('Adjust Earbuds Images', 'activity_adjust_bluetooth_img.xml'),
    ('Live Alerts & Timers', 'activity_live_alerts.xml'),
    ('Order & Delivery Tracking', 'activity_order_tracking.xml'),
    ('Weather Settings', 'activity_weather.xml'),
    ('Quick Settings & Action Island', 'activity_quick_settings.xml'),
    ('Multi Action Gestures', 'activity_mutli_action.xml'),
    ('Border Animation & RGB Glow', 'activity_notch_border_animation.xml'),
    ('Notch By App Color', 'activity_notch_by_app_color.xml'),
    ('Hide In Selected Apps', 'activity_hide_notch_app.xml'),
    ('Other Notch Settings', 'activity_other_notch_settings.xml'),
    ('Keep Alive & Battery Protection', 'activity_notch_auto_kill.xml'),
    ('Wave Themes', 'activity_wave_theme_more.xml')
]

res_dir = r'referenceapp/decompiled/resources/res/layout'
all_settings_inventory = {}

for cat_name, layout_file in layouts_to_audit:
    file_path = os.path.join(res_dir, layout_file)
    if not os.path.exists(file_path):
        all_settings_inventory[cat_name] = {'error': f'File not found: {layout_file}'}
        continue

    tree = ET.parse(file_path)
    items = []
    for node in tree.iter():
        tag = node.tag.split('}')[-1]
        attribs = {k.split('}')[-1]: v for k, v in node.attrib.items()}
        id_val = attribs.get('id', '').replace('@+id/', '').replace('@id/', '')
        text_val = attribs.get('text', '')
        if text_val.startswith('@string/'):
            text_val = strings_map.get(text_val.replace('@string/', ''), text_val)

        if text_val or ('Switch' in id_val) or ('seek' in id_val.lower()) or ('radio' in id_val.lower()):
            items.append({
                'tag': tag,
                'id': id_val,
                'text': text_val
            })
    all_settings_inventory[cat_name] = items

with open('reference_all_settings_extracted.json', 'w', encoding='utf-8') as f:
    json.dump(all_settings_inventory, f, indent=2)

print('Successfully extracted settings from all layouts!')
for cat, items in all_settings_inventory.items():
    print(f'Category: {cat} -> {len(items)} items')
