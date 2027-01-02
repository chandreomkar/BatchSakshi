# Android 1.2 pilot evaluation

The [unit suite](db12/units.json) passed all 33 checks. The [six Android tests](db12/instrumented.txt) ran on an isolated Android API 37 emulator. They check the archive, saved reports, image decoding, backup handling and ten training labels. See [test cases](../app/src/androidTest/java/org/novyx/batchsakshi/OfflineTest.kt) and [database coverage](Database-1.2.md).

The [stored OCR results](db12/ocr.json) come from bundled images on an x86-64 emulator with airplane mode enabled. An automated test supplied the operator confirmations. These results cannot establish camera performance on physical packaging.

## Known-image results

The ten images were rendered from a purpose-made training sheet. Four have clear listed codes, four use invented negative codes, one hides the medicine name and one displays a literal question mark. No pack photos or patient data were collected.

| Check | Observation |
|---|---|
| OCR strings containing the printed target | 9 of 10, including the visible question mark on A07 |
| Median recognition call time only | 303.5 ms on this emulator run, excluding capture, confirmation and correction |
| Exact normalized lookup | All required candidates retained on 4 of 6 alert or ambiguity exercises |
| Normalized Levenshtein at the earlier 0.91 threshold | All required candidates retained on 4 of 6 |
| Android candidate search | All required candidates retained on 6 of 6, with an extra possibility on A09 |
| Four negative exercises | No candidate before confirmation. All four initially abstained. They cannot support an estimate at 1% false alerts. |

Run `python tools/compare_practice.py` from the Android project directory to compare the same stored readings against the same index. The earlier fuzzy threshold came from a synthetic text calibration. It has no validated photo operating point. The comparison includes the unresolved A07 mask and measures whether all necessary source links survived. It does not measure product identification.

**A09 lost a zero.** The recognizer returned `IEW148C` for `IEW1480C`. The app kept both `IEW1480C` and `IEW-1487C` for review. The scripted confirmation supplied the printed code. The first reading alone could not identify the right entry.

## Required FH-2 measures

| Measure | Status |
|---|---|
| Recall at 1% false alerts | Pending the common organizer photographs and scoring rules. Do not infer this from the practice sheet or earlier May synthetic stress test. |
| Held-out month field accuracy | The original February ledger experiment found 411 of 416 usable matching fields across 104 records. The two automatic readers can share errors. Four blank expiries and one unknown maker counted against the score. See [frozen protocol](Evidence/protocol.md) and [desktop validation](Evidence/Validation.md). |
| Median end-to-end time | The app clock works. Independent operator timing on physical devices is still needed. Script delays and OCR-only times are excluded from that claim. |
| Ten manual PDF checks versus scans | [Counterbalanced materials and forms](Benchmark/Protocol.md) are supplied. No participant results were invented. |

The 26-row AI-assisted cross-check was completed earlier. Independent human teammate review is still pending. Use [the guarded worksheet](Evidence/Team%20spot-check%20guarded.csv). The historical nine-file archive is not current. No app result constitutes treatment advice, a formal recall order or assurance of medicine safety.
