import json

with open(r'referenceapp\layout_specs_summary.json', 'r') as f:
    data = json.load(f)

for layout_name, views in data.items():
    print(f"\n==================== {layout_name} ====================")
    for v in views:
        if v['id'] or v['tag']:
            print(f"  {v['type']:30s} id={str(v['id']):35s} tag={v['tag']}")

