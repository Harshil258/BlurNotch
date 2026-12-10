import os
import re
import json

SOURCES_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources"
BASE_PKG = os.path.join(SOURCES_DIR, "com", "dynamicisland", "notchscreenview")
LAYOUTS_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\resources\res\layout"

def inspect_all_activities():
    act_dir = os.path.join(BASE_PKG, "activity")
    results = {}
    
    for fname in os.listdir(act_dir):
        if not fname.endswith(".java"):
            continue
        fpath = os.path.join(act_dir, fname)
        with open(fpath, "r", encoding="utf-8", errors="ignore") as f:
            code = f.read()
            
        act_name = fname[:-5]
        
        # Extends
        extends = re.findall(r"class\s+" + act_name + r"\s+extends\s+([A-Za-z0-9_]+)", code)
        
        # Layouts
        layouts = re.findall(r"R\.layout\.([A-Za-z0-9_]+)", code)
        
        # ViewBinding
        bindings = re.findall(r"([A-Za-z0-9_]+Binding)", code)
        
        # Explicit Intents
        intents = re.findall(r"new\s+Intent\s*\([^,]+,\s*([A-Za-z0-9_]+)\.class\)", code)
        intents += re.findall(r"setClass\s*\([^,]+,\s*([A-Za-z0-9_]+)\.class\)", code)
        
        # Implicit Intents / Actions
        implicit = re.findall(r'new\s+Intent\s*\(\s*"([^"]+)"\s*\)', code)
        implicit += re.findall(r'setAction\s*\(\s*"([^"]+)"\s*\)', code)
        settings_actions = re.findall(r'Settings\.([A-Z_]+)', code)
        
        # Buttons / Clicks
        clicks = re.findall(r'(\w+)\.setOnClickListener', code)
        
        # Dialogs
        dialogs = re.findall(r'new\s+([A-Za-z0-9_]*Dialog[A-Za-z0-9_]*)\s*\(', code)
        dialog_methods = re.findall(r'void\s+([A-Za-z0-9_]*dialog[A-Za-z0-9_]*)\s*\(', code, re.IGNORECASE)
        dialog_methods += re.findall(r'([A-Za-z0-9_]*Dialog[A-Za-z0-9_]*)\s*\(', code)
        
        # SharedPreferences (mbe / da.o0)
        mbe_calls = re.findall(r'mbe\.([A-Za-z0-9_]+)\s*\(', code)
        o0_calls = re.findall(r'da\.o0\.([A-Za-z0-9_]+)\s*\(', code)
        
        # onBackPressed
        has_on_back = "onBackPressed" in code
        back_matches = re.findall(r'onBackPressed\s*\(\s*\)\s*\{([^}]+)\}', code)
        
        results[act_name] = {
            "name": act_name,
            "extends": extends[0] if extends else "Activity",
            "layouts": sorted(list(set(layouts))),
            "bindings": sorted(list(set(bindings))),
            "explicit_destinations": sorted(list(set(intents))),
            "implicit_destinations": sorted(list(set(implicit + [f"Settings.{a}" for a in settings_actions]))),
            "click_targets": sorted(list(set(clicks))),
            "dialogs": sorted(list(set(dialogs))),
            "dialog_methods": sorted(list(set([m for m in dialog_methods if "Dialog" in m or "dialog" in m]))),
            "prefs_methods": sorted(list(set(mbe_calls + o0_calls))),
            "has_on_back": has_on_back,
            "on_back_snippet": back_matches[0].strip()[:200] if back_matches else ""
        }
        
    return results

def main():
    act_data = inspect_all_activities()
    out_file = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\tools\reference_activities_audit.json"
    with open(out_file, "w", encoding="utf-8") as f:
        json.dump(act_data, f, indent=2)
    print(f"Audited {len(act_data)} activities, saved to {out_file}")

if __name__ == "__main__":
    main()
