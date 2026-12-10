for f in ['referenceapp/decompiled/sources/da/u.java', 'referenceapp/decompiled/sources/da/o0.java', 'referenceapp/decompiled/sources/da/r.java', 'referenceapp/decompiled/sources/com/dynamicisland/notchscreenview/helpers/m.java']:
    try:
        with open(f, 'r', encoding='utf-8', errors='ignore') as fp:
            text = fp.read()
        print(f"\n==========================================")
        print(f"FILE: {f} (length: {len(text)})")
        print("==========================================")
        for l in text.splitlines()[:60]:
            print(l)
    except Exception as e:
        print(f"Error {f}: {e}")
