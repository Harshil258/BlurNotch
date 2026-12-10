import json

with open(r'referenceapp\layout_specs_summary.json', 'r') as f:
    data = json.load(f)

for name in ['layout_notch_big_stand_by_digital_clock', 'layout_notch_big_weather']:
    if name in data:
        print(f"\n==================== {name} ====================")
        for v in data[name]:
            if v['id'] or v['tag']:
                print(f"  {v['type']:30s} id={str(v['id']):35s} tag={v['tag']}")

