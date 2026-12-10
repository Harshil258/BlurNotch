import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\data\preferences\AuroraPreferences.kt', 'r', encoding='utf-8') as f:
    text = f.read()

keys = re.findall(r'stringPreferencesKey\("([^"]+)"\)|booleanPreferencesKey\("([^"]+)"\)|intPreferencesKey\("([^"]+)"\)|floatPreferencesKey\("([^"]+)"\)|longPreferencesKey\("([^"]+)"\)|stringSetPreferencesKey\("([^"]+)"\)', text)

flattened_keys = []
for k_tuple in keys:
    for k in k_tuple:
        if k:
            flattened_keys.append(k)

print(f"Total typed preferences in AuroraPreferences.kt: {len(flattened_keys)}")
for k in sorted(flattened_keys):
    print(" ", k)
