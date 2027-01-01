# BatchSakshi 1.2 · Offline database

The ordinary search has 7,600 links between batch identifiers and saved reports. This is an increase of 3,128 links from 1.1. There are 7,281 distinct indexed code strings. Different products, labs and reporting periods can share a code. The index includes selected reports from January 2019 through November 2026. It cannot establish current status or safety.

## Sources and counting

| Source | Source rows | Search links |
| --- | ---: | ---: |
| Original nine PDFs used in practice | 481 | 480 |
| Portal 2019 | 404 | 403 |
| Portal 2020 | 326 | 318 |
| Portal 2021 | 345 | 342 |
| Portal 2022 | 572 | 569 |
| Portal 2023 | 644 | 626 |
| Portal 2024 | 877 | 872 |
| Portal 2025 outside the original PDF months | 1,452 | 1,451 |
| Portal 2026 through November | 2,543 | 2,537 |
| Two additional spurious alerts from March and April 2025 | 2 | 2 |
| Seven additional supporting or revised PDFs | 21 | 0 |
| **Total** | **7,667** | **7,600** |

The [CDSCO public portal](https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug) supplies 92 NSQ tables and 15 spurious tables. The [CDSCO archive](https://cdsco.gov.in/opencms/opencms/en/Alerts/) supplies the PDFs. See [source URLs and response checksums](../tools/portal_sources.json), [PDF references](../tools/bulletins.json) and [original PDF checksums](Evidence/source_index.json). The new historical tables add 3,130 links. Two additional PDF links and the removal of four redundant search entries from the previous snapshot give the net increase.

- All original raw fields are preserved. Seventeen identical rows within their respective monthly responses retain their ordinals but share one search result per distinct payload. Separate products using TST2301 remain visible.
- Some records contain multiple codes. There are 42 source rows without an indexed code. An annotation in a batch cell is preserved separately from the searchable part.
- The 21 supporting rows are matched by reporting month and exact code. They add context to the alert, without increasing the link count. A related notice flags the result for review and blocks automatic promotion to a confirmed match. Where two products share a candidate code the user must compare details.
- 118 links start with zero. The March and May 2025 source spellings 5240226 and 05240226 remain separate. A spelling difference can generate a warning but cannot by itself confirm a match.

## Verification

[33 unit tests](db12/units.json) and [six Android tests](db12/instrumented.txt) passed. On an isolated Android API 37 emulator, the development-signed 1.2 APK installed over 1.1. An Android System UI startup delay cleared before the pilot UI checks.

With airplane mode on, a virtual camera [read a rendered 2019 label](db12/read12.png), [found the candidate](db12/old12.png) and [opened the saved entry](db12/record12.png). The pilot displayed [a revised alert](db12/review12.png), [highlighted the PDF row](db12/revised12.png), [opened an additional 2025 PDF](db12/newpdf12.png) and [showed a scoped no-hit result](db12/prior12.png). Counts were verified in [English](db12/home12.png) and [Marathi](db12/mr12.png).

Nine of ten [rendered practice labels](db12/ocr.json) included the expected text. A09 missed a zero. The original nine-PDF practice set remains isolated. Physical packaging accuracy and independent human review of the expanded records are outstanding.

## Reproduction

The APK uses the bundled files. A phone needs no external database or network access for search. Run `python tools/check_release.py` from the Android project, optionally followed by the APK path, to check source hashes, row counts, duplicate pointers, positions and packaged bytes. The 107 raw portal response hashes are pinned. A changed online response will require review before rebuilding.

Run `python tools/export_index.py` with Python 3.11 and SQLite 3.37 or later to produce a standalone SQLite copy under `build/exports`. The `alerts` view contains the 7,600 search links. The `records` and `sources` tables retain row and source information, including PDF references and duplicate rows. For an exact lookup, pass the code as text.

```sql
SELECT batch, product, reporting_month, category, related_source, url
FROM alerts WHERE batch = '05240198'
```

The standalone database is for inspection. It is separate from the ZIP-based restore function.
