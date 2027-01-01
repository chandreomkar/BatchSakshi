from ledger import *
import random
def read(n):
    return list(csv.DictReader((root/n).open(encoding="utf-8-sig")))
if __name__=='__main__':
    refs=read('dev_reference.csv')+read('holdout_reference.csv')
    parse={key(r):r for r in read('dev_parsed.csv')+read('holdout_parsed.csv')}
    chosen=[]
    def pick(s,nums,label):
        for n in nums:
            r=next(t for t in refs if t['source']==s and int(t['serial'])==n)
            chosen.append((label,r))
    pick('jun_central',[25,26],'Two codes')
    pick('may_state',range(101,106),'Shared code and expiry')
    pick('feb_state',[37,38,39,40],'Missing expiry')
    pick('feb_spurious',[1],'Maker under investigation and initial zero')
    pick('jun_central',[6,14,17,46],'Letter order or wrapped code')
    pick('feb_state',[34,35,36],'Wrapped text or expiry phrase')
    rng=random.Random(271828)
    eligible=[r for r in refs if r['source'].startswith('feb') and r not in [t[1] for t in chosen] and all(r[f+'_norm'] for f in F)]
    chosen.extend(('Seeded ordinary record',r) for r in rng.sample(eligible,7))
    rows=[]
    for reason,r in chosen:
        p=parse.get(key(r),{})
        rows.append(dict(reason=reason,source=r['source'],file=catalog[r['source']]['file'],page=r['page'],serial=r['serial'],url=r['url'],**{k+'_raw':r[k] for k in F},**{k+'_normalized':r[k+'_norm'] for k in F},**{k+'_candidate':p.get(k+'_norm','') for k in F},status="Human spot-check pending",reviewer='',review_date='',product_ok='',codes_ok='',expiry_ok='',maker_ok='',page_ok='',corrections=''))
    assert len(rows)==26
    if not (root/'Team spot-check.csv').exists():write('Team spot-check.csv',rows)
    print('26 rows. Preserve the raw columns as text in the CSV reader.')
