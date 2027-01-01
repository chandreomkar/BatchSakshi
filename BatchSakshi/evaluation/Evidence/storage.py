"""Lossless SQLite, machine CSV and text-guarded CSV. No inference of identifier types."""
from matching import *
import sqlite3,io,html,os
def strict_read(s):
    rows=list(csv.DictReader(io.StringIO(s)))
    return validate_codes(rows,'split')
def pack(s):
    return 'id:'+batch_text(s)
def unpack(s):
    if not s.startswith('id:'):raise ValueError('Text guard missing')
    return batch_text(s[3:])
def safe_copy(rows,name,guard):
    encoded=[{k:pack(v) if k in guard else v for k,v in row.items()} for row in rows]
    write(name,encoded)
    loaded=[{k:unpack(v) if k in guard else v for k,v in row.items()} for row in read(name)]
    assert loaded==rows
def run():
    rows=[];ref=[]
    for kind in ('dev','holdout'):
        rows+=strict_read((root/(kind+'_parsed.csv')).read_text(encoding='utf-8-sig'))
        ref+=read(kind+'_reference.csv')
    ix=index(rows,'');keyed={(r['source'],int(r['serial'])):r for r in rows}
    assert len(keyed)==len(rows)==481
    tmp=root/'validated-next.sqlite'
    if tmp.exists():raise FileExistsError('Remove the stale temporary database after review.')
    db=sqlite3.connect(tmp);db.execute('PRAGMA foreign_keys=ON')
    db.executescript("""
    CREATE TABLE records(source TEXT, page INTEGER, serial INTEGER, raw_batch ANY NOT NULL CHECK(typeof(raw_batch)='text'), product TEXT, raw_expiry TEXT, expiry_kind TEXT, expiry_month TEXT, maker TEXT, url TEXT, PRIMARY KEY (source,serial)) STRICT;
    CREATE TABLE codes(source TEXT, serial INTEGER, printed_id ANY NOT NULL CHECK(typeof(printed_id)='text'), search_key ANY NOT NULL CHECK(typeof(search_key)='text'), PRIMARY KEY(source,serial,printed_id), FOREIGN KEY(source,serial) REFERENCES records(source,serial)) STRICT;
    CREATE INDEX normalized ON codes(search_key);
    CREATE INDEX raw_id ON codes(printed_id);
    """)
    for r in rows:
        s=r['source'];n=int(r['serial'])
        db.execute('insert into records values(?,?,?,?,?,?,?,?,?,?)',(s,int(r['page']),n,batch_text(r['batch']),r['product'],r['expiry'],r['expiry_type'],r['expiry_month'] or None,r['maker'],r['url']))
        for code in json.loads(r['batch_ids']):
            db.execute('insert into codes values(?,?,?,?)',(s,n,batch_text(code),canon(code)))
    db.commit()
    def lookup(code):
        return db.execute("select source,serial from codes where printed_id=?",(batch_text(code),)).fetchall()
    tel='05240198';wrong='5240198'
    assert lookup(tel)==[('feb_spurious',1)] and not lookup(wrong)
    assert db.execute('select raw_batch,expiry_month from records where source=?',('feb_spurious',)).fetchone()==(tel,'2027-01')
    matched=[r for r in ref+rows if r['source']=='feb_spurious'];assert len(matched)==2
    assert all(r['batch']==r['batch_norm']==tel for r in matched)
    assert db.execute("select count(*) from codes where typeof(printed_id)!='text' or typeof(search_key)!='text'").fetchone()==(0,)
    bad=0
    for f in (lambda:lookup(5240198),lambda:canon(5240198),lambda:tokens(5240198,'split'),lambda:db.execute("insert into codes values('feb_spurious',1,5240198,'5240198')"),lambda:strict_read((root/'holdout_parsed.csv').read_text(encoding='utf-8-sig').replace('"05240198"','"5240198"'))):
        try:f()
        except (TypeError,ValueError,sqlite3.IntegrityError):bad+=1
    assert bad==5
    db.rollback()
    for code,month in [('LGN05/186/08','2026-04'),('AT24034149','2026-02'),('DFP-2403','2025-12')]:
        assert db.execute('select expiry_month from records join codes using(source,serial) where printed_id=?',(code,)).fetchall()==[(month,)]
    assert all(keyed['feb_state',i]['expiry_type']=='missing' and not keyed['feb_state',i]['expiry_month'] for i in range(37,41))
    rel=keyed['feb_state',35]
    assert rel['expiry_type']=='relative' and '36 months' in rel['expiry'] and rel['expiry_month']==''
    assert all(not r['expiry_month'] or re.fullmatch(r'\d{4}-\d{2}',r['expiry_month']) for r in rows)
    assert [lookup(x) for x in ('IEW1480C','IEW-1480B')]==[[('jun_central',25)]]*2
    assert not lookup('IEW-1480C')
    assert [lookup(x) for x in ('IEW-1487C','IEW-1487B')]==[[('jun_central',26)]]*2
    assert len(lookup('TST2301'))==5
    assert db.execute("select count(distinct product) from records join codes using(source,serial) where printed_id='TST2301'").fetchone()==(5,)
    assert canon(tel)!=canon(wrong)
    # Even if punctuation is removed during retrieval, distinct rows must survive. No auto-confirmation.
    r=keyed['jun_central',25];trial=[{**r,'batch_norm':'AB-0123','serial':'1'},{**r,'batch_norm':'AB0123','serial':'2'}]
    one=index(trial,'')
    q={'frames':['AB-0123'],'context':context(r),'complete':True}
    label,links=decide(q,score_one(one,q),'candidate',1)
    assert label=='NEAR MATCH' and len(links)==2
    # Exercise same-row ambiguity in both insertion orders and with either spelling.
    for spellings in ('AB-0123|AB0123','AB0123|AB-0123'):
        twin=index([{**r,'batch_norm':spellings}], '')
        assert len(twin['AB0123'])==2
        for spelling in spellings.split('|'):
            trial_case={**q,'frames':[spelling]}
            result,refs=decide(trial_case,score_one(twin,trial_case),'candidate',1)
            assert result=='NEAR MATCH' and len(refs)==1
    try:score_one(ix,{**q,'frames':[0]})
    except TypeError:pass
    else:raise AssertionError('Numeric zero was accepted as an OCR frame')
    for column,value in [('batch_norm',wrong),('batch_ids','[5240198]')]:
        try: validate_codes([{**matched[0],column:value}],'ref')
        except (ValueError,TypeError):pass
        else: raise AssertionError('Malformed machine CSV was accepted')
    fake={'frames':[wrong],'context':context(matched[0]),'complete':True}
    assert decide(fake,score_one(ix,fake),'candidate',1)[0]!='MATCH'
    extracted=[dict(zip(['source','serial','printed_id','search_key','raw_batch','expiry_month'],[str(v) if v is not None else '' for v in t])) for t in db.execute('select source,serial,printed_id,search_key,raw_batch,expiry_month from codes join records using(source,serial) order by source,serial,printed_id')]
    expected={(r['source'],r['serial'],b) for r in rows for b in json.loads(r['batch_ids'])}
    assert {(t['source'],t['serial'],t['printed_id']) for t in extracted}==expected and len(expected)==480
    assert db.execute('pragma integrity_check').fetchone()==('ok',)
    db.close();os.replace(tmp,root/'BatchSakshi.sqlite')
    safe_copy(extracted,'guarded_codes.csv',{'raw_batch','printed_id','search_key'})
    review=read('Team spot-check.csv')
    assert len(review)==26 and any(r['batch_raw']==tel and r['batch_normalized']==tel for r in review)
    safe_copy(review,'Team spot-check guarded.csv',{'batch_raw','batch_normalized','batch_candidate'})
    # Compare correction scope against the preserved first run.
    old={(r['source'],r['serial']):r for n in ('dev','holdout') for r in read('first_run/'+n+'_parsed.csv')}
    changes=[dict(source=r['source'],page=r['page'],serial=r['serial'],identifier=pack(r['batch_norm']),old_expiry=old[r['source'],r['serial']]['expiry_norm'],new_month=r['expiry_month']) for r in rows if r['expiry_norm']!=old[r['source'],r['serial']]['expiry_norm']]
    write('expiry_changes.csv',changes)
    assert all(r['batch_norm']==old[r['source'],r['serial']]['batch_norm'] for r in rows)
    result={'status':'PASS','source_records':len(rows),'code_links':len(expected),'number_of_numeric_or_corrupt_writes_blocked':bad,'telma':tel,'exact_hits_for_truncated_code':0,'may_shared_products':5,'expiry_corrections':len(changes),'feb_expiry_corrections':sum(r['source'].startswith('feb') for r in changes),'original_and_revised_batch_keys_equal':True,'spreadsheet_guard_verified':True,'relative_expiry_preserved':True,'blank_expiries_preserved':True,'separator_collision_retains_both':True,'single_row_spelling_permutations':4,'numeric_zero_frame_rejected':True,'tampered_machine_columns_rejected':2,'sqlite_version':sqlite3.sqlite_version}
    print(result);dump('regression_results.json',result)
if __name__=='__main__':run()
