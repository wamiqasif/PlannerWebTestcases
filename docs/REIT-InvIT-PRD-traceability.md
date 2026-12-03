# PRD: REITs inclusion in top holdings + Equity Concentration rectification
Source: https://docs.google.com/document/d/1XU197WXM7H0sygEeBMoHvXxvO_gxjHJ0e1DImGQp-9Y (v1.0, 02-09-2026, owner Shruti Agarwal)
Platforms: VRO web, VRO App, Advisor web, Advisor App. (Fund/SIF details page + Portfolio tracker)
Decision: REITs are NOT counted as equity; shown separately.

## Requirements (R) -> test IDs (TC-<RFCID>-NNN, RFCID TBD)
| ID | Requirement | Status |
|----|-------------|--------|
| R1 | Asset class "Real Estate" renamed "REITs & InvITs" (DB + front-end, Asset Allocation on fund pages) | todo |
| R2 | Portfolio tracker: REIT/InvIT holdings bucket renamed "Alternatives" -> "REITs & InvITs" | todo |
| R3 | "Top REITs & InvITs Holdings" table shown only if fund/SIF combined REIT+InvIT exposure >= 20% | todo |
| R3a | Exactly 20% -> shown; 19.99% -> hidden; 0% -> hidden | todo |
| R4 | Equity fund/SIF order: Top Equity, then Top REITs & InvITs | todo |
| R5 | Debt fund/SIF: no change, only Top Debt Holdings (no REIT table even if >=20%) | todo |
| R6 | Hybrid order: Top Equity, Top Debt, Top REITs & InvITs | todo |
| R7 | Commodity fund: no change, Top Commodity Holdings only | todo |
| R8 | REIT table format identical to Top Equity Holdings (columns, sort, % etc.) | todo |
| R9 | Each Top Holding table has only its own asset class (REITs must NOT appear in Top Debt Holdings) | todo |
| R10 | For MF holdings (fund-of-fund / portfolio), classify Equity vs Debt by the fund's primary category | todo |
| R11 | Portfolio Analysis: REITs & InvITs excluded from "Debt Credit Rating" | todo |
| R12 | Portfolio Analysis: REITs & InvITs excluded from "See Debt Investments" | todo |
| R13 | REITs/InvITs do not appear under Analysis tab / Asset Allocation card (no new card) | todo |
| R14 | Equity Concentration Top 10 / Top 5 Stocks: count Equity shares + Futures>0 + Foreign equity shares | todo |
| R15 | Equity Concentration: new "Category" column (avg of that field across all funds in category), like Debt Concentration | todo |
| R16 | Hybrid pages Equity Concentration structure == Equity pages (no "Number of bonds", "Average Maturity") | todo |
| R17 | All of the above on VRO, App, Advisor web, Advisor App (+ SIF pages) | todo |
| R18 | PRD comments: user's portfolio analysis impact (equity & debt holdings) added; "change at all places" (not only screenshot areas) -> grep every label occurrence (Real Estate/Alternatives) | todo |

## Negative / regression
- REIT not counted in equity %, equity concentration, equity market-cap split.
- Debt fund with REIT holding: REIT absent from Top Debt Holdings.
- Fund with no REIT: no empty table/heading.
- Pure-equity funds: Top 10/5 numbers change only by futures/foreign inclusion.
- Old label "Real Estate"/"Alternatives"(for REITs) appears nowhere (page, tooltip, chart legend, filters, download/export).
- Category average with funds lacking data (null) not treated as 0.

## Open questions for PRD owner
1. Does ">=20%" use REIT+InvIT combined % of net assets?  Is SIF same threshold?
2. Futures>0: long only? exact definition and how counted in Top 10.
3. Category figure rounding / which funds make the "category".
4. Do other "Alternatives" items (gold, etc.) keep the name?
5. Marketing sign-off pending.

## Automation status (REITSInvitsTest + REITSInvitsPage, 2026-12-03)
Run: `mvn test -Dsurefire.suiteXmlFiles=src/test/resources/rfc-reits-invits.xml -Dheadless=true` (also registered in testng.xml). Read-only.
| Req | Test IDs | Result on QA2 |
|---|---|---|
| R1 | TC-REIT-001..003 | pass |
| R2, R18 | 004..007 | pass |
| R3 / R3a | 008, 011, 012, 013 (+009, 010 findings); 014, 015 disabled (no 20.00 / 19.99 % fund) | 009 Motilal idx (60 %) and 010 Mahindra FoF (99 %) FAIL: no REIT table |
| R4 | 016 | pass |
| R5 | 017; 018 disabled (no debt fund >= 20 %) | pass |
| R6 | 019; 020 disabled (no hybrid >= 20 %) | pass |
| R7 | 021 | pass |
| R8 | 022..024 | pass |
| R9 | 025, 026 | pass |
| R10 | 027 | pass |
| R11 | 028, 029 | pass |
| R12 | 030, 031 | 030 FAIL: "Knowledge Realty Trust" (Real Estate Investment Trusts) listed in See Debt Investments |
| R13 | 029, 032 | pass |
| R14 | 033 | pass |
| R15 | 034 | pass |
| R16 | 035, 037, 038 pass; 036 FAIL (hybrid label "Top 10 Holdings" vs equity "Top 10 Stocks") | |
| R17 | 039 (Advisor web); 040 VRO web, 041 VRO App, 042 Advisor App, 043 SIF disabled | |
