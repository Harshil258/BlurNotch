import json

with open(r'referenceapp\layout_specs_summary.json', 'r') as f:
    data = json.load(f)

for v in data['layout_notch_big_single_notification']:
    if v['id'] or v['tag']:
        print(f"  {v['type']:30s} id={str(v['id']):35s} tag={v['tag']}")

