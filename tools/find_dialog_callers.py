import os
import re

sources_dir = r'referenceapp\decompiled\sources'

dialogs = [
    'dialog_feature_unlocked_for_7days',
    'dialog_activate_limited_premium',
    'dialog_choose_trial_or_full_extend',
    'dialog_premium_activated',
    'dialog_prepare_reward_video',
    'dialog_reward_load_failed',
    'dialog_stop_premium',
    'dialog_offer_deal_exit',
    'dialog_rate_app'
]

matches = {d: [] for d in dialogs}

for root, dirs, files in os.walk(sources_dir):
    for f in files:
        if f.endswith('.java'):
            p = os.path.join(root, f)
            with open(p, 'r', encoding='utf-8', errors='ignore') as fp:
                c = fp.read()
                for d in dialogs:
                    if d in c:
                        matches[d].append(p)

for d, files in matches.items():
    print(f"=== {d} ({len(files)} callers) ===")
    for f in files:
        print(" ", f)
