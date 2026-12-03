# RFC #36944 – NPS Import correction: coverage audit (coverage only, not pass/fail)

Audit date: 2026-12-01. Sources: PRD (`Portfolio Changes_ NPS Import correction.md`), `test-cases.md`, the test classes under `src/test/java/com/vro/rfc/tests/rfc/`.
Scope: NSDL (Protean) import only – KFintech was ruled out by the requester.

"Test likha hai?" = **real code** (enabled `@Test` with a real body), **placeholder** (`@Test(enabled = false)` without usable body) or **not written**.
"Real assertion hai?" = the test executes at least one `Verify.*` assertion on product behaviour (the listener marks an NPS test without one as FAILED).

## 1. PRD acceptance criteria, one per line, with traceability

| # | PRD acceptance criterion | REQ | TC IDs | Test likha hai? | Real assertion hai? |
|---|---|---|---|---|---|
| AC-01 | The system must not exclude/ignore **standalone holdings** even if overall totals exceed 100% (ongoing KFintech file changes due to MSF) | REQ-01 | 006, 009, 010, 047a | real code (`NpsStandaloneImportTest`, `NpsMixedFileTest`) | Yes |
| AC-02 | Newly introduced standalone holdings follow the same logic and are shown as **separate entries with 100% contribution** | REQ-02 | 011, 012, 047a | real code (`NpsStandaloneImportTest`, `NpsMultiStandaloneImportTest`, `NpsMixedFileTest`) | Yes |
| AC-03 | All pre-Multiple-NAV schemes are classified **POP** with "POP" appended to the existing scheme name (already implemented) | REQ-04 | 015, 016, 041, 044, 047c | real code (`NpsMnfWithContributionsTest`, `NpsStandaloneImportTest`, `NpsControlImportTest`, `NpsMixedFileTest`) | Yes |
| AC-04a | Narration "**Debit** of units due to implementation of Multiple NAV Framework" is read as Scheme Preference Change – **Out** | REQ-05 | 017, 019, 041, 047 (POP E debit in file) | real code (`NpsMnfWithContributionsTest`) | Yes |
| AC-04b | Narration "**Credit** of units due to implementation of Multiple NAV Framework" is read as Scheme Preference Change – **In** | REQ-06 | 018, 019, 047b | real code (`NpsMnfWithContributionsTest`, `NpsMixedFileTest`) | Yes |
| AC-05 | If POP opening on 1-Apr-2026 is 0 but there is a closing balance on 31-Mar-2026 and a GS opening balance, **add a Scheme Preference Change dated 31-Mar-2026** POP → GS (user may not have uploaded Feb–Mar data); no duplicate when the narrations already show the switch (PM Q-03); only into the matching GS (PM Q-04) | REQ-07 | 022, 023, 024, 025, 026a/b, 027, 042a/b, 045a/b | real code (`NpsPopToGsSwitchTest`, `NpsControlImportTest`, `NpsPopToGsNegativeTest`, `NpsNarrationPlusSwitchTest`, `NpsPopToGsMatchingTest`, `NpsPopWithoutMatchingGsTest`) | Yes (023/024/025/027 are negative checks) |
| AC-06a | **Unit transfer**: full POP balance debited, same units credited to the matching GS; each POP scheme closes at 0.0000 | REQ-08 | 028, 029, 037, 042a, 045a | real code (`NpsPopToGsSwitchTest`, `NpsPopToGsMatchingTest`, `NpsPopWithoutMatchingGsTest`) | Yes |
| AC-06b | **NAV and amount**: debit and credit both use the POP NAV of that date, which becomes the GS starting NAV | REQ-09 | 030, 031 | real code (`NpsPopToGsSwitchTest`) | Yes |
| AC-06c | **No financial impact – holding value is unchanged** by the switch | REQ-10 | 032, 043a/b (header vs table returns) | real code (`NpsPopToGsSwitchTest`, `NpsReturnsHeaderTest`) | Yes |
| AC-06d1 | Contributions and withdrawals unaffected; **switch amounts are not counted as contributions/withdrawals** | REQ-10 | 033 | real code (`NpsPopToGsSwitchTest`) | Yes |
| AC-06d2 | **XIRR unaffected** by the switch | REQ-10 | 034 | **placeholder** (`NpsFileUploadTest.tc034_xirrUnaffected`, disabled): the header shows "-- p.a." on QA2, XIRR is not displayed, and no reference value exists | No |
| AC-06e | After the switch, all later transactions use the **GS NAV** (units = amount ÷ GS NAV) | REQ-11 | 035, 036 | real code (`NpsPopToGsSwitchTest`) | Yes |
| AC-07 | For KFintech NPS files, identify narrations with keywords such as "debit/credit" and "multi-nav" | REQ-12 | 021 | **placeholder** (`tc021_keywordCaseInsensitive`, disabled) – **Out of scope (decision: only NSDL/Protean is tested)** | No |

Objective / reason (not numbered acceptance criteria, still covered):

| Statement | REQ | TC IDs | Test likha hai? | Real assertion? |
|---|---|---|---|---|
| Split (E, C, G) holdings accurately represented next to standalone holdings (Objective) | REQ-03 | 013, 014, 047 | real code (`NpsStandaloneImportTest`, `NpsControlImportTest`, `NpsMixedFileTest`) | Yes |
| Reduce upload failures / support new Protean file changes (Reason for Change) | REQ-13 | 005, 006, 007, 008a/b, 038, 039, 040, 046a/b, 048 | real code | Yes |
| Page/user-type behaviour (notes.md: logged-out, free, premium) | REQ-14 | 001, 002, 003, 004 | real code (`NpsFileUploadTest`) | Yes |

## 2. GAP list (AC with no executable, asserting test)

| GAP | Reason | Needs |
|---|---|---|
| AC-06d2 – XIRR unaffected (TC-034) | Placeholder only. The "p.a." XIRR is not displayed on QA2 (header and table show "--"), so there is nothing to assert and no reference value | A reference XIRR for a file before/after the switch from PM/Dev, or XIRR shown in the UI |
| AC-07 – KFintech narration keywords (TC-021) | **Out of scope (decision)** – KFintech is not tested | Nothing, by decision |

## 3. Cases requested for this audit – status

| Requested case | TC | Result of the check |
|---|---|---|
| Header "All-time returns" == table "Total Return" (switch file + control file) | **TC-043a / 043b – added** | Not in the PRD ACs, added under REQ-10 (value/returns unaffected). Locators found live (header `h3` in the "All-Time Returns" block; NPS table `tfoot` total row, 7th cell). Code: `NpsReturnsHeaderTest` |
| Active POP holdings carry the "POP" suffix | **TC-044 – added** (015 covered only closed pre-MNF holdings) | Code in `NpsControlImportTest` |
| POP's matching GS scheme not in the file | **TC-045a/b – added**; expected behaviour per PM Q-04, UI message = open question OQ-3 | Code: `NpsPopWithoutMatchingGsTest` |
| Same file uploaded twice → no duplicate holdings / switch | **TC-046a/b – added** (switch duplicates on re-upload were already TC-027) | Code: `NpsDuplicateUploadTest` |
| Mixed file: POP + GS + standalone | **TC-047a/b/c – added** | Code: `NpsMixedFileTest` (synthetic `SYNTHETIC_M1`) |
| State Govt (`protean-state-gs`) files regression import | **TC-048 – added** (also TC-020) | Code: `NpsStateGovtRegressionTest` |
| KFintech keywords | TC-021 | **Out of scope (decision)**, kept in the GAP list |

## 4. Test case → class map (all enabled unless stated)

| Class | TCs |
|---|---|
| `NpsFileUploadTest` (fast) | 001, 002, 003, 004, 007, 038, 039; disabled: 021 (out of scope), 034 (XIRR, see GAP) |
| `NpsControlImportTest` | 005, 014, 023, 044 |
| `NpsStandaloneImportTest` | 006, 009, 010, 011, 013, 016 |
| `NpsMultiStandaloneImportTest` | 012 |
| `NpsMixedFileTest` | 047a, 047b, 047c |
| `NpsMnfWithContributionsTest` | 015, 017, 018, 019, 041 |
| `NpsMnfNoContributionsTest` | 040 |
| `NpsStateGovtRegressionTest` | 020, 048 |
| `NpsDuplicateUploadTest` | 046a, 046b |
| `NpsCorruptFileTest` | 008a, 008b |
| `NpsReturnsHeaderTest` | 043a, 043b |
| `NpsPopToGsSwitchTest` | 022, 028, 029, 030, 031, 032, 033, 035, 036, 037 |
| `NpsPopToGsMatchingTest` | 042a, 042b |
| `NpsNarrationPlusSwitchTest` | 026a, 026b |
| `NpsPopWithoutMatchingGsTest` | 045a, 045b |
| `NpsPopToGsNegativeTest` | 024, 025, 027 |

Synthetic files used (all fake identity): `synthetic/` (A, B HDFC-E, N/S/M/P in `synthetic/v3/`) and `synthetic/v2/` (A1/A2, B1–B3, C0–C3).

## 5. Summary

| Total AC | Covered by real tests | Placeholder (disabled test only) | Gap (no executable coverage) |
|---|---|---|---|
| **13** (12 PRD criteria; AC-06d split into d1/d2) | **11** (AC-01, 02, 03, 04a, 04b, 05, 06a, 06b, 06c, 06d1, 06e) | **2** (AC-06d2 XIRR – TC-034; AC-07 KFintech – TC-021) | **2** – the same two: AC-06d2 (missing reference / XIRR not shown in the UI) and AC-07 (**out of scope by decision**) |
