import os, re

filepath = r"referenceapp\decompiled\sources\pb\oe.java"
with open(filepath, "r", encoding="utf-8", errors="ignore") as f:
    content = f.read()

lines = content.splitlines()

# Extract method definitions and their contents
method_pattern = re.compile(r"public static boolean (\w+)\s*\(([^)]*)\)\s*\{([^}]+)\}", re.MULTILINE)
matches = method_pattern.findall(content)

print(f"Total boolean detector methods matched: {len(matches)}")
detectors = []
for m_name, params, body in matches:
    # Look for string literals in the body
    str_literals = re.findall(r"\"([^\"]+)\"", body)
    detectors.append((m_name, params, str_literals, body.strip().replace("\n", " ")[:150]))

for m_name, params, str_literals, snippet in detectors[:70]:
    print(f"\nMethod: {m_name}({params})")
    print(f"  Strings: {str_literals}")
    print(f"  Code: {snippet}")
