# BatchSakshi

**NovYX · INCURSION 2027 · Final Hour FH-2**

Scan a printed medicine batch, review possible matches and open the exact row in the original CDSCO bulletin. The Android prototype runs offline in English and Marathi.

[Download the Android pilot](https://github.com/chandreomkar/BatchSakshi/releases/download/v1.0-pilot/BatchSakshi-NovYX.apk) · [All release files](https://github.com/chandreomkar/BatchSakshi/releases/tag/v1.0-pilot) · [Watch the walkthrough](Round%202/Demo/Practice%20walkthrough.mp4) · [Read the shortlisted deck](V2/NovYX_FH-2_BatchSakshi_V2.pdf)

> **For supervised demonstrations only.** This archive covers February, May and June 2025. An absent record does not establish safety or authenticity. Do not use the pilot for treatment or dispensing decisions.

<p>
  <img src="BatchSakshi/evaluation/screens/start.png" width="23%" alt="Android home screen">
  <img src="BatchSakshi/evaluation/screens/Camera-reading.png" width="23%" alt="Reviewing a code captured by the camera">
  <img src="BatchSakshi/evaluation/screens/evidence.png" width="23%" alt="Original bulletin with a highlighted row">
  <img src="BatchSakshi/evaluation/screens/marathi.png" width="23%" alt="Marathi interface">
</p>

## Try it offline

Install the development-signed APK on an Android 8 or newer test device, enable airplane mode and open **Practice lab**. The demo uses rendered training labels. No account or model download is required.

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

The app ships with nine PDFs, 481 source records and 480 indexed batch links. [Source checksums](BatchSakshi/evaluation/Evidence/source_index.json) and [validation notes](BatchSakshi/evaluation/Evidence/Validation.md) document the archive. Physical-device testing and independent human review remain open.

## Project files

| Directory | Contents |
| --- | --- |
| [BatchSakshi](BatchSakshi/) | Android source, Gradle wrapper, Kotlin tests, SQLite, bulletins, Python tools and evaluation reports |
| [Round 2](Round%202/) | Demo recordings, print sheet, backup test fixtures and original package checksums |
| [V2](V2/) | Shortlisted [PPTX](V2/NovYX_FH-2_BatchSakshi_V2.pptx), [PDF](V2/NovYX_FH-2_BatchSakshi_V2.pdf), jury guide and benchmark design |
| [NovYX](NovYX/) | Earlier concept, research, alternative problems and first presentation |
| [Official](Official/) | Organizer template and problem briefs, including [Final Hour](Official/Incursion2027_Track3_Final_Hour.pdf) |

The [pilot release](https://github.com/chandreomkar/BatchSakshi/releases/tag/v1.0-pilot) holds the APK and original ZIP bundles separately from Git history. Extract the Round 2 bundle to use its complete folder and checksum manifest. Earlier submission notes describe the project at the time each package was made.

Built by NovYX at K. K. Wagh Institute of Engineering Education and Research, Nashik. See [acknowledgments](BatchSakshi/README.md#acknowledgments) for sources, prior work and tool disclosures.
