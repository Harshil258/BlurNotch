import re

with open(r'referenceapp\decompiled\sources\pb\ha.java', 'r', encoding='utf-8', errors='ignore') as f:
    code = f.read()

# Look for touch listeners or gestures
touches = re.findall(r'setOnTouchListener\([^\)]+\)', code)
print(f'Found {len(touches)} setOnTouchListener calls in pb/ha.java')

# Look for OnClickListener
clicks = re.findall(r'setOnClickListener\([^\)]+\)', code)
print(f'Found {len(clicks)} setOnClickListener calls in pb/ha.java')

# Look for gesture detectors or motion events
gestures = re.findall(r'GestureDetector[^\n]+', code)
print(f'GestureDetectors in pb/ha.java: {len(gestures)}')

# Let's inspect touch handling in MyAccesibilityService
with open(r'referenceapp\decompiled\sources\com\dynamicisland\notchscreenview\service\MyAccesibilityService.java', 'r', encoding='utf-8', errors='ignore') as f:
    code_acc = f.read()

touches_acc = re.findall(r'setOnTouchListener\([^\)]+\)', code_acc)
print(f'Found {len(touches_acc)} setOnTouchListener calls in MyAccesibilityService')
gestures_acc = re.findall(r'GestureDetector[^\n]+', code_acc)
print(f'GestureDetectors in MyAccesibilityService: {len(gestures_acc)}')

