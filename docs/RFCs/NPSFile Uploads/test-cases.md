# RFC #36944 – Portfolio Changes: NPS Import correction

Phase 1 – Test design (no code). Status: **awaiting review**.

Sources read: `Portfolio Changes_ NPS Import correction.md` (RFC + 1 embedded screenshot), `notes.md`, `PortfolioChanges_NPS_DocsLink.PDF` (not a real PDF – a 92-byte text file containing only a Google Docs link, so it adds nothing beyond the .md).

- Test URL (notes.md): `https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&label-ids=89660240`
- User types to cover: logged-out, free, premium
- Scope restriction (notes.md): **"Only Test Import from NSDL"**
- Screenshot in RFC: a Subscriber Details page with Scheme 1–3 (HDFC Pension Fund Scheme E/C/G – Tier I, 75% / 10% / 15%) and Scheme 4 "NPS Trust A/C – HDFC PF NPS Equity Advantage Fund – Tier I" at 100% – i.e. the standalone holding that makes the total 200%.

## 1. Requirements

| REQ | Requirement (from RFC) |
|---|---|
| REQ-01 | Standalone holdings are not excluded/ignored even when overall scheme allocation totals exceed 100% (KFintech MSF file changes). |
| REQ-02 | Newly introduced standalone holdings follow the same logic and are shown as separate entries with 100% contribution. |
| REQ-03 | Split holdings (E, C, G) are still interpreted and represented accurately alongside standalone holdings (Objective). |
| REQ-04 | All pre-Multiple-NAV schemes are classified POP and "POP" is appended to the existing scheme name (already implemented – regression check). |
| REQ-05 | Narration "Debit of units due to implementation of Multiple NAV Framework" is identified and treated as a Scheme Preference Change – **Out**. |
| REQ-06 | Narration "Credit of units due to implementation of Multiple NAV Framework" is identified and treated as a Scheme Preference Change – **In**. |
| REQ-07 | If POP opening balance on 1-Apr-2026 is 0, but there is a closing balance on 31-Mar-2026 and a GS opening balance, the system adds a Scheme Preference Change dated 31-Mar-2026 from POP to GS (user may not have uploaded Feb–Mar 2026 data). |
| REQ-08 | Unit transfer: on 31-Mar-2026 the full POP unit balance is debited and the same units credited to the matching GS scheme (same fund manager and same scheme type E/C/G, per PM); each POP scheme closes at 0.0000 units. |
| REQ-09 | NAV/amount: debit and credit both use the POP NAV of that date; this becomes the GS starting NAV. |
| REQ-10 | No financial impact: holding value unchanged; contributions, withdrawals and XIRR unaffected; switch amounts not counted as contributions/withdrawals. |
| REQ-11 | After the switch, later transactions use the GS NAV (units = amount ÷ GS NAV). |
| REQ-12 | **OUT OF SCOPE (confirmed by user):** KFintech narration keyword identification ("debit/credit", "multi-nav"). Only NSDL (Protean) file import is tested. |
| REQ-13 | Reduce NPS upload failures by supporting new KFintech/Protean file changes (Reason for Change). |
| REQ-14 | NPS upload page behaves correctly per user type: logged-out, free, premium (notes.md). |

## 2. Test cases

Legend – Type: P = positive, N = negative, E = edge, UI = UI, M = mobile.
Test IDs follow `TC-<RFCID>-<NNN>` (RFC ID = 36944).

Data dependency: the RFC's sample files live on Google Drive (not in the repo). Rows marked **needs file** cannot be executed until the NSDL sample files listed in section 4 are provided as `src/test/resources/testdata/nps/`.

| TC ID | REQ | Title | Preconditions | Steps | Expected | Priority | Type | Automate? |
|---|---|---|---|---|---|---|---|---|
| TC-36944-001 | REQ-14 | NPS upload tab loads for logged-in user | Logged in (free user), label 89660240 | 1. Open NPS uploads URL | Page loads on the NPS tab (`tab=nps`), NSDL import option and file chooser visible, no error | High | UI | Yes – smoke, verified locators only |
| TC-36944-002 | REQ-14 | Logged-out visitor is redirected to login/subscribe page | Not logged in | 1. Open NPS uploads URL | Redirected to `/fund-advisor/subscribe/…` (login/subscribe); no upload control shown. **Interim expectation – PM confirmation pending (B-7)** | High | N | Yes – but needs a logged-out browser; suite shares one logged-in session (see memory: logged-out browser needed), so run in a dedicated suite XML |
| TC-36944-003 | REQ-14 | Free user can upload NPS file | Free-plan user | 1. Open NPS uploads URL 2. Upload a valid NSDL file | Import accepted/processed for free user, no paywall | High | P | Needs file |
| TC-36944-004 | REQ-14 | Premium user can upload NPS file | Premium user | Same as 003 | Import processed; no paywall | High | P | Needs file + premium credentials |
| TC-36944-005 | REQ-13 | Valid NSDL file (pre-change format) still imports | Valid legacy NSDL NPS file | 1. Upload file 2. Wait for result | Success message, holdings appear, no failure | High | P | Needs file |
| TC-36944-006 | REQ-13 | Valid NSDL file (new MSF format) imports without failure | NSDL file containing MSF/standalone scheme rows | 1. Upload 2. Wait for result | Success; no "upload failed" error | High | P | Needs file |
| TC-36944-007 | REQ-13 | Invalid/unsupported file type is rejected gracefully | – | 1. Upload a .txt/.png | Clear validation error; no crash; nothing imported | Medium | N | Yes (no sample file needed) |
| TC-36944-008 | REQ-13 | Empty / corrupt NSDL file is rejected gracefully | Empty and truncated PDF/CSV | 1. Upload | Friendly error, no partial import | Medium | N | Needs file (can be generated) |
| TC-36944-009 | REQ-01 | Standalone holding kept when total allocation > 100% | NSDL file like RFC screenshot: E 75% + C 10% + G 15% + standalone 100% (total 200%) | 1. Upload 2. Open imported holdings | All four schemes imported; standalone scheme is not dropped | High | P | Needs file |
| TC-36944-010 | REQ-01 | Total > 100% does not trigger import failure | Same as 009 | 1. Upload | No validation error about allocation exceeding 100% | High | N | Needs file |
| TC-36944-011 | REQ-02 | Standalone holding shown as separate entry with 100% contribution | Same as 009 | 1. Upload 2. Inspect holdings list | Standalone listed as its own row/entry, contribution 100% | High | P | Needs file |
| TC-36944-012 | REQ-02 | Multiple standalone holdings each separate at 100% | File with ≥2 standalone schemes | 1. Upload | Each shown separately, each 100% | Medium | E | Needs file |
| TC-36944-013 | REQ-03 | Split E/C/G schemes keep their 75/10/15 allocation | Same as 009 | 1. Upload 2. Inspect E, C, G rows | E, C, G present with correct split; unaffected by standalone | High | P | Needs file |
| TC-36944-014 | REQ-03 | File with only split holdings (no standalone) unchanged | Legacy file, total = 100% | 1. Upload | Same result as before the change | Medium | P | Needs file |
| TC-36944-015 | REQ-04 | Pre-MNF schemes shown with "POP" suffix | File with pre-MNF schemes; account setting Display investments = Display (fully sold shown) | 1. Upload 2. Inspect scheme names on Overview / transactions | Each pre-MNF (POP) holding is listed and its name ends with "POP" (no double "POP POP"). **PM-confirmed (B-4)**; currently FAILS | High | P | Needs file |
| TC-36944-016 | REQ-04 | Standalone/new schemes do NOT get the POP suffix | Same as 009 | 1. Upload | New standalone scheme name has no "POP" | Medium | N | Needs file |
| TC-36944-017 | REQ-05 | "Debit … Multiple NAV Framework" narration → SPC Out | File with debit narration; Display investments = Display | 1. Upload 2. Open transactions of the POP holding | POP holding shows a Scheme Preference Change – Out transaction, units match the debit. **PM-confirmed (B-4)**; currently FAILS (no POP holding, no Out txn) | High | P | Needs file |
| TC-36944-018 | REQ-06 | "Credit … Multiple NAV Framework" narration → SPC In | File with credit narration | 1. Upload 2. Open transactions | Txn typed Scheme Preference Change – In, units match credit | High | P | Needs file |
| TC-36944-019 | REQ-05/06 | Debit/credit pair nets to zero units across POP and GS | Files 017+018; Display investments = Display | 1. Upload 2. Compare totals of SPC Out (POP) and SPC In (GS) | POP units out == GS units in. Currently FAILS (no Out leg, B-4/B-3) | High | P | Needs file |
| TC-36944-020 | REQ-05/06 | Ordinary debit/credit narrations (no Multi-NAV) are NOT treated as SPC | File with normal "credit/debit" txns | 1. Upload | Typed as regular txns (contribution/withdrawal), not SPC | High | N | Needs file |
| TC-36944-021 | REQ-12 | Keyword match is case-insensitive ("MULTI-NAV", "multi nav") | Narration variants | 1. Upload | Identified consistently or documented otherwise (see Q-05) | Medium | E | **No – out of scope** (KFintech-only keyword rule, REQ-12). Kept for coverage record |
| TC-36944-022 | REQ-07 | Auto SPC added dated 31-Mar-2026 when POP open=0 on 1-Apr, closing POP on 31-Mar, GS opening > 0 | File meeting all 3 conditions, no Feb–Mar data | 1. Upload 2. Open transactions | One SPC dated 31-Mar-2026, POP → GS | High | P | Needs file |
| TC-36944-023 | REQ-07 | No auto SPC when POP opening on 1-Apr ≠ 0 | POP opening > 0 | 1. Upload | No synthetic SPC added | High | N | Needs file |
| TC-36944-024 | REQ-07 | No auto SPC when no closing balance on 31-Mar | Closing = 0 | 1. Upload | No synthetic SPC | Medium | N | Needs file |
| TC-36944-025 | REQ-07 | No auto SPC when GS opening balance = 0 | GS opening 0 | 1. Upload | No synthetic SPC | Medium | N | Needs file |
| TC-36944-026 | REQ-07 | No duplicate SPC if file already has MNF narrations for the same switch | File with the Multi-NAV debit/credit narrations AND the auto-switch conditions (POP opening 0 on 1-Apr-2026, POP closing on 31-Mar-2026, GS opening > 0) | 1. Upload 2. Open transactions of each POP/GS scheme | **Per scheme exactly ONE Scheme Preference Change pair (one Out on POP, one In on GS); units are not doubled** (GS units after the switch = POP closing units, not 2×). The auto-switch is not added when the narrations already show the switch. **Q-03 resolved by PM** | High | E | Yes – needs a synthetic file with narrations + conditions; the switch must exist first (B-9) |
| TC-36944-027 | REQ-07 | Re-uploading the same file does not add a second synthetic SPC | After 022 | 1. Re-upload same file | Still one SPC | Medium | E | Needs file |
| TC-36944-028 | REQ-08 | Full POP units debited; POP closes at 0.0000 | After 022 | 1. Check POP units as of 31-Mar | POP balance = 0.0000 | High | P | Needs file |
| TC-36944-029 | REQ-08 | Same units credited to matching GS scheme | After 022 | 1. Compare debit and credit units | Equal to 4 decimals; goes to the *matching* GS scheme (E→E, C→C, G→G) | High | P | Needs file |
| TC-36944-030 | REQ-09 | Debit and credit use POP NAV of 31-Mar-2026 | After 022 | 1. Read NAV/amount of both legs | Both NAV == POP NAV on that date; amount = units × NAV | High | P | Needs file |
| TC-36944-031 | REQ-09 | GS starting NAV == POP NAV on switch date | After 022 | 1. Read GS NAV on 31-Mar | Equal to POP NAV | Medium | P | Needs file |
| TC-36944-032 | REQ-10 | Holding value unchanged by the switch | Before/after view | 1. Note value as of 31-Mar 2. After switch compare | Same total value | High | P | Needs file |
| TC-36944-033 | REQ-10 | Switch not counted in contributions/withdrawals | After 022 | 1. Check invested/withdrawn totals | Totals exclude switch amounts | High | P | Needs file |
| TC-36944-034 | REQ-10 | XIRR unaffected by switch | After 022 | 1. Compare XIRR with/without synthetic SPC | Identical | High | P | Needs file + reference calc |
| TC-36944-035 | REQ-11 | Post-switch txns use GS NAV; units = amount ÷ GS NAV | File with txn after 31-Mar | 1. Upload 2. Check unit calc | Units == amount ÷ GS NAV | High | P | Needs file |
| TC-36944-036 | REQ-11 | No post-switch txns go to POP scheme | Same | 1. Check POP txns after 31-Mar | None | Medium | N | Needs file |
| TC-36944-037 | REQ-02/09 | Fractional units precision (4 dp) maintained | Odd unit counts | 1. Upload | No rounding drift; POP exactly 0.0000 | Medium | E | Needs file |
| TC-36944-038 | REQ-13 | NPS upload page usable at 375px | Logged in | 1. Resize to 375 2. Open URL | Upload controls visible, no horizontal overflow | Medium | M | Yes (after locators verified on mobile) |
| TC-36944-039 | REQ-13 | Upload failure message is user-friendly (no stack trace) | Bad file | 1. Upload | Readable error | Low | UI | Yes (with 007) |

| TC-36944-042 | REQ-07/08 | Auto POP→GS switch goes only to the matching GS scheme (same fund manager and same scheme type E/C/G) | Clean investor; FY25-26 file with POP E/C/G closing balances, then FY26-27 file with POP opening 0 and GS E/C/G (HDFC) openings; ideally also a GS scheme of another fund manager or type in the file | 1. Upload FY25-26 2. Upload FY26-27 3. Open transactions of every GS holding | POP E units → GS E only, POP C → GS C only, POP G → GS G only (each GS gets exactly one Scheme Preference Change In equal to its POP closing units); nothing is credited to a GS scheme of another type or fund manager. **Q-04 resolved by PM** | High | P | Yes – v2 B1+B2 (HDFC E/C/G) covers the positive part; a GS of another fund manager/type must be added to prove "only". Currently fails: no switch at all (B-9) |
| TC-36944-041 | REQ-04/05 | Fully sold investments displayed: POP holdings with "POP" suffix and SPC Out entries | `20260506_102843_…csv` imported; setting Display investments = Display (restored afterwards) | 1. Turn setting ON 2. Overview > NPS 3. View Transactions of each POP holding | 3 POP holdings listed with "POP" suffix; each shows a Scheme Preference Change (Out/Debit) entry. **PM-confirmed (B-4)**; currently FAILS (0 POP holdings) | High | UI | Yes – added 2026-11-30 |
| TC-36944-040 | REQ-05/06/13 | Multi-NAV file without contributions imports (repro of B-1) | File `20260506_093019_89290_110163222021_4.csv` | 1. Upload via NSDL import 2. Wait for result | Import is SUCCESS/PARTIAL, not FAILED | High | N | Yes – added in Phase 3 |
| TC-36944-043 | REQ-10 | Header "All-Time Returns" equals the NPS table "Total Return" (a: control file `2026-27.csv`, b: POP→GS switch files v2 B1 + B2) | Clean investor (label 89660729, only NPS) so header and NPS table cover the same holdings | 1. Import the file(s) 2. Open Overview 3. Read the header "All-Time Returns" value and the NPS table total row "Total Return" | Both numbers are equal (header may be rounded to ₹ / 0.005 Lakh / 0.005 Crore) | High | P | Yes – `NpsReturnsHeaderTest` |
| TC-36944-044 | REQ-04 | ACTIVE POP holdings (POP-named schemes that still have units) carry the "POP" suffix in their name | `2026-27.csv` (POP E/C/G, POP opening ≠ 0) | 1. Import 2. Overview / holding heading | Each active POP holding is named "… Scheme X - TIER I POP" | High | UI | Yes – `NpsControlImportTest` (currently FAILS: plain names, B-4) |
| TC-36944-045 | REQ-07/08 | POP scheme WITHOUT a matching GS scheme in the file (G has no GS) | v2 B1 (POP E/C/G closing 31-Mar-2026) then `SYNTHETIC_P1` (GS only for E and C) | 1. Import both 2. View transactions of E, C, G | E and C get one switch each with their own units; G is NOT moved into another scheme (PM Q-04: same fund manager + same type only) and keeps its units; the message/behaviour shown to the user is open question OQ-3 | High | E | Yes – `NpsPopWithoutMatchingGsTest` (a: matched schemes switched, b: unmatched not moved) |
| TC-36944-046 | REQ-13 | Same file uploaded twice → no duplicate holdings, transactions, units | `2026-27.csv` uploaded twice on the same investor | 1. Upload 2. Upload again 3. Overview + transactions | One holding per scheme; 5 transaction rows each (opening + 4 contributions); closing units unchanged (11,865.0057 / 1,424.2742 / 5,349.6847). Duplicate SPC on re-upload: TC-027 | High | E | Yes – `NpsDuplicateUploadTest` |
| TC-36944-047 | REQ-01/02/04/05/06 | Mixed file: ACTIVE POP scheme + GS scheme with Multi-NAV narrations + standalone scheme | `SYNTHETIC_M1` | 1. Import 2. Inspect holdings (a standalone, b GS Scheme Pref Change credit, c POP suffix of the active POP scheme) | a: standalone separate entry with its 27,652.00 contribution; b: GS E shows Scheme Pref Change Credit 10,975.3449 units; c: active POP scheme C named with "POP" | High | P | Yes – `NpsMixedFileTest` |
| TC-36944-048 | REQ-13/05/06 | State Govt (non Multi-NAV) Protean files keep importing: FY25-26 `protean-state-gs-110103016475.csv` then FY26-27 `… (1).csv` | Real files (PII, git-ignored) | 1. Import both 2. Holdings LIC / SBI / UTI State Govt | Both SUCCESS; closing units 11,417.5158 / 11,680.0649 / 10,847.3980; ordinary narrations are not Scheme Pref Change (this is also TC-020) | Medium | P | Yes – `NpsStateGovtRegressionTest` |

> Automation note: any TC that imports a file **writes data into label 89660240 on QA**. Imports are not idempotent, so I propose a cleanup step (delete imported NPS data) or a dedicated label. See Q-08.

## 3. Traceability

| REQ | Test cases |
|---|---|
| REQ-01 | 009, 010, 047 |
| REQ-02 | 011, 012, 037, 047 |
| REQ-03 | 013, 014, 047 |
| REQ-04 | 015, 016, 041, 044, 047 |
| REQ-05 | 017, 019, 020, 021, 041, 047, 048 |
| REQ-06 | 018, 019, 020, 021, 047, 048 |
| REQ-07 | 022, 023, 024, 025, 026, 027, 042, 045 |
| REQ-08 | 028, 029, 037, 042, 045 |
| REQ-09 | 030, 031, 037 |
| REQ-10 | 032, 033, 034, 043 |
| REQ-11 | 035, 036 |
| REQ-12 | 021 |
| REQ-13 | 005, 006, 007, 008, 038, 039, 040, 046, 048 |
| REQ-14 | 001, 002, 003, 004 |

Every REQ has ≥ 1 TC.

## 4. Sample files needed (blocker for most automation)

| File | Covers |
|---|---|
| NSDL legacy file, total = 100%, split only | 005, 014, 015 |
| NSDL file as in RFC screenshot (E 75 / C 10 / G 15 + standalone 100) | 006, 009–013, 016 |
| NSDL file with ≥ 2 standalone schemes | 012 |
| NSDL file with debit + credit Multi-NAV narrations | 017–021 |
| NSDL file satisfying all 3 conditions of REQ-07 (no Feb–Mar data) | 022, 028–037 |
| Variants breaking each REQ-07 condition | 023–025 |
| File containing both narrations and REQ-07 conditions | 026 |
| Invalid / empty / corrupt files | 007, 008 |

### 4a. Files found in Drive folder "NPS FIles- multi nav" (not yet in repo, not yet analysed)

| Drive file | Type | Size |
|---|---|---|
| 2026-27.csv | CSV | 2.9 KB |
| 20260506_093019_89290_110163222021_4.csv | CSV | 3.3 KB |
| 20260506_102843_82355487_110153966257_15.csv | CSV | 4.1 KB |
| protean-state-gs-110103016475.csv | CSV | 6.1 KB |
| protean-state-gs-110103016475 (1).csv | CSV | 3.2 KB |
| naik.pdf | PDF | 236 KB |
| portean-gs-1789462908889772-statement.pdf | PDF | 130 KB |
| protean-state-gs-1789542485453.pdf | PDF | 105 KB |
| protean-state-gs-1789542333578.pdf | PDF | 118 KB |

(naik.pdf appears to be the subscriber statement shown in the RFC screenshot – it contains a real person's details, so it must not be committed; keep it git-ignored.)

## 5. Open questions / ambiguities

| # | Question |
|---|---|
| Q-01 | **RESOLVED – user:** test NSDL (Protean) file import only; KFintech not required. REQ-12 / TC-021 out of scope. |
| Q-02 | "Overall totals exceed 100%" – is there any upper cap or validation (e.g. 200%, 300%)? What does "100% contribution" mean concretely in the UI – a % column, a pie/allocation chart, or just the stored allocation? Where is it displayed? |
| Q-03 | **RESOLVED – PM (2026-12-01): a duplicate switch must not be created – the POP→GS switch is part of the Multi-NAV framework itself; if the narrations already show the switch, the auto-switch must not be added again.** TC-026 expected result updated. |
| Q-04 | **RESOLVED (matching rule) – PM (2026-12-01): the auto-switch happens within the same fund manager and the same scheme type (POP E → GS E, C → C, G → G).** The second half (what happens when no matching GS scheme exists) is now **OQ-3**. New TC-042. |
| Q-05 | Exact narration text/keywords: case sensitivity, "multi-nav" vs "multi nav", and what happens when the keyword is missing (RFC says "we can try"). |
| Q-06 | "GS" is never expanded in the RFC (assumed Growth/"GS" scheme). Is "MFS" in the REQ-07 note a typo for MSF? Also "Multiple NAV Framework" vs "Multiple Scheme Framework" are used interchangeably. |
| Q-07 | **RESOLVED – user:** all user types (logged-out, free, premium) can use and see the NPS upload; no plan gating. TC-002/003/004 expectations updated: every user type can open the page and import. |
| Q-08 | **RESOLVED – user:** verify results at Portfolio > Overview. Imported data can be deleted (cleanup step between imports). |
| Q-09 | **PARTLY RESOLVED:** Drive folder "NPS FIles- multi nav" holds 9 files (5 CSV, 4 PDF – see section 4a). User has premium credentials (to be provided as env vars, never in files). Still needed: which file maps to which scenario, and the files placed in the repo. |
| Q-10 | 31-Mar-2026 date: what if the user holds the scheme through a different financial year / the file has no opening-balance data at all? Is a fixed date acceptable for all users? |
| Q-11 | The RFC title says "NPS Import correction" but the Acceptance Criteria include the display behaviour (REQ-02). Is the Subscriber Details screenshot a *source file* sample, or a UI screen of the app? (I assumed a source-file page.) |

## 5a. Open questions added in Phase 3

| # | Question |
|---|---|
| OQ-1 | **Switch ke baad GS scheme ki cost basis me POP cost carry forward honi chahiye ya nahi?** (Seen on QA2: GS holding shows Total Cost 16,008 against Current Value 3,42,252 because only post-switch contributions are counted.) |
| OQ-3 | **If the matching GS scheme (same fund manager and same scheme type) is not present in the file for a POP scheme, what is the expected behaviour?** Options: no switch is added for that scheme and the POP units stay; the switch goes to another GS scheme; the import is flagged/rejected; a message is shown. Needs PM/dev answer; once known it becomes a TC next to TC-042. |
| OQ-2 | B-7: should a logged-out visitor be redirected to the subscribe page (current behaviour, used as interim TC-002 expectation) or be able to use the NPS upload as stated in Q-07? PM confirmation pending. |

## 5c. Run note 2026-11-30 (POP→GS block)

TC-022, 024, 025, 027–033, 035–037 are automated (`NpsPopToGsSwitchTest`, `NpsPopToGsNegativeTest`) on the clean investor (label 89660729). Results: TC-022, 028–033, 036, 037 fail (bug B-9); TC-035 passes; TC-024, 025, 027 are negative checks that pass trivially until the switch exists. TC-026 stays blocked (Q-03), TC-034 stays blocked (XIRR reference).

## 5b. Synthetic sample files (fake identity, no PII)

Stored in `docs/RFCs/NPSFile Uploads/synthetic/` (copied to `src/test/resources/testdata/nps-synthetic/`). Built by copying the layout of the real NSDL CSVs.

| File | Purpose | TCs it would unblock | Live acceptance |
|---|---|---|---|
| `SYNTHETIC_A_standalone_over_100pct.csv` | POP E/C/G + a 4th standalone scheme "NPS TRUST A/C - HDFC PF NPS EQUITY ADVANTAGE FUND - TIER I" | 009–013, 016 | **Accepted by importer, PARTIAL** (3 of 4 schemes imported, standalone scheme skipped). Can run, but expected result will FAIL; real file needed to tell if bug (candidate C-1) |
| `SYNTHETIC_B1_FY25-26_POP_closing_31Mar.csv` + `SYNTHETIC_B2_FY26-27_POP_open0_GS_open_positive.csv` (now LIC Scheme G; HDFC-E variants `SYNTHETIC_B*_HDFC-E_*` also kept; `SYNTHETIC_B1_v1_…FAILED_on_QA2.csv` kept for the record) | Pair: upload B1 (POP closing on 31-Mar-2026), then B2 (POP opening 0 on 1-Apr-2026, GS opening > 0, no Multi-NAV narrations). One file cannot express this: the condition spans two financial years | 022, 028–033, 035–037 | **LIC-G pair: B1 accepted (SUCCESS), B2 FAILED** (LIC G GS block, links to B-1). HDFC-E pair could not be tested (account collision). Still blocked – see locators.md section 6 |

Note: an NSDL CSV carries no allocation percentages (those appear only in the KFintech/PDF subscriber page of the RFC screenshot), so "total > 100%" can only be represented as an extra standalone scheme block.

## 6. Notes on automation realism

- Without sample files, only TC-001, 002, 007, 038, 039 can be automated and run today; the rest are designed but blocked (marked "Needs file").
- No locators or flows have been invented – Phase 2 will verify them with Playwright MCP.
- Imports into QA data are write operations; nothing in Phase 3 will touch production or submit transactions.

**STOP – Phase 1 complete (Q-01 resolved).** Please review the test cases and answer the open questions (Q-01 is resolved; Q-07, Q-08, Q-09 still open) before I start Phase 2.
