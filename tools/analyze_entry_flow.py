import os
import re

SOURCES_DIR = r"C:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\referenceapp\decompiled\sources"
ACT_DIR = os.path.join(SOURCES_DIR, "com", "dynamicisland", "notchscreenview", "activity")

def analyze_file(fname):
    fpath = os.path.join(ACT_DIR, fname)
    if not os.path.exists(fpath):
        return f"File {fname} not found"
    with open(fpath, "r", encoding="utf-8", errors="ignore") as f:
        return f.read()

def main():
    # 1. SplashActivity
    splash_src = analyze_file("SplashActivity.java")
    print("=== SplashActivity Analysis ===")
    # Look for onCreate, timer, checks, and intent starts
    for line in splash_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "mbe.", "da.o0.", "isFirst", "permission", "setContentView"]):
            print("  ", line.strip())
            
    print("\n=== LanguageActivity Analysis ===")
    lang_src = analyze_file("LanguageActivity.java")
    for line in lang_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "mbe.", "da.o0.", "setContentView", "finish"]):
            print("  ", line.strip())

    print("\n=== QuickSetupActivity Analysis ===")
    quick_src = analyze_file("QuickSetupActivity.java")
    for line in quick_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "mbe.", "da.o0.", "setContentView"]):
            print("  ", line.strip())

    print("\n=== BeginPermissionActivity Analysis ===")
    begin_src = analyze_file("BeginPermissionActivity.java")
    for line in begin_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "mbe.", "da.o0.", "setContentView"]):
            print("  ", line.strip())

    print("\n=== PermissionActivity Analysis ===")
    perm_src = analyze_file("PermissionActivity.java")
    for line in perm_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "mbe.", "da.o0.", "setContentView"]):
            print("  ", line.strip())

if __name__ == "__main__":
    main()
