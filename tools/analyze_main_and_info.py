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
    print("=== DynamicInfoActivity ===")
    info_src = analyze_file("DynamicInfoActivity.java")
    for line in info_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "mbe.", "da.o0.", "setContentView", "finish", "R$layout"]):
            print("  ", line.strip())

    print("\n=== MainActivity ===")
    main_src = analyze_file("MainActivity.java")
    for line in main_src.split("\n"):
        if any(k in line for k in ["startActivity", "Intent", "setContentView", "R$layout", "mbe.", "da.o0."]):
            print("  ", line.strip())

if __name__ == "__main__":
    main()
