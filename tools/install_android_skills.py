import os
import glob
import shutil
import re

src_root = os.path.join(os.environ['TEMP'], 'android_skills')
target_global = r'C:\Users\PC\.gemini\config\skills'
target_workspace = r'c:\Users\PC\StudioProjects\DYNAMIC_NOTCH_JETPACK\.agents\skills'

skill_files = glob.glob(os.path.join(src_root, '**', 'SKILL.md'), recursive=True)
print(f'Found {len(skill_files)} skills.')

installed = []
for sf in skill_files:
    skill_dir = os.path.dirname(sf)
    skill_name = os.path.basename(skill_dir)
    with open(sf, 'r', encoding='utf-8') as f:
        content = f.read(500)
    m = re.search(r'^name:\s*([^\r\n]+)', content, re.MULTILINE)
    if m:
        canonical_name = m.group(1).strip().strip('"\'')
    else:
        canonical_name = skill_name
    
    print(f'Installing skill: {canonical_name} (from {os.path.relpath(skill_dir, src_root)})')
    
    # Copy to global
    dest_g = os.path.join(target_global, canonical_name)
    if os.path.exists(dest_g):
        shutil.rmtree(dest_g)
    shutil.copytree(skill_dir, dest_g)
    
    # Copy to workspace
    dest_w = os.path.join(target_workspace, canonical_name)
    if os.path.exists(dest_w):
        shutil.rmtree(dest_w)
    shutil.copytree(skill_dir, dest_w)
    
    installed.append(canonical_name)

print(f'\nSuccessfully installed all {len(installed)} skills to global and workspace config!')
