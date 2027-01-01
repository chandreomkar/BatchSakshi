"""Rebuild the offline release from the NovYX V2 evidence. No network required.
Usage: python tools/prepare.py [path/to/V2]. Requires PyMuPDF 1.26.6.
"""
from pathlib import Path
import sys, json, hashlib, shutil, sqlite3, re, csv, zipfile
import pymupdf as pdf

here=Path(__file__).resolve().parents[1]
v2=Path(sys.argv[1]) if len(sys.argv)>1 else here/'evaluation'
src=v2/'Evidence'
dst=here/'app/src/main/assets'
files=dst/'archive'
demo=dst/'training'
for p in (files,demo,here/'evaluation'):p.mkdir(parents=True,exist_ok=True)
sha=lambda path:hashlib.sha256(path.read_bytes()).hexdigest()
sources=json.loads((src/'source_index.json').read_text('utf8'))
lookup={}
for label in ['dev','holdout']:
    with (src/(label+'_parsed.csv')).open(encoding='utf-8-sig',newline='') as fh:
        for r in csv.DictReader(fh):lookup[(r['source'],int(r['serial']))]=r
db=sqlite3.connect((src/'BatchSakshi.sqlite').resolve().as_uri()+'?mode=ro',uri=True)
assert db.execute('pragma integrity_check').fetchone()==('ok',)
# Use a portable read-only schema for devices with SQLite versions before 3.37.
ledger=files/'ledger.sqlite'
tmp=here/'build/stage.sqlite'
tmp.parent.mkdir(exist_ok=True)
if tmp.exists():tmp.unlink()
out=sqlite3.connect(tmp)
out.executescript("""
CREATE TABLE rows(source TEXT,serial INTEGER,page INTEGER,product TEXT,maker TEXT,expiry TEXT,month TEXT,raw_batch TEXT,reason TEXT,url TEXT,top REAL,bottom REAL,can_confirm INTEGER, PRIMARY KEY(source,serial));
CREATE TABLE ids(source TEXT,serial INTEGER,printed_id TEXT,search_key TEXT, PRIMARY KEY(source,serial,printed_id));
CREATE INDEX idx ON ids(search_key);
CREATE INDEX spelling ON ids(printed_id);
PRAGMA user_version=1;
""")
matched=0
info=[]
for name,meta in sources.items():
    file=src/meta['file']
    assert sha(file)==meta['sha256']
    shutil.copyfile(file,files/(name+'.pdf'))
    with pdf.open(file) as doc:
        coords={}
        for pg in doc:
            tabs=pg.find_tables(strategy='lines').tables
            for table in tabs:
                for row,cells in zip(table.rows,table.extract()):
                    num=(cells[0] or '').strip('. )\n')
                    if not num.isdecimal() or len(cells)<6:continue
                    coords[pg.number+1,int(num)]=(row.bbox[1]/pg.rect.height,row.bbox[3]/pg.rect.height)
        count=0
        for s,page,n,raw,product,expiry,kind,month,maker,url in db.execute('select * from records where source=? order by serial',(name,)):
            row=lookup[s,n]
            assert int(row['page'])==page and raw==row['batch'] and isinstance(raw,str)
            assert hashlib.sha256(raw.encode()).hexdigest()==row['batch_sha256']
            top,bottom=coords.get((page,n),(0,0))
            if bottom: matched+=1
            cols=json.loads(row['raw_rows'])[0]
            reason=cols[6] or '' if len(cols)>6 else ''
            clean=lambda s:re.sub(r'\s+',' ',s).strip()
            complete=bool(month and row['maker_norm'] and row['product_norm'] and row['expiry_type']=='month')
            out.execute('insert into rows values(?,?,?,?,?,?,?,?,?,?,?,?,?)',(s,n,page,clean(product),clean(maker),clean(expiry),month or '',raw,clean(reason),url,top,bottom,int(complete)))
            count+=1
        info.append(dict(id=name,pages=len(doc),count=count,**{k:meta[k] for k in ['posted','title','url','sha256']}))
codes=list(db.execute('select * from codes order by source,serial,printed_id'))
assert len(codes)==480 and len(lookup)==481
for s,n,code,key in codes:
    assert isinstance(code,str) and isinstance(key,str) and code in json.loads(lookup[s,n]['batch_ids'])
    out.execute('insert into ids values(?,?,?,?)',(s,n,code,key))
assert out.execute("select count(*) from ids where printed_id='05240198'").fetchone()[0]==1
assert out.execute("select count(*) from ids where printed_id='5240198'").fetchone()[0]==0
out.commit()
out.close()
db.close()
tmp.replace(ledger)
(dst/'catalog.json').write_text(json.dumps({'version':1,'database':sha(ledger),'sources':info},indent=2),encoding='utf8')
with pdf.open(v2/'Benchmark'/'Practice labels.pdf') as doc:
    p=doc[0]
    for i in range(10):
        x,y=33+i%2*266.45,84+i//2*141.75
        rect=pdf.Rect(x,y,x+265.5,y+140.8)
        p.get_pixmap(matrix=pdf.Matrix(3.5,3.5),clip=rect).save(demo/f'A{i+1:02}.png')
from portal import pin
pin()
print('Verified',len(lookup),'records,',len(codes),'links,',matched,'table highlights,',len(info),'PDFs')
print('SQLite SHA-256',sha(ledger))
