for f in ['referenceapp/decompiled/sources/ra/d1.java', 'referenceapp/decompiled/sources/ra/z0.java']:
    try:
        with open(f, 'r', encoding='utf-8', errors='ignore') as fp:
            text = fp.read()
        print(f"\n==========================================")
        print(f"FILE: {f} (length: {len(text)})")
        print("==========================================")
        for l in text.splitlines():
            if 'streak' in l.lower() or 'day' in l.lower() or 'reward' in l.lower():
                print(l[:120])
    except Exception as e:
        print(f"Error {f}: {e}")
