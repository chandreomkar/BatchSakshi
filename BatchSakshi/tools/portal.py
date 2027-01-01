"""Build a fixed offline snapshot of public CDSCO tables. Run on the build host only."""
import calendar, hashlib, json, re, time, sys, unicodedata
from pathlib import Path
from urllib.request import urlopen
from urllib.parse import urlencode

root = Path(__file__).resolve().parents[1]
cache = root / 'build' / 'cdsco'
assets = root / 'app/src/main/assets'
base = 'https://cdscoonline.gov.in/CDSCO/'
cache.mkdir(exist_ok=True, parents=True)


def read(path, key):
    file = cache / (key + '.json')
    if not file.exists():
        for attempt in range(3):
            try:
                with urlopen(base + path, timeout=28) as response:
                    content = response.read()
                json.loads(content.decode('latin1'))
                file.write_bytes(content)
                time.sleep(.35)
                break
            except (OSError, ValueError):
                if attempt == 2:
                    raise
                time.sleep(3)
    data = file.read_bytes()
    return json.loads(data.decode('latin1')), hashlib.sha256(data).hexdigest()


def download():
    tables = []
    for kind in ('nsq', 'spurious'):
        for year in range(2019 if kind=='nsq' else 2025, 2027):
            available, _ = read(f'publicReportingMonths?year={year}&tab={kind}', f'{year}_{kind}')
            for m in available:
                month = list(calendar.month_abbr).index(m)
                # Retain original PDFs for the benchmark. Never count matching months twice.
                if year == 2025 and (month in (2, 5, 6) or (kind == 'spurious' and month < 7)):
                    continue
                if year == 2026 and month > 11:
                    continue
                period = f'{m}-{year}'
                url = ('filteredNsqDrugTable' if kind == 'nsq' else 'filteredSpuriousDrugTable')
                url += '?' + urlencode(dict(month=period, source='All', tab=kind))
                body, sha = read(url, period + '_' + kind)
                rows = body['aaData']
                assert len(rows) == body['iTotalRecords'] == body['iTotalDisplayRecords']
                assert all(r['dt_reporting_month_year'].upper() == period.upper() for r in rows)
                print(period, kind, len(rows), flush=True)
                tables.append(dict(month=period, kind=kind, url=base + url, sha256=sha, rows=rows))
    return tables


def batch_ids(raw):
    if not isinstance(raw, str):
        raise TypeError("Never coerce batch identifiers to numbers")
    value = re.sub(r'\s+', '', unicodedata.normalize('NFKC', raw).upper()).rstrip(',.')
    # Keep source annotations in raw, and never allow an annotation to become an ID.
    annotated = re.fullmatch(r'([A-Z0-9-]+)\(TWODIFFERENTSAMPLESRECEIVEDWITHSAMEBATCHNUMBER\)', value)
    if annotated:
        return [annotated[1]], False
    if value == 'AB301008C(DRUG)WM21E005(WFI)':
        return ['AB301008C','WM21E005'], False
    if value == 'OL0492(FORIFOSFAMIDE),GN2064(FORMESNA)':
        return ['OL0492','GN2064'], False
    if value.startswith('(10)'):
        return [value], False
    # Source notation is retained separately, especially for co-packaged products.
    if value == 'WZ-4817A&B':
        return ['WZ-4817A', 'WZ-4817B'], False
    if value.startswith('325-864AB;PARTA:'):
        return ['325-864AB', '325-864A', '325-864B'], False
    if value.startswith('(A)') and '(B)' in value:
        return value[3:].split('(B)'), False
    if not re.search(r'\d', value):
        return [], False
    uncertain = '?' in value or '(N)' in value
    values = [x for x in value.replace('?', '-').split(',') if x]
    assert all(re.fullmatch(r'[A-Z0-9()+._/-]{1,32}', x) for x in values), raw
    return values, not uncertain and len(values) == 1 and value == re.sub(r'\s+', '', raw.upper())


def usable(text):
    return bool(text and not re.search(r'(?i)investig|not (?:mention|known|avail|applic)|unknown|^n/?a$|^nil\b|^nm$|^[-.?]+$', text.strip()))


def generate(tables):
    data = []
    for table in tables:
        items = []
        spurious = table['kind'] == 'spurious'
        previous = {}
        for i, row in enumerate(table['rows'], 1):
            raw = row['str_batch_no']
            codes, clear = batch_ids(raw)
            product = row['product_name_from_dtl' if spurious else 'str_product_name'] or ''
            maker = row['str_spurious_manufactured_by' if spurious else 'str_manufactured_by'] or ''
            expiry = row.get('dt_expiry_date') or ''
            reason = row.get('str_nsq_result') or ''
            complete = (not spurious and 'spurious' not in reason.lower() and clear and
                        len(codes[0]) >= 4 and usable(product) and usable(maker) and usable(reason) and
                        bool(re.fullmatch('[A-Za-z]{3}-20[0-9]{2}', expiry)))
            items.append(dict(row=i, raw=raw, codes=codes, product=product, maker=maker, expiry=expiry,
                              confirm=complete, result=reason, manufactured=row.get('dt_manufacturing_date') or '',
                              agency=row.get('str_reporting_source') or '', lab=row.get('str_reported_by_lab_or_state') or '',
                              remarks=row.get('str_nsq_remarks') or '', reply=row.get('str_firm_reply') or '',
                              brand=row.get('str_brand_name') or '', makerName=row.get('str_spurious_manufacturer_name') or ''))
            # Never deduplicate on batch number alone. Preserve every raw row and its ordinal.
            signature=json.dumps(row,sort_keys=True,ensure_ascii=False)
            if signature in previous:
                items[-1]['repeatOf']=previous[signature]
            else:
                previous[signature]=i
        data.append({**table, 'rows': items})
    data.sort(key=lambda t: (int(t['month'][-4:]), list(calendar.month_abbr).index(t['month'][:3])), reverse=True)
    return data


def pin():
    file = assets / 'portal.json'
    data = json.loads(file.read_bytes())
    rows = [x for table in data for x in table['rows']]
    summary = dict(sha256=hashlib.sha256(file.read_bytes()).hexdigest(), tables=len(data),
                   rows=len(rows), links=sum(len(x['codes']) for x in rows if 'repeatOf' not in x),
                   repeats=sum('repeatOf' in x for x in rows), earliest=data[-1]['month'],
                   unindexed=sum(not x['codes'] for x in rows), latest=data[0]['month'])
    path = assets / 'catalog.json'
    cat = json.loads(path.read_bytes())
    cat['portal'] = summary
    bulletins=(assets/'bulletins.json').read_bytes()
    additional=json.loads(bulletins)
    cat['bulletins']=dict(sha256=hashlib.sha256(bulletins).hexdigest(),documents=len(additional),
                          links=sum(len(d['rows']) for d in additional if d['standalone']))
    path.write_text(json.dumps(cat, indent=2), encoding='utf8', newline='\n')
    print(summary)


if __name__ == '__main__':
    data = generate(download())
    assert len(data) == 107 and data[0]['month']=='Nov-2026' and data[-1]['month']=='Jan-2019'
    assert len({(t['month'],t['kind']) for t in data})==len(data)
    manifest=json.loads((root/'tools/portal_sources.json').read_bytes())
    assert {t['url']:t['sha256'] for t in data}==manifest, 'Portal response changed. Review before replacing the pinned archive.'
    (assets / 'portal.json').write_text(json.dumps(data, ensure_ascii=False, indent=1), encoding='utf8', newline='\n')
    pin()
