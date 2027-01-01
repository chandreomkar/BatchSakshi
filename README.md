# BatchSakshi

**NovYX · INCURSION 2027 · Final Hour FH-2**

Scan a printed medicine batch, review possible matches and inspect the source PDF or saved CDSCO portal record. The Android prototype runs offline in English and Marathi.

[Android 1.2 update guide](Releases/1.2/Update%20guide.md) · [Available releases](https://github.com/chandreomkar/BatchSakshi/releases) · [Database coverage and tests](BatchSakshi/evaluation/Database-1.2.md) · [Watch the walkthrough](Round%202/Demo/Practice%20walkthrough.mp4) · [Read the shortlisted deck](V2/NovYX_FH-2_BatchSakshi_V2.pdf)

> **For supervised demonstrations only.** The offline index includes selected reports from January 2019 through November 2026. Coverage is incomplete. An absent record does not establish safety or authenticity. Do not use the pilot for treatment or dispensing decisions.

<p>
  <img src="BatchSakshi/evaluation/db12/home12.png" width="23%" alt="Android home screen">
  <img src="BatchSakshi/evaluation/db12/read12.png" width="23%" alt="Reviewing a code captured by the camera">
  <img src="BatchSakshi/evaluation/db12/revised12.png" width="23%" alt="Original bulletin with a highlighted row">
  <img src="BatchSakshi/evaluation/db12/mr12.png" width="23%" alt="Marathi interface">
</p>

## Try it offline

Install the development-signed APK on an Android 8 or newer test device and enable airplane mode. Use **Open camera**, **Use photo** or **Type batch**. Check every character before tapping **Check batch**.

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

[Printable labels](Round%202/Demo/Practice%20labels.pdf) · [Virtual camera recording](Round%202/Demo/Virtual%20camera%20test.mp4) · [Pilot test results and limits](BatchSakshi/evaluation/Android.md)

## Build and verify

Open **[BatchSakshi/](BatchSakshi/)** in Android Studio. The [build guide](BatchSakshi/README.md) covers the SDK, dependencies, instrumentation and evidence pipeline. With the Android SDK and JDK configured, run the following from the repository root on Windows.

```powershell
cd BatchSakshi
.\gradlew.bat testDebugUnitTest assemblePilot
python tools/check_release.py app/build/outputs/apk/pilot/app-pilot.apk
```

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
