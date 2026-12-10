import json

with open(r'referenceapp\layout_specs_summary.json', 'r') as f:
    data = json.load(f)

for name in ['layout_notch_big_incoming_system_call', 'layout_notch_big_ongoing_system_call', 'layout_notch_big_incoming_other_call', 'layout_notch_big_ongoing_other_call']:
    print(f"\n==================== {name} ====================")
    for v in data[name]:
        if v['id'] or v['tag']:
            print(f"  {v['type']:30s} id={str(v['id']):35s} tag={v['tag']}")

