"""Score one completed counterbalanced log. Reject blanks and mismatched trials."""
from pathlib import Path
from statistics import median
import argparse, csv, math, json
def score(file):
    with Path(file).open(encoding='utf-8-sig',newline='') as f:
        rows=list(csv.DictReader(f))
    ids={f'A{i:02d}' for i in range(1,11)}
    assert len(rows)==20 and {(r['method'],r['task']) for r in rows}=={(m,i) for m in ('PDF','SCAN') for i in ids},'Need the same ten tasks in each mode.'
    for field in ['operator_id','device_os','network','scope_version','language']:
        assert len({r[field] for r in rows})==1 and rows[0][field].strip(),f'Check {field}'
    for r in rows:
        assert all(r[k].strip() for k in ['run_date','build_or_reader','lighting','start_ms','end_ms','elapsed_s','attempts','verdict','correct','source_ok']),'Log is incomplete'
        t=float(r['elapsed_s'])
        assert math.isfinite(t) and t>0 and abs(t-(int(r['end_ms'])-int(r['start_ms']))/1000)<.051,'Check elapsed seconds'
        assert r['correct'] in ['0','1'] and r['source_ok'] in ['0','1'] and int(r['attempts'])>=1
        assert r['verdict'] in ('MATCH','NEAR MATCH','NOT LISTED','UNVERIFIED','TIMEOUT','FAILED')
        if r['verdict'] in ('UNVERIFIED','TIMEOUT','FAILED'):assert r['correct']=='0' and r['failure_or_abstention'].strip()
        if r['correct']=='1':assert r['source_ok']=='1' and r['evidence_or_scope'].strip()
    res={};by={}
    for mode in ['PDF','SCAN']:
        group=[r for r in rows if r['method']==mode]
        times={r['task']:float(r['elapsed_s']) for r in group if r['verdict'] in ('MATCH','NEAR MATCH','NOT LISTED')}
        by[mode]=times
        res[mode]={'completed':len(times),'failures':10-len(times),'correct_out_of_10':sum(int(r['correct']) for r in group),
                   'median_completed_seconds':median(times.values()) if times else None,
                   'total_effort_seconds':round(sum(float(r['elapsed_s']) for r in group),3)}
    delta=[by['PDF'][t]-by['SCAN'][t] for t in ids if t in by['PDF'] and t in by['SCAN']]
    res['completed_pairs']=len(delta)
    res['paired_median_PDF_minus_SCAN_seconds']=median(delta) if delta else None
    return res
if __name__=='__main__':
    p=argparse.ArgumentParser()
    p.add_argument('log')
    try:print(json.dumps(score(p.parse_args().log),indent=2))
    except (ValueError,KeyError,AssertionError) as e:raise SystemExit(f'Cannot score this log. {e}')
