# REITs & InvITs PRD - bugs (QA2, latest run 2026-12-08 17:38 IST; earlier run 2026-12-04 17:24 IST)
Source: REITSInvitsTest (45 test cases TC-REIT-001..045, 140 runs because data providers repeat a case per fund). Google doc "ReitsBug" holds the original report and the PM answers.
Re-run: `mvn test -Dsurefire.suiteXmlFiles=src/test/resources/rfc-reits-invits.xml -Dheadless=true` (ENV_USERNAME / ENV_PASSWORD must be exported).

## Latest run (2026-12-08, reports/RFC_Execution_Report_20261208_173836.html)
132 entries: **126 pass, 6 fail**. Failures: TC-009 and TC-011[46321] (BUG-1), TC-044 x3 and TC-045 (BUG-5). TC-030 (BUG-3) passed in this run. All 6 failures are product defects, none are test issues.

## Result of the 2026-12-04 run
140 runs: **125 pass, 7 fail, 0 errors, 8 skipped** (the 8 are disabled on purpose: TC-014/015/018/020 per PM Q10, TC-040 VRO web host unknown, TC-041/042 mobile apps, TC-043 no SIF holds REITs per PM Q9).
TC-029 / TC-031 (REIT-only portfolio) passed again, so the earlier failure was test-data pollution on label 89660731, not a product bug.

## Open bugs (all failures of this run)
| ID | PRD | Title | Severity | Tests | Evidence |
|---|---|---|---|---|---|
| BUG-1 | R3 | Motilal Oswal Nifty REITs & Realty Index (/funds/46321/) has 60.15 % REIT but no "Top REITs & InvITs Holdings" table | High | TC-009, TC-011[46321] | Only `company-holding_table` ("Top Holdings", 9 rows) is rendered. WhiteOak (/funds/46152/) renders the REIT table. PM confirmed the data has REIT holdings, so the table must appear. |
| BUG-3 | R12 | "Knowledge Realty Trust" (Real Estate Investment Trusts, AAA, 703, 0.34) is listed in See Debt Investments | High | TC-030 | Held only through the REIT tables of funds 46142 / 46152 / 46305. PM Q5 says debt securities issued by a REIT stay in the list; PM must confirm whether this row is a REIT unit (bug) or a REIT-issued debt security (not a bug). |
| BUG-5 | R4, R7 | "Top Holdings" is not renamed to "Top Equity Holdings" / "Top Commodity Holdings" | Low | TC-044 (3 funds), TC-045 | Equity page heading is "Top Holdings" (e.g. fund 46142); gold FoF 44662 heading is "Top Holdings". PM Q6: better to rename; **PM confirmed the rename should ship (2026-12-08)**, so the tests stay failing until dev renames. |

## Closed / downgraded after PM answers
- BUG-2 (Mahindra FoF, no REIT table): not a bug, PM Q1. TC-010 asserts no REIT table and passes. The empty "Concentration" heading on that page was not covered by the PM answer.
- BUG-4 (hybrid "Top 10 Holdings"): dropped, PM Q4 accepts either wording. TC-036 passes.
- TC-029 / TC-031: pass again, earlier failure was NPS leftovers on the shared label.

## Replies to Shruti's three comments (2026-12-04)
**Q8 - "Category average of what?"**
PRD R15 adds a "Category" column to Equity Concentration (No. of Stocks, Top 10 Stocks, Top 5 Stocks, Top 3 Sectors, P/B, P/E), like Debt Concentration. The value is the average of that field across all funds in the fund's category. My question is about funds in the category that have no value for the field (null, for example no P/E): should they be left out of the average (average over funds that have data) or counted as 0? Leaving them out is what I assume and what I test (TC-034 only checks that the Category figure is filled for the numeric metrics). Please confirm. Futures above 0 = long positions only is already answered.

**Q9 - "Which QA hosts and builds should be used?"**
All executed tests ran on Advisor web only: https://advisorqa2.valueresearch.in (QA2), desktop Chrome. For the PRD's other surfaces I need: (1) the QA URL and login for VRO web (TC-040), (2) the build / TestFlight / APK of VRO App and Advisor App (TC-041/042, tested manually, Selenium cannot drive them). SIF (TC-043) is not needed now because you said no SIF holds REITs/InvITs.

**Q10 - "Can dev seed funds at exactly 20.00 % and 19.99 %, and debt/hybrid funds at 20 % or more?"**
The PRD rule is ">= 20 % combined REIT+InvIT shows the table", so the edge values 20.00 % (shown) and 19.99 % (hidden) are the cases most likely to break, plus debt funds >= 20 % (must still show only Top Debt Holdings) and hybrid funds >= 20 % (Equity, Debt, then REITs). No fund on QA2 has these values, so they can only be tested if dev seeds data. Your answer was to skip them, so TC-014/015/018/020 stay disabled and are marked "skipped per PM". Nothing more is needed unless you want them tested later.

## Still open
Marketing sign-off (Q11) pending. PM to answer: where BUG-1 "no data" was seen (steps above), BUG-3 unit vs debt security, BUG-3 unit vs debt security (TC-030 passed on 2026-12-08, re-check before filing). BUG-5 rename is confirmed, no longer open.
