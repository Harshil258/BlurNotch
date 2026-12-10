import os
import re
import json

act_dir = r'referenceapp/decompiled/sources/com/dynamicisland/notchscreenview/activity'
layouts_dir = r'referenceapp/decoded_layouts'

activities_to_inspect = [
    'NotificationActivity.java',
    'OtherNotchSettingsActivity.java',
    'DisplayActivity.java',
    'MusicActivity.java',
    'CallActivity.java',
    'BatteryInfoActivity.java',
    'SmallChargingNotchAnimActivity.java',
    'BluetoothActivity.java',
    'LiveAlertsActivity.java',
    'OrderTrackingActivity.java',
    'WeatherActivity.java',
    'QuickSettingsActivity.java',
    'MultiActionActivity.java',
    'BorderAnimationActivity.java',
    'NotchByAppColorActivity.java',
    'HideNotchAppActivity.java',
    'DynamicInfoActivity.java',
    'AnimatorActivity.java',
]

results = {}

for act in activities_to_inspect:
    path = os.path.join(act_dir, act)
    if not os.path.exists(path):
        continue
    with open(path, 'r', encoding='utf-8', errors='ignore') as f:
        src = f.read()

    # Layout
    layouts = re.findall(r'setContentView\(R\.layout\.([a-zA-Z0-9_]+)\)', src)
    if not layouts:
        layouts = re.findall(r'inflate\(R\.layout\.([a-zA-Z0-9_]+)', src)

    # SharedPreferences calls
    prefs_getString = re.findall(r'getString\("([^"]+)"', src)
    prefs_getBoolean = re.findall(r'getBoolean\("([^"]+)"', src)
    prefs_getInt = re.findall(r'getInt\("([^"]+)"', src)
    prefs_putBoolean = re.findall(r'putBoolean\("([^"]+)"', src)
    prefs_putString = re.findall(r'putString\("([^"]+)"', src)
    prefs_putInt = re.findall(r'putInt\("([^"]+)"', src)

    all_pref_keys = sorted(list(set(
        prefs_getString + prefs_getBoolean + prefs_getInt +
        prefs_putBoolean + prefs_putString + prefs_putInt
    )))

    # Find view bindings / R.id
    view_ids = sorted(list(set(re.findall(r'R\.id\.([a-zA-Z0-9_]+)', src))))

    results[act] = {
        'layouts': layouts,
        'pref_keys': all_pref_keys,
        'view_ids_sample': view_ids[:30],
        'total_view_ids': len(view_ids)
    }

print(json.dumps(results, indent=2))
