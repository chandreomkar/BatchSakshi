# BatchSakshi 1.2 · NovYX

## Building from GitHub

Follow the [1.2 build instructions](../../README.md#build-and-verify) to create `app-pilot.apk`. Install it on an Android 8 or newer test device. The home screen should show **7,600 batch links**. If an existing installation uses a different signing key, use a separate test profile or emulator. Removing an installation erases its local data.

## Using the team package

If you already have `BatchSakshi-NovYX-v1.2.apk`, it uses the same signing certificate as the team’s 1.1 pilot and can upgrade it in place. The [checksums](SHA256SUMS.txt) identify the original team files. An APK built with a different local signing key will have a different checksum.

Both builds include the expanded archive. For an optional inspection copy, run `python tools/export_index.py` from the Android project and open the `alerts` view in `build/exports/BatchSakshi-index-v1.2.sqlite`.

In airplane mode, use **Type batch** from the main screen to try 21702S1117 for a January 2019 report or 4F30009 for a November 2024 report with a revised PDF. Practice lab still uses the nine original PDFs to keep the test consistent.

[Coverage, sources and Android test evidence](../../BatchSakshi/evaluation/Database-1.2.md)

Supervised demonstration only. This snapshot is incomplete and ends in November 2026. A missing result does not establish safety or authenticity. Check current [official notices](https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug) with a pharmacist.
