# BatchSakshi • NovYX

**An offline Android prototype for reviewing medicine batch alerts.** A worker can scan a label, choose an existing image or enter the batch number. The app searches a local CDSCO archive and opens a highlighted PDF row or saved reporting table entry. English and Marathi are available on every main screen. The source records retain their original language.

Built for INCURSION 2027, Final Hour FH-2, by NovYX, K. K. Wagh Institute of Engineering Education and Research, Nashik.

**Use for supervised demonstration only.** The 1.2 collection includes selected CDSCO bulletins and public portal reports from January 2019 to November 2026. It is incomplete. This prototype cannot certify a medicine or support a treatment or dispensing decision. A missing entry proves neither safety nor authenticity. Consult current official sources and qualified staff.

## Try the app

Install the supplied pilot APK on an Android 8.0 or later test device. The pilot uses a local development signature. Launch it with airplane mode enabled and Wi-Fi off. No account, cloud model, API key, server or first-run OCR download is required.

For a regular check, open the camera or type a batch. The 1.2 pilot distinguishes a completed local search (**NOT LISTED HERE**) from a number needing review (**CHECK CODE**) and an archive failure (**UNVERIFIED**). See [the 1.2 checks and limitations](evaluation/Database-1.2.md). The practice sequence below uses the original PDF-only reference set.

1. Open **Practice lab** and choose A01. The app decodes a rendered label with the same on-device text recognizer used by the camera. Compare the displayed code to the label before pressing **Check batch**.
2. Open the original June central PDF. Page 3 highlights row 26. Both IEW-1487C and IEW-1487B belong to this record. Return and tap **Compare with pack**. Re-enter the code from the label and confirm the three identity fields only if they agree.
3. Try A04. Five products share TST2301. The product name is hidden, so leave the warning unresolved. For A07 the final character is hidden. Review B and C without choosing a winner.
4. Try A02. A second matching entry is required for a practice-only NOT LISTED. Turn on **Simulate overdue list** and try it again. The absence result is blocked. Previously listed alerts remain visible.
5. For camera practice, print the [label sheet](evaluation/Benchmark/Practice%20labels.pdf) and select **Scan a practice pack**. Keep the full label, including the word Batch and the expiry prefix, in the frame. Tap to focus and hold steady until both readings finish. Only use controlled training materials.
6. The regular home screen always treats the archive as historical. Try manual entry with 05240198 and 5240198. A missing leading zero produces a possible warning. It cannot be silently confirmed. The February spurious notice has a maker under investigation, so confirmation remains unavailable.
7. **History** is opt-in. All checks stay on the device until you choose export. The CSV uses an id: prefix to protect leading zeros in spreadsheets. Clearing the log leaves any external CSV copies untouched. Never enter patient details.
8. **Notices** supports local search and PDF zoom, paging and scrolling. Keyword search covers 7,600 indexed batch links. Three PDF rows and 39 portal records have no indexed numeric or alphanumeric batch code.

## Build locally

Open this directory in Android Studio or use the included Gradle wrapper. Set ANDROID_HOME to the Android SDK and JAVA_HOME to the bundled Android Studio JBR. The tested environment used JBR 25, Gradle 9.6.0, AGP 9.4.1, Android SDK 37.0 and Build Tools 36.0.0. The first build needs access to Google Maven and Maven Central. Subsequent phone checks run locally.

```powershell
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat testDebugUnitTest assemblePilot
python tools/check_release.py app/build/outputs/apk/pilot/app-pilot.apk
```

On macOS or Linux use `sh gradlew testDebugUnitTest assemblePilot` and the equivalent SDK paths. The APK is under `app/build/outputs/apk/pilot/`. Pilot builds use the current machine's debug key for local testing and include R8 shrinking. There are no signing credentials in this repository. A build signed on another machine may require a separate test profile or uninstalling the older build, which removes its local data.

For the Android tests, use a separate test emulator with airplane mode enabled. The command below builds and runs the debug test suite. Use an isolated device as test tooling can remove installed test packages.

```powershell
.\gradlew.bat connectedDebugAndroidTest
```

## How it works

| Component | Responsibility |
|---|---|
| Reader.kt and Camera.kt | CameraX frame analysis, two readings, selected photo decoding, EXIF rotation and bundled Latin-script ML Kit OCR. Camera and photo paths fall back to manual entry. |
| Engine.kt | Preserves exact printed forms. Tests variants without collapsing source identities. Handles letter and digit confusion, punctuation, masked characters and a one-character difference for longer identifiers. |
| Vault.kt | Verifies pinned SHA-256 digests before reading the portable SQLite index, 18 PDFs and saved portal data. A separate directory stages a replacement. An atomic pointer switches only after validation. |
| Station.kt | Holds the current check, timers, operator confirmation, screen state and optional local history. |
| MainActivity.kt, Checks.kt and Library.kt | Compose views, language selection, status guidance, evidence pages, training and CSV export. Spoken guidance uses an installed offline system voice if available. |

On startup the app reads the verified SQLite rows into memory. This is a deliberate small-dataset design. Normal search compares retained readings against 7,600 batch links. Practice searches 480 PDF links. Product, maker and expiry confirmation is operator-assisted. An explicit expiry conflict blocks MATCH. A missing or unknown source identity stays unresolved. A local clock records elapsed time through confirmation, including retries in the same check. Starting another check resets that timer.

The current archive has no live update service. Backups restore the pinned PDFs and SQLite index. The portal snapshot and nine extra PDF files come from the APK. An external ZIP can only restore the original nine PDFs and benchmark index. To rehearse failure handling, run `python tools/backup.py`, transfer the two generated ZIPs from build/backups to the test phone, and use **Notices → Import backup**. The damaged test fixture should fail. An older positive remains visible. Use **Restore bundled copy** to recover. A successful file check never changes publication dates. Secure distribution of newer releases remains future work.

## Reproduce the data

The build contains the offline assets. Run `python tools/export_index.py` to recreate the standalone 7,600-link SQLite mirror in `build/exports`. Use `python tools/bulletins.py` with PyMuPDF 1.26.6 to rebuild the nine additional PDF indexes. The app reads `portal.json` without any network request. The optional build-host command `python tools/portal.py` creates a new snapshot of the specified public report months using a local response cache in `build/cdsco`. Changes at the source may affect a later export. Recheck counts and sources before distributing a replacement. The [technical record](evaluation/Evidence/Validation.md) documents the separate desktop pipeline and the original held-out month. To reproduce the nine-document import, make a disposable copy, install the pinned dependencies in evaluation/Evidence/requirements.txt, run reproduce.py from that directory and run `python tools/prepare.py` from the project root. The latter uses PyMuPDF for page geometry and renders the training sheet. Then run `python tools/check_release.py` and rebuild the APK. Changes to the assets change the pinned file digests. Use the guarded CSV when working in a spreadsheet.

## Evaluation

Read [Android test notes](evaluation/Android.md), the [timing protocol](evaluation/Benchmark/Protocol.md), and the [observer key](evaluation/Benchmark/Observer%20key.md). Use independent operators for the actual paired study. Process one completed log with `python tools/score_timing.py "completed-log.csv"`. Leave blank logs unscored. The bundled demonstration cannot establish accuracy on shiny foil, curved bottles, blurred images or the organizer's common photo set.

## Acknowledgments

See [official FH-2 requirements, pages 10–11](https://www.incursion.tech/ps/Incursion2027_Track3_Final_Hour.pdf#page=10), [CDSCO archive](https://cdsco.gov.in/opencms/opencms/en/Alerts/), the [nine source URLs and checksums](evaluation/Evidence/source_index.json), [CameraX](https://developer.android.com/media/camera/camerax/analyze), [ML Kit](https://developers.google.com/ml-kit/vision/text-recognition/v2/android) and [StripCheck](https://github.com/Suraj-B12/StripCheck) for related prior work. Research, coding, testing and documentation used OpenAI ChatGPT and Codex. The product is an independent student prototype. No regulator endorsement or production certification is implied. Check third-party terms and data permissions before wider distribution.
