# Android pilot evaluation • NovYX FH-2

## What was exercised

The pilot APK was installed on an isolated Android 17 / API 37 x86-64 emulator with airplane mode enabled and Wi-Fi disabled. The package declares CAMERA and an app-specific receiver permission. It requests no INTERNET permission. It contains ML Kit libraries for ARM64, ARMv7, x86 and x86-64. Only the x86-64 emulator was run. The APK uses a development signature and is for demonstration.

The installation test covered CameraX using a virtual camera pointed at an A01 image, an image picked from the Android photo chooser, typed entry, stored label images, Marathi guidance, original PDF navigation, history, a guarded CSV export and rejection of a damaged archive. The virtual feed cropped some surrounding text. It read IEW-1487B and left the unlabeled expiry for the operator. The full image yielded both fields. Hardware camera focus, speed and voice availability on the team's devices remain open.

[Camera preview](screens/camera.png) · [Review](screens/Camera-reading.png) · [PDF evidence](screens/evidence.png) · [Shared batch](screens/A04-initial.png) · [Marathi](screens/marathi.png) · [Rejected update](screens/retained.png)

### Tests

- 26 local unit tests passed. These cover identity retention, typos, two alternative readings, expiry, missing fields, stale coverage, differing repeat reads and confirmation rules.
- Four Android instrumentation tests passed on the debug variant. They covered a portable SQLite read, PDF page and geometry checks, a damaged then valid replacement, image-file decoding and ten actual bundled ML Kit invocations. See [instrumentation output](instrumentation.txt) and [unit results](unit-summary.json).
- The test of ten training labels records observations. Its pass status means all ten ran. Recognition errors are retained in [the raw results](practice-report.json).
- In a separate pilot UI run, the emulator opened the app offline, selected the five practice labels, retyped the displayed identifiers and used scripted answers for operator confirmations. A01 and A03 reached MATCH. A02, A05 and A08 reached NOT LISTED after a second reading. A04 presented five possible products. With overdue coverage enabled, A02 stayed UNVERIFIED. This was scripted interaction on simulated inputs.
- A damaged ZIP was refused and previously stored hits remained visible after restart. The backup check covers a release pinned to the APK. It does not establish trust in a remote publisher, interrupted-write recovery under power loss or incremental updates.
- Manual entry preserved 05240198 in the rendered notice, local history and a CSV exported through the system document picker. The CSV contains id:05240198 so spreadsheet readers keep the zero.

### Known-image results

The ten images were rendered from a purpose-made training sheet. Four have clear listed codes, four use invented negative codes, one hides the medicine name and one displays a literal question mark. No pack photos or patient data were collected.

| Check | Observation |
|---|---|
| OCR strings containing the printed target | 9 of 10, including the visible question mark on A07 |
| Median recognition call time only | 1,345.5 ms on this emulator run, excluding capture, confirmation and correction |
| Exact normalized lookup | All required candidates retained on 4 of 6 alert or ambiguity exercises |
| Normalized Levenshtein at the earlier 0.91 threshold | All required candidates retained on 4 of 6 |
| Android candidate search | All required candidates retained on 6 of 6, with an extra possibility on A09 |
| Four negative exercises | No candidate before confirmation. All four initially abstained. They cannot support an estimate at 1% false alerts. |

Run `python tools/compare_practice.py` to compare the same stored readings against the same index. The earlier fuzzy threshold came from a synthetic text calibration. It has no validated photo operating point. The comparison includes the unresolved A07 mask and measures whether all necessary source links survived. It does not measure product identification.

**A09 is the most important counterexample.** ML Kit read IEW148C instead of IEW1480C. The [first run](first-practice-report.json) missed the alert. After adding a one-character insertion or deletion check on longer strings, the app presented both IEW1480C and IEW-1487C for review. The OCR error remains. The operator must inspect the printed code. These labels were used during development and are unsuitable for independent accuracy claims.

## Required FH-2 measures

| Measure | Status |
|---|---|
| Recall at 1% false alerts | Pending the common organizer photographs and scoring rules. Do not infer this from the practice sheet or earlier May synthetic stress test. |
| Held-out month field accuracy | The original February ledger experiment found 411 of 416 usable matching fields across 104 records. The two automatic readers can share errors. Four blank expiries and one unknown maker counted against the score. See [frozen protocol](Evidence/protocol.md) and [desktop validation](Evidence/Validation.md). |
| Median end-to-end time | The app clock works. Independent operator timing on physical devices is still needed. Script delays and OCR-only times are excluded from that claim. |
| Ten manual PDF checks versus scans | [Counterbalanced materials and forms](Benchmark/Protocol.md) are supplied. No participant results were invented. |

The 26-row AI-assisted cross-check was completed earlier. Independent human teammate review is still pending. Use [the guarded worksheet](Evidence/Team%20spot-check%20guarded.csv). The historical nine-file archive is not current. No app result constitutes treatment advice, a formal recall order or assurance of medicine safety.
