"""Export an inspectable, offline SQLite mirror of all lookup sources in this APK.

Run after check_release.py. This file is not an importable update or a safety database.
"""
from pathlib import Path
import calendar, hashlib, json, re, sqlite3

root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
read=lambda name: json.loads((assets/name).read_bytes())
catalog=read('catalog.json')
ledger=assets/'archive/ledger.sqlite'
def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()
assert digest(ledger)==catalog['database']
for name in ['portal','bulletins']:
    assert digest(assets/(name+'.json'))==catalog[name]['sha256']
folder=root/'build/exports'
folder.mkdir(parents=True,exist_ok=True)
path=folder/'BatchSakshi-index-v1.2.sqlite'
tmp=path.with_suffix('.tmp')
if tmp.exists():tmp.unlink()
db=sqlite3.connect(tmp)
db.executescript("""
PRAGMA foreign_keys=ON;
CREATE TABLE sources(id TEXT PRIMARY KEY, reporting_month TEXT, category TEXT, url TEXT, original_sha256 TEXT) STRICT;
CREATE TABLE records(source TEXT REFERENCES sources(id), ordinal INTEGER, page INTEGER, raw_batch ANY CHECK(typeof(raw_batch)='text'),
  product TEXT, maker TEXT, expiry TEXT, expiry_month TEXT, finding TEXT, confirmable INTEGER, repeated_row INTEGER,
  details_json TEXT, PRIMARY KEY(source,ordinal)) STRICT;
CREATE TABLE links(source TEXT, ordinal INTEGER, batch ANY CHECK(typeof(batch)='text'),
  search_key ANY CHECK(typeof(search_key)='text'), related_source TEXT, related_row INTEGER,
  PRIMARY KEY(source,ordinal,batch), FOREIGN KEY(source,ordinal) REFERENCES records(source,ordinal),
  FOREIGN KEY(related_source,related_row) REFERENCES records(source,ordinal)) STRICT;
CREATE INDEX printed ON links(batch);
CREATE INDEX normalized ON links(search_key);
CREATE VIEW alerts AS SELECT batch,search_key,product,maker,expiry,expiry_month,reporting_month,category,finding,
  confirmable,raw_batch,r.source,r.ordinal,page,url,related_source,related_row
  FROM links l JOIN records r USING(source,ordinal) JOIN sources s ON s.id=l.source;
""")
def source(id,period,kind,d):
    db.execute('INSERT INTO sources VALUES(?,?,?,?,?)',(id,period,kind,d['url'],d['sha256']))
def record(*args):
    db.execute('INSERT INTO records VALUES(?,?,?,?,?,?,?,?,?,?,?,?)',args)
def link(id,ordinal,code,ref=(None,None)):
    assert isinstance(code,str)
    key=re.sub('[^A-Z0-9]','',code.upper())
    db.execute('INSERT INTO links VALUES(?,?,?,?,?,?)',(id,ordinal,code,key,*ref))
def month(text):
    m=re.fullmatch(r'(\w{3})-(\d{2}|\d{4})',text)
    if not m or m[1].title() not in list(calendar.month_abbr):return ''
    year=('20'+m[2]) if len(m[2])==2 else m[2]
    return '%s-%02d'%(year,list(calendar.month_abbr).index(m[1].title()))

with sqlite3.connect(ledger.resolve().as_uri()+'?mode=ro',uri=True) as original:
    for doc in catalog['sources']:
        id=doc['id']
        source(id,id[:3].title()+'-2025',id.split('_')[1],doc)
    for row in original.execute('SELECT source,serial,page,raw_batch,product,maker,expiry,month,reason,can_confirm FROM rows'):
        record(*row,None,None)
    for id,n,code in original.execute('SELECT source,serial,printed_id FROM ids'):
        link(id,n,code)
refs={}
for doc in read('bulletins.json'):
    id=doc['id']
    source(id,doc['month'],doc['kind'],doc)
    for r in doc['rows']:
        serial=r['row']
        record(id,serial,r['page'],r.get('raw',r['code']),r.get('product'),r.get('maker'),r.get('expiry'),
               month(r.get('expiry','')),r.get('result'),0,None,json.dumps(r,ensure_ascii=False))
        if doc['standalone']:link(id,serial,r['code'])
        else: refs[doc['month'],r['code']]=(id,serial)
for t in read('portal.json'):
    id='portal_'+t['kind']+'_'+t['month']
    source(id,t['month'],t['kind'],t)
    for r in t['rows']:
        ref=any((t['month'],code) in refs for code in r['codes'])
        ok=r['confirm'] and not ref and not r.get('repeatOf') and bool(month(r['expiry']))
        record(id,r['row'],None,r['raw'],r['product'],r['maker'],r['expiry'],month(r['expiry']),r['result'],
               int(ok),r.get('repeatOf'),json.dumps(r,ensure_ascii=False))
        if 'repeatOf' in r:continue
        for code in r['codes']:
            link(id,r['row'],code,refs.get((t['month'],code),(None,None)))
db.commit()
assert db.execute('PRAGMA integrity_check').fetchone()[0]=='ok'
assert not db.execute('PRAGMA foreign_key_check').fetchall()
assert db.execute('SELECT count(*),count(distinct batch),sum(batch LIKE "0%") FROM alerts').fetchone()==(7600,7281,118)
assert db.execute("SELECT count(*) FROM alerts WHERE batch='05240198'").fetchone()==(1,)
assert db.execute("SELECT count(*) FROM alerts WHERE batch='5240198'").fetchone()==(0,)
assert db.execute("SELECT count(DISTINCT product) FROM alerts WHERE batch='TST2301'").fetchone()==(5,)
assert db.execute("SELECT count(*) FROM alerts WHERE related_source IS NOT NULL AND confirmable<>0").fetchone()==(0,)
db.close()
tmp.replace(path)
print(path.name,digest(path))
