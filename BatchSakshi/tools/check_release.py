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
print('Checked 9 PDFs, 481 source records and highlight positions, 480 code links, dates, zeros and shared identity.')
if len(sys.argv)>1:
    apk=Path(sys.argv[1])
    with zipfile.ZipFile(apk) as a:
        assert a.testzip() is None
        for f in assets.rglob('*'):
            if f.is_file():assert a.read('assets/'+f.relative_to(assets).as_posix())==f.read_bytes(),f.name
        for abi in ['arm64-v8a','armeabi-v7a','x86','x86_64']:
            assert 'lib/'+abi+'/libmlkit_google_ocr_pipeline.so' in a.namelist()
    print('APK payload OK. SHA-256',digest(apk))
