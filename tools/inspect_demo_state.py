with open(r'app\src\main\java\com\blur\notch\notificationbar\ui\components\BlurNotchPill.kt', 'r', encoding='utf-8', errors='ignore') as f:
    for idx, line in enumerate(f):
        if 'enum class IslandDemoState' in line:
            print(f'Line {idx}: {line}')
            for j in range(idx, idx + 100):
                print(f.readline(), end='')
            break

