"""Reads the Java app's Handbook.java into src/handbook.json (guide structure as string keys).
Run from react-native/: python3 scripts/handbook-to-json.py"""
import json, re
src = open('../src/com/local/studio/Handbook.java', encoding='utf-8').read()
body = src[src.index('design = new Guide[]'):src.index('private String s(')]
out = {'design': [], 'build': []}
part = 'design'
for chunk in re.split(r'(?=new Guide\(|build = new Guide\[\])', body):
    if chunk.startswith('build = new Guide[]'):
        part = 'build'; continue
    m = re.match(r'new Guide\("([^"]+)", s\(R\.string\.(\w+)\), s\(R\.string\.(\w+)\), (null|"[^"]+"), new String\[\]\[\]\{', chunk)
    if not m: continue
    gid, title, blurb, tool = m.groups()
    sections = []
    for sec in re.findall(r'\{(s\(R\.string\.\w+\)[^{}]*)\}', chunk[m.end():]):
        items = re.findall(r'(s|rule|doo|avoid)\(R\.string\.(\w+)\)', sec)
        head, lines = items[0][1], [{'kind': {'s': None, 'rule': 'rule', 'doo': 'do', 'avoid': 'avoid'}[k], 'key': key} for k, key in items[1:]]
        sections.append({'heading': head, 'lines': lines})
    out[part].append({'id': gid, 'title': title, 'blurb': blurb, 'tool': None if tool == 'null' else tool.strip('"'), 'sections': sections})
groups = {}
for line in re.findall(r'((?:case "[^"]+": )+)return R\.string\.(\w+);', src):
    for gid in re.findall(r'case "([^"]+)"', line[0]): groups[gid] = line[1]
out['groups'] = groups
out['defaultGroup'] = re.search(r'default: return R\.string\.(\w+);', src).group(1)
out['checklist'] = [[k for k in re.findall(r'R\.string\.(\w+)', row)] for row in re.findall(r'\{(R\.string\.ck_[^}]*)\}', src)]
json.dump(out, open('src/handbook.json', 'w'), indent=1)
print(len(out['design']), len(out['build']), sum(len(s['lines']) for g in out['design'] + out['build'] for s in g['sections']), 'lines', len(out['checklist']), 'check groups')
