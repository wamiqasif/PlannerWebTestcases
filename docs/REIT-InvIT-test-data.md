# REIT/InvIT PRD - test data (QA env advisorqa2.valueresearch.in), created 2026-12-03

## Investors (verified labels: MFs cannot be added manually, only REIT/InvIT/PPF/SGB/Bond)
| Label | id | Direct REIT/InvIT added |
|---|---|---|
| Vikas Vardhan | 89660731 | Embassy Office Parks REIT x1000, Mindspace Business Parks REIT x500, IRB Infrastructure Trust (InvIT) x20000 |
| Vinit Sharma | 89660287 | Embassy Office Parks REIT x200 (+ existing MFs) |
| Manish Khatri | 89660304 | Brookfield India REIT x300 (+ existing 4 MF, NPS) |
| Synthetic Test User | 89660729 | Powergrid InvIT x2000 (+ NPS) |
| Wamiq Azeem Asif | 89660276 | untouched (protected NPS control) |

## Old labels (unverified; hold many MFs already)
My Investment - 1 (89660279: 32 MF, 48 stocks, 2 REIT), - 2 (89660280: 20 MF), - 3 (89660281: 72 MF), - 5 (89660283: 53 MF)

## Fund REIT/InvIT exposure (API /api/funds/asset-allocation-chart/<id>), scanned over 151 funds held in the above
API already labels the class "REITs & InvITs" on QA2 (R1 check).
| fund id | fund | REIT % | type |
|---|---|---|---|
| 395 | HDFC Dynamic Term Fund Reg | 10.16 | Debt |
| 25074 | HDFC Credit Risk Fund Reg | 8.25 | Debt |
| 29947 | ABSL Credit Risk Dir | 7.20 | Debt |
| 19701 | Parag Parikh Flexi Cap Dir | 5.90 | Equity |
| 40105 | Parag Parikh ELSS Dir | 5.31 | Equity |
| 3906 | ICICI Pru Balanced Advantage | 3.71 | Hybrid |
| 210 | Tata Children's Fund Reg | 2.03 | Hybrid/Equity |
| 686 | ICICI Pru Aggressive Hybrid | 1.82 | Hybrid |
| 16021 | HDFC Focused Dir | 1.78 | Equity |
| 16055 | HDFC Balanced Advantage Dir | 1.61 | Hybrid |
| 2138 / 15920 | UTI Mid Cap Reg / Dir | 1.26 | Equity |
| 2668 | HDFC Aggressive Hybrid Reg | 0.83 | Hybrid |
| 16453 | HDFC Conservative Hybrid Dir | 0.79 | Hybrid |
| 37991 | Tata Small Cap Dir | 0.09 | Equity |
| 17381 | Quant ELSS Dir | 0 (row present, 0%) | Equity |
Other categories present in held set: Commodity (e.g. 44662 Groww Gold ETF FoF), arbitrage (2882), liquid, gilt.

## GAP
No held fund has REIT/InvIT >= 20% (max 10.16%). Need funds >=20% (and ~19.99/20.00 boundary) from the wider universe - not found yet.

## User-provided >=20% REIT funds (added 2026-12-03 to old label "My Investment - 2", id 89660280, via MF "Manual entry" tab)
| Fund | VRO ids (Reg / Direct) | REIT % (QA2 asset-allocation API) | Added |
|---|---|---|---|
| WhiteOak Capital Dividend Yield | 46150 / 46152 | 64.65 (Equity 5.66, Debt 10.92, Cash 18.77) | Direct-G, Rs 1,00,000, folio TESTFOLIO1 |
| Franklin India Dividend Yield | 3280 / 16782 | 10.20 (Equity 85.87, Cash 3.94) -- BELOW 20% | Direct-G, Rs 1,00,000, folio TESTFOLIO2 |
Use: WhiteOak = positive R3 case; Franklin = negative (<20%, table must be hidden). Boundary 20.00/19.99 still missing.
MF manual add path (old labels only): /my-investments/uploads/?label-ids=<id>&tab=funds&tab_form=funds_manual -> "Manual entry" tab.
| Edelweiss Nifty REITs & Realty Index | 46140 / 46142 | 60.07 (Equity 39.5, Debt 0.27, Cash 0.16) | Direct-G, Rs 1,00,000, folio TESTFOLIO3 (label 89660280) |
Edelweiss Technology Fund (44120/44122): REIT 0% -> negative case, already held in label 89660283.
Lead: VRO story 230294 "REIT funds India: five new launches" (Aug-Oct 2026) lists 5 REIT-focused funds - candidates for more >=20% data.

## More REIT funds added to label 89660280 (Direct-G, Rs 1,00,000 each) - total MF count now 26
| Fund | VRO ids | REIT % (QA2 API) | Folio |
|---|---|---|---|
| Motilal Oswal Nifty REITs & Realty Index | 46320 / 46321 | 60.15 (Equity 39.56) | TESTFOLIO4 |
| HDFC BSE REITs & Commercial Real Estate Index | 46303 / 46305 | 65.52 (Equity 33.98) | TESTFOLIO5 |
| Mahindra Manulife Asia Pacific REITs FoF | 41762 (Dir) | 99.46 (Cash 0.54) - pure REIT, no equity/debt | TESTFOLIO6 |
NOT added: Navi Nifty REITs & Realty Index (46271/46272) - QA2 shows 0% REIT (Equity 39.4, Cash 60.6) -> use as negative case (candidate).
Final >=20% set in label 89660280: WhiteOak DY 64.65, Edelweiss REITs&Realty 60.07, Motilal 60.15, HDFC BSE 65.52, Mahindra FoF 99.46. <20%: Franklin DY 10.2.
Tip for automation: MF manual-entry autocomplete needs box.fill('') before typing; query 'REITS' lists all REIT funds; wait for "Recorded investment" confirmation before navigating.
