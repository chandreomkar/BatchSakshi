# Reproduce the two-minute BatchSakshi demo

[Build the 1.2 pilot](README.md#build-and-verify) and open it with airplane mode on and Wi-Fi off. The recording used an Android emulator, a virtual camera and training labels. The timestamps below locate the edited scenes. They do not measure search speed.

For the same inputs without a camera, open **Practice lab** and select the named [training label](BatchSakshi/app/src/main/assets/training/). To try the camera path, print the [practice sheet](BatchSakshi/evaluation/Benchmark/Practice%20labels.pdf) and choose **Scan a practice pack**. Check the displayed reading against the label before continuing.

## Follow the recording

| Time | Action | Expected result |
| --- | --- | --- |
| 00:00 | Look for the shared code `TST2301` later in the demo. | Five products share this identifier. A code alone cannot identify the product. |
| 00:06 | Open **Notices** from the home screen. | The local archive lists 7,600 batch links from 18 PDFs and 107 saved tables. |
| 00:18 | Open **Practice lab**. Leave **Simulate overdue list** off. | This exercise uses 480 links from nine PDFs for February, May and June 2025. |
| 00:24 | Choose **A01**. Compare `IEW-1487B` and `08/2026` with the label. Tap **Check batch**. | **NEAR MATCH** appears while product details await comparison. |
| 00:42 | Tap **Open original PDF**. | Page 3, row 26 of the [June central bulletin](BatchSakshi/app/src/main/assets/archive/jun_central.pdf#page=3) contains both `IEW-1487C` and `IEW-1487B`. |
| 00:48 | Return to **Compare with pack**. Compare product, maker and expiry, re-enter the printed code and confirm if they agree. | **MATCH** refers to the saved alert. Switch to Marathi to see the translated guidance. |
| 01:00 | Repeat with **A03** (`EZF-2107`). | The details match the June central bulletin on page 1, row 6. |
| 01:06 | Check **A02** (`1-7831`), **A05** (`IEW1672C`) and **A08** (`EZF-3046`). Re-enter each code from its label when prompted. | Each returns **NOT LISTED** within the practice set. This says nothing about safety or authenticity. |
| 01:24 | Review the first five checks. | Two labels matched alerts and three codes were absent from the practice list. These five examples do not estimate accuracy. |
| 01:30 | Choose **A04** (`TST2301`). Review all five records. | [May state bulletin](BatchSakshi/app/src/main/assets/archive/may_state.pdf#page=15) rows 101 to 105 share the code and expiry. The product name is hidden on A04. Leave the result at **NEAR MATCH**. |
| 01:42 | Turn on **Simulate overdue list** and repeat **A02**. | The same input now returns **UNVERIFIED**. Turn the switch off after this check. |
| 01:48 | Leave practice. Select **Type batch** on the home screen and enter `05240198`. | The [February bulletin](BatchSakshi/app/src/main/assets/archive/feb_spurious.pdf#page=1) retains the leading zero. The maker is under investigation, so confirmation stays unavailable. |

## Check the expanded archive

Use **Type batch** outside the practice lab to verify that the full archive is loaded. Search for `21702S1117` to open a January 2019 entry. Then try `4F30009` to inspect the November 2024 report and its revision. The app keeps this entry open for review.

The archive is a historical snapshot through November 2026. Physical packaging performance and independent human review remain open. See the [coverage report](BatchSakshi/evaluation/Database-1.2.md), [Android test cases](BatchSakshi/app/src/androidTest/java/org/novyx/batchsakshi/OfflineTest.kt) and [benchmark protocol](BatchSakshi/evaluation/Benchmark/Protocol.md) for test scope and limits.
