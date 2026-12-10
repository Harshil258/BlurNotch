import os, re

# Find in ha.java how each layout is handled
with open('referenceapp/decompiled/sources/pb/ha.java', 'r', encoding='utf-8', errors='ignore') as f:
    ha_src = f.read()

features = [
    ('screen_recording', 'R.layout.layout_notch_big_screen_recording'),
    ('voice_recording', 'R.layout.layout_notch_big_voice_recording'),
    ('stand_by', 'R.layout.layout_notch_big_stand_by'),
    ('weather', 'R.layout.layout_notch_big_weather'),
    ('flash', 'R.layout.layout_notch_big_flash'),
    ('facelock', 'R.layout.layout_notch_big_facelock'),
    ('ask_ai', 'R.layout.layout_notch_big_ask_ai'),
    ('volume_alert', 'layout_notch_big_volume_alert')
]

for name, needle in features:
    pos = ha_src.find(needle)
    print(f'=== {name} (needle: {needle}) ===')
    if pos != -1:
        # print snippet around it
        start = max(0, pos - 100)
        end = min(len(ha_src), pos + 500)
        print(ha_src[start:end])
    else:
        print('Not found in ha.java directly')

