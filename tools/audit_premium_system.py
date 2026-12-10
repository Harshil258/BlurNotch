import os
import re
import json

# 1. Audit PremiumActivity.java
premium_act_path = r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\activity\PremiumActivity.java'
if os.path.exists(premium_act_path):
    with open(premium_act_path, 'r', encoding='utf-8', errors='ignore') as f:
        text = f.read()
    print("=== PremiumActivity.java ===")
    print("Length:", len(text))
    
    # Find SKU / Product IDs
    skus = re.findall(r'"([a-zA-Z0-9_\.\-]+(?:sub|pro|premium|lifetime|weekly|monthly|yearly|deal|discount)[a-zA-Z0-9_\.\-]*)"', text, re.IGNORECASE)
    print("SKUs found in PremiumActivity:", set(skus))

    # Find layout
    layouts = re.findall(r'R\$layout\.([a-zA-Z0-9_]+)', text)
    print("Layouts in PremiumActivity:", set(layouts))

# 2. Check discount screens
discount_dir = r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\discountscreens'
if os.path.exists(discount_dir):
    print("\n=== Discount Screens ===")
    for f in sorted(os.listdir(discount_dir)):
        print(" ", f)

# 3. Check iapmodels
iap_dir = r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\iapmodels'
if os.path.exists(iap_dir):
    print("\n=== IAP Models ===")
    for f in sorted(os.listdir(iap_dir)):
        print(" ", f)

# 4. Check dialog_feature_unlocked_for_7days.xml & dialog_choose_trial_or_full_extend.xml
res_layout = r'referenceapp\decompiled\resources\res\layout'
for dlg in ['dialog_feature_unlocked_for_7days.xml', 'dialog_choose_trial_or_full_extend.xml', 
            'dialog_activate_limited_premium.xml', 'dialog_premium_activated.xml',
            'dialog_prepare_reward_video.xml', 'activity_premium_new.xml']:
    p = os.path.join(res_layout, dlg)
    if os.path.exists(p):
        with open(p, 'r', encoding='utf-8', errors='ignore') as f:
            c = f.read()
        ids = re.findall(r'@\+id/([a-zA-Z0-9_]+)', c)
        print(f"\n=== Layout {dlg} ({len(ids)} ids) ===")
        print("  IDs:", ", ".join(ids[:15]))
