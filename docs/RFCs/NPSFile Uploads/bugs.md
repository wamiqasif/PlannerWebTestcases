# RFC #36944 – NPS Import correction: defects / mismatches for Jira

Environment: `https://advisorqa2.valueresearch.in` (QA2), suite account wamiqasif+spqa@valueresearch.in (free plan), investor "Wamiq Azeem Asif" label 89660276; clean investor "wamiq" label 89660729 for the POP→GS bug (B-9). Observed 2026-11-30 / 2026-12-01.
Reporter: wamiqasif@valueresearch.in
RFC reference: #36944 "Portfolio Changes: NPS Import correction" (https://space.valueresearchonline.in/issues/36944).
Sample files: Drive folder "NPS Files – multi nav" (copies in `src/test/resources/testdata/NPS/`, contain personal data – do not attach publicly).
Automated repro: `NpsFileUploadTest` (suite `src/test/resources/rfc-36944.xml`).

Not listed here on purpose: B-5 (cost basis – open question OQ-1, not a bug), B-7 (logged-out redirect – PM confirmation pending). B-4 is now a CONFIRMED bug (section below).

---

## How to reproduce manually (applies to all bugs below)

| Item | Value |
|---|---|
| Login | https://qa.valueresearch.in/login → "Log in with password" → **wamiqasif+spqa@valueresearch.in** (password: ask the QA owner; never stored in the repo). The session is shared with advisorqa2. |
| NPS upload page, investor "Wamiq Azeem Asif" | https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660276** (B-1, B-2, B-3, B-4, B-8) |
| NPS upload page, clean investor "wamiq" (PAN CCZPA7818B, no NPS data) | https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660729** (B-9) |
| Overview (NPS holdings) | https://advisorqa2.valueresearch.in/my-investments/overview/?label-ids=<label> → tab NPS |
| Transactions of one holding | Overview → row menu (⋮ icon) → "Edit/view transactions", or `/my-investments/view-edit-transactions?label-ids=<label>&nps-holding-id=<holding id>` |
| Import | Select "Import from NSDL" in the CRA dropdown, choose the file, click "Upload NSDL XLS". Imports are asynchronous: wait 1–3 minutes (once more than 6) for the progress card to show SUCCESS / PARTIAL / FAILED. |
| Files | Real files: Drive folder "NPS Files – multi nav" (also `src/test/resources/testdata/NPS/`, git-ignored, personal data). Synthetic files: `docs/RFCs/NPSFile Uploads/synthetic/`. |
| Note | The suite account already holds HDFC Scheme C/E/G NPS holdings under "Wamiq Azeem Asif" (label 89660276); an import into a scheme it already holds is merged into the same Overview row. To remove only what you imported: open the NEW holding's transactions page → "Delete investment" (never use the row-level Remove on a merged row). |
| Setting used by B-4 / B-9 | Portfolio > Settings > **Display investments** → option "Display investments" (other option "Hide investments"); restore to "Hide investments" afterwards. |

---

## B-1 – Multi-NAV NSDL file without contributions fails to import

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in

- **Severity:** High · **RFC:** AC "Identify and read the narrations … Scheme Preference Change" (Out/In) and Reason for Change "reduce upload failures"
- **File:** `20260506_093019_89290_110163222021_4.csv` (NSDL/Protean, Tier I, ACTIVE CHOICE; 3 POP schemes + 3 GS schemes; statement date 06-May-2026)
- **Steps**
  1. Log in as **wamiqasif+spqa@valueresearch.in** (https://qa.valueresearch.in/login, password login).
  2. Open https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660276** (investor "Wamiq Azeem Asif").
  3. Select "Import from NSDL", choose the file above, click "Upload NSDL XLS".
  4. Wait for the progress card (about 1–2 minutes).
- **Expected:** Import completes (SUCCESS or PARTIAL). POP schemes get a "Scheme Pref Change – Out" (Debit of units due to Multiple NAV Framework) and GS schemes a "Scheme Pref Change – In" on 01-Apr-2026, as happens for the other Multi-NAV file.
- **Actual:** Status card shows `data-upload-status="FAILED"` ("Upload Failed"), nothing is imported (import id 99533).
- **Notes:** File has no contributions in the period and all three POP schemes close at 0.0000. Control file without narrations (`2026-27.csv`) imports (SUCCESS); the sibling Multi-NAV file `20260506_102843_82355487_110153966257_15.csv`, which has contributions, imports (PARTIAL). Needs developer log for import id 99533.
- **Root-cause isolation (2026-12-01, `synthetic/v2/` C0–C3, each uploaded alone on the clean investor, label 89660729):**

  | File | Only change vs the failing file | Result | Import id | Time |
  |---|---|---|---|---|
  | `SYNTH_C0_B1_masked_original.csv` | none (masked identity) | **FAILED** (control, reproduces B-1) | 99596 | 59 s |
  | `SYNTH_C1_B1_without_No_row.csv` | removed the "No," row of the Contribution section | **FAILED** | 99597 | 40 s |
  | `SYNTH_C2_B1_LIC_G_replaced_by_HDFC_G.csv` | LIC Scheme G POP/GS replaced by HDFC Scheme G | **FAILED** | 99598 | 35 s |
  | `SYNTH_C3_B1_without_withdrawal_rows.csv` | removed the "Withdrawal for Ack id" rows | **FAILED** | 99599 | 85 s |

  **Conclusion:** none of the three single changes makes the file import, so the cause is NOT (on its own) the "No," row, the LIC Scheme G POP/GS blocks, or the withdrawal rows. The earlier hypothesis "LIC G GS not mapped" is therefore weakened. What all failing files share and the importing sibling `…102843…csv` does not have: **no contribution rows in the period** (empty Contribution section) while three POP schemes close at 0.0000 after the Multi-NAV debit. Next isolation step (not run yet): add one contribution row to C0.
- **Update 2026-12-01 (later runs):** the original file `20260506_093019_89290_110163222021_4.csv` imported as **PARTIAL** ("2 NPS", HDFC E and C only, 52–82 s) in the 11:26 and 12:5x suite runs, while on Nov 30 and in the C0 run (10:4x) it FAILED. So the behaviour changed or is intermittent; the import is still incomplete (no POP holdings, LIC Scheme G block skipped). TC-040 therefore passes its 'not FAILED' assertion now – needs dev confirmation of the intended result.
- **ROOT-CAUSE ISOLATION (2026-12-01) – the scheme-choice line:** the masked original `SYNTH_C0_B1_masked_original.csv` (header `Scheme Choice - ACTIVE CHOICE`) FAILED (import id 99596). The **same file with only that one line changed to `Scheme Choice - Life Cycle 75 - High (15E / 55 Y)`** (`synthetic/v3/SYNTHETIC_X1_C0_with_LifeCycle_header.csv`) imports: **PARTIAL, id 99663, "Your transaction history before 01-Apr-2026 is missing. Do upload the entire NPS history for accurate NPS analysis. 3 NPS with 3 transactions"**, including the LIC Scheme G holding. So the failure depends on the ACTIVE CHOICE scheme-choice value of the Protean statement – not on the LIC G scheme, the "No," row or the withdrawal rows (C1–C3 all failed with ACTIVE CHOICE). The Life Cycle path even shows a helpful reason message, which the failing path (B-2) lacks.
- **Automated repro:** TC-36944-040 (`tc040_mnfFileWithoutContributionsImports`) – expected to FAIL while the bug exists (it passed on 2026-12-01 only because the original file imported PARTIAL in some runs).

## B-2 – Failed import shows a misleading message and no reason

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in

- **Severity:** Medium · **RFC:** Reason for Change – reduce upload failures (user-facing handling of failures)
- **File:** same as B-1 (import id 99533)
- **Steps**
  1. Reproduce B-1 (login **wamiqasif+spqa@valueresearch.in**, upload page with **label-ids=89660276**).
  2. Click "Upload Failed" on the progress card (opens `/my-investments/import-summary/?nps-file-id=<import id>`; id 99533 in the original run).
- **Expected:** Entry marked FAILED with a reason (for example "could not read scheme X") or a clear retry instruction.
- **Actual:** Entry shows status `FAILED` together with the text "Your file is under process. Please wait for sometime. We will send you the email once your report is ready." – i.e. it says the file is still processing and promises an email, although the import has already failed. No failure reason is shown.
- **Automated repro:** none yet (message text is only readable via page text; data-testid requested).

## B-3 – Multi-NAV file imports as PARTIAL without saying what was skipped

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in

- **Severity:** Medium · **RFC:** AC "Identify and read the narrations … Scheme Preference Change Out/In"
- **File:** `20260506_102843_82355487_110153966257_15.csv` (3 POP + 3 GS schemes, narrations on 01-Apr-2026, 3 contributions on 04-May-2026) – import id 99535
- **Steps**
  1. Log in as **wamiqasif+spqa@valueresearch.in** and open https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660276**.
  2. Import the file via "Import from NSDL" (as in B-1) and wait for PARTIAL.
  3. Open the import summary, then https://advisorqa2.valueresearch.in/my-investments/overview/?label-ids=89660276 → tab NPS; open "Edit/view transactions" of "HDFC Pension Fund - Scheme E - TIER I - Government (GS)".
- **Expected:** Import SUCCESS. Both legs of the switch are visible: POP "Scheme Pref Change – Out" (debit) and GS "Scheme Pref Change – In" (credit) for each of E, C, G.
- **Actual:** Status `PARTIAL`: "3 NPS with 12 transactions imported". Only the three GS holdings exist on Overview; the "Scheme Pref Change Credit" (01-Apr-2026, 42,153.4316 units, NAV 49.5635, ₹20,89,271.60) is present on GS Scheme E, but no POP holding / debit leg is visible, and the summary does not say what was skipped.
- **Automated repro:** TC-36944-017 (debit rows expected = 3) and TC-36944-019 (debit units = credit units) – expected to FAIL if the debit legs are not stored.

## B-4 – POP holdings (with "POP" suffix) and their Scheme Preference Change are not shown, even with fully sold investments displayed  ✅ CONFIRMED by PM

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in

- **Severity:** High · **RFC:** AC "All schemes existing before the implementation of the Multiple NAV Framework will be classified as **POP**, with **"POP" appended to their existing scheme names**" and AC "Identify and read the narrations and treat them as **Scheme Preference Change** – **Out:** Debit of units due to implementation of Multiple NAV Framework"
- **File:** `20260506_102843_82355487_110153966257_15.csv` (3 POP schemes closing at 0.0000 after a 01-Apr-2026 debit + 3 GS schemes with the matching credit); import id 99563 (PARTIAL, "3 NPS …")
- **Steps**
  1. Log in as **wamiqasif+spqa@valueresearch.in**. Open https://advisorqa2.valueresearch.in/my-investments/overview/?label-ids=89660276 and in Portfolio > Settings set **"Display investments" → option "Display investments"** (the other option is "Hide investments"; exact UI wording of the setting that lists fully sold investments). "Include fully sold investments in returns" is a separate setting and stays at Yes.
  2. Open https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660276**, import the file above via "Import from NSDL" and wait for the import to finish.
  3. Open the Overview of label 89660276 → tab NPS, then "Edit/view transactions" of the new holdings.
  4. Afterwards set the setting back to "Hide investments" and delete the imported holdings (see "Note" above).
- **Expected (PM):** with the setting ON the three POP holdings are listed with the "POP" suffix (for example "HDFC Pension Fund - Scheme E - TIER I POP", 0 units) and each POP holding shows its 01-Apr-2026 debit as a **Scheme Preference Change (Out)** transaction; the GS holdings show the matching Scheme Preference Change (In).
- **Actual:** only the three GS holdings are created ("HDFC Pension Fund - Scheme C/E/G - TIER I - Government (GS)"). No POP holding exists, no name carries "POP", and there is no Scheme Preference Change debit/Out transaction anywhere; the GS holdings show only the "Scheme Pref Change Credit" (E: 42,153.4316 units, NAV 49.5635, ₹20,89,271.60 on 01-Apr-2026). The same setting does show other closed holdings of the account (SBI Scheme C/E/G with "--" values), so closed holdings are displayable – the POP ones are simply not stored. Also seen with `2026-27.csv` (POP-named source): Overview and transaction heading show the plain name without "POP".
- **Related:** B-3 (PARTIAL import without the debit leg – same root cause is likely).
- **Automated repro:** TC-36944-041 (`tc041_popHoldingsVisibleWhenSoldInvestmentsDisplayed`, fails: 0 POP holdings instead of 3), plus TC-36944-015 / 017 / 019.

## B-9 – No automatic POP → GS Scheme Preference Change on 31-Mar-2026; GS opening balance imported as an "Investment"

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in

- **Severity:** High · **RFC:** AC "If the opening balance in POP is 0 as of 1 April 2026, but the user has a closing balance as of 31 March 2026 and an opening balance in the GS scheme, add a Scheme Preference Change dated 31 March 2026, changing the scheme preference from POP to GS" plus the calculation rules (full POP units debited and credited to GS, both at the POP NAV, no financial impact, switch not counted as contribution/withdrawal)
- **Environment / data:** QA2, clean investor "wamiq" (label 89660729, no NPS data before the test). Synthetic files (fake identity, HDFC Scheme E), see `docs/RFCs/NPSFile Uploads/synthetic/`:
  1. `SYNTHETIC_B1_HDFC-E_FY25-26_POP_closing_31Mar.csv` – FY25-26, closing balance 1,000.0000 units on 31-Mar-2026, NAV 49.5635
  2. `SYNTHETIC_B2_HDFC-E_FY26-27_POP_open0_GS_open_positive.csv` – FY26-27, POP block opening 0.0000 / closing 0.0000 on 1-Apr-2026, GS block opening 1,000.0000, one contribution on 04-May-2026
- **Steps**
  1. Log in as **wamiqasif+spqa@valueresearch.in**. Set Portfolio > Settings > **"Display investments" → "Display investments"**.
  2. Open https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660729** (clean investor "wamiq", PAN CCZPA7818B).
  3. "Import from NSDL" → file 1 (`SYNTHETIC_B1_…`), wait for SUCCESS; then file 2 (`SYNTHETIC_B2_…`), wait for SUCCESS.
  4. Open https://advisorqa2.valueresearch.in/my-investments/overview/?label-ids=89660729 → tab NPS → "Edit/view transactions" of the holding.
  5. Clean up: delete the holding (transactions page → "Delete investment") and restore the setting to "Hide investments".
- **Expected:** a Scheme Preference Change dated 31-Mar-2026: POP debited 1,000.0000 units and GS credited 1,000.0000 units, both at NAV 49.5635 (amount ₹49,563.50); POP holding listed with "POP" suffix closing at 0.0000; the switch not counted as a contribution.
- **Actual:** one merged holding "HDFC Pension Fund - Scheme E - TIER I" (units 1,169.9856) with only "Investment in NPS" rows: 31-Mar-2026 (183.5221 units), **01-Apr-2026 816.4779 units / ₹40,467.50 – the GS opening balance imported as a normal investment**, 04-May-2026 (169.9856). No Scheme Preference Change row, no POP holding, and the GS opening balance inflates the invested amount (sum of "Investment in NPS" amounts is ₹58,659.00 instead of the real contributions ₹18,192.00).
- **Status:** raised from the clean-investor run (2026-11-30), awaiting PM/dev confirmation.
- **Caveat:** synthetic files; the same checks should be repeated with a real FY25-26 + FY26-27 pair from PM/Dev before closing.
- **Note on the files:** the FY25-26 synthetic file must carry realistic NAVs: an earlier version with a contribution dated 15-Jan-2026 at the 31-Mar NAV failed to import (ids 99571 and others), while the same file with the contribution on 31-Mar-2026 imports – the importer seems to reject a NAV that does not match the date.
- **Re-confirmed with the v2 files (2026-12-01, `synthetic/v2/`, clean investor 89660729, Display investments = Display):** `SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv` then `SYNTH_B2_…with_POP_zero_sections.csv` (B1 id 99602 SUCCESS "3 NPS with 39 transactions", B2 id 99603 SUCCESS "3 NPS with 15 transactions") and, on a fresh clean state, B1 then `SYNTH_B3_…GS_only_no_POP_sections.csv` (B1 id 99604, B3 id 99605, both SUCCESS). **Identical outcome in both runs:** 0 "Scheme Pref Change" rows, no POP holdings, and the GS opening balance is booked on 01-Apr-2026 as an "Investment in NPS" for the difference in units: E 8,953.6078 units / ₹4,43,772.14, C 1,072.5492 units / ₹32,112.02, G 3,866.4112 units / ₹1,06,767.08 (all three schemes, not only E). So the missing POP sections in B3 make no difference. Final units match the files (E 11,865.0060, C 1,424.2744, G 5,349.6849).
- **Re-verified with the Life Cycle header (2026-12-01):** the same v2 B1 + B2 pair with `Scheme Choice - Life Cycle 75 - High (15E / 55 Y)` (`SYNTHETIC_X2_B1/B2_LifeCycle_header.csv`, ids 99664 / 99665, both SUCCESS) gives the identical result – no Scheme Pref Change row, no POP holding, GS opening booked as an Investment (E 8,953.6078 units / ₹4,43,772.14, C 1,072.5492, G 3,866.4112). So B-9 does NOT depend on the scheme-choice line.
- **Related:** B-3, B-4 (POP holdings not stored), OQ-1 (cost basis).
- **Test cases that cover this bug** (automated in `NpsPopToGsSwitchTest` and `NpsPopToGsNegativeTest`, clean investor label 89660729):

  | TC | What it checks | Result (2026-12-01) |
  |---|---|---|
  | TC-36944-022 | One Scheme Preference Change Debit (POP) and one Credit (GS) dated 31-Mar-2026 | FAIL – 0 rows |
  | TC-36944-028 | POP holding exists and closes at 0.0000 | FAIL – no POP holding |
  | TC-36944-029 | GS credited with the same 1,000.0000 units | FAIL – no credit row |
  | TC-36944-030 | Debit and credit both at POP NAV 49.5635 | FAIL – legs missing |
  | TC-36944-031 | GS starting NAV equals POP NAV | FAIL – no credit row |
  | TC-36944-032 | Debit amount equals credit amount (value unchanged) | FAIL – legs missing |
  | TC-36944-033 | Switch not counted as a contribution (sum of "Investment in NPS" = ₹18,192.00) | FAIL – ₹58,659.00 (GS opening booked as investment) |
  | TC-36944-035 | After the switch units = amount / NAV | PASS |
  | TC-36944-036 / 037 | No POP transaction after the switch / POP closes at exactly 0.0000 | FAIL – no POP holding |
  | TC-36944-024 / 025 / 027 | No switch without closing balance / with GS opening 0 / no second switch on re-upload | PASS (negative checks, only meaningful once the switch exists) |

- **For developers – data left on QA on purpose (2026-12-01, 15:47–15:59 IST):** the repro was run once more WITHOUT the automatic cleanup, so the rows exist now:
  - Label (URL parameter `label-ids`): **89660729**; investor id **87683729** (the investor was created as "wamiq"; the import renamed it to **"SYNTHETIC TEST USER"** – importing a file renames the investor to the name in the file)
  - **nps_holding_id 17746954** – "HDFC Pension Fund - Scheme E - TIER I", PRAN `110999000003`, 1,169.9856 units
  - Import ids (`/my-investments/import-summary/?nps-file-id=`): **99634** = B1 (SUCCESS, 91 s, "1 NPS with 2 transactions"), **99635** = B2 (SUCCESS, "1 NPS with 2 transactions"; took more than 480 s – see slow import below)
  - Transactions of that holding: `04-May-2026 Investment 169.9856 units ₹9,096.00`, `01-Apr-2026 Investment 816.4779 units ₹40,467.50`, `31-Mar-2026 Investment 183.5221 units ₹9,096.00`; no Scheme Preference Change.
  - **Why the query found nothing earlier:** all earlier runs were removed by the automation's cleanup right after each run, so `nps_holdings` had no row for this label at that moment. Please re-run the query now. If it still returns nothing for `label_id = 89660729`, look the data up by `nps_holding_id = 17746954` (or PRAN `110999000003`, or import id 99635) – the label id shown in the QA URL may not be the value stored in `eusr.nps_holdings.label_id`; please tell me which column to use.
  - These rows stay until I am told to delete them (they would also merge into any new import on that label).
- **Slow import (logged):** import id 99635 (`SYNTHETIC_B2_HDFC-E_FY26-27_POP_open0_GS_open_positive.csv`) was not finished after 485 s and reached SUCCESS later; the same file normally takes 42–98 s.
- **Automated repro:** `NpsPopToGsSwitchTest` TC-36944-022, 028–033, 036, 037 (all fail); TC-035 passes; negative checks TC-024, 025, 027 pass trivially.

## B-10 – Mixed file (POP scheme still active + GS Multi-NAV credit): credit imported as "NAV Migration Credit" and units are doubled

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in
- **Severity:** High (units / value wrong) · **Status:** new, raised from the TC-047 run (2026-12-01), awaiting dev confirmation · **RFC / PM:** AC "Credit of units due to implementation of Multiple NAV Framework → Scheme Preference Change In" and PM Q-03 (2026-12-01): a duplicate switch must not be created / units must not double.
- **File (synthetic, fake identity, PRAN 110999000401):** `docs/RFCs/NPSFile Uploads/synthetic/v3/SYNTHETIC_M1_mixed_POP_GS_standalone.csv` – FY26-27, POP C still **active** (opening 1,319.8267 + contributions), POP E opening 10,975.3449 with the Multi-NAV **Debit** of 10,975.3449 on 01-Apr-2026 (closes 0.0000), GS E opening 0.0000 with the matching **Credit** of 10,975.3449 plus May–Jul contributions, and a standalone "NPS EQUITY ADVANTAGE FUND".
- **Steps**
  1. Log in as **wamiqasif+spqa@valueresearch.in** (https://qa.valueresearch.in/login, password login).
  2. Open https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660276** → "Import from NSDL" → choose the file above → Upload; wait for the result (PARTIAL).
  3. Open https://advisorqa2.valueresearch.in/my-investments/overview/?label-ids=89660276 → NPS → "Edit/view transactions" of "HDFC Pension Fund - Scheme E - TIER I" (the new holding).
  4. Delete the new holding afterwards (its own transactions page → "Delete investment").
- **Expected:** the GS E credit is imported as **Scheme Preference Change In** of 10,975.3449 units; the POP debit is the matching Out; Scheme E ends with the GS closing units of the file (about 11,488.3544 after three contributions).
- **Actual:** Scheme E shows `01-Apr-2026 Investment in NPS 49.5635 10,975.3449 units ₹5,43,976.51` (the POP opening booked as a purchase), then `01-Apr-2026 **NAV Migration Credit** 49.5635 10,975.3449 units ₹5,43,976.51` (balance 21,950.6898), then the three contributions – final balance **22,463.6993 units, about double**. No "Scheme Pref Change" row. For comparison, the file `20260506_102843_…csv` (all POP schemes closing at 0.0000) imports the credit as "Scheme Pref Change Credit".
- **Same behaviour in the TC-026 scenario (PM Q-03: narrations + auto-switch conditions):** FY25-26 file closing 1,000.0000 units on 31-Mar-2026, then an FY26-27 file with the Multi-NAV debit/credit of 1,000.0000 (`SYNTHETIC_B1_HDFC-E_FY25-26_PRAN601.csv` + `SYNTHETIC_N1_narrations_plus_switch_conditions_PRAN601.csv`, own PRAN 110999000601, ids 99661/99662; and the Life Cycle-header copies `SYNTHETIC_X3_*`, ids 99666/99667): the credit is again imported as `01-Apr-2026 NAV Migration Credit 1,000.0000 units ₹49,563.50`, balance **2,169.9856 instead of 1,169.9856 – the units are doubled**, no Scheme Pref Change. Not caused by the ACTIVE CHOICE header (same result with Life Cycle).
- **Caveat:** synthetic files; please repeat with a real partially-migrated statement (one POP scheme still active) before closing.
- **Related:** B-3, B-4, B-9, PM Q-03.
- **More slow imports (2026-12-01):** id 99660 (`SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv`, clean label, started 19:35:49) was not finished after 480 s and reached SUCCESS later; typical for this file is 75–90 s. Earlier cases: ids 99560, 99587, 99604, 99635.
- **Automated repro:** TC-36944-047b (`NpsMixedFileTest.tc047b_gsSchemeHasSchemePrefChangeCredit`, fails). TC-047a (standalone dropped) and TC-047c (active POP scheme without "POP" suffix) fail in the same run.

## B-8 – NSDL widget text says XLS/XLSX only, but CSV is accepted

- **Reported by:** wamiqasif@valueresearch.in · **Test account (QA2):** wamiqasif+spqa@valueresearch.in

- **Severity:** Low (UI copy) · **RFC:** none (UX consistency)
- **Steps**
  1. Log in as **wamiqasif+spqa@valueresearch.in** and open https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&**label-ids=89660276**.
  2. Select "Import from NSDL" and read the dropzone text and the button label; then upload a `.csv` NSDL statement (for example `2026-27.csv`).
- **Expected:** Copy matches behaviour (mention CSV), or CSV is rejected.
- **Actual:** Dropzone reads "Drop your Excel file here, or click to browse – Accepted: XLS / XLSX" and the button reads "Upload NSDL XLS", but the file input has `accept=".csv,.xls,.xlsx"`, CSV statements import successfully, and the server error says "The uploaded file is not an excel or csv file. Please try again with an excel or csv file only."
- **Automated repro:** TC-36944-001 asserts the input accepts `.csv` (documents the actual behaviour).

---

## Additional evidence gathered 2026-11-30 (live runs with synthetic files)

**B-1 refinement (hypothesis for developers; superseded by the C0–C3 isolation inside B-1 – the LIC G part is weakened, see B-1):** every file that contains the pair `LIC PENSION FUND SCHEME G - TIER I POP` / `NPS TRUST A/C LIC PENSION FUND SCHEME G - TIER I GS` failed (the original B-1 file, import 99533, and my synthetic LIC-G B2 with correct NAV, import 99544), whereas every file whose GS blocks are HDFC E/C/G imported (SUCCESS/PARTIAL). A LIC-only FY25-26 file without GS imports fine (99541/99543). Suggests the LIC Scheme G GS scheme is not resolved by the importer.

### Candidates that need a REAL file before they can be filed as bugs
- **C-1 (REQ-01/02):** a scheme block that is not E/C/G ("NPS TRUST A/C - HDFC PF NPS EQUITY ADVANTAGE FUND - TIER I", synthetic) was silently skipped; status PARTIAL "3 NPS with 6 transactions" without naming the skipped scheme. **v2 check (2026-12-01):** both naming styles were tried – `SYNTH_A1` (KFintech-style name, id 99600) and `SYNTH_A2` (Protean-style name "…HDFC PENSION FUND MANAGEMENT LIMITED NPS EQUITY ADVANTAGE FUND - TIER I GS", id 99601) – both PARTIAL "3 NPS with 12 transactions": E/C/G imported correctly, the standalone scheme and its 27,652 August contribution were skipped silently. Next step per the v2 README: ask dev for the exact standalone scheme name in the scheme master. If a real standalone scheme behaves the same, REQ-01 ("do not exclude standalone holdings") is not met.
- ~~C-2 (REQ-07)~~ → validated on the clean investor and logged as bug **B-9** (synthetic files; confirm with real files).
- ~~C-3 (REQ-04 / B-4)~~ → promoted to confirmed bug **B-4** below (PM confirmed 2026-11-30).

Not defects: Overview merges a newly imported holding into an existing holding of the same scheme (one row with two holding ids); the suite account is a different account from the one that owns label 89660240 in notes.md.

## Phase 4 run notes (2026-11-30)

- **Slow import observation (rule: log every import above 6 minutes with id and time; the test limit is now 6 minutes and the log line `SLOW IMPORT: import id … after …s` is written automatically):** imports above 6 minutes so far: **id 99587** (`SYNTHETIC_B1_HDFC-E_FY25-26_POP_closing_31Mar.csv`, clean investor) not finished after 362 s, reached SUCCESS later (the same file normally takes 52–98 s). **Another case:** id 99635 (B2 HDFC-E, 2026-12-01 15:5x) not finished after 485 s, SUCCESS later. Not reproduced when TC-025 was re-run on 2026-12-01 with an 8-minute limit (imports took 93 s and 98 s). **Second case above the limit:** import id 99604 (`SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv`, clean investor) was not finished after 486 s (the runner's 8-minute window) and reached SUCCESS later; the same file took 80 s earlier the same day (id 99602). One import above the former 4-minute limit: id 99560 (`2026-27.csv`), finished SUCCESS later than 240 s (exact duration not captured; typical for this file is 60–115 s).
- **Candidate C-4 – import latency:** the control file `2026-27.csv` normally finishes in ~60–115 s, but in one run the card (id 99560) only reached SUCCESS after more than 4 minutes. The status card gives no queue/progress info beyond 20%/40%. Environment load vs product performance is unknown.
- **B-1 re-confirmed** by TC-36944-040 in three separate suite runs (FAILED in 40–50 s each time, ids 99559, 99562 and earlier).
- **B-3 re-confirmed** by TC-36944-017/019: 0 "Scheme Pref Change Debit" rows exist after importing `…102843…`; 3 "Scheme Pref Change Credit" rows exist (TC-018 passes).
