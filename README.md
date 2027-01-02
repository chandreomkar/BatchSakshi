# BatchSakshi

**NovYX · INCURSION 2027 · Final Hour FH-2**

Scan a printed medicine batch, review possible matches and inspect the source PDF or saved CDSCO portal record. The Android prototype runs offline in English and Marathi.

[Build v1.2](#build-and-verify) · [Reproduce the two-minute demo](DEMO.md) · [Database coverage and tests](BatchSakshi/evaluation/Database-1.2.md) · [Android update guide](Releases/1.2/Update%20guide.md) · [Read the shortlisted deck](V2/NovYX_FH-2_BatchSakshi_V2.pdf)

> **For supervised demonstrations only.** The offline index includes selected reports from January 2019 through November 2026. Coverage is incomplete. An absent record does not establish safety or authenticity. Do not use the pilot for treatment or dispensing decisions.

<p>
  <img src="BatchSakshi/evaluation/db12/home12.png" width="23%" alt="Android home screen">
  <img src="BatchSakshi/evaluation/db12/read12.png" width="23%" alt="Reviewing a code captured by the camera">
  <img src="BatchSakshi/evaluation/db12/revised12.png" width="23%" alt="Original bulletin with a highlighted row">
  <img src="BatchSakshi/evaluation/db12/mr12.png" width="23%" alt="Marathi interface">
</p>

## Try it offline

Build the [1.2 pilot](#build-and-verify) and install it on an Android 8 or newer test device. Enable airplane mode and turn off Wi-Fi. Use **Open camera**, **Use photo** or **Type batch**. Check every character before tapping **Check batch**.

- **NOT LISTED HERE** means the code has no matching entry in the bundled index. It says nothing about the medicine's safety.
- **CHECK CODE** asks you to reread an uncertain number. **UNVERIFIED** warns that the archive check failed or the demo is simulating overdue data.
- **NEAR MATCH** includes exact codes awaiting pack comparison. Open the source and compare the product, maker and expiry before confirming a **MATCH**.

The **Practice lab** uses rendered training labels and the original nine PDFs to keep the comparison reproducible. No account or model download is required.

| Try | What to look for |
| --- | --- |
| A01 · `IEW-1487B` | Check the reading, then open page 3 of the June central bulletin. Row 26 lists both B and C endings. |
| A04 · `TST2301` | Five products share the code. Leave the case unresolved when the product name is hidden. |
| A02 with **Simulate overdue list** | The result stays unverified when coverage is overdue. |
| Manual entry · `05240198` | The leading zero survives. Dropping it cannot produce a confirmed match. |

[Printable labels](Round%202/Demo/Practice%20labels.pdf) · [Earlier practice walkthrough](Round%202/Demo/Practice%20walkthrough.mp4) · [Virtual camera recording](Round%202/Demo/Virtual%20camera%20test.mp4) · [Pilot test results and limits](BatchSakshi/evaluation/Android.md)

## Build and verify

Clone this repository and open the **[BatchSakshi/](BatchSakshi/)** subfolder in Android Studio. It contains the Gradle wrapper, app, tests and offline data. The APK on the original v1.0 release uses an older archive.

The 1.2 build was checked with Android SDK Platform 37, JBR 25 and Python 3.11. Gradle needs network access on the first build unless the dependencies are cached. The app can then search offline. In PowerShell, with the SDK and JDK configured, run the following commands.

```powershell
git clone https://github.com/chandreomkar/BatchSakshi.git
Set-Location BatchSakshi/BatchSakshi
.\gradlew.bat testDebugUnitTest assemblePilot
python tools/check_release.py app/build/outputs/apk/pilot/app-pilot.apk
```

On macOS or Linux, run `./gradlew testDebugUnitTest assemblePilot` from the same Android project directory. The build produces `app/build/outputs/apk/pilot/app-pilot.apk` with a local development signature. The verification script checks the source counts, PDF hashes, batch identifiers, packaged assets and OCR libraries.

- [Build, architecture and device tests](BatchSakshi/README.md) explain how to run the project and rebuild the data.
- [Matching tests](BatchSakshi/app/src/test/java/org/novyx/batchsakshi/EngineTest.kt) cover matching rules. [Android tests](BatchSakshi/app/src/androidTest/java/org/novyx/batchsakshi/OfflineTest.kt) cover the archive, on-device OCR, PDF references and damaged backups.
- Run `python tools/export_index.py` to inspect the merged data in `build/exports/BatchSakshi-index-v1.2.sqlite`. The app already contains the required data.

Normal search covers 7,600 links and 7,281 distinct codes. The archive contains 18 PDFs and 107 tables. The [CDSCO portal](https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug) data are saved offline. Practice uses the original 480 links from 481 PDF rows. [Source checksums](BatchSakshi/evaluation/Evidence/source_index.json) and [validation notes](BatchSakshi/evaluation/Evidence/Validation.md) document the archive. Physical-device testing and independent human review remain open.

## Project files

| Directory | Contents |
| --- | --- |
| [BatchSakshi](BatchSakshi/) | Android source, Gradle wrapper, Kotlin tests, SQLite, bulletins, Python tools and evaluation reports |
| [Round 2](Round%202/) | Demo recordings, print sheet, backup test fixtures and original package checksums |
| [V2](V2/) | Shortlisted [PPTX](V2/NovYX_FH-2_BatchSakshi_V2.pptx), [PDF](V2/NovYX_FH-2_BatchSakshi_V2.pdf), jury guide and benchmark design |
| [NovYX](NovYX/) | Earlier concept, research, alternative problems and first presentation |
| [Official](Official/) | Organizer template and problem briefs, including [Final Hour](Official/Incursion2027_Track3_Final_Hour.pdf) |

The [original 1.0 release](https://github.com/chandreomkar/BatchSakshi/releases/tag/v1.0-pilot) holds the APK and original ZIP bundles separately from Git history. Extract the Round 2 bundle to use its complete folder and checksum manifest. Earlier submission notes describe the project at the time each package was made.

Built by NovYX at K. K. Wagh Institute of Engineering Education and Research, Nashik. See [acknowledgments](BatchSakshi/README.md#acknowledgments) for sources, prior work and tool disclosures.
