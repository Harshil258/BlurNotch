import json, os
import sys
D = sys.argv[1]
seen = {}
for f in ('notifications.old.jsonl', 'notifications.jsonl'):
    for line in open(os.path.join(D, f), encoding='utf-8', errors='replace'):
        try: r = json.loads(line)
        except Exception: continue
        if r.get('event') != 'posted': continue
        e = r.get('extras', {})
        def s(k):
            v = e.get(k)
            return '' if v in (None, 'null') else str(v).replace('\t', ' ').replace('\n', ' ')[:80]
        pm = int(s('android.progressMax') or 0); p = int(s('android.progress') or 0)
        pstate = 'none' if pm == 0 else ('done' if p >= pm else 'mid')
        key = (r['pkg'], r.get('channel'), r.get('category'), bool(r.get('ongoing')), pstate, s('android.progressIndeterminate'), s('android.title')[:12])
        acts = '|'.join((a.get('title') or '').replace('\t', ' ') for a in r.get('actions', []))
        seen[key] = '\t'.join([r['key'], r['pkg'], s('android.title'), s('android.text'), s('android.subText'), r.get('category') or 'general',
                               r.get('channel') or '', str(bool(r.get('ongoing'))).lower(), str(p), str(pm),
                               s('android.progressIndeterminate') or 'false', s('android.showChronometer') or 'false',
                               str(bool(r.get('isGroupSummary'))).lower(), acts, str(bool(r.get('hasContentIntent'))).lower()])
out = sys.argv[2]
open(out, 'w', encoding='utf-8').write('\n'.join(seen.values()) + '\n')
print(len(seen), out)
