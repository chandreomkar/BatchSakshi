"""Desktop unit cases, including a disposable file integrity simulation. No Android, network, signing or trusted publisher."""
from matching import *
import tempfile,hashlib,os
def simulate_files():
    with tempfile.TemporaryDirectory() as d:
        f=Path(d)/'ledger';st=Path(d)/'staged'
        f.write_bytes(b'known-good')
        def install(data,expected):
            st.write_bytes(data)
            if hashlib.sha256(st.read_bytes()).hexdigest()!=expected:return False
            os.replace(st,f);return True
        expected=hashlib.sha256(b'next').hexdigest()
        assert not install(b'broken',expected) and f.read_bytes()==b'known-good'
        assert install(b'next',expected) and f.read_bytes()==b'next'
        return dict(wrong_digest_rejected=True,previous_bytes_retained=True,valid_replacement=True,limit='Desktop fixture with known expected digest. No signature, downgrade prevention or crash test.')
def run():
    ix=index(read('dev_parsed.csv'),'')
    threshold=json.loads((root/'thresholds.json').read_text())['candidate']
    b,c='IEW-1487B','IEW-1487C';missing='ZZZ90493'
    ctx=context(ix[canon(b)][0][1])
    results=[]
    def verify(name,frames,expect,identity=ctx,complete=True,n=None,**kw):
        t=dict(frames=frames,context=identity,complete=complete)
        label,rows=decide(t,score_one(ix,t),'candidate',threshold,**kw)
        assert label==expect,(name,label,expect)
        if n is not None:assert len(rows)==n,(name,rows)
        results.append(dict(synthetic_case=name,frames=frames,identity=identity,complete=complete,conditions=kw,expected=expect,actual=label,rows=rows))
    verify('exact',[b],'MATCH',n=1)
    verify('two listed alternatives',[b,c],'NEAR MATCH',n=1)
    verify('one plausible warning',[b,'IEW-1487X'],'NEAR MATCH')
    verify('collision',['TST2301'],'NEAR MATCH',identity=['','',''],n=5)
    verify('leading digit vs letter',['1EW-1487B'],'NEAR MATCH')
    verify('8 for B',['IEW-14878'],'NEAR MATCH')
    verify('O for zero',['1-3O98'],'NEAR MATCH',identity=['','',''])
    verify('separator',['IEW 1487B'],'NEAR MATCH')
    verify('partial',['IEW-14'],'UNVERIFIED',complete=False)
    verify('unreadable',[],'UNVERIFIED',complete=False)
    verify('missing manufacturer',[b],'NEAR MATCH',identity=[ctx[0],'',ctx[2]])
    verify('missing expiry',[b],'NEAR MATCH',identity=ctx[:2]+[''])
    verify('conflicting product',[b],'NEAR MATCH',identity=['OTHER',*ctx[1:]])
    verify('complete no entry',[missing],'NOT LISTED',days=7)
    verify('inconsistent absent readings',[missing,'ZZZ47692'],'UNVERIFIED')
    verify('overdue no entry',[missing],'UNVERIFIED',days=8)
    verify('overdue alert retained',[b],'MATCH',days=8)
    verify('coverage incomplete',[missing],'UNVERIFIED',coverage=False)
    verify('failed update no entry',[missing],'UNVERIFIED',failed=True)
    verify('failed update keeps warning',[b,c],'NEAR MATCH',failed=True)
    write('safety_cases.csv',results);dump('file_fixture.json',simulate_files());print(len(results),'decision cases passed and file replacement checks passed')
if __name__=='__main__':run()
