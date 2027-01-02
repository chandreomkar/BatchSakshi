# BatchSakshi 1.2 · NovYX

[Get the v1.2 files](https://github.com/chandreomkar/BatchSakshi/releases/tag/v1.2-pilot) · [SHA-256 checksums](SHA256SUMS.txt)

## Downloads

| File | Use |
| --- | --- |
| [Android APK](https://github.com/chandreomkar/BatchSakshi/releases/download/v1.2-pilot/BatchSakshi-NovYX-v1.2.apk) | Install the pilot on an Android 8 or newer test device. The offline data is included. |
| [Source ZIP](https://github.com/chandreomkar/BatchSakshi/releases/download/v1.2-pilot/BatchSakshi-v1.2-source.zip) | Extract and open the BatchSakshi directory in Android Studio. |
| [SQLite database](https://github.com/chandreomkar/BatchSakshi/releases/download/v1.2-pilot/BatchSakshi-index-v1.2.sqlite) | Open the `alerts` view in a SQLite viewer. The file is for inspection only. |

## Building from GitHub

Follow the [1.2 build instructions](../../README.md#build-and-verify) to create `app-pilot.apk`. Install it on an Android 8 or newer test device. The home screen should show **7,600 batch links**. If an existing installation uses a different signing key, use a separate test profile or emulator. Removing an installation erases its local data.

## Using the team package

The team APK uses a development signing key. Independently built APKs can have a different signature and checksum. Check the downloaded files against the [published hashes](SHA256SUMS.txt).

Both builds include the expanded archive. For an optional inspection copy, run `python tools/export_index.py` from the Android project and open the `alerts` view in `build/exports/BatchSakshi-index-v1.2.sqlite`.

In airplane mode, use **Type batch** from the main screen to try 21702S1117 for a January 2019 report or 4F30009 for a November 2024 report with a revised PDF. Practice lab still uses the nine original PDFs to keep the test consistent.

[Coverage, sources and Android test evidence](../../BatchSakshi/evaluation/Database-1.2.md)

Supervised demonstration only. This snapshot is incomplete and ends in November 2026. A missing result does not establish safety or authenticity. Check current [official notices](https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug) with a pharmacist.
