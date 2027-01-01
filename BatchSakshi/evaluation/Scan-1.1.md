# Scan update · Android 1.1 pilot

The original pilot withheld a negative result on every ordinary search with zero candidates. The updated app separates an archive lookup from a current regulatory assessment. It does not verify a medicine's safety, quality or authenticity.

## What changes on the phone

| Result | Meaning |
| --- | --- |
| NOT LISTED HERE | No matching batch link in the saved index for the reviewed code. The snapshot is incomplete. |
| CHECK CODE | The code is unclear, appears clipped, lacks a clear label or needs a second reading. Re-enter it from the pack. |
| NEAR MATCH | Inspect the source. Even an exact code needs product, maker and expiry confirmation. |
| MATCH | The retyped code and operator-confirmed details match the selected saved record. |
| UNVERIFIED | A failed archive check or simulated overdue list blocks a negative result. Existing positive candidates remain visible. |

A clear manual entry or a single labelled candidate agreed across available readings can finish an ordinary search. Uncertain readings require review. Rechecking another code never suppresses an existing potential alert. An incomplete archive cannot answer whether an alert exists today.

## Data boundaries

| Source | Rows | Indexed links | Rows without indexed codes |
| --- | ---: | ---: | ---: |
| Nine [PDFs](Evidence/source_index.json) from February, May and June 2025 | 481 | 480 | 3 |
| 35 [portal tables](https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug) | 3,995 | 3,992 | 10 |
| Normal search | 4,476 | 4,472 | 13 |

One row can link to multiple batches. The portal supplement contains 20 NSQ tables and 15 spurious tables for selected reporting months from January 2025 through November 2026. The archive does not cover all reporting sources or months. A table row number refers to the saved response order. The online table may change.

The [snapshot](../app/src/main/assets/portal.json) contains the displayed source fields, original batch strings, search forms, response addresses and digests. The [build script](../tools/portal.py) checks period and row counts. The APK checks the bundled digest before use. Ambiguous codes, incomplete maker details and spurious portal records require further review. Opening CDSCO online launches a browser without transmitting the query. There is no automatic sync.

Practice lab still searches only the nine original PDFs, with a second entry required for NOT LISTED. Its scores cannot be extrapolated to the larger collection.

## Verification

- [33 unit tests](scan11/unit.json) and [five Android instrumentation tests](scan11/instrumented.txt) passed. The offline Gradle runner lacked a cached UTP dependency, so the compiled tests ran directly using AndroidJUnitRunner on an isolated API 37 emulator in airplane mode.
- With a generated label in the virtual camera, [26861295 was read](scan11/reading11.png) and returned [NOT LISTED HERE](scan11/result11.png). The same result was checked in [Marathi](scan11/mr11.png). A [cropped frame](scan11/cut11.png) showing only six digits triggered [CHECK CODE](scan11/confirm11.png).
- Manual entry opened [a portal candidate](scan11/listed11.png), its [saved record](scan11/source11.png), the [leading-zero case](scan11/zero11.png) and the [original highlighted PDF](scan11/evidence11.png).
- The development-signed pilot installed over version 1.0 on the emulator and [retained its Marathi preference](scan11/upgrade11.png). Package ID and signing certificate matched.
- On [ten rendered practice images](scan11/ocr.json), nine included the expected code. The recognizer dropped a zero on A09. The expected source was among the candidates. These are synthetic checks. Physical-pack performance, field accuracy and independent review of the added records remain unmeasured.
