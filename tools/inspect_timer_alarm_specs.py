import json

with open(r'referenceapp\layout_specs_summary.json', 'r') as f:
    data = json.load(f)

for name in ['layout_notch_big_alarm', 'layout_notch_big_stopwatch', 'layout_notch_big_timer', 'layout_notch_big_screen_recording', 'layout_notch_big_voice_recording']:
    print(f"\n==================== {name} ====================")
    for v in data[name]:
        if v['id'] or v['tag']:
            print(f"  {v['type']:30s} id={str(v['id']):35s} tag={v['tag']}")

