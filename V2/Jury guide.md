# BatchSakshi • NovYX • FH-2

**Strict jury recommendation — shortlist for the idea round, with a technical challenge for Round 2.** A judge can check the second code in row 26, the five products behind one key and the number of missed alerts. The strongest live demonstration would show what happens when a clean-looking label leads to the wrong answer. Whether the confirmation step prevents that mistake remains open.

**Opening line.** “What if the pharmacist reads every character correctly and still misses the alert? Open row 26. A simple importer keeps the first code and loses the second.”

[PowerPoint](NovYX_FH-2_BatchSakshi_V2.pptx) · [PDF](NovYX_FH-2_BatchSakshi_V2.pdf) · [Interactive concept](Concept.html) · [Technical evidence](Evidence/Validation.md) · [Benchmark protocol](Benchmark/Protocol.md) · [Export checks](Export%20checks.json)

## Ten reasons to reject the pitch

| Risk | What the revised slides show | What still needs proof |
|---|---|---|
| 1. A familiar scanner with a new name | Slides 3–5 show how B and C lead to the same evidence and how a stale list changes a decision. | Compare against an equally strong implementation on the same packs. |
| 2. An artificially weak baseline | Slide 6 discloses the 480/480 tie with multi-code regex. | Test new layouts and scanned documents. |
| 3. A batch number is mistaken for a product | Slide 5 shows five products with one code and expiry. | Measure correct resolution separately from retaining all five candidates. |
| 4. One normalization step destroys the evidence | Slide 6 shows the exact result with and without the leading zero. | Retest the phone import and upgrades, including interrupted transfers. |
| 5. Real OCR could produce a confident miss | Slide 6 states that 25 listed synthetic cases received a wrong absence result. | Test an independent reread on glare, curved packs and code confusion. |
| 6. Positive retrieval can hide false alarms | Slides 6–7 separate false alerts, abstentions and the pending common benchmark. | Run the common set with the baseline and frozen rules. |
| 7. Two automatic readers can agree on an error | Slide 7 labels the reference and five missing fields. | Have a teammate check the 26 rows, then label a fresh unseen month. |
| 8. Offline freshness could give false reassurance | Slides 4–5 block absence results after a failed update, missing coverage or an overdue check. | Demonstrate persistence on a real phone after a failed update and restart. |
| 9. Mockups and a desktop script could be mistaken for a working app | Slide 3 says simulated. Slides 6–8 separate evidence, open metrics and milestones. | Show the actual five-pack scan and ten paired tasks. |
| 10. A medical claim could outweigh a credible demonstration | Slide 7 limits the verdict to the saved collection. Impact and rollout are prospective. | Review wording with pharmacists and Marathi-speaking users. Avoid promises of universal coverage. |

The cover line expresses a design goal. Always state the dates and sources included in the check. The [Ministry’s testing table](https://www.pib.gov.in/PressReleasePage.aspx?PRID=2237744&lang=1&reg=1) describes tested samples. Its denominator cannot establish an individual patient’s risk.

## Does FH-2 remain the right choice?

The [published briefs](https://www.incursion.tech/problems) define different proof requirements. These trade-offs are a team judgment. The earlier internal ranking has no official weight.

| Alternative | What would make it competitive | Why retain FH-2 for NovYX |
|---|---|---|
| [SC-4, pp. 12–13](https://www.incursion.tech/ps/Incursion2027_Track5_Survival_City.pdf#page=12) | A simulated ward can show coverage, prioritization and neighborhood disparities against a complaint-only baseline. | The central risk is whether the simulator embeds the advantage. FH-2 already has documented counterexamples in public records. |
| [GW-3, pp. 10–11](https://www.incursion.tech/ps/Incursion2027_Track4_Glass_Wall.pdf#page=10) | A demonstrable escalation and disputed closure workflow is easier to complete without a camera. | Correct synthetic escalation is tractable. Credible closure evidence under manipulation still requires a convincing test. This is the strongest alternative if an Android build becomes impossible. |
| [FZ-3, p. 11](https://www.incursion.tech/ps/Incursion2027_Track2_Firewall_Zero.pdf#page=11) | A controlled privacy and utility comparison on two approved datasets has clean quantitative outputs. | The result hinges on a defensible risk measure. The specific lost code in FH-2 is easier to show in seconds. |
| [FH-3, pp. 12–13](https://www.incursion.tech/ps/Incursion2027_Track3_Final_Hour.pdf#page=12) | A time-stamped parcel file could show evidence completeness and manual preparation time. | Image interpretation and a credible parcel history add setup costs. FH-2 already has a reproducible ledger and local evidence. |

**Keep FH-2.** The decision depends on getting an actual camera loop running early. If time slips, drop extras such as dashboards and inventory exports before sacrificing the five offline checks.

## What the alternatives already do

| Capability | Manual government PDFs | CDSCO public portal | StripCheck code | BatchSakshi tested on desktop | Proposed phone behavior |
|---|---|---|---|---|---|
| Several codes in a cell | Both visible in the original | Split logic unverified | Splits lists | 480/480 links, tied with regex | Check release against page and row |
| One code, several products | Compare entries manually | Internal resolution unverified | Index retains multiple hits | Five TST2301 rows retained | Require product and strength confirmation |
| Uncertain reading | Reread the pack and try variants | Handling unverified | Searches variants and requires evidence | Two-frame string simulation | Show plausible codes and preserve warnings |
| Stale data | Reader checks publication dates | Local failure policy unverified | Monitors sync and list freshness | Decision checks and a disposable file test | Withhold an absence result after an incomplete or failed check |
| Source evidence | Original notice | Public records by alert class | Verifies citations | Original PDF, page, serial and hash | Open the relevant saved page offline |

See the [CDSCO archive](https://cdsco.gov.in/opencms/opencms/en/Alerts/), [public portal](https://cdscoonline.gov.in/CDSCO/viewPublicNSQDrug), [June row 26](https://cdsco.gov.in/opencms/resources/UploadCDSCOWeb/2018/UploadAlertsFiles/CDSCO%20NSQ%20june25.pdf#page=3) and [May rows 101–105](https://cdsco.gov.in/opencms/resources/UploadCDSCOWeb/2018/UploadAlertsFiles/STATE%20NSQ%20MAY-2025.pdf#page=15). StripCheck was assessed from a pinned code revision for [ingestion](https://github.com/Suraj-B12/StripCheck/blob/65f5041cd7bb37c56d5691e2877a65b9e6da606c/core/ingest.py#L124), [matching](https://raw.githubusercontent.com/Suraj-B12/StripCheck/65f5041cd7bb37c56d5691e2877a65b9e6da606c/core/matching.py), [monitoring](https://github.com/Suraj-B12/StripCheck/blob/65f5041cd7bb37c56d5691e2877a65b9e6da606c/core/monitor.py#L56) and [verdict checks](https://raw.githubusercontent.com/Suraj-B12/StripCheck/65f5041cd7bb37c56d5691e2877a65b9e6da606c/core/verifier.py). There was no live comparative performance test. Unknown portal behavior remains unknown.

## Fifteen questions to practise

1. **Why build this if a CDSCO portal exists?** The portal is a valuable source. The proposed phone would answer a narrower question during a network outage, show the saved evidence and tell the worker when it cannot establish absence.
2. **What does StripCheck already do?** It splits codes, retains several hits, tries variants and checks evidence. Our testable proposition is a worker-visible treatment of competing readings, source rows and failed updates on the phone. We have no measured advantage over StripCheck.
3. **Is extracting every code an innovation?** No. The regex baseline tied our importer. The harder problem is deciding when to retain a warning and when to withhold a result.
4. **What if two medicines use the same number?** TST2301 appears on five products with the same expiry and maker. Keep five records. Ask for the product and strength before resolving. The desktop test demonstrates retention only.
5. **Can OCR hide an alert?** Yes. Repeated wrong strings caused 25 false absence results. The proposed check asks the worker to reread or re-enter the printed identifier independently. Test this safeguard on new data before trusting it.
6. **How old is too old?** For a pilot, suppress a negative after seven days since the last successful source check, immediately after any failure or if a required bulletin is missing. Show last sync, dates, scope and retained warnings. New alerts can still appear within seven days.
7. **What if an update is corrupted?** A desktop fixture rejected changed bytes and retained the prior file. Stage the phone update, validate schema, hashes, source counts and links before activation. On failure display the earlier version and withhold absence results. Publisher trust and restart recovery still need work.
8. **Where does 98.8% come from?** February 2025 contributed 104 records and four fields each. Automatic readers agreed on 411 usable fields. Four missing expiries and one unknown maker counted as errors. Both readers can share a mistake. The corrected rerun is a regression check. Use a fresh month for new blind testing.
9. **Is the 1% target proven?** No. One false alert in 498 decided synthetic negatives has a Wilson 95% interval of about 0.04%–1.13%. Another 102 negative cases produced no verdict. Use the organizer’s common photos and report both errors and abstentions.
10. **What runs today?** Python extraction, source-linked desktop SQLite, test matching, integrity checks, a reproducible benchmark on strings and a preset HTML concept. See [measured results](Evidence/Validation.md). Android camera capture, speech, secure distribution and live synchronization remain unbuilt.
11. **Can students deliver it?** A frozen local dataset, one phone and bundled recognition make the first demonstration plausible. Gate additional work on a reproducible phone scan. An optional dashboard can wait.
12. **How will the app prove it works offline?** Install with local assets, disable network access and show five actual checks with verdicts and timers. Open the saved PDF before reconnecting.
13. **How do we compare ten checks fairly?** Use identical task IDs, source files, device and starting state. Alternate method order and include corrections in each elapsed time. Score against a hidden key. Publish failures alongside totals, medians and accuracy.
14. **Does an alert establish a recall or clinical decision?** NSQ concerns a reported quality failure. Spurious is a separate official alert class. A formal recall needs its own evidence. The app cannot certify safety, authenticity, approval or absence of defects. A pharmacist reviews the source and follows the applicable process.
15. **Is the submission complete?** The idea deck addresses the verified template, proposal and evaluation plan. The working demonstration, human checks and three empirical FH-2 measures remain open. Registration and successful portal receipt are separate from file compliance.

## Implementation milestones

| Stage | Build and acceptance test |
|---|---|
| M1 · Desktop evidence, review open | Match all 480 links against their source, inspect missing fields, complete independent review and freeze a new evaluation month. Each release records bulletin type, URL, hash, page and serial. |
| M2 · Proposed Android MVP | Build Kotlin and Compose screens with [CameraX](https://developer.android.com/media/camera/camerax/analyze) and [bundled ML Kit](https://developers.google.com/ml-kit/vision/text-recognition/v2/android). Test first launch offline, two independent views and manual entry. Do not require an account, server or cloud inference for checking a label. |
| M3 · Proposed matching | Use indexed SQLite on device. Keep raw strings, candidate keys and lists of source records. Test shared codes, conflicting fields and follow-up confirmation. Port the schema to the target Android SQLite version and test type preservation. |
| M4 · Proposed offline safeguards | Preload the index and source files. Validate a staged update against the release manifest. Fail a transfer, restart, check version and scope, and demonstrate retained positives plus blocked negatives. |
| M5 · Proposed interface | Show the original page, printed identifiers, source class and next step in English and Marathi. Use explicit text, scalable type and screen-reader labels. Keep images in memory. Make local history optional and erasable. Exclude patient identifiers. |
| M6 · Required demonstration | Freeze the phone build. Run the five-pack airplane-mode sequence, common-image benchmark, independent ledger check and paired trial. Save raw outcomes, device conditions and reproducible setup instructions. |

**Verdict contract.** MATCH requires one confirmed source identity, with batch, product and strength, maker and expiry corroborated. NEAR MATCH keeps plausible rows visible through conflict or missing details. NOT LISTED requires a deliberate independent label check, no remaining plausible hits and adequate coverage. UNVERIFIED is an operational state blocking unreliable conclusions. If the list is old, retain known alerts and flag their age. A code, its search key and an evidence record are different things.

**Beyond the MVP.** A later prototype could support pharmacist-reviewed bulk stock checks, source-linked alert and recall assistance reports, local resolution history and Marathi or Hindi voice. Test incremental releases, signed manifests, atomic activation, last-valid recovery and downgrade protection before field deployment. A NovYX key authenticates its own distribution only. PHC dashboards and aggregated district reports need governance and pilot evidence. No pharmacy, primary health centre or regulator partnership is assumed.


## Human spot-check

AI-assisted source cross-check completed for 26 records. One batch identifier discrepancy and three expiry normalization inconsistencies identified. Independent human teammate review remains pending.

The team reported 25/26 core agreement before correction. The preserved CSV already held the zero in 05240198. The precise point where the shorter display arose is unknown. Read [the technical record](Evidence/Validation.md) before presenting this as a failure mechanism.

1. Give an independent teammate a copy of [the guarded worksheet](Evidence/Team%20spot-check%20guarded.csv). Use UTF-8 text import for all columns. Keep a dated copy outside the rerun folder. The leading `id:` is a spreadsheet guard. Exclude exactly that prefix when comparing with the printed code. Preserve all other characters.
2. Start from file, page and serial. Read the original page visually before revealing the candidate transcription. Record each code, product including strength, expiry wording and maker independently. Inspect any continuation lines. Compare every field and the page locator. Keep two codes in one printed record and all five TST2301 records distinct.
3. Check leading zeros, punctuation and month precision. Preserve the 36-month condition and the four empty expiry cells. An unavailable manufacturer stays unknown. Mark whether the transcription agrees with the source separately from whether the field can be used for scoring.
4. Enter reviewer initials, actual date, five check columns and corrections only after the work is done. Give exact replacement text, page and serial for discrepancies. Have another person resolve disputed values, retain originals and rerun tests in a copy. A completed sample review covers 26 rows only.

## Round 2 video plan

These are target recording windows, not measured performance. Use an actual Android build and approved pack materials. Keep the [practice labels](Benchmark/Practice%20labels.pdf) for a controlled rehearsal and the [answer key](Benchmark/Observer%20key.md) with the observer. The preset HTML concept cannot stand in for live scans.

| Video window | What the audience should see |
|---|---|
| 0:00–0:25 | Launch the installed app, show version, local sources, language and last successful check. Enable airplane mode, show Wi-Fi off and reopen the app without a connection. Disclose historical fixture mode when used. |
| 0:25–1:15 | Scan A01 and A03 live. Show the observed readings, label details, verdicts and elapsed times. Open the local June page 3 for A01. On any failure keep the recording and show the fallback. |
| 1:15–2:15 | Scan A02, A05 and A08. Include the reread, corrections, final result and time for each. Say “Only this collection was searched. A missing entry cannot establish medicine safety.” |
| 2:15–3:05 | Outside the required five, use A04 with the name hidden. Show five retained records. Reveal the product and check the appropriate source row. Use A07 to show why a B/C ambiguity deserves a warning. Switch to Marathi. |
| 3:05–3:35 | In a labelled failure test, simulate an overdue check or rejected update. Show A01 still visible with its original evidence. Repeat A02 and show that the app withholds a negative. |
| 3:35–4:15 | Show the results table for the common-set recall, held-out fields, median end-to-end time and ten-task comparison. Include errors, retries, actual counts and unmeasured items. Point to the repository and instructions. |

Keep times visible on screen. If the five checks take longer, reduce the optional examples and preserve the actual elapsed values. Avoid implied speedups from editing.

## Submission checklist

- **Deck verified.** The [official template](https://www.incursion.tech/ps/Incursion2027_Idea_Submission_Template_Final.pptx) has eight slides at 720 × 405 points. The exports retain the organizer marks, prescribed headings and order, team, college and city, track, problem code and title. The source excerpt, comparisons, feasibility, impact, architecture and milestone plan address the five [Unstop judging areas](https://unstop.com/hackathons/incursion-2027-24-hour-national-level-hackathon-dr-dy-patil-institute-of-technology-1806016). No official scoring weights were assumed.
- **Files checked.** PowerPoint notes on all eight slides, six editable connectors, three tested native tables, 109 PowerPoint text bounds and 15 PDF link annotations across 11 distinct online destinations. Every slide and PDF page was rendered and inspected. Mockups are screenshots of a simulation. PowerPoint contains more source detail in its notes.
- **Disclosures included.** Slide 8 credits StripCheck, AI assistance and test libraries. Follow [participant guidelines, p. 4](https://www.incursion.tech/ps/Incursion2027_Track3_Final_Hour.pdf#page=4). Keep source acknowledgments and applicable licenses with code, document assumptions and use controlled, permitted data. Check rights before redistributing packs or third-party assets.
- **Round 1 action remains with NovYX.** Verify registration and upload one presentation in an accepted format. Prefer the PDF for consistent viewing. Keep the editable file and supporting archive for the team. No upload was made. As checked on 16 December 2026, the [organizer schedule](https://www.incursion.tech/universe) shows 20 December at 22:00 IST. [Unstop](https://unstop.com/hackathons/incursion-2027-24-hour-national-level-hackathon-dr-dy-patil-institute-of-technology-1806016) shows 12:00 AM in the body and 23:59 on the stage card. Aim for 19 December IST to avoid the discrepancy.
- **Round 2 remains open.** Confirm the common photo release and licensing, build the Android loop, collect the actual five verdicts and times, complete the four evaluations and supply an accessible GitHub repository, README, project details and a 3–5 minute working video. Add a live deployment link if available. The [mandatory FH-2 scope](https://www.incursion.tech/ps/Incursion2027_Track3_Final_Hour.pdf#page=11) controls the demonstration.

