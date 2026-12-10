import re

with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\screens\SettingsVaultScreen.kt', 'r', encoding='utf-8') as f:
    text = f.read()

titles = re.findall(r'AppSectionTitle\("([^"]+)"\)', text)
print("Section titles in SettingsVaultScreen.kt:")
for t in titles:
    print("  -", t)

navs = re.findall(r'AppNavRow\(\s*title\s*=\s*"([^"]+)"', text)
print("\nNav rows in SettingsVaultScreen.kt:")
for n in navs:
    print("  -", n)
