# Technical validation • NovYX • 16 December 2026

## Reproduction
Extract the package. Use a clean Python 3.11 environment and run `python -m pip install -r requirements.txt` then `python reproduce.py` in this directory. After installation, tests run locally. Use a copy if retaining first-run outputs. The source index records URLs, archive posting dates, filenames, alert classes and SHA-256. Each CSV locates its source page and serial. Treat batch codes as text, including initial zeros. The original subfolder is a copy of the earlier evidence and scripts. Its manifest covers all 12 earlier files. The new evaluation covers February, May and June 2025. No contemporary coverage is implied.

## Parser
The archived scripts reproduced 706 serials in 12 PDFs and June central 55/57 versus 57/57 correct batch-to-source links. We retained the June visual transcription with the two previously corrected letter transpositions. No independent human review has occurred.

| PDF group | Numbered records | Reference links | First code | Multi-code regex | Split and validate |
|---|---:|---:|---:|---:|---:|
| June central NSQ, included below | 55 | 57 | 55 | 57 | 57 |
| Six May and June files | 377 | 376 | 374 | 376 | 376 |
| Three held-out February files | 104 | 104 | 104 | 104 | 104 |
| Nine files combined | 481 | 480 | 478 | 480 | 480 |

Two dual-code records add two links. Three May central records lack a usable code. No extra mappings were observed. The stronger baseline tied the proposed importer. One row may produce several keys and one key may point to several rows. Keeping all five TST2301 records is a retrieval test. Identifying a product from its photo remains untested.

## Prespecified February holdout
The scoring method and parser were saved before the first February evaluation. This retrospective holdout excludes all development months. The reference was automatically transcribed from the original PDFs using PyMuPDF ruled-table detection. The candidate independently used pdfplumber. The two libraries share the same PDF text and can make the same error. This measures agreement with an automated reference, subject to human review. Source and page identity plus serial were checked. Fields were normalized before comparison. See protocol.md, the raw_rows column and holdout_errors.csv. Date phrases are compared as source text where conversion is unavailable. This is a transcription score, not an estimate of usable pack matches.

| Record class | Numbered records |
|---|---:|
| State NSQ | 56 |
| Central NSQ | 47 |
| Spurious | 1 |

| Field | Correct / 104 | Errors |
|---|---:|---:|
| Product | 104 | 0 |
| Batch set | 104 | 0 |
| Expiry | 100 | 4 |
| Manufacturer | 103 | 1 |
| Total | 411 / 416 (98.8%) | 5 |

No absent or extra serials. I inspected original renders for the final serials (state page 15, central page 6, spurious page 1), state page 9 rows 37–40 and the spurious row. The four expiry cells are empty. The spurious row says the manufacturer is under investigation. Each unknown counts as an error. The state bulletin explicitly lists reporting gaps on page 16. A complete set of three published PDFs does not cover every state, medicine or recall. Team review of 26 records is pending.

## Text matching experiment
Thresholds selected on the June simulation under a 1% false-alert constraint were 1.00 for exact, 0.91 for Levenshtein and 1.00 for the candidate rule, which also retains alternative readings under O/0, I/1 and B/8. At this threshold the extra fuzzy branch did not contribute. Context affects the verdict. The alert gain cannot be credited to superior product resolution. The fuzzy threshold made it behave like exact lookup on these short codes. All three methods used identical May cases and both supplied frames. Source retrieval, including an unresolved NEAR MATCH, counts as success. Broad sets can improve this metric without resolving identity.

| Method | TP | FN | FP | TN | Listed abstentions | Unlisted abstentions | Recall | False alerts |
|---|---:|---:|---:|---:|---:|---:|---:|---:|
| Exact | 103 | 61 | 0 | 498 | 5 | 102 | 62.8% | 0/498 |
| Fuzzy | 103 | 61 | 0 | 498 | 5 | 102 | 62.8% | 0/498 |
| Candidate | 134 | 30 | 1 | 497 | 5 | 102 | 81.7% | 1/498 (0.20%) |

The pilot contains 164 listed cases and 600 distinct absent identifiers. Listed abstentions count among misses. Negative abstentions are separate from TN. All strategies abstained on 107/764 inputs, including 17% of negatives. The 95% Wilson interval for the candidate false-alert proportion is about 0.04%–1.13% among the 498 decided negative cases. The sampling process is artificial. Correlated errors, synthetic contexts and mutations chosen to exercise the substitution rule prevent real-world inference. This is not the official operating point. No model or threshold was refitted to these results.

The candidate issued 25 wrong NOT LISTED outcomes after repeated misreads and abstained on five partial labels. A matching second frame can repeat the first error. The proposed Android design would require an independent label confirmation before an absence result, then abstain if unresolved. That change is untested and must be evaluated on a new split.

## Failure tests and scope
Twenty deterministic decision checks passed, including missed fields, candidate collisions, unreadable labels, substitutions, stale warnings and update failure. A disposable desktop file test rejected altered bytes against an expected SHA-256, preserved the earlier file and replaced it with a valid test file. This does not test distribution security, publisher identity, Android persistence, signing or recovery after a crash.

Official common-photo recall at 1% false alerts, median elapsed user time and ten-batch manual versus phone timing remain open. No Android camera results, patient outcomes or adoption data were used.
