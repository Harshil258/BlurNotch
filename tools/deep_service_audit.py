import os, re

base_dir = r"referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service"

def analyze_file(filename):
    filepath = os.path.join(base_dir, filename)
    if not os.path.exists(filepath):
        print(f"File not found: {filepath}")
        return
    with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
        content = f.read()

    print(f"==================================================")
    print(f"ANALYSIS OF {filename} (Total lines: {len(content.splitlines())})")
    print(f"==================================================")

    # Class declaration
    class_match = re.search(r"public\s+(?:abstract\s+)?class\s+(\w+)\s+(?:extends\s+([\w\.\$]+))?\s*(?:implements\s+([\w\.\$,\s]+))?\{", content)
    if class_match:
        print(f"Class: {class_match.group(1)}")
        print(f"Extends: {class_match.group(2)}")
        print(f"Implements: {class_match.group(3)}")

    # Methods
    print("\n--- Key Override & Lifecycle Methods ---")
    method_matches = re.findall(r"(?:@Override\s+)?public\s+(?:synchronized\s+)?(?:void|int|boolean|String|View|Notification)\s+(\w+)\s*\(([^)]*)\)", content)
    for name, params in method_matches:
        if any(k in name.lower() for k in ["notification", "accessibility", "create", "start", "destroy", "bind", "event", "touch", "click", "media", "call", "battery", "service", "gesture", "action"]):
            print(f"  {name}({params.strip()})")

    # Broadcast receivers
    print("\n--- Broadcast Receivers & Intent Filters ---")
    actions = set(re.findall(r"\"(android\.intent\.action\.[A-Z_]+|android\.media\.[A-Z_]+|android\.bluetooth\.[A-Z_]+|android\.net\.[A-Z_]+|android\.os\.action\.[A-Z_]+)\"", content))
    for a in sorted(actions):
        print(f"  Action: {a}")

    # SharedPreferences / Settings Keys
    print("\n--- Preferences & Settings Keys ---")
    prefs = set(re.findall(r"getString\(\"([^\"]+)\"|getBoolean\(\"([^\"]+)\"|getInt\(\"([^\"]+)\"|put(?:String|Boolean|Int)\(\"([^\"]+)\"", content))
    flat_prefs = set()
    for p in prefs:
        for x in p:
            if x: flat_prefs.add(x)
    for p in sorted(flat_prefs)[:30]: # top 30
        print(f"  Pref Key: {p}")
    if len(flat_prefs) > 30:
        print(f"  ... and {len(flat_prefs)-30} more keys")

if __name__ == "__main__":
    analyze_file("FloatingNotifService.java")
    analyze_file("MyAccesibilityService.java")
    analyze_file("ChargingService.java")
    analyze_file("FloatingCallScreeningService.java")

