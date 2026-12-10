import os

files = [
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

# Load resource map
res_map = {}
if os.path.exists('referenceapp/public_resources.txt'):
    with open('referenceapp/public_resources.txt', 'r', encoding='utf-8') as f:
        for line in f:
            parts = line.strip().split()
            if len(parts) >= 3:
                res_type, name, resid = parts[0], parts[1], parts[2]
                res_map[resid.lower()] = name

for f in files:
    path = os.path.join('referenceapp/decoded_layouts', f)
    if not os.path.exists(path):
        continue
    print(f'=== {f} ===')
    with open(path, 'r', encoding='utf-8', errors='ignore') as fp:
        lines = fp.readlines()
    curr_view = ''
    for line in lines:
        s = line.strip()
        if s.startswith('E:'):
            curr_view = s.split('(')[0].replace('E: ', '')
        elif 'android:id' in s:
            raw_id = s.split('=')[-1]
            resolved = res_map.get(raw_id.lower(), raw_id)
            print(f'  [{curr_view}] id: {resolved} ({raw_id})')
        elif 'android:text(' in s:
            raw_text = s.split('=')[-1]
            resolved = res_map.get(raw_text.lower(), raw_text)
            print(f'      text: {resolved}')

