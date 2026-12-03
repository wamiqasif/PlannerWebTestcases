# RFC #36944 – NPS Import correction: Phase 2 exploration

Environment: `https://advisorqa2.valueresearch.in` (account: free-plan QA user, label 89660240).
Explored live with Playwright MCP on 2026-11-30. Status: **awaiting review**.

## 1. Locator map

Match count = number of matches for the locator on the live page. All locators below were evaluated live; each matched exactly 1 unless noted.
Desktop = 1366px (also 1853px), Mobile = 375px.

### 1a. NPS upload page – `/my-investments/uploads/?tab=nps&label-ids=89660240`

| Element | Locator | Strategy | Match | Desktop | Mobile | Notes |
|---|---|---|---|---|---|---|
| CRA dropdown | `#nps-cra-select` | id | 1 | ok | ok | Options: "Select your CRA", "Import from NSDL", "Import from KFintech". Select by visible text; option text has whitespace padding on mobile – use `selectOption` by label/value, not exact text compare |
| NSDL widget container | `#nps-cra-protean` | id | 1 | ok (class gets `visible` after select) | ok | Wait for visible after selecting NSDL |
| NSDL dropzone (click target) | `#nps-pro-dz` | id | 1 | ok | ok | Opens native file chooser |
| NSDL file input | `#nps-pro-input` | id | 1 | ok (hidden) | ok (hidden) | `accept=".csv,.xls,.xlsx"`. Use Selenium `sendKeys(path)` on this input (no chooser). A 2nd input `#portfolio-nps` (same accept) is the hidden form input – do not use |
| Selected file row | `#nps-pro-file` | id | 1 | ok | ok | Shows after file chosen |
| Selected file name | `#nps-pro-name` | id | 1 | ok | ok | |
| Selected file size | `#nps-pro-size` | id | 1 | ok | ok | |
| Upload button | `#nps-pro-btn` | id | 1 | ok | ok | Disabled until a file is chosen. Label "Upload NSDL XLS" |
| Inline error container | `#nps-upload-fail` | id | 1 | ok | not checked | Hidden (`d-none`) until server rejects the file |
| Inline error text | `#nps-pro-fail-msg` | id | 1 | ok | not checked | Real text seen: "The uploaded file is not an excel or csv file. Please try again with an excel or csv file only." |
| Inline success block | `#nps-success-block` | id | 1 | ok | not checked | "File successfully uploaded. You will be notified soon." + "View NPS" |
| Import progress/status slot | `#upload-slot-nps` | id | 1 | ok | not checked | Child cards: `[data-upload-status]` with ids `progress_file_id-<fileId>` |
| Latest import status | `#upload-slot-nps [data-upload-status]` (first) | id parent + data-attr | 1 per import | ok | not checked | `data-upload-status` values seen: `""` (in progress, 20–40%), `SUCCESS`, `PARTIAL`, `FAILED`. Newest import is first. Match by file name text to avoid reading an old card |
| Import-summary link in card | `#upload-slot-nps a.upload_report` | class | 1 per card | ok | n/a | href `/my-investments/import-summary/?nps-file-id=<id>` (class is semantic, but ask dev for data-testid) |
| KFintech widgets (out of scope) | `#nps-cra-kfintech`, `#nps-kft-input` (`accept=.pdf`) | id | 1 | – | – | Not used |

### 1b. Import summary – `/my-investments/import-summary/?nps-file-id=<id>`

| Element | Locator | Strategy | Match | Desktop | Mobile | Notes |
|---|---|---|---|---|---|---|
| Result entry (status + message) | none stable found | visible text | – | – | – | Only readable via text (`NPS - Import` / `SUCCESS` / `3 NPS with 15 transactions imported to …`). **Ask dev to add data-testid** |
| View Transactions link | text "View Transactions" | visible text | per entry | ok | – | |

### 1c. Overview (verification) – `/my-investments/overview/`

| Element | Locator | Strategy | Match | Desktop | Mobile | Notes |
|---|---|---|---|---|---|---|
| NPS holdings table | `#overview-nps-table` | id | 1 | ok | not checked | Lazy-loaded (needs ~5-10 s); absent entirely when the label has no NPS |
| NPS holding rows | `#overview-nps-table tbody tr` | id + tag | n (one per scheme) | ok | – | Cell text carries name, PRAN, price, cost, current value, units |
| Row action menu toggle | `#overview-nps-table tbody tr img.more-setting` | id + class | 1 per row | ok | – | Opens a dropdown that is **moved out of the row** into a body-level container (`#table-one-id-N`, N is index based – do not use). After opening, query actions globally |
| Row action: view transactions | `a.action[data-action-type="view-txn"][data-holding-type="nps"][data-holding-ids="<holdingId>"]` | data-* | 1 | ok | – | Read `data-holding-ids` from the row **before** opening the menu (row link set disappears after open). Holding ids are dynamic |
| Row action: remove | `a.action[data-action-type="del-hold"][data-holding-type="nps"][data-holding-ids="<holdingId>"]` | data-* | 1 | ok | – | Triggers a **native JS confirm** "Do you want to delete this investment?" → Selenium `alert().accept()` |
| Transactions page table | `#DataTables_Table_0` | id | 1 | ok | – | Columns: date, type, price, units, amount, balance units. URL `/my-investments/view-edit-transactions?label-ids=…&nps-holding-id=<id>` |

Gaps ("Ask dev to add data-testid"):
- Import-summary result entry and its status badge.
- Overview NPS rows (scheme name / units / cost cells) – currently only readable via cell text.
- Transactions page rows (type/units/amount cells).
- Latest upload card status (works via `data-upload-status` but has no testid).

Mobile (375px): CRA dropdown, NSDL dropzone, upload button and widget all visible and inside the viewport (x=33..327). The page's horizontal scroll overflow (263 px) comes from the collapsed navbar (`#navbarSupportedContent`), not from the upload widget.

## 2. Sample file ↔ scenario mapping (files in `src/test/resources/testdata/NPS/`, git-ignored, real PII)

| File | Content | Scenario / TCs |
|---|---|---|
| `20260506_093019_89290_110163222021_4.csv` | FY26-27, 3 POP + 3 GS schemes, Multi-NAV debit/credit narrations on 01-Apr-2026, no contributions | REQ-05/06, TC-017–019. **Failed on QA – see B-1** |
| `20260506_102843_82355487_110153966257_15.csv` | Same pattern + 3 contributions on 04-May-2026 (post-switch) | REQ-05/06/11, TC-017–019, 035. Imported (PARTIAL) |
| `2026-27.csv` | FY26-27, POP-named schemes, no narrations, POP opening ≠ 0 | REQ-04, TC-005, 015, 023 (control). Imported (SUCCESS) |
| `protean-state-gs-110103016475.csv` + `(1).csv` | State-govt schemes, FY25-26 and FY26-27, same PRAN | Legacy/regression, TC-005, 014. **Not yet imported** |
| `*.pdf` (4) | KFintech-style PDFs, incl. `naik.pdf` from the RFC screenshot | Out of scope (KFintech not required) |

**Coverage gap:** none of the CSVs is an NSDL file with standalone holdings and allocation > 100% (REQ-01/02, TC-009–013), and none is a file where POP opening on 1-Apr is 0 with GS opening > 0 plus a prior-year closing balance (REQ-07/08/09/10, TC-022–037). Those TCs stay blocked until such files are supplied.

## 3. Actual behaviour vs RFC – findings

| # | RFC says | Actual (QA2) | Verdict |
|---|---|---|---|
| B-1 | Multi-NAV debit/credit narrations are read as Scheme Preference Change (REQ-05/06); reduce upload failures (REQ-13) | `20260506_093019_…_4.csv` → status **FAILED**, nothing imported. Control file imported fine; the sibling `…102843…` file with the same narrations imported (PARTIAL) and showed "Scheme Pref Change Credit". The failing file differs by having **no contributions** and 3 POP schemes closing at 0.0000 | **Possible bug** (REQ-05/06/13). Needs dev log |
| B-2 | – | Failed import page shows text "Your file is under process. Please wait… email once your report is ready" while status is FAILED | **Possible bug** (misleading message; no failure reason shown) |
| B-3 | – | File `…102843…` finished as **PARTIAL**: "3 NPS with 12 transactions imported". File has 3 POP + 3 GS schemes; no explanation of what was skipped | **Needs clarification** – may be the dropped Debit legs on the closed POP schemes |
| B-4 | POP schemes appear with "POP" appended to name (REQ-04, "already implemented") | Scheme names in the file end with `POP` / `GS`; Overview shows "HDFC Pension Fund - Scheme E - TIER I" (no POP) for POP data and "… - Government (GS)" for GS | **Under verification (not yet a bug):** Overview normalises names. Requested check – does a closed 0-unit POP holding show "POP" on View Transactions? **PENDING: Playwright session expired, needs re-login** (TC-36944-015 automates this check) |
| B-5 | Switch does not change holding value; not a contribution (REQ-10) | GS holdings show Total Cost 16,008 vs Current Value 3,42,252 (cost/unit 1.45 vs NAV 30.98), i.e. the transferred units carry **no cost basis**. Value is correct (units match file closing balance) | **Not marked as a bug (decision 2026-11-30).** Open question OQ-1 in test-cases.md: should the GS cost basis carry forward the POP cost after the switch? |
| B-6 | – | Opening balance on 01-Apr-2026 is imported as an "Investment in NPS" of 5,43,976.51 (FY26-27 file) | Existing behaviour; note only |
| B-7 | "All user types can use and see" (Q-07 answer) | Logged-out visitor is redirected to `/fund-advisor/subscribe/…premium-auth-redirection` (subscribe page, login form), not the NPS upload | PM confirmation pending. Interim expectation for TC-002: logged-out visitor is redirected to the login/subscribe page |
| B-8 | – | Dropzone says "Accepted: XLS / XLSX" and button "Upload NSDL XLS", but the input also accepts `.csv` and the server error says "excel or csv file" | UI text mismatch (low) |
| B-9 | – | Invalid `.txt` bypassing `accept` is rejected server-side with a clear message (`#nps-pro-fail-msg`) | OK (TC-007, TC-039) |
| B-10 | – | Import is asynchronous: 20 % → 40 % → 100 %, taking ~2–3 minutes for a 3 KB file (first run ~2.5 min, later ~1 min) | Test design: wait up to ~4 min with explicit wait on `data-upload-status` |

Not verified (blocked by missing files or time): REQ-01/02 (standalone > 100 %), REQ-07–10 (auto POP→GS on 31-Mar), TC-036/037 detail, free vs **premium** user (no premium credentials exposed to this session yet – need `PREMIUM_*` env vars), POP-debit transaction leg view.

## 4. Test data side effects

Imports created 3 import records (99533–99535) plus 6 holdings in label 89660240; all 6 holdings were removed afterwards via the overview Remove action (label had no NPS before my first upload). One extra import record (the `.txt`) was rejected before creating anything. Cleanup recipe for Phase 3: for each row in `#overview-nps-table`, read `data-holding-ids`, open `img.more-setting`, click `del-hold`, accept confirm, reload (lazy table).

## 5. Impact on test plan (proposed edits to test-cases.md after your OK)

- TC-002 expected: redirect to subscribe/login (B-7) – DONE, interim expectation until PM confirms.
- TC-005/006/014/015/017/018/019/023: automatable now with the files above (each ~1–3 min wait).
- TC-007/039: automatable now with a temp `.txt`.
- TC-038: automatable (mobile widget fits at 375px).
- TC-009–013, 022, 024–037: blocked – need new sample files.

**STOP – Phase 2 complete.** Please review the findings (esp. B-1, B-4, B-5, B-7) and tell me whether to proceed to Phase 3 and which of the blocked TCs to leave disabled.

---

## 6. Phase 3 live exploration (second session, 2026-11-30) – synthetic files, B-4, account facts

Method note: the Playwright MCP browser profile was locked by another running Chrome (pid 1288278, not mine), so this round was done with a standalone Playwright script using the **suite account** (`ENV_USERNAME`, credentials never printed): login at `qa.valueresearch.in/login`, then advisorqa2. The session **is shared** between the two hosts.

### 6a. Facts about the suite account (differs from the account used in Phase 2)

| Fact | Detail |
|---|---|
| Label in notes.md (89660240) | Not an investor of the suite account. Uploading there returns inline error **"Either pan or investor is required."** |
| Suite account investors | Selector `button.person-trigger` opens `li.label-options[data-label-id][data-investor-id]`; "Wamiq Azeem Asif" = label **89660276** (used now by the page object: `NpsPortfolioPage.labelId()`, override `-Dnps.label.id`). Another investor, label 89660287, already has HDFC NPS history |
| Pre-existing NPS data | 3 holdings (HDFC Scheme C/E/G, PRAN 111101988002, ids 17746755/56/57) with a Scheme Pref Change Credit dated 19-Nov-2025. These are the account's own data and must never be deleted |
| Import merges into existing schemes | When an imported scheme already exists, Overview shows ONE row with `data-holding-ids="oldId,newId"` and summed units. The row-level Remove must not be used for cleanup |
| Safe cleanup | Open `/my-investments/view-edit-transactions?label-ids=<label>&nps-holding-id=<oneId>`, click `button[data-href*="/my-investments/delete-in"]` (href `/my-investments/delete-investments/?selected_label_id=…&nps_holdings=<oneId>`), confirm `#btn-delete-investment`; lands on `/my-investments/organise-investments/`. Also on that page: `#btn-delete-series`, `#btn-delete-transaction` |

### 6b. Synthetic file results (each file uploaded once through "Import from NSDL")

| File | Status | Expected (RFC) | Actual | Pass / Bug |
|---|---|---|---|---|
| `SYNTHETIC_A_standalone_over_100pct.csv` (POP E/C/G + extra scheme "NPS TRUST A/C - HDFC PF NPS EQUITY ADVANTAGE FUND - TIER I") | **PARTIAL** (id 99536, 87 s): "3 NPS with 6 transactions imported" | REQ-01/02: standalone holding not dropped, shown as separate entry | Only E/C/G imported (merged into the account's existing E/C/G). The standalone scheme is **not imported**, no message says why | **Unconfirmed** – the scheme name is invented, it may simply be unknown to the scheme master. Needs a real file with a standalone scheme (see candidate C-1 in bugs.md) |
| `SYNTHETIC_B1_v1_with_POP_suffix_FAILED_on_QA2.csv` / `SYNTHETIC_B1_HDFC-E_FY25-26…` (HDFC, FY25-26, opening 01-Apr-2025) | **FAILED** (99538, 99539, 99545) | Import | Failed three times (also with the second investor label). The real FY25-26 sample `protean-state-gs-110103016475.csv` imports (SUCCESS, 45 transactions) | **Not valid evidence**: HDFC history of the account (19-Nov-2025 switch, 08-Dec-2025 contribution) overlaps with the synthetic 2025 transactions. Environment collision, not a confirmed product bug |
| `SYNTHETIC_B1_FY25-26_POP_closing_31Mar.csv` (LIC Scheme G, no POP suffix, closing 2,000.0000 on 31-Mar-2026) | **SUCCESS** (99541/99543): "1 NPS with 2 transactions" | Accepted | Holding "LIC Pension Fund - Scheme G - TIER I", closing balance 2,000.0000 | Pass (format accepted) |
| `SYNTHETIC_B2_FY26-27_POP_open0_GS_open_positive.csv` (LIC G, POP opening 0, GS opening 2,000, no narrations) – first run with a wrong NAV | SUCCESS (99542) | – | GS block was matched to **HDFC Scheme G** (my NAV belonged to HDFC G), so the GS scheme did not match the POP holding; no switch added | Invalid run (synthetic data error, fixed) |
| same file, corrected LIC G NAV | **FAILED** (99544) | REQ-07: add Scheme Pref Change POP→GS dated 31-Mar-2026 | Import fails; same LIC G POP/GS pair as in B-1 | **Possible bug**, linked to B-1: every file containing the `LIC PENSION FUND SCHEME G … GS` block failed; every file with HDFC GS blocks imported. Hypothesis: that GS scheme is not mapped |
| `SYNTHETIC_B2_HDFC-E_…` | not uploaded | – | Cannot be tested on this account: all HDFC schemes already carry history (collision) | Blocked |

### 6c. B-4 – does a closed POP holding show "POP" on View Transactions?

**CONFIRMED BUG (PM, 2026-11-30) – see bugs.md B-4.** With account setting "Display investments" = Display (`#display-investments-show`, restore afterwards with `#display-investments-hide`; form `#port-setting-submit` does a POST + full reload) the account's other closed holdings are listed (SBI C/E/G, "--" values) but no POP holding appears. Original finding: **no closed POP holding exists to inspect.** In every import that contains POP blocks closing at 0.0000 (`…102843…` and the synthetic B2 files) the summary says "3 NPS" / "1 NPS", i.e. only the GS holdings are created; zero-unit POP schemes are never stored (so there is also no POP "Scheme Pref Change Debit" leg – see B-3). Where POP-named source data does import (`2026-27.csv`), both Overview and the View Transactions heading show the plain name ("HDFC Pension Fund - Scheme E - TIER I"), no "POP". Result: **the POP suffix is not displayed anywhere reachable**.
