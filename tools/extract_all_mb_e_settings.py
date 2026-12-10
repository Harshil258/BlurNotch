import re
import json

path = r'referenceapp\decompiled\sources\mb\e.java'
with open(path, 'r', encoding='utf-8', errors='ignore') as f:
    text = f.read()

# Pattern for methods in mb.e
# e.g.:
# public final boolean isAutoNotch() ...
# public final void setAutoNotch(Context context, boolean z10) ...
# or shared preferences get/put calls

# Let's extract all methods in e.java
pattern = re.compile(r'public final ([a-zA-Z0-9_<>, ?]+)\s+([a-zA-Z0-9_]+)\(Context [^)]*\)\s*\{([^}]+)\}', re.DOTALL)
matches = pattern.findall(text)

results = []
for ret_type, method_name, body in matches:
    # search for key strings in body
    keys = re.findall(r'"([^"\\]+)"', body)
    results.append({
        'return_type': ret_type.strip(),
        'method_name': method_name.strip(),
        'keys': keys,
        'body_snippet': body.strip()[:100]
    })

print(f"Extracted {len(results)} methods from mb.e")

# Save to json
with open('reports/all_mbe_methods.json', 'w', encoding='utf-8') as f:
    json.dump(results, f, indent=2)

# Also collect all unique SharedPreferences keys referenced in mb.e
all_keys = set()
for r in results:
    for k in r['keys']:
        if len(k) > 2 and not k.startswith('http') and not '/' in k:
            all_keys.add(k)

print(f"Total unique preference keys in mb.e: {len(all_keys)}")
with open('reports/all_unique_pref_keys.txt', 'w', encoding='utf-8') as f:
    for k in sorted(all_keys):
        f.write(k + '\n')
