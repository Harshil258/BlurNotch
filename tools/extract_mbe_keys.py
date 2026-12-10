import re
import json

mbe_path = r'C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources\mb\e.java'
with open(mbe_path, 'r', encoding='utf-8', errors='ignore') as f:
    src = f.read()

# Find string literals used with getSharedPreferences / getString / getBoolean / getInt
keys = re.findall(r'(?:getString|getBoolean|getInt|getFloat|getLong)\s*\(\s*"([^"]+)"\s*,\s*([^)]+)\)', src)
keys_put = re.findall(r'(?:putString|putBoolean|putInt|putFloat|putLong)\s*\(\s*"([^"]+)"\s*,\s*([^)]+)\)', src)

all_keys = {}
for k, default_val in keys:
    all_keys[k] = {'default': default_val.strip(), 'ops': ['get']}
for k, val in keys_put:
    if k not in all_keys:
        all_keys[k] = {'default': 'unknown', 'ops': []}
    all_keys[k]['ops'].append('put')

print(f'Total SharedPreferences keys found in mb/e.java: {len(all_keys)}')
out_path = r'C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\mbe_preference_keys.json'
with open(out_path, 'w', encoding='utf-8') as f:
    json.dump(all_keys, f, indent=2)

for k in sorted(all_keys.keys())[:40]:
    print(f'  {k}: default={all_keys[k]["default"]}')
