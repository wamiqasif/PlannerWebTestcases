# RFC #36944 – NPS Import correction: status summary

Updated: 2026-11-30 · Scope: NSDL (Protean) import only (KFintech out of scope) · Environment: advisorqa2 (QA2), suite account, label 89660276 (clean investor for POP→GS tests: label 89660731, investor "wamiq", PAN CCZPA7818B)

Automation: `NpsFileUploadTest` (group `fast`, suite `rfc-36944-fast.xml`, 1:33 min) and the three import classes (group `import`, suite `rfc-36944-import.xml`, 8:40 min). Docs: test-cases.md, locators.md, bugs.md.

## Summary

| Pass | Fail | Skipped | Blocked | Total |
|---|---|---|---|---|
| 23 | 26 | 1 | 1 | 51 |

Headline (2026-12-01, after the coverage audit): every PRD acceptance criterion except XIRR (TC-034, no value shown in the UI / no reference) and the out-of-scope KFintech rule (TC-021) now has an enabled test with real assertions (see coverage.md). Failures are product behaviour (B-1 ACTIVE CHOICE files, B-3, B-4, B-9, B-10, candidate C-1 standalone); the tests that pass include split/duplicate/State Govt regression, header-vs-table returns and graceful rejection of corrupt files.

## Test cases

Owner = who has to act to unblock or fix (Me = automation/QA, PM, Dev).

| TC | REQ | Title | Status | Blocker / reason | Owner |
|---|---|---|---|---|---|
| TC-36944-001 | REQ-14 | NPS upload page loads, NSDL widget usable | Pass | – | – |
| TC-36944-002 | REQ-14 | Logged-out visitor redirected to login/subscribe (interim expectation) | Pass | B-7 PM confirmation pending (does not block the test) | PM |
| TC-36944-003 | REQ-14 | Free user can upload | Pass | Free-plan suite account chooses an NSDL file and the Upload button becomes enabled (3 real assertions) | – |
| TC-36944-004 | REQ-14 | Premium user can open NPS upload | Pass | 2026-12-01 final run: premium login in an isolated browser OK, NPS dropdown and NSDL dropzone visible (3 real assertions) | – |
| TC-36944-005 | REQ-13 | Valid NSDL file (no narrations) imports | Pass | Not a product bug (script issue corrected 2026-12-01): each holding is matched by SCHEME NAME (C, E, G of 2026-27.csv, PRAN 110145633862) and its own closing units are compared (C 1,424.2742, E 11,865.0057, G 5,349.6847); no holding count is asserted any more. Run: SUCCESS in 57 s, 7 real assertions | – |
| TC-36944-006 | REQ-13 | NSDL file in new MSF format imports | Fail | Standalone file imports PARTIAL (standalone skipped): candidate C-1 | Dev |
| TC-36944-007 | REQ-13 | Unsupported file type rejected with clear message | Pass | – | – |
| TC-36944-008 | REQ-13 | Empty/corrupt NSDL file rejected gracefully | Pass | Empty and truncated .csv are rejected gracefully (inline error or FAILED), nothing imported (008a, 008b) | – |
| TC-36944-009 | REQ-01 | Standalone holding kept when total > 100% | Fail | Standalone holding dropped (C-1) | Dev |
| TC-36944-010 | REQ-01 | Total > 100% does not fail import | Fail | Over-100% file imports PARTIAL, not SUCCESS (C-1) | Dev |
| TC-36944-011 | REQ-02 | Standalone shown separately at 100% contribution | Fail | No standalone holding imported (C-1) | Dev |
| TC-36944-012 | REQ-02 | Multiple standalone holdings each separate at 100% | Fail | Neither standalone scheme imported as its own holding (C-1) | Dev |
| TC-36944-013 | REQ-03 | E/C/G split kept next to a standalone holding | Pass | E/C/G keep the 75/5/20 split and closing units next to the standalone (9 real assertions) | – |
| TC-36944-014 | REQ-03 | Split-only file unchanged | Pass | Per-date contributions of E+C+G equal the statement totals (16 real assertions) | – |
| TC-36944-015 | REQ-04 | Pre-MNF schemes shown with POP suffix | Fail | Bug B-4 (confirmed by PM) | Dev |
| TC-36944-016 | REQ-04 | Standalone/new schemes have no POP suffix | Fail | No standalone holding exists to check (C-1) | Dev |
| TC-36944-017 | REQ-05 | Debit narration → Scheme Preference Change Out | Fail | Bugs B-3 / B-4 (no POP holding, no Out entry) | Dev |
| TC-36944-018 | REQ-06 | Credit narration → Scheme Preference Change In | Pass | – | – |
| TC-36944-019 | REQ-05/06 | POP debit units equal GS credit units | Fail | Bugs B-3 / B-4 (no debit leg stored) | Dev |
| TC-36944-020 | REQ-05/06 | Ordinary debit/credit narrations are not SPC | Pass | State Govt ordinary narrations are not Scheme Pref Change (7 real assertions) | – |
| TC-36944-021 | REQ-12 | Keyword case-insensitivity | Skipped | Out of scope: KFintech-only rule (decided by requester) | – |
| TC-36944-022 | REQ-07 | Auto SPC dated 31-Mar-2026 POP→GS | Fail | Bug B-9, re-run with the stale-card fix: both imports SUCCESS, but 0 'Scheme Pref Change' rows dated 31-Mar-2026 (2 real assertions) | Dev |
| TC-36944-023 | REQ-07 | No auto SPC when POP opening on 1-Apr is not 0 | Pass | Final run: 19 real assertions, no Scheme Pref Change row on any imported holding | – |
| TC-36944-024 | REQ-07 | No auto SPC without closing balance on 31-Mar | Pass | Negative check – meaningful only once TC-022 passes (no switch exists at all) | – |
| TC-36944-025 | REQ-07 | No auto SPC when GS opening is 0 | Pass | Re-run 2026-12-01 with the 8-min limit: imports finished in 93 s and 98 s. Negative check – meaningful only once TC-022 passes (no switch exists at all) | – |
| TC-36944-026 | REQ-07 | No duplicate SPC when narrations also exist | Fail | Bug B-10: with narrations + switch conditions the credit is 'NAV Migration Credit' and units double (026a/b); own-PRAN files, Life Cycle header also tested | Dev |
| TC-36944-027 | REQ-07 | Re-upload adds no second synthetic SPC | Pass | Negative check – meaningful only once TC-022 passes; run may have been touched by the late import 99587 | – |
| TC-36944-028 | REQ-08 | Full POP units debited, POP closes at 0.0000 | Fail | Bug B-4/B-9: no POP holding exists (only 'HDFC Pension Fund - Scheme E - TIER I'), so POP cannot close at 0.0000 | Dev |
| TC-36944-029 | REQ-08 | Same units credited to matching GS scheme | Fail | Bug B-9: no SPC credit of 1,000.0000 units on 31-Mar-2026 | Dev |
| TC-36944-030 | REQ-09 | Debit/credit use POP NAV of 31-Mar-2026 | Fail | Bug B-9: SPC legs missing, NAV not verifiable | Dev |
| TC-36944-031 | REQ-09 | GS starting NAV equals POP NAV | Fail | Bug B-9: no SPC credit, GS starting NAV not verifiable | Dev |
| TC-36944-032 | REQ-10 | Holding value unchanged by the switch | Fail | Bug B-9: SPC legs missing (open question OQ-1 on cost basis is separate) | Dev |
| TC-36944-033 | REQ-10 | Switch not counted in contributions/withdrawals | Fail | Bug B-9: GS opening balance (1,000 units, ₹49,563.50) is imported as an 'Investment in NPS' and counted as a contribution | Dev |
| TC-36944-034 | REQ-10 | XIRR unaffected by the switch | Blocked | Same as TC-022 and needs a reference XIRR calculation | PM/Dev |
| TC-36944-035 | REQ-11 | Post-switch units = amount / GS NAV | Pass | Post-switch contribution units = amount / NAV (169.9856 = 9,096.00 / 53.5104) | – |
| TC-36944-036 | REQ-11 | No post-switch transactions on POP scheme | Fail | Bug B-4: no POP holding exists to check | Dev |
| TC-36944-037 | REQ-08/09 | 4-decimal precision, POP exactly 0.0000 | Fail | Bug B-4: no POP holding exists to check 0.0000 precision | Dev |
| TC-36944-038 | REQ-13 | Upload widget fits at 375px | Pass | – | – |
| TC-36944-039 | REQ-13 | Failure message is user friendly | Pass | – | – |
| TC-36944-040 | REQ-05/06/13 | Multi-NAV file without contributions imports | Pass | B-1 file now imports PARTIAL ("2 NPS", 52–82 s) in the latest runs, so the 'not FAILED' assertion passes; earlier the file and its masked copy C0 FAILED – behaviour is intermittent or changed on QA2; the import is still partial (no POP holdings) | Dev (confirm B-1) |
| TC-36944-042 | REQ-07/08 | Auto POP→GS switch only into the matching GS scheme (same fund manager + same E/C/G type) | Fail | Bug B-9: no switch, so no per-scheme matching can be shown (042a/b) | Dev |
| TC-36944-041 | REQ-04/05 | Display investments ON: POP holdings with POP suffix and SPC Out | Fail | Bug B-4 (confirmed by PM): 0 POP holdings instead of 3 | Dev |
| TC-36944-043a/b | REQ-10 | Header "All-Time Returns" equals NPS table "Total Return" (control file / switch files) | Pass | Run 2026-12-01 on the clean investor: control file header ₹+1.15 Lakh = table 1,14,668; switch files header ₹+1.05 Lakh = table 1,05,392 (within the header's 0.005 Lakh rounding), 1 real assertion each | – |
| TC-36944-044 | REQ-04 | Active POP holdings carry the POP suffix | Fail | Bug B-4 family: names are plain ("… Scheme E - TIER I") | Dev |
| TC-36944-045a | REQ-07/08 | POP scheme without matching GS: matched schemes (E, C) are switched | Fail | Bug B-9: no switch at all | Dev |
| TC-36944-045b | REQ-07/08 | POP scheme without matching GS (G) is not moved elsewhere and keeps its units | Pass | G stays at 4,903.9878, no cross credit (partly vacuous while no switch exists); message when no GS exists = OQ-3 | – |
| TC-36944-046a/b | REQ-13 | Same file twice: no duplicate holdings / transactions | Pass | One holding per scheme, 5 rows each, units unchanged | – |
| TC-36944-047a | REQ-01/02 | Mixed file: standalone imported separately | Fail | Candidate C-1 (standalone skipped, PARTIAL) | Dev |
| TC-36944-047b | REQ-06 | Mixed file: GS credit imported as Scheme Pref Change In, units not doubled | Fail | Bug B-10: "NAV Migration Credit", units doubled | Dev |
| TC-36944-047c | REQ-04 | Mixed file: active POP scheme keeps the POP suffix | Fail | Bug B-4 family | Dev |
| TC-36944-048 | REQ-13 | State Govt files (FY25-26 + FY26-27) import | Pass | Both SUCCESS, closing units match | – |

## Bugs

| ID | Title | Severity | Status | Owner | Automated repro |
|---|---|---|---|---|---|
| B-1 | Multi-NAV NSDL file without contributions fails to import (ids 99533, 99559, 99562). Hypothesis: LIC Scheme G "GS" scheme not mapped – every failing file contains it | High | Open – needs dev log | Dev | TC-040 |
| B-2 | Failed import shows "Your file is under process…" and no reason | Medium | Open | Dev | – |
| B-3 | Multi-NAV file imports as PARTIAL, debit leg of the switch not stored, nothing says what was skipped | Medium | Open | Dev | TC-017, TC-019 |
| B-4 | POP holdings (with "POP" suffix) and their Scheme Preference Change (Out) not shown even with "Display investments" = Display | High | **Confirmed by PM** – open | Dev | TC-041, TC-015, TC-017 |
| B-9 | No automatic POP→GS Scheme Preference Change dated 31-Mar-2026 when POP opening=0 on 1-Apr, closing balance existed on 31-Mar and GS opening>0; GS opening balance imported as a normal "Investment" (cost inflated); no POP holding. Evidence: clean investor label 89660731, synthetic HDFC-E pair | High | Open – confirm with a real file pair | Dev | TC-022, 028–033, 036, 037 |
| B-8 | NSDL widget says XLS/XLSX only but CSV is accepted | Low | Open | Dev/PM | TC-001 documents behaviour |
| C-1 | Standalone scheme skipped silently – both name styles tried (v2 A1 id 99600, A2 id 99601: PARTIAL, standalone + Aug contribution missing) | – | Candidate – dev must give the exact scheme name from the scheme master | Dev | TC-009 (blocked) |
| C-2 | POP→GS auto-switch not validated | – | Promoted to B-9 (validated on the clean investor with synthetic files) | – | – |
| C-4 | Import latency: id 99560 exceeded 4 min, id 99587 exceeded 6 min (362 s, later SUCCESS); typical 42–115 s. TC-025 re-run with 8-min limit: 93 s / 98 s; id 99604 took >486 s (later SUCCESS, 80 s earlier the same day) | Low | Observation – timeout now 8 min, slow imports are logged; not reproduced on re-run | Dev | TC-005, TC-025 |
| B-5 | GS cost basis after switch (cost 16,008 vs value 3,42,252) | – | **Not a bug – open question OQ-1** | PM | – |
| B-7 | Logged-out visitor redirected to subscribe page | – | **Pending PM** | PM | TC-002 |

## Open questions

| # | Question | Needed from | Impact |
|---|---|---|---|
| B-7 | Is it intended that a logged-out visitor is redirected to the subscribe page (current behaviour) instead of being able to use NPS upload (Q-07 answer "all user types can use and see")? | PM | TC-002 expectation (currently the interim "redirect") |
| OQ-1 | After the switch, should the GS scheme's cost basis carry forward the POP cost? (QA2 shows GS cost 16,008 vs value 3,42,252.) | PM | TC-032–034, cost/return display |
| XIRR | A reference XIRR calculation (expected value) for a file before/after the POP→GS switch | PM/Dev | TC-034 can only be written with it |
| ~~Q-03~~ | **Resolved (PM, 2026-12-01):** a duplicate switch must not be created – the POP→GS switch is part of the Multi-NAV framework itself; if the narrations already show the switch, the auto-switch must not be added again. | – | TC-026 expected updated: one Scheme Preference Change per scheme, units not doubled |
| ~~Q-04~~ | **Resolved (PM, 2026-12-01):** the auto-switch happens within the same fund manager and the same scheme type (POP E → GS E, C → C, G → G). | – | New TC-042; TC-022 / 029 match rule |
| OQ-3 | **If the matching GS scheme (same fund manager and scheme type) is not in the file for a POP scheme, what is the expected behaviour?** (no switch and POP units stay / switch to another GS / import flagged / message shown) | PM/Dev | A TC next to TC-042 once answered |
| Env | Clean investor in use: name "wamiq", label-ids=89660731, PAN CCZPA7818B (QA only). All POP→GS imports ran there and were fully cleaned up; setting "Display investments" restored to Hide | – (resolved) | – |
| Env | ~~Premium credentials~~ – resolved 2026-11-30, TC-004 passes. Note: with `BASIC_AUTH_USER/PASS` set, browser start-up used to fail (Selenium 4.27 has no DevTools implementation for Chrome 156); Basic Auth registration is now non-fatal (warning only) | – | – |

## Environment notes for the lead
- **Data left on QA for the B-9 investigation (2026-12-01):** clean label 89660731 (investor id 87683729, now named "SYNTHETIC TEST USER") holds nps_holding_id 17746954 (imports 99634/99635). Delete it (transactions page → "Delete investment") once dev has looked, before the next suite run – otherwise new imports merge into it and the clean-investor results change.
- **Never run two NPS suites at once on this account.** On 2026-12-01 two runs overlapped (reports created 6 s apart); one run's cleanup deleted the other run's imports (holdings 17746911–16), baselines were wrong and pages were left half-loaded. The suite now takes a file lock (`rfc-36944-nps-account.lock` in the temp folder) and a second run fails fast. Cleanup only deletes ids that are newer than every holding that existed before the scenario.
- Headed Chrome in a background window left the NPS panel semi-transparent (mid fade-in) and the CRA dropdown "not visible"; the dropdown wait is 30 s + one reload and failures save a screenshot, page source and a diagnosis. Not seen in headless single runs.
- Importing a file renames the investor to the name in the file (clean investor "wamiq" shows as "TEST SUBSCRIBER POPGS" after the synthetic imports).
- The suite account's investor "Wamiq Azeem Asif" (label 89660276) already has HDFC E/C/G NPS history; imports into it merge with those holdings. Cleanup deletes only the new holding ids.
- notes.md label 89660240 belongs to a different account; with the suite account the upload fails with "Either pan or investor is required".
- Playwright MCP browser: cannot be logged in with the suite credentials without exposing them in a tool call (cookie transfer does not authenticate); live checks use an env-based Playwright script.
