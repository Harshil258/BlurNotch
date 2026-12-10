import json

with open('reference_all_settings_extracted.json', 'r', encoding='utf-8') as f:
    data = json.load(f)

for cat, items in data.items():
    print('========================================')
    print('CATEGORY:', cat, f'({len(items)} items)')
    print('========================================')
    for it in items:
        id_str = it['id'] or ''
        text_str = it['text'] or ''
        tag_str = it['tag']
        if text_str:
            print(f"  [{tag_str}] {id_str:32} -> {text_str}")
        elif id_str:
            print(f"  [{tag_str}] {id_str}")
