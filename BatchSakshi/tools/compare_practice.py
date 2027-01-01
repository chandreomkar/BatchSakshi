"""Compare retrieval on the 10 training images using the stored Android OCR strings.
This is a known-case regression set. It is too small and too clean for FH-2's 1% target.
"""
import json,re,statistics,sqlite3
from pathlib import Path
root=Path(__file__).resolve().parents[1]
db=root/'app/src/main/assets/archive/ledger.sqlite'
def similarity(a,b):
    cost=list(range(len(a)+1))
    for i,ch in enumerate(b):
        cur=[i+1]
        for j,letter in enumerate(a):
            cur.append(min(cur[-1]+1,cost[j+1]+1,cost[j]+(letter!=ch)))
        cost=cur
    return 1-cost[-1]/max(len(a),len(b),1)
def key(s):return re.sub('[^A-Z0-9]','',s.upper())
with sqlite3.connect(db.as_uri()+'?mode=ro',uri=True) as d:
    rows={f'{s}-{n}-{c}':k for s,n,c,k in d.execute('SELECT * FROM ids')}
trial=json.loads((root/'evaluation/practice-report.json').read_text('utf-8-sig'))
data=trial['trials']
assert len(data)==10 and trial['airplaneMode']
expect={
 'A01':{'jun_central-26-IEW-1487B'},
 'A03':{'jun_central-6-EZF-2107'},
 'A04':{f'may_state-{i}-TST2301' for i in range(101,106)},
 'A06':{'jun_central-1-1-3098'},
 'A07':{'jun_central-26-IEW-1487B','jun_central-26-IEW-1487C'},
 'A09':{'jun_central-25-IEW1480C'}}
report={'scope':'Known practice labels only. First-pass candidate sets before any user confirmation.',
        'text_as_printed':sum(t['containsExpected'] for t in data),'images':len(data),
        'masked_target_included':'A07 includes a literal question mark',
        'median_ocr_only_ms':statistics.median(t['ocrOnlyMs'] for t in data)}
for method in ('exact','fuzzy_0.91','android'):
    positive=negative=unresolved=0
    details=[]
    for t in data:
        expected=expect.get(t['task'],set())
        if method=='android':hits=set(t['rows'])
        else:
            threshold=1 if method=='exact' else .91
            hits={r for r,v in rows.items() if any(similarity(key(c),v)>=threshold for c in t['codes'])}
        positives=bool(expected) and expected<=hits
        extras=hits-expected
        if expected:positive+=int(positives)
        elif hits:negative+=1
        else:unresolved+=1
        details.append(dict(id=t['task'],matches=sorted(hits),additional_candidates=sorted(extras)))
    report[method]=dict(all_expected_rows_found_out_of_six=positive,
        negative_images_with_any_alert_out_of_four=negative,negative_images_without_hits_awaiting_confirmation=unresolved,
        cases=details)
print(json.dumps(report,indent=2))
