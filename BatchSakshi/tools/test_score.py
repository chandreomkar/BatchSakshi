"""Self-test only. Constructs in-memory timings and never populates a trial log."""
import tempfile,csv
from pathlib import Path
from score_timing import score
log=Path(__file__).resolve().parents[1]/'evaluation/Benchmark/Log A.csv'
try:score(log)
except AssertionError:pass
else:raise AssertionError('Blank template unexpectedly scored')
with log.open(encoding='utf-8-sig') as f:rows=list(csv.DictReader(f))
with tempfile.TemporaryDirectory() as tmp:
    path=Path(tmp)/'unit-only.csv'
    for r in rows:
        r.update({k:'test' for k in ['operator_id','device_os','network','scope_version','language','run_date','build_or_reader','lighting','evidence_or_scope']})
        r.update(start_ms='0',end_ms='1000',elapsed_s='1',attempts='1',verdict='MATCH',correct='1',source_ok='1')
    rows[1].update(verdict='TIMEOUT',correct='0',failure_or_abstention='test')
    with path.open('w',newline='') as f:
        w=csv.DictWriter(f,fieldnames=rows[0].keys());w.writeheader();w.writerows(rows)
    result=score(path)
    assert result['completed_pairs']==9 and result['PDF']['failures']==1 and result['SCAN']['total_effort_seconds']==10
print('Scoring logic passed in a temporary folder.')
