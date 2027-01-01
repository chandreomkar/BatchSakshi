"""Repeat the NovYX source count offline. Requires pdfplumber 0.11.9.
This inspects numbered table rows. It does not validate medicines or individual entries.
From the evidence directory, run: python recheck.py
"""
from pathlib import Path
import hashlib
import json
import re
import pdfplumber

base = Path(__file__).resolve().parent
files = json.loads((base / "manifest.json").read_text(encoding="utf-8"))
rows = zeros = 0
for stem, item in files.items():
    path = base / (stem + ".pdf")
    if hashlib.sha256(path.read_bytes()).hexdigest() != item["sha256"]:
        raise ValueError(f"The contents of {stem} have changed. Check {item['url']}")
    numbers, hits = [], []
    with pdfplumber.open(path) as document:
        for page_no, page in enumerate(document.pages, 1):
            for table in page.extract_tables():
                for row in table:
                    fields = [s for s in row if s is not None]
                    if len(fields) < 6 or not re.fullmatch(r"[0-9]+\.?", fields[0].strip()):
                        continue
                    serial = int(fields[0].strip().rstrip("."))
                    numbers.append(serial)
                    batch = re.sub(r"\s+", "", fields[2])
                    if re.fullmatch(r"0[0-9]+", batch):
                        hits.append((page_no, serial))
    if numbers != list(range(1, 1 + item["rows"])):
        raise ValueError(f"Review serials for {stem}. The extraction has changed.")
    print(f"{stem:9} {len(numbers):3} rows. Leading-zero (page, serial) pairs: {hits}")
    rows += len(numbers)
    zeros += len(hits)
print(f"Total: {rows} rows in {len(files)} documents, {zeros} numeric batch fields with leading zeros.")
if (rows, zeros) != (706, 11):
    raise ValueError("Count differs from the deck. Check the package and parser version.")

