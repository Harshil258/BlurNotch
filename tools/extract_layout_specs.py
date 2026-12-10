import os, re, json

aapt2 = r'C:\Users\PC\AppData\Local\Android\Sdk\build-tools\35.0.0\aapt2.exe'
apk = r'referenceapp\DynamicNotch.apk'
import subprocess

res = subprocess.run([aapt2, 'dump', 'resources', apk], capture_output=True, text=True, errors='ignore')
id_map = {}
for line in res.stdout.splitlines():
    m = re.search(r'resource (0x[0-9a-fA-F]+) ([\w/]+)', line)
    if m:
        id_map[m.group(1).lower()] = m.group(2)

def dump_layout_details(name):
    path = os.path.join(r'referenceapp\decoded_layouts', f'{name}.txt')
    if not os.path.exists(path):
        return f"File {path} not found"
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        text = f.read()
    
    # Parse elements
    lines = text.splitlines()
    spec = []
    current_element = None
    for line in lines:
        line_s = line.strip()
        if line_s.startswith('E: '):
            current_element = {'type': line_s[3:].split()[0], 'id': None, 'tag': None, 'w': None, 'h': None, 'text': None}
            spec.append(current_element)
        elif current_element:
            if 'res/android:id' in line_s:
                m = re.search(r'=@(0x[0-9a-fA-F]+)', line_s)
                if m:
                    current_element['id'] = id_map.get(m.group(1).lower(), m.group(1))
            elif 'res/android:tag' in line_s:
                m = re.search(r'="([^"]+)"', line_s)
                if m:
                    current_element['tag'] = m.group(1)
            elif 'layout_width' in line_s:
                current_element['w'] = line_s.split('=')[-1]
            elif 'layout_height' in line_s:
                current_element['h'] = line_s.split('=')[-1]
            elif 'res/android:text(' in line_s:
                current_element['text'] = line_s.split('=')[-1]
    return spec

layouts_to_inspect = [
    'layout_notch_big_expanded',
    'layout_notch_big_multi_notification',
    'layout_notch_big_download',
    'layout_notch_big_music',
    'layout_notch_big_incoming_system_call',
    'layout_notch_big_ongoing_system_call',
    'layout_notch_big_alarm',
    'layout_notch_big_stopwatch',
    'layout_notch_big_timer',
    'layout_notch_big_bluetooth',
    'layout_notch_big_charging',
    'layout_notch_big_volume_alert',
    'layout_notch_big_screen_recording',
    'layout_notch_big_voice_recording',
    'layout_notch_big_map',
    'layout_notch_big_blink_it_delivery'
]

results = {}
for l in layouts_to_inspect:
    results[l] = dump_layout_details(l)

with open(r'referenceapp\layout_specs_summary.json', 'w') as f:
    json.dump(results, f, indent=2)

print("Dumped specifications to referenceapp/layout_specs_summary.json")

