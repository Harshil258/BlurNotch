import re
import os

res_map = {}
dim_map = {}
str_map = {}

# Detect encoding
encoding = 'utf-16le' if os.path.getsize('referenceapp/resources_dump.txt') > 0 else 'utf-8'
try:
    with open('referenceapp/resources_dump.txt', 'r', encoding='utf-16') as f:
        first_line = f.readline()
        if 'Binary' in first_line or 'Package' in first_line:
            encoding = 'utf-16'
except:
    encoding = 'utf-8'

with open('referenceapp/resources_dump.txt', 'r', encoding=encoding, errors='ignore') as f:
    for line in f:
        m = re.search(r'resource\s+(0x[0-9a-fA-F]+)\s+([a-zA-Z0-9_]+)/([a-zA-Z0-9_]+)', line)
        if m:
            res_id = m.group(1).lower()
            res_type = m.group(2)
            res_name = m.group(3)
            res_map[res_id] = (res_type, res_name)

print(f'Total resources mapped: {len(res_map)}')

targets = [
    'layout_notch_big_screen_recording.txt',
    'layout_notch_big_voice_recording.txt',
    'layout_notch_big_stand_by_digital_clock.txt',
    'layout_notch_big_stand_by_analog_clock.txt',
    'layout_notch_big_weather.txt',
    'layout_notch_big_flash.txt',
    'layout_notch_big_facelock.txt',
    'layout_notch_big_ask_ai.txt',
    'layout_notch_big_volume_alert.txt'
]

for t in targets:
    path = os.path.join('referenceapp/decoded_layouts', t)
    if not os.path.exists(path): continue
    print(f'\n=================== {t} ===================')
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        for line in f:
            s = line.strip()
            if s.startswith('E:'):
                print(f'<{s[3:].split()[0]}>')
            elif 'id(' in s or 'id/' in s:
                raw_id = s.split('=')[-1].replace('@', '').strip()
                t_n = res_map.get(raw_id.lower())
                name = f'{t_n[0]}/{t_n[1]}' if t_n else raw_id
                print(f'    id: {name} ({raw_id})')
            elif 'android:text(' in s:
                raw_text = s.split('=')[-1].replace('@', '').strip()
                t_n = res_map.get(raw_text.lower())
                text = f'{t_n[0]}/{t_n[1]}' if t_n else raw_text
                print(f'    text: {text}')
            elif 'layout_width' in s or 'layout_height' in s:
                dim_str = s.split('=')[-1].replace('@', '').strip()
                t_n = res_map.get(dim_str.lower())
                dim = f'{t_n[0]}/{t_n[1]}' if t_n else dim_str
                print(f'    {s.split("(")[0].split(":")[-1]}: {dim}')
