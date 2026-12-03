# NPS synthetic test files (PRD #36944) — all SYNTHETIC, masked identities

Format copied from real Protean (NSDL) CSV statements. NAVs are real HDFC NAVs from the sample
statements, except Feb-2026 and Mar-2026 contributions in B1 (approximated).
Fake PRANs 110999000xxx, fake names. Upload only on QA.

## A — Standalone scheme (TC-009 to 013, 016)
Base: 2026-27.csv (HDFC E/C/G POP). May–Jul contributions split 75/5/20 to E/C/G;
Aug contribution (27,652) goes 100% to a standalone scheme (as in naik.pdf, Equity Advantage Fund).
| File | Standalone scheme name |
|---|---|
| SYNTH_A1_..._kfintech_style_name.csv | NPS TRUST A/C - HDFC PF NPS EQUITY ADVANTAGE FUND - TIER I |
| SYNTH_A2_..._protean_style_name.csv | NPS TRUST A/C HDFC PENSION FUND MANAGEMENT LIMITED NPS EQUITY ADVANTAGE FUND - TIER I GS |
Expected (PRD): standalone holding imported as a separate entry with 100% contribution, not ignored
even though E+C+G (100%) + standalone (100%) > 100%. E/C/G holdings unaffected.
If both fail with "unknown scheme" -> ask dev for the exact standalone scheme name in the scheme master.

## B — POP->GS auto-switch (REQ-07 to 11, TC-022, 024–037)
Upload B1 first, then B2 (or B3) on the SAME clean investor. Same PRAN 110999000201.
| File | Content |
|---|---|
| SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv | POP E/C/G, Apr-2025..Mar-2026, closing 31-Mar-2026: E 10975.3449, C 1319.8267, G 4903.9878 |
| SYNTH_B2_..._with_POP_zero_sections.csv | FY26-27: POP sections opening 0 / closing 0; GS opening = same units; contributions on GS. No Multi-NAV narration |
| SYNTH_B3_..._GS_only_no_POP_sections.csv | Same as B2 but POP sections absent |
Expected after B1 + B2 (PRD): Scheme Preference Change dated 31-Mar-2026 POP -> GS for each of E/C/G;
POP closes at 0.0000; debit and credit use POP NAV of that date (E 49.5635, C 29.9399, G 27.6140);
holding value unchanged by the switch; switch not counted as contribution/withdrawal; XIRR unaffected;
later contributions use GS NAV. Test B3 on a fresh investor to see if behaviour differs.

## C — B-1 root cause isolation (one change each vs the failing file 20260506_093019…)
| File | Only change | If this imports, cause is |
|---|---|---|
| SYNTH_C0_B1_masked_original.csv | none (masked) | control, should FAIL like B-1 |
| SYNTH_C1_B1_without_No_row.csv | removed the "No," row in Contribution section | parser fails on "No," (no contributions) |
| SYNTH_C2_B1_LIC_G_replaced_by_HDFC_G.csv | LIC Scheme G POP/GS -> HDFC Scheme G | LIC G (GS) not mapped / LIC POP name without "NPS TRUST" prefix |
| SYNTH_C3_B1_without_withdrawal_rows.csv | removed "Withdrawal for Ack id" rows (closings adjusted) | withdrawal rows after MNF credit |
Note: in the original file the LIC POP section name has no "NPS TRUST" prefix ("LIC PENSION FUND SCHEME G - TIER I POP").
