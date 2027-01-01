"""Read-only checks on the application assets and (optionally) the installed-build APK."""
import hashlib, json, sqlite3, sys, zipfile
from pathlib import Path
root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
lib=assets/'archive'
info=json.loads((assets/'catalog.json').read_text(encoding='utf8'))
def digest(f):return hashlib.sha256(f.read_bytes()).hexdigest()
assert len(info['sources'])==9 and sum(s['count'] for s in info['sources'])==481
for s in info['sources']:
    assert digest(lib/(s['id']+'.pdf'))==s['sha256']
file=lib/'ledger.sqlite'
assert digest(file)==info['database']
with sqlite3.connect(file.as_uri()+'?mode=ro',uri=True) as db:
    assert db.execute('pragma integrity_check').fetchone()[0]=='ok'
    assert db.execute('select count(*) from rows').fetchone()[0]==481
    assert db.execute('select count(*) from ids').fetchone()[0]==480
    assert db.execute("select count(*) from ids where typeof(printed_id)!='text'").fetchone()[0]==0
    assert db.execute("select printed_id from ids where printed_id in ('05240198','5240198')").fetchall()==[('05240198',)]
    assert db.execute("select count(distinct product) from ids join rows using(source,serial) where printed_id='TST2301'").fetchone()[0]==5
    assert db.execute("select count(*) from rows where top>=0 and bottom>top and bottom<=1").fetchone()[0]==481
    assert db.execute("select count(*) from rows where source='feb_state' and serial between 37 and 40 and month=''").fetchone()[0]==4
    assert db.execute("select count(*) from rows where source='feb_state' and serial=35 and month='' and expiry like '%36%'").fetchone()[0]==1
    assert db.execute("select count(*) from ids join rows using(source,serial) where (printed_id,month) in (('DFP-2403','2025-12'),('AT24034149','2026-02'),('LGN05/186/08','2026-04'))").fetchone()[0]==3
portal=assets/'portal.json'
meta=info['portal']
assert digest(portal)==meta['sha256']
tables=json.loads(portal.read_bytes())
assert len(tables)==meta['tables']==107
assert meta['earliest']=='Jan-2019' and meta['latest']=='Nov-2026'
assert len({(s['month'],s['kind']) for s in tables})==len(tables)
assert {s['url']:s['sha256'] for s in tables}==json.loads((root/'tools/portal_sources.json').read_bytes())
records=[r for t in tables for r in t['rows']]
assert len(records)==meta['rows']==7163 and sum(not r['codes'] for r in records)==meta['unindexed']==39
assert sum('repeatOf' in r for r in records)==meta['repeats']==17
links=[code for r in records if 'repeatOf' not in r for code in r['codes']]
assert all(isinstance(code,str) and code for code in links) and len(links)==meta['links']==7118
assert {'PSV-02/26','03BF2260','21702S1117','17B24005','OL0492','GN2064','AB301008C','WM21E005'} <= set(links)
assert all(not r['confirm'] for t in tables if t['kind']=='spurious' for r in t['rows'])
for t in tables:
    assert t['url'].startswith('https://cdscoonline.gov.in/CDSCO/filtered')
    assert len(t['sha256'])==64
    for i,r in enumerate(t['rows'],1):
        assert isinstance(r['raw'],str) and r['row']==i
        if 'repeatOf' in r:
            assert 0<r['repeatOf']<i
            assert {k:v for k,v in r.items() if k!='repeatOf'}==dict(t['rows'][r['repeatOf']-1],row=i)
        if '?' in r['raw']: assert not r['confirm']
index=assets/'bulletins.json'
assert digest(index)==info['bulletins']['sha256']
extra=json.loads(index.read_bytes())
assert len(extra)==info['bulletins']['documents']==9
assert len({s['sha256'] for s in info['sources']+extra})==18
linked={(t['month'],code) for t in tables for r in t['rows'] for code in r['codes']}
added=[]
reference=set()
for s in extra:
    assert digest(assets/'bulletins'/(s['id']+'.pdf'))==s['sha256']
    assert s['url'].startswith('https://cdsco.gov.in/')
    for r in s['rows']:
        assert 1<=r['page']<=s['pages'] and 0<=r['top']<r['bottom']<=1
        k=(s['month'],r['code'])
        if s['standalone']:
            assert k not in linked and r['raw']==r['code'] and r['maker']=='Under Investigation'
            added.append(r['code'])
        else:
            assert k in linked
            reference.add(k)
assert len(reference)==21 and set(added)=={'5240226','G303123'}
assert len(added)==info['bulletins']['links']==2
with sqlite3.connect(file.as_uri()+'?mode=ro',uri=True) as db:
    baseline=[r[0] for r in db.execute('select printed_id from ids')]
all_codes=links+baseline+added
assert len(all_codes)==7600 and len(set(all_codes))==7281
assert sum(x.startswith('0') for x in all_codes)==118
assert all_codes.count('05240198')==1 and '5240198' not in all_codes
assert '05240226' in all_codes and '5240226' in all_codes
assert all_codes.count('TST2301')==5 and '26861295' not in all_codes
print('Verified 107 portal tables, 18 PDFs, 7,600 links, 7,281 distinct codes and 21 supporting PDF rows.')
if len(sys.argv)>1:
    apk=Path(sys.argv[1])
    with zipfile.ZipFile(apk) as a:
        assert a.testzip() is None
        for f in assets.rglob('*'):
            if f.is_file():assert a.read('assets/'+f.relative_to(assets).as_posix())==f.read_bytes(),f.name
        for abi in ['arm64-v8a','armeabi-v7a','x86','x86_64']:
            assert 'lib/'+abi+'/libmlkit_google_ocr_pipeline.so' in a.namelist()
    print('APK payload OK. SHA-256',digest(apk))
