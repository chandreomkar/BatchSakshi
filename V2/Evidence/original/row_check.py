"""Run with Python 3.11 and pdfplumber. No internet, phone or other input needed.
Reference lines correspond to pages. Space separates serials, comma separates batches.
This is a development check on one known PDF layout, without optical recognition.
"""
from pathlib import Path
import collections, json, re, hashlib
import pdfplumber
root=Path(__file__).resolve().parent
pdf=root/'sample6.pdf'
def reference():
    data=set()
    serial=0
    for page,line in enumerate((root/'june_reference.txt').read_text(encoding='utf-8-sig').splitlines(),1):
        for item in line.split():
            serial+=1
            for code in item.split(','):
                data.add((code,page,serial))
    return serial,data
def parse():
    first,all_codes=set(),set()
    rows=[]
    with pdfplumber.open(pdf) as doc:
        for pg in doc.pages:
            for table in pg.extract_tables():
                for row in table:
                    cells=[x.strip() for x in row if x is not None]
                    if len(cells)<6 or not re.fullmatch(r'\d+[.]?',cells[0]):continue
                    serial=int(cells[0].rstrip('.'))
                    rows.append(serial)
                    cell=re.sub(r'\s+','',cells[2])
                    raw=re.sub(r'^B[.]no:', '',cell,flags=re.I)
                    codes=raw.split(',')
                    if not all(re.fullmatch(r'[A-Z0-9]+(?:[-/][A-Z0-9]+)*',c) for c in codes):
                        raise ValueError(f'Review needed at page {pg.page_number}, serial {serial}')
                    for i,code in enumerate(codes):
                        key=code,pg.page_number,serial
                        all_codes.add(key)
                        if i==0:first.add(key)
    return rows,first,all_codes

def lookup_index(entries):
    index=collections.defaultdict(set)
    for code,page,row in entries:
        index[code].add((page,row))
    return index

def check(entries,truth):
    index=lookup_index(entries)
    recovered={(c,p,n) for c,p,n in truth if (p,n) in index.get(c,set())}
    return {'found':len(recovered),'missing':sorted(truth-recovered),'extra':sorted(entries-truth),
            'passed':recovered==truth and entries==truth}

def decide(index,readings,context_ok=True,complete=True,current=True):
    """Simplified rule test. All external fields/flags are supplied as fixtures."""
    codes=set(readings)
    hits=[index.get(c,set()) for c in codes]
    union=set().union(*hits)
    if union:
        if len(codes)==len(union)==1 and context_ok and complete:
            return 'MATCH','one confirmed code',sorted(union)
        if len(union)==1 and all(hits) and len(codes)>1 and context_ok:
            return 'NEAR MATCH','same source row',sorted(union)
        return 'NEAR MATCH','review evidence',sorted(union)
    if not complete or not context_ok or len(codes)!=1:
        return 'RESCAN','insufficient evidence',[]
    if not current:
        return 'UPDATE','negative result blocked',[]
    return 'NOT LISTED','dated snapshot only',[]

def run():
    count,truth=reference()
    rows,first,all_codes=parse()
    base=check(first,truth)
    split=check(all_codes,truth)
    print('Source rows',count,'Parsed rows',len(rows),'Expected links',len(truth))
    print('First only',base,'\nSplit',split)
    assert sorted(rows)==list(range(1,count+1)) and split['passed']
    assert not check(all_codes-{('IEW-1487B',3,26)},truth)['passed']
    ix=lookup_index(all_codes)
    B,C,X='IEW-1487B','IEW-1487C','IEW-1487X'
    tests=[
        ([B],{},'MATCH'),([B,C],{},'NEAR MATCH'),([B,X],{},'NEAR MATCH'),
        ([B],{'context_ok':False},'NEAR MATCH'),([],{},'RESCAN'),
        ([X],{'complete':False},'RESCAN'),([X],{'current':False},'UPDATE'),
        ([B],{'current':False},'MATCH'),([X],{},'NOT LISTED')]
    results=[]
    for reads,flags,expected in tests:
        output=decide(ix,reads,**flags)
        assert output[0]==expected
        results.append({'codes':reads,'fixture_flags':flags,'output':output})
    assert decide(ix,[B,C])[1:]==('same source row',[(3,26)])
    assert decide(ix,[B,X])[1]=='review evidence'
    ix[B].add((999,999))
    assert decide(ix,[B])[0]=='NEAR MATCH'
    # Second fixture: a deliberate collision from the May state bulletin.
    may=root/'sample11.pdf'
    collision=set()
    products=set()
    with pdfplumber.open(may) as d:
        for pg in d.pages[14:16]:
            for table in pg.extract_tables():
                for row in table:
                    vals=[x.strip() for x in row if x is not None]
                    if len(vals)>=6 and vals[2]=='TST2301':
                        collision.add((vals[2],pg.page_number,int(vals[0].rstrip('.'))))
                        products.add(vals[1])
    assert collision=={('TST2301',15 if i==101 else 16,i) for i in range(101,106)}
    assert len(products)==5
    idx=lookup_index(collision)
    decision=decide(idx,['TST2301'])
    assert decision[0]=='NEAR MATCH' and len(decision[-1])==5
    # A one-record-per-code dictionary overwrites four references in this fixture.
    last_only={c:(pg,r) for c,pg,r in sorted(collision)}
    assert len(last_only)==1
    omissions=sum(not check(all_codes-{k},truth)['passed'] for k in all_codes)
    assert omissions==len(truth)
    print('May state, serials 101-105',decision,'| deliberate single omissions detected',omissions)
    result={'may_state_pdf_sha256':hashlib.sha256(may.read_bytes()).hexdigest(),
            'may_selected_links':sorted(collision),'may_overwrite_baseline':len(last_only),
            'may_decision':decision,'single_omissions_detected':omissions,
            'pdf_sha256':hashlib.sha256(pdf.read_bytes()).hexdigest(),'pdfplumber':pdfplumber.__version__,
            'expected_links':len(truth),'serials':count,'first_batch_only':base,'split_on_comma':split,
            'dropped_code_detected':True,'simulated_duplicate_routes_to_review':True,'simulated_decisions':results}
    (root/'june_results.json').write_text(json.dumps(result,indent=2)+'\n',encoding='utf8')
    print('PASS. Simulated decisions only. No OCR or validation of coverage beyond this source.')
if __name__=='__main__':run()
