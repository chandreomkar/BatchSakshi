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

## Review and full rerun, 16 December 2026

AI-assisted source cross-check completed for 26 records. One batch identifier discrepancy and three expiry normalization inconsistencies identified. Independent human teammate review remains pending.

The team reported 25/26 (96.15%) prior row agreement for the selected sample. That description applies to their AI-assisted review. It is separate from field-level agreement. No human approval or initials have been entered.

I confirmed Telma H on the original spurious notice (February 2025, page 1, serial 1). The printed string is 05240198, expiry Jan-2027, manufacturer under investigation. The preserved first-run extraction, reference and raw review CSV already contained the initial zero. I cannot attribute the team's shorter display to an ingestion bug. An external numeric conversion can reproduce that discrepancy. The new desktop SQLite ledger uses STRICT storage with a text-only constraint, including a check before type conversion. The pipeline rejects numeric writes and checks the raw batch digest and serialized code list on CSV reimport. Punctuation-free search keys point to sets of original identities. The test recovered all 480 original links. 05240198 returned the correct row. 5240198 returned zero exact hits. Five deliberate numeric or corrupted inputs were rejected. A separator collision with two candidate spellings remained unresolved.

The three printed state expiry strings end with a period. Serial 13 on page 3, AT24034149, is 2026-02. Serial 17 on page 5, DFP-2403, is 2025-12. Serial 20 on page 6, LGN05/186/08, is 2026-04. The general rule corrected 16 February values and two other month strings in June, listed in expiry_changes.csv. Relative dates remain conditional, blank dates stay blank and only unambiguous month strings receive an expiry_month. The original date text is in expiry and raw_expiry. See February state page 9, serial 35 for the unconverted 36-month condition.

I reran both original tests, all nine PDFs, all matching benchmarks, twenty decision cases, file integrity and SQLite regression checks. No batch key changed. The field summaries and matching counts are byte-identical to the first run. Both libraries had agreed on the original date strings even when normalization was incomplete. The metric cannot detect common processing errors. Keep the 411/416 result as the frozen first-run agreement score. The corrected rerun is post-review and requires a fresh month for a new blinded evaluation.

### File safety
Use **Team spot-check guarded.csv** and **guarded_codes.csv** when opening in a spreadsheet. The reversible id: prefix prevents automatic numeric parsing. It is absent from identifiers in storage. The plain Team spot-check.csv and machine files retain the raw values. CSV has no column type system, and third-party software can still change unguarded files. Import those as UTF-8 text, never numeric. Keep the original source files untouched. The digest detects accidental changes, not malicious replacement. No existing SQLite database was present. BatchSakshi.sqlite is the new offline test ledger, not an Android release.

The first_run folder preserves the unmodified pre-review scripts, hashes and outputs. Its source files were shared. To re-execute that version independently, copy first_run and add the sibling original and sources directories inside that copy. The top-level freeze.sha256 refers to these archived versions. The active rerun uses revised.sha256.


### Additional collision tests

A final code review found that two candidate spellings on the same source row could replace each other in the decision function. We now keep each source and spelling pair until the verdict. A test using AB-0123 and AB0123 produced NEAR MATCH for either input and either storage order, with one source citation. The separate two-row collision test retained both source records. The machine readers now check the identifier columns and digest before indexing. A numeric zero in a frame, a changed normalized field and a numeric item in the identifier array all triggered rejection.

After this change the entire pipeline passed again. All 764 May records per method matched the frozen results field by field. Development, held-out and matching summary files and thresholds retained their original hashes. The new checks are in storage.py and regression_results.json. The measurements in the deck remain unchanged.
