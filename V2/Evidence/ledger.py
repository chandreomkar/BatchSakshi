"""Post-review normalization rerun. Frozen scoring in first_run/. Use Python 3.11 and requirements.txt."""
import csv, json, re, hashlib, unicodedata, datetime, collections, sys
from pathlib import Path
import pdfplumber,pymupdf
root=Path(__file__).resolve().parent
catalog=json.loads((root/'source_index.json').read_text(encoding='utf8'))
F=['product','batch','expiry','maker']
def write(name,rows):
    rows=list(rows)
    if not rows:return
    with (root/name).open('w',newline='',encoding='utf-8-sig') as stream:
        w=csv.DictWriter(stream,fieldnames=rows[0].keys(),quoting=csv.QUOTE_ALL)
        w.writeheader()
        for row in rows:
            for label in ('batch','batch_norm','code','batch_normalized','batch_candidate','batch_raw'):
                if label in row and not isinstance(row[label],str):raise TypeError('Batch identifiers must be text.')
            w.writerow(row)
def dump(name,thing):
    (root/name).write_text(json.dumps(thing,indent=2,ensure_ascii=False)+'\n',encoding='utf8')
def clean(t):
    t=unicodedata.normalize('NFKC',t or '').upper()
    t=re.sub('[‐‑‒–—−]','-',t)
    t=re.sub(r'\s+','',t)
    if t.strip('.-') in {'','NIL','NOTMENTIONED','NOTAVAILABLE','NM','NA','N/A','NOTKNOWN','UNKNOWN','UNDERINVESTIGATION','NOTAPPLICABLE','NOTGIVEN','UNAVAILABLE','NOTSPECIFIED','ILLEGIBLE'}:return ''
    return t
def batch_text(t):
    if type(t) is not str:raise TypeError('The batch identifier must come from a string.')
    return t
def date(t):
    s=clean(t)
    if not s:return ''
    if not re.fullmatch(r'[A-Z]{3,9}[-./]*[0-9]{2,4}[.]?|[0-9]{1,2}[./-][0-9]{2,4}[.]?|[0-9]{4}-[0-9]{2}',s):
        return s
    val=s.rstrip('.').replace('--','-')
    for form in ['%b/%Y','%b/%y','%B/%Y','%m/%Y','%m-%Y','%m/%y','%m-%y','%b-%y','%b-%Y','%b%Y','%B%Y','%Y-%m','%b%y','%m.%Y']:
        try:return datetime.datetime.strptime(val,form).strftime('%Y-%m')
        except ValueError:pass
    return s
def expiry_type(t):
    normalized=date(t)
    if not normalized:return 'missing'
    if re.fullmatch(r'\d{4}-\d{2}',normalized):return 'month'
    if any(a in normalized for a in ('MONTH','YRS','FROM','YEARS')):return 'relative'
    if normalized=='NOEXPIRY':return 'no expiry stated'
    return 'other printed value'
def tokens(raw,method):
    batch_text(raw)
    s=clean(re.sub(r'\band\b',',',raw or '',flags=re.I))
    s=re.sub(r'^(?:B[.]?NO|BATCH(?:NO)?)[.:#]+','',s).strip(',;')
    if not s:return []
    if method=='ref':
        parts=s.replace(';',',').replace('&',',').split(',')
        return [clean(x) for x in parts if clean(x)]
    if method=='regex':
        return [c for c in re.findall(r'[A-Z0-9]+(?:[-./+_][A-Z0-9]+)*',s) if clean(c)]
    out=[k for k in re.split(r'[,;&]+',s) if clean(k)]
    return [c for c in out if re.fullmatch(r'[A-Z0-9]+(?:[./+_-][A-Z0-9]+)*',c)]
def extract(stem,reference):
    source=catalog[stem];fn=root/source['file']
    assert hashlib.sha256(fn.read_bytes()).hexdigest()==source['sha256']
    rec=[];pending=None
    with (pymupdf.open(fn) if reference else pdfplumber.open(fn)) as doc:
        for page_no,page in enumerate(doc if reference else doc.pages,1):
            tables=[t.extract() for t in page.find_tables(strategy='lines').tables] if reference else page.extract_tables()
            for t in tables:
                for raw in t:
                    v=[(s or '').strip() for s in raw if s is not None]
                    if len(v)<6:continue
                    serial=v[0].strip().strip('. )')
                    cols=[v[i] for i in [1,2,4,5]]
                    if re.fullmatch(r'[0-9]{1,4}',serial):
                        pending=dict(source=stem,page=page_no,serial=int(serial),posted=source['posted'],url=source['url']+'#page='+str(page_no),raw_rows=[raw],**dict(zip(F,cols)));rec.append(pending)
                    elif pending and not serial and any(cols) and 'BATCH' not in clean(v[2]):
                        pending['raw_rows'].append(raw)
                        for f,c in zip(F,cols):
                            if c:pending[f]=(pending[f]+'\n'+c).strip()
        for row in rec:
            row['raw_rows']=json.dumps(row['raw_rows'],ensure_ascii=False)
            for f in F: row[f+'_norm']=date(row[f]) if f=='expiry' else clean(row[f]) if f!='batch' else '|'.join(sorted(set(tokens(row[f],'ref' if reference else 'split'))))
            row['expiry_type']=expiry_type(row['expiry'])
            row['expiry_month']=row['expiry_norm'] if row['expiry_type']=='month' else ''
            row['batch_sha256']=hashlib.sha256(batch_text(row['batch']).encode('utf8')).hexdigest()
            row['batch_ids']=json.dumps(tokens(row['batch'],'ref' if reference else 'split'))
    return rec
def key(r):return (r['source'],int(r['page']),int(r['serial']))
def evaluate(mode):
    ids=[s for s in catalog if s.startswith('feb')==(mode=='holdout')]
    ref=[];candidate=[];runs={}
    for s in ids:
        a=extract(s,True);b=extract(s,False)
        ref+=a;candidate+=b
        nums=[t['serial'] for t in a]; m=max(nums,default=0)
        runs[s]=dict(reference_rows=len(a),parsed_rows=len(b),first=min(nums,default=0),last=m,serial_gaps=sorted(set(range(1,m+1))-set(nums)),repeated=len(nums)-len(set(nums)))
    write(mode+'_reference.csv',ref);write(mode+'_parsed.csv',candidate)
    A={key(r):r for r in ref};B={key(r):r for r in candidate}
    diffs=[];agg=collections.Counter();links=[];scores={}
    for k,a in A.items():
        for field in F:
            u=a[field+'_norm'];v=B.get(k,{}).get(field+'_norm','')
            if u and u==v:agg[field]+=1
            else:diffs.append(dict(source=k[0],page=k[1],serial=k[2],field=field,reference=a[field],extracted=B.get(k,{}).get(field,''),issue='record absent' if k not in B else 'empty or unknown' if not u or not v else 'disagreement',url=a['url']))
    for group in [*ids,'all']:
        regs={};dct={}
        for m in ['ref','first','regex','split']:
            entries=set()
            for k,r in (A if m=='ref' else B).items():
                if group!='all' and k[0]!=group:continue
                for code in tokens(r['batch'],'regex' if m=='first' else m)[:1 if m=='first' else None]:entries.add((code,*k))
            dct[m]=entries
            if m=='ref':regs['expected']=len(entries)
            else:regs[m]=dict(found=len(entries & dct['ref']),extra=len(entries-dct['ref']),missed=len(dct['ref']-entries))
        if group=='all':
            for k in sorted(set.union(*dct.values())):
                links.append(dict(code=k[0],source=k[1],page=k[2],serial=k[3],**{m:int(k in t) for m,t in dct.items()}))
        scores[group]=regs
    write(mode+'_links.csv',links);write(mode+'_errors.csv',diffs)
    summary=dict(sources=runs,records=len(A),parsed=len(B),missing_records=len(A.keys()-B.keys()),extra_records=len(B.keys()-A.keys()),fields=len(A)*len(F),correct=sum(agg.values()),wrong_or_missing=len(diffs),by_field=dict(agg),index=scores)
    dump(mode+'_summary.json',summary)
    print(mode,runs,len(A),len(B),agg,len(diffs),scores['all'])
if __name__=='__main__':
    for mode in sys.argv[1:] or ['dev','holdout']:evaluate(mode)
