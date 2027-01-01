"""Simulated text only. No photographs, OCR, camera or organizer data.
Thresholds are fit on June cases only. No patient records are used."""
from review import *
from rapidfuzz.distance import Levenshtein
import string,math
abc=string.ascii_uppercase+string.digits
subs=str.maketrans("O0I1B8","0O1I8B")
fold=str.maketrans("OIB","018")
def canon(text):return re.sub('[^A-Z0-9]','',clean(batch_text(text)))
def context(r):return [r.get(f+'_norm','') for f in ['product','maker','expiry']]
def index(rows,period):
    d=collections.defaultdict(list)
    for r in rows:
        if not r['source'].startswith(period):continue
        for batch in r['batch_norm'].split('|'):
            if canon(batch):d[canon(batch)].append((batch,r))
    return d
def replace(x,r,confusable=False):
    options=[i for i,c in enumerate(x) if c.translate(subs)!=c] if confusable else []
    i=r.choice(options) if options else r.randrange(len(x))
    x2=x[i].translate(subs) if options else r.choice(abc.replace(x[i],''))
    return x[:i]+x2+x[i+1:]
def make_cases(period,source,excluded,seed,avoid):
    r=random.Random(seed);cases=[];used=set(avoid)
    keys=[k for k in sorted(source) if len(k)>=5 and k not in excluded]
    # Same mechanisms and proportions in both partitions.
    for k in keys:
        batch,row=r.choice(source[k]);ctx=context(row)
        z=r.random()
        if z<.32:pair=[batch,batch];kind='clear'
        elif z<.48:pair=[k[:2]+' '+k[2:],batch];kind='format'
        elif z<.65:pair=[replace(k,r,True),batch];kind='two readings'
        elif z<.83:pair=[replace(k,r,True)]*2;kind='repeated confusion'
        elif z<.96:pair=[replace(k,r)]*2;kind='repeated substitution'
        else:pair=[k[:-1]]*2;kind='partial'
        if r.random()<.20:ctx[r.randrange(3)]=''
        cases.append(dict(kind=kind,truth=':'.join(map(str,key(row))),batch=batch,frames=pair,context=ctx,complete=kind!='partial'))
    for i in range(600):
        while True:
            k=r.choice(keys);b,source_row=r.choice(source[k])
            if i<200:x=''.join(r.choices(abc,k=len(k)));kind='unlisted random'
            elif i<400:x=k[:-3]+''.join(r.choices(abc,k=3));kind='unlisted prefix'
            else:x=replace(k,r);kind='unlisted lookalike'
            if x not in used and x not in source and x not in excluded:break
        used.add(x)
        ctx=context(source_row if r.random()<.15 else r.choice(source[r.choice(keys)])[1])
        if r.random()<.20:ctx[r.randrange(3)]=''
        # Keep all negative identifiers absent even after synthetic read noise.
        x2=replace(x,r,True) if r.random()<.18 else x
        if x2 in source or x2 in excluded:x2=x
        cases.append(dict(kind=kind,truth='',batch=x,frames=[x,x2],context=ctx,complete=True))
    return cases
def score_one(ix,case):
    raw=[batch_text(v) for v in case['frames']];keys={canon(z) for z in raw if canon(z)}
    scores=[]
    for k,records in ix.items():
        sim=max((Levenshtein.normalized_similarity(x,k) for x in keys),default=0)
        eq=k in keys
        alias=any(k.translate(fold)==x.translate(fold) for x in keys)
        for b,r in records:
            ctx=context(r);hits=sum(bool(a) and a==v for a,v in zip(ctx,case['context']))
            # Lexical equality always keeps the warning. Context restricts uncertain fuzzy candidates only.
            scores.append((eq,sim,alias,hits,':'.join(map(str,key(r))),b))
    return scores
def decide(case,scores,method,threshold,days=0,coverage=True,failed=False):
    rows={}
    for eq,sim,alias,hits,rid,b in scores:
        emit=eq if method=='exact' else (sim>=threshold if method=='fuzzy' else (eq or alias or (hits>=2 and sim>=threshold)))
        # Two spellings on a single source row can share a normalized retrieval key.
        # Keep the identity pair until the verdict, then return unique page/serial references.
        if emit:rows[(rid,b)]=(eq,hits,b)
    frames={clean(f) for f in case['frames'] if clean(batch_text(f))}
    if rows:
        eq,hits,b=next(iter(rows.values()))
        strong=(len(rows)==1 and eq and hits==3 and frames=={b} and case['complete'])
        return ('MATCH' if strong else 'NEAR MATCH'),sorted({rid for rid,_ in rows})
    if days>7 or not coverage or failed or not case['complete'] or len({canon(x) for x in frames})!=1:return 'UNVERIFIED',[]
    return 'NOT LISTED',[]
def wilson(fp,n):
    if n==0:return None
    z=1.959964;r=fp/n;a=1+z*z/n;h=z*math.sqrt(r*(1-r)/n+z*z/(4*n*n))
    return [round((r+z*z/(2*n)+i*h)/a,6) for i in (-1,1)]
def evaluate(pairs,method,threshold,save=None):
    c=collections.Counter();out=[]
    for case,sc in pairs:
        label,refs=decide(case,sc,method,threshold)
        if case['truth']:
            tag='TP' if case['truth'] in refs else 'FN'
            if refs and tag=='FN':c['wrong_source_only']+=1
            if label=='UNVERIFIED':c['listed_abstain']+=1
        else:tag='FP' if refs else 'negative_abstain' if label=='UNVERIFIED' else 'TN'
        c[tag]+=1;c[label]+=1
        if save:out.append(dict(**case,verdict=label,links='|'.join(refs),outcome=tag))
    if save:write(save,out)
    n=c['FP']+c['TN'];pos=c['TP']+c['FN']
    return dict(method=method,threshold=threshold,listed=pos,unlisted=len(pairs)-pos,**{k:c[k] for k in ['TP','FN','FP','TN','listed_abstain','negative_abstain','wrong_source_only','MATCH','NEAR MATCH','NOT LISTED','UNVERIFIED']},recall=c['TP']/pos,far=c['FP']/n,far_wilson=wilson(c['FP'],n))
def run():
    ref=read('dev_reference.csv');pred=read('dev_parsed.csv')
    A=index(ref,'jun');B=index(ref,'may')
    cal=make_cases('jun',A,set(B),1927,[])
    june=index(pred,'jun')
    cache=[(c,score_one(june,c)) for c in cal]
    grid=[];cut={}
    for m in ['exact','fuzzy','candidate']:
        scores=[evaluate(cache,m,i/100) for i in ([100] if m=='exact' else range(60,101))]
        grid+=scores
        acceptable=[s for s in scores if s['far']<=.01]
        cut[m]=max(acceptable,key=lambda x:(x['recall'],-x['FP'],x['threshold']))['threshold']
    write('june_calibration.csv',grid);dump('calibration_inputs.json',cal);dump('thresholds.json',cut)
    print('June only',cut,flush=True)
    test=make_cases('may',B,set(A),2027,[canon(c['batch']) for c in cal])
    assert not set(canon(c['batch']) for c in test)&set(canon(c['batch']) for c in cal)
    assert len({c['batch'] for c in test if not c['truth']})==600
    dump('may_test_inputs.json',test)
    may=index(pred,'may');cache=[(c,score_one(may,c)) for c in test]
    final=[evaluate(cache,m,t,'may_'+m+'.csv') for m,t in cut.items()]
    dump('matching_results.json',final);print(*final,sep='\n')
if __name__=='__main__':run()
