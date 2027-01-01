"""Rebuild the row references for nine additional, pinned CDSCO PDFs."""
import hashlib, json, re
from pathlib import Path
import pymupdf as pdf

root=Path(__file__).resolve().parents[1]
assets=root/'app/src/main/assets'
def build():
    docs=json.loads((root/'tools/bulletins.json').read_bytes())
    for doc in docs:
        file=assets/'bulletins'/(doc['id']+'.pdf')
        assert hashlib.sha256(file.read_bytes()).hexdigest()==doc['sha256']
        locations=[]
        with pdf.open(file) as pages:
            doc['pages']=len(pages)
            for page in pages:
                for table in page.find_tables(strategy='lines').tables:
                    for pos, cells in zip(table.rows, table.extract()):
                        if len(cells)<6 or not cells[2]: continue
                        serial=re.sub(r'[()\s.]','',cells[0] or '')
                        if not serial.isdecimal(): continue
                        code=re.sub(r'\s+','',cells[2])
                        # On the rendered Aug sheet the adjacent product text bleeds into column 3.
                        if doc['id']=='aug2024_spurious' and serial=='4' and code=='t18230080':
                            code='18230080'
                        assert code==doc['expected'][serial], (doc['id'],serial,code)
                        record=dict(row=int(serial),code=code,page=page.number+1,
                                    top=pos.bbox[1]/page.rect.height,bottom=pos.bbox[3]/page.rect.height)
                        if doc['standalone']:
                            assert len(cells)==10
                            for k,i in [('raw',2),('product',1),('expiry',4),('maker',5),('result',6)]:
                                record[k]=' '.join(cells[i].split())
                            assert record['maker']=='Under Investigation'
                        locations.append(record)
        assert len(locations)==len(doc.pop('expected'))
        doc['rows']=locations
    return docs

if __name__=='__main__':
    data=build()
    (assets/'bulletins.json').write_text(json.dumps(data,indent=2),encoding='utf8',newline='\n')
    print(len(data),'additional PDF files,',sum(len(s['rows']) for s in data),'row references')
