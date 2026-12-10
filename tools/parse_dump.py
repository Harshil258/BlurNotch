import re

try:
    with open('dump.xml', 'r', encoding='utf-16', errors='ignore') as f:
        text = f.read()
except:
    with open('dump.xml', 'r', encoding='utf-8', errors='ignore') as f:
        text = f.read()

matches = re.findall(r'text="([^"]*)"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', text)
for t, x1, y1, x2, y2 in matches:
    if t:
        print(f"[{t}] -> center: ({(int(x1)+int(x2))//2}, {(int(y1)+int(y2))//2}) bounds: [{x1},{y1}][{x2},{y2}]")
