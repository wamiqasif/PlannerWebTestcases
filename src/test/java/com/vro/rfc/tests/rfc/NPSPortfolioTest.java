package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import com.vro.rfc.pages.NpsPortfolioPage;
import com.vro.rfc.pages.NpsUploadPage;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RFC #36944 - NPS Import correction (NSDL / Protean only; KFintech out of scope).
 * NPS PORTFOLIO side: what the imported holdings, transactions and returns look like in Portfolio > Overview and on
 * the holding's transactions page (standalone holdings, POP / GS, Scheme Preference Change, POP -> GS switch,
 * header returns). Upload page / file validation are verified in {@link NPSUploadsTest}.
 *
 * LIFECYCLE: tests are grouped into SCENARIOS (one set of NSDL files each). A scenario is imported lazily by the first
 * test that needs it and re-used by the next tests of the same scenario ({@code priority} keeps a scenario's tests
 * together); when a test of another scenario runs, the previous scenario's holdings are removed first (only ids newer
 * than the baseline, see NpsImportTestBase.cleanupScenario) and the account setting "Display investments" is restored.
 * Scenarios marked clean run on the clean investor (label 89660731, existing NPS holdings are deleted first).
 *
 * Test IDs: TC-36944-NNN (docs/RFCs/NPSFile Uploads/test-cases.md).
 */
public class NPSPortfolioTest extends NpsImportTestBase {

    // ---- scenario handling -----------------------------------------------------------------

    private record Scenario(String key, boolean clean, boolean displayOn, List<String> files) { }

    private static final String CLEAN_LABEL = System.getProperty("nps.clean.label.id", "89660731");
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);

    private static final String B1_V2 = "SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv";
    private static final String B2_V2 = "SYNTH_B2_FY26-27_POP_open0_GS_open_with_POP_zero_sections.csv";
    private static final String B1 = "SYNTHETIC_B1_HDFC-E_FY25-26_POP_closing_31Mar.csv";
    private static final String B2 = "SYNTHETIC_B2_HDFC-E_FY26-27_POP_open0_GS_open_positive.csv";
    private static final String B2_GS_OPEN0 = "SYNTHETIC_B2_HDFC-E_GS-open0_FY26-27.csv";

    /** POP -> GS file set: "hdfc" (HDFC-E synthetic pair, default) or "v2" (SYNTH_B1/B2, E/C/G). */
    private static final boolean V2 = System.getProperty("nps.pop.set", "hdfc").equals("v2");
    private static final double SWITCH_UNITS = V2 ? 10975.3449 : 1000.0;
    private static final double SWITCH_NAV = 49.5635;
    /** Sum of 'Investment in NPS' of Scheme E in paise (real contributions only). */
    private static final long SWITCH_INVESTED_PAISE = V2 ? 15717900L : 1819200L;

    // default investor (suite account, protected holdings stay untouched)
    private static final Scenario CONTROL = new Scenario("control", false, false, List.of("2026-27.csv", "2026-27.csv")); // uploaded twice on purpose (TC-046)
    private static final Scenario STANDALONE = new Scenario("standalone", false, false,
            List.of("SYNTH_A2_standalone_EquityAdvantage_protean_style_name.csv"));
    private static final Scenario MULTI_STANDALONE = new Scenario("multiStandalone", false, false,
            List.of("SYNTHETIC_S2_two_standalone_schemes.csv"));
    private static final Scenario MIXED = new Scenario("mixed", false, false, List.of("SYNTHETIC_M1_mixed_POP_GS_standalone.csv"));
    private static final Scenario MNF_WITH_CONTRIBUTIONS = new Scenario("mnfWithContributions", false, false,
            List.of("20260506_102843_82355487_110153966257_15.csv"));
    private static final Scenario STATE_GOVT = new Scenario("stateGovt", false, false,
            List.of("protean-state-gs-110103016475.csv", "protean-state-gs-110103016475 (1).csv"));
    // clean investor
    private static final Scenario POP_TO_GS = new Scenario("popToGs", true, true,
            V2 ? List.of(B1_V2, B2_V2) : List.of(B1, B2));
    private static final Scenario NO_CLOSING = new Scenario("noClosingBalance", true, false, List.of(B2));
    private static final Scenario GS_OPEN_ZERO = new Scenario("gsOpeningZero", true, false, List.of(B1, B2_GS_OPEN0));
    private static final Scenario REUPLOAD_FY2627 = new Scenario("reuploadFy2627", true, false, List.of(B1, B2, B2));
    private static final Scenario MATCHING = new Scenario("matching", true, true, List.of(B1_V2, B2_V2));
    private static final Scenario NARRATION_PLUS_SWITCH = new Scenario("narrationPlusSwitch", true, true,
            List.of("SYNTHETIC_B1_HDFC-E_FY25-26_PRAN601.csv", "SYNTHETIC_N1_narrations_plus_switch_conditions_PRAN601.csv"));
    private static final Scenario POP_WITHOUT_GS = new Scenario("popWithoutMatchingGs", true, true,
            List.of(B1_V2, "SYNTHETIC_P1_POP_EG_without_matching_GS_for_G_FY26-27.csv"));
    private static final Scenario RETURNS_CONTROL = new Scenario("returnsControl", true, false, List.of("2026-27.csv"));
    private static final Scenario RETURNS_SWITCH = new Scenario("returnsSwitch", true, false, List.of(B1_V2, B2_V2));

    private Scenario active;
    private Throwable scenarioFailure;
    private String currentLabel = NpsPortfolioPage.labelId();
    private boolean currentClean;
    private boolean originalDisplaySold;
    private boolean displayChanged;

    @Override
    protected String labelId() {
        return currentLabel;
    }

    @Override
    protected boolean requiresEmptyInvestor() {
        return currentClean;
    }

    /** Imports the scenario once (lazily); a failing set-up fails every test of the scenario with the real reason. */
    private void use(Scenario s) {
        if (s != active) {
            finishActive();
            active = s;
            scenarioFailure = null;
            try {
                currentLabel = s.clean() ? CLEAN_LABEL : NpsPortfolioPage.labelId();
                currentClean = s.clean();
                upload = new NpsUploadPage(driver, currentLabel);
                portfolio = new NpsPortfolioPage(driver, currentLabel);
                if (s.displayOn()) {
                    originalDisplaySold = portfolio.isFullySoldDisplayed();
                    portfolio.setFullySoldDisplayed(true);
                    displayChanged = !originalDisplaySold;
                }
                runScenario(s.files());
            } catch (Throwable t) {
                scenarioFailure = t;
            }
        }
        if (scenarioFailure instanceof SkipException) {
            throw (SkipException) scenarioFailure;
        }
        if (scenarioFailure != null) {
            throw new AssertionError("Scenario '" + s.key() + "' set-up failed: "
                    + String.valueOf(scenarioFailure.getMessage()).split("\n")[0], scenarioFailure);
        }
    }

    /** Like {@link #use} and the import must not have FAILED. */
    private void useImported(Scenario s) {
        use(s);
        Assert.assertNotEquals(importStatus, "FAILED", "Import failed, nothing to verify (statuses: " + importStatuses + ")");
    }

    private void finishActive() {
        if (active == null) {
            return;
        }
        active = null;
        try {
            cleanupScenario();
        } finally {
            if (displayChanged) {
                displayChanged = false;
                portfolio.setFullySoldDisplayed(originalDisplaySold);
            }
        }
    }

    @AfterClass(alwaysRun = true)
    public void cleanAndRestoreSettings() {
        finishActive();
    }

    // ---- shared helpers ------------------------------------------------------------------------

    private static final Pattern SPC_ROW = Pattern.compile("Scheme Pref Change (Credit|Debit) ([\\d,.]+) ([\\d,.]+) ([\\d,.]+)");

    private List<Txn> txnsOf(String heading) {
        return rowsByHeading(heading).stream().map(NpsImportTestBase::parseTxn).toList();
    }

    /** Scheme Preference Change credits (GS in) of the holding whose heading contains {@code scheme}. */
    private List<Txn> credits(String scheme) {
        return txnsOf(scheme).stream().filter(t -> t.isSchemePrefChange() && t.type().endsWith("Credit")).toList();
    }

    /** POP holding of a Multi-NAV file = a non-GS holding with a 'Scheme Pref Change Debit' row (identified without the suffix). */
    private List<String> popHoldingIdsFrom(Map<String, List<String>> txnsById, Map<String, String> names) {
        List<String> ids = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : txnsById.entrySet()) {
            if (!isGsHeading(names.get(e.getKey())) && e.getValue().stream().anyMatch(r -> r.contains("Scheme Pref Change Debit"))) {
                ids.add(e.getKey());
            }
        }
        return ids;
    }

    private void assertHeaderEqualsTable() {
        portfolio.openOverview();
        String header = portfolio.headerAllTimeReturnsText();
        String table = portfolio.npsTableTotalReturnText();
        double h = NpsPortfolioPage.parseRupees(header);
        double t = NpsPortfolioPage.parseRupees(table);
        double tolerance = NpsPortfolioPage.headerResolutionRupees(header);
        Verify.assertTrue(Math.abs(h - t) <= tolerance,
                "Header All-Time Returns (" + header + " = " + h + ") must equal the NPS table Total Return (" + table + " = " + t
                        + "), tolerance " + tolerance);
    }

    // =========================================================================================
    // Scenario 1 - control file 2026-27.csv (no Multi-NAV narrations, POP opening on 1-Apr-2026 not 0).
    // The file is uploaded TWICE: every test of this scenario also proves that the second upload changed nothing (TC-046).
    // =========================================================================================

    @Test(priority = 1, groups = "import", description = "TC-36944-005 | REQ-13 | Valid NSDL file without Multi-NAV narrations still imports (control)")
    public void tc005_validNsdlFileImports() {
        use(CONTROL);
        Verify.assertEquals(importStatuses, List.of("SUCCESS", "SUCCESS"), "Import statuses of " + CONTROL.files());
        // Match each holding by SCHEME NAME and check ITS OWN closing units (file 2026-27.csv, PRAN 110145633862).
        String[][] expected = {{"Scheme C", "1,424.2742"}, {"Scheme E", "11,865.0057"}, {"Scheme G", "5,349.6847"}};
        for (String[] e : expected) {
            String scheme = e[0];
            String holdingId = headings.entrySet().stream()
                    .filter(h -> h.getValue().contains(scheme + " - TIER I") && !h.getValue().contains("Government"))
                    .map(Map.Entry::getKey).findFirst().orElse(null);
            Verify.assertTrue(holdingId != null,
                    "No imported holding named '" + scheme + " - TIER I'. Imported: " + headings.values());
            Verify.assertEquals(closingBalanceOf(transactions.get(holdingId)), e[1],
                    "Closing units of " + scheme + " (holding " + holdingId + ")");
        }
    }

    @Test(priority = 1, groups = "import", description = "TC-36944-023 | REQ-07 | No automatic Scheme Preference Change when POP opening balance on 1-Apr-2026 is not 0")
    public void tc023_noAutoSwitchWhenPopOpeningNonZero() {
        useImported(CONTROL);
        Verify.assertTrue(!transactions.isEmpty(), "Holdings must have been imported, otherwise there is nothing to check");
        for (List<String> rows : transactions.values()) {
            Verify.assertTrue(!rows.isEmpty(), "Imported holding without transactions");
            for (String row : rows) {
                Verify.assertFalse(row.contains("Scheme Pref Change"), "Unexpected Scheme Pref Change row: " + row);
            }
        }
    }

    @Test(priority = 1, groups = "import", description = "TC-36944-014 | REQ-03 | Split-only file (E/C/G, total 100%): each month's contribution is split across E, C and G exactly as in the statement")
    public void tc014_splitOnlyFileUnchanged() {
        useImported(CONTROL);
        Object[][] totalsByDate = {{"04-May-2026", 1212800L}, {"08-Jun-2026", 1212800L}, {"06-Jul-2026", 1212800L}, {"14-Aug-2026", 2765200L}};
        for (Object[] d : totalsByDate) {
            long sum = 0;
            for (String scheme : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I")) {
                List<String> rows = rowsByHeading(scheme);
                Verify.assertTrue(!rows.isEmpty(), "No holding for " + scheme);
                for (String r : rows) {
                    Txn t = parseTxn(r);
                    if (t.date().equals(d[0])) {
                        sum += Math.round(t.amount() * 100);
                    }
                }
            }
            Verify.assertEquals(sum, (Long) d[1], "Sum of the E + C + G contributions on " + d[0] + " must equal the statement total");
        }
    }

    @Test(priority = 1, groups = "import", description = "TC-36944-044 | REQ-04 | ACTIVE POP holdings (non-GS holdings with units) exist and carry the POP suffix; suffix assertion is separate: PM decision pending")
    public void tc044_activePopHoldingsHavePopSuffix() {
        useImported(CONTROL);
        for (String scheme : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I")) {
            String id = popHoldingIdByHeading(scheme); // POP = the non-GS holding of that scheme, found without the suffix
            Verify.assertTrue(id != null, "No non-GS (POP) holding for " + scheme + ". Imported: " + headings.values());
            Verify.assertTrue(units(closingBalanceOf(transactions.get(id))) > 0, "Active POP holding " + scheme + " must have units");
            Verify.assertTrue(headings.get(id).contains("POP"),
                    "[PM decision pending] Active POP holding should be named with the POP suffix, but it is: " + headings.get(id));
        }
    }

    @Test(priority = 1, groups = "import", description = "TC-36944-046a | REQ-13 | Uploading the same file twice does not create duplicate holdings (one holding per scheme)")
    public void tc046a_noDuplicateHoldings() {
        useImported(CONTROL);
        Verify.assertEquals(importStatuses.size(), 2, "Both uploads must have finished");
        for (String scheme : List.of("Scheme C - TIER I", "Scheme E - TIER I", "Scheme G - TIER I")) {
            long count = headings.values().stream().filter(h -> h.contains(scheme)).count();
            Verify.assertEquals(count, 1L, "Holdings named '" + scheme + "' after the same file was uploaded twice: " + headings.values());
        }
    }

    @Test(priority = 1, groups = "import", description = "TC-36944-046b | REQ-13 | Uploading the same file twice does not duplicate transactions or units")
    public void tc046b_noDuplicateTransactions() {
        useImported(CONTROL);
        Object[][] expected = {{"Scheme E - TIER I", "11,865.0057"}, {"Scheme C - TIER I", "1,424.2742"}, {"Scheme G - TIER I", "5,349.6847"}};
        for (Object[] e : expected) {
            List<String> rows = rowsByHeading((String) e[0]);
            Verify.assertTrue(!rows.isEmpty(), "No holding for " + e[0]);
            Verify.assertEquals(rows.size(), 5, "Transaction rows of " + e[0] + " (opening + 4 contributions, once): " + rows);
            Verify.assertEquals(closingBalanceOf(rows), e[1], "Closing units of " + e[0] + " must not double");
        }
    }

    // =========================================================================================
    // Scenario 2 - standalone holding next to split E/C/G (SYNTH_A2)
    // =========================================================================================

    private static final String STANDALONE_SCHEME = "equity advantage";

    @Test(priority = 2, groups = "import", description = "TC-36944-006 | REQ-13 | NSDL file in the new MSF format (split + standalone) imports completely")
    public void tc006_msfFormatImports() {
        useImported(STANDALONE);
        Verify.assertEquals(importStatus, "SUCCESS", "Import status (PARTIAL = something was skipped silently)");
        for (String scheme : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I", STANDALONE_SCHEME)) {
            Verify.assertTrue(holdingIdByHeading(scheme) != null, "No imported holding for '" + scheme + "'. Imported: " + headings.values());
        }
    }

    @Test(priority = 2, groups = "import", description = "TC-36944-009 | REQ-01 | The standalone holding is kept although E+C+G (100%) + standalone (100%) exceed 100%")
    public void tc009_standaloneHoldingKept() {
        useImported(STANDALONE);
        Verify.assertTrue(holdingIdByHeading(STANDALONE_SCHEME) != null,
                "Standalone 'Equity Advantage Fund' holding was dropped. Imported: " + headings.values());
    }

    @Test(priority = 2, groups = "import", description = "TC-36944-010 | REQ-01 | A total above 100% does not fail or partially fail the import")
    public void tc010_over100DoesNotFailImport() {
        use(STANDALONE);
        Verify.assertEquals(importStatus, "SUCCESS", "Import status of a file whose allocation exceeds 100%");
    }

    @Test(priority = 2, groups = "import", description = "TC-36944-011 | REQ-02 | The standalone holding is a separate entry that carries 100% of its contribution (August 27,652.00)")
    public void tc011_standaloneSeparateWith100Percent() {
        useImported(STANDALONE);
        List<Txn> sa = txnsOf(STANDALONE_SCHEME);
        Verify.assertTrue(!sa.isEmpty(), "No standalone holding imported. Imported: " + headings.values());
        Verify.assertTrue(sa.stream().anyMatch(t -> t.date().equals("14-Aug-2026") && Math.round(t.amount() * 100) == 2765200L),
                "Standalone must hold the full August contribution of 27,652.00: " + sa);
        for (String s : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I")) {
            Verify.assertTrue(txnsOf(s).stream().noneMatch(t -> t.date().equals("14-Aug-2026")),
                    s + " must not receive any part of the standalone August contribution");
        }
    }

    @Test(priority = 2, groups = "import", description = "TC-36944-013 | REQ-03 | E/C/G keep their 75/5/20 split and units next to the standalone holding")
    public void tc013_splitKeptNextToStandalone() {
        useImported(STANDALONE);
        Object[][] expected = {{"Scheme E - TIER I", 909600L, "11,488.3544"}, {"Scheme C - TIER I", 60640L, "1,379.6371"},
                {"Scheme G - TIER I", 242560L, "5,160.1994"}};
        for (Object[] e : expected) {
            String scheme = (String) e[0];
            List<Txn> t = txnsOf(scheme);
            Verify.assertTrue(!t.isEmpty(), "No holding for " + scheme);
            Verify.assertTrue(t.stream().anyMatch(x -> x.date().equals("04-May-2026") && Math.round(x.amount() * 100) == (Long) e[1]),
                    scheme + " May contribution must be its share of the 12,128 split: " + t);
            Verify.assertEquals(closingBalanceOf(rowsByHeading(scheme)), e[2], "Closing units of " + scheme);
        }
    }

    @Test(priority = 2, groups = "import", description = "TC-36944-016 | REQ-04 | The standalone/new scheme does NOT get the POP suffix")
    public void tc016_standaloneHasNoPopSuffix() {
        useImported(STANDALONE);
        String id = holdingIdByHeading(STANDALONE_SCHEME);
        Verify.assertTrue(id != null, "No standalone holding to check. Imported: " + headings.values());
        Verify.assertFalse(headings.get(id).contains("POP"), "Standalone holding must not carry the POP suffix: " + headings.get(id));
    }

    // =========================================================================================
    // Scenario 3 - two standalone schemes (SYNTHETIC_S2)
    // =========================================================================================

    @Test(priority = 3, groups = "import", description = "TC-36944-012 | REQ-02 | Two standalone holdings are each imported as a separate entry with 100% of their own contribution")
    public void tc012_multipleStandaloneHoldingsSeparate() {
        useImported(MULTI_STANDALONE);
        String[][] expected = {{"equity advantage", "2765200"}, {"balanced advantage", "2000000"}};
        for (String[] e : expected) {
            List<String> rows = rowsByHeading(e[0]);
            Verify.assertTrue(!rows.isEmpty(), "Standalone '" + e[0] + "' was not imported as its own holding. Imported: " + headings.values());
            Verify.assertTrue(rows.stream().map(NpsImportTestBase::parseTxn).anyMatch(t -> Math.round(t.amount() * 100) == Long.parseLong(e[1])),
                    "Standalone '" + e[0] + "' must hold its full contribution: " + rows);
        }
        Verify.assertTrue(!holdingIdByHeading("equity advantage").equals(holdingIdByHeading("balanced advantage")),
                "The two standalone schemes must be two different holdings");
    }

    // =========================================================================================
    // Scenario 4 - mixed file: active POP + GS with narrations + standalone (SYNTHETIC_M1)
    // =========================================================================================

    @Test(priority = 4, groups = "import", description = "TC-36944-047a | REQ-01/02 | Mixed file: the standalone holding is imported as a separate entry")
    public void tc047a_standaloneImportedInMixedFile() {
        useImported(MIXED);
        List<String> rows = rowsByHeading("equity advantage");
        Verify.assertTrue(!rows.isEmpty(), "Standalone holding missing from the mixed-file import (status " + importStatus
                + "). Imported: " + headings.values());
        Verify.assertTrue(rows.stream().map(NpsImportTestBase::parseTxn).anyMatch(t -> Math.round(t.amount() * 100) == 2765200L),
                "Standalone must hold its August contribution of 27,652.00: " + rows);
    }

    @Test(priority = 4, groups = "import", description = "TC-36944-047b | REQ-05/06 | Mixed file: the GS scheme shows the Multi-NAV credit as Scheme Preference Change In")
    public void tc047b_gsSchemeHasSchemePrefChangeCredit() {
        useImported(MIXED);
        String gsId = headings.entrySet().stream().filter(e -> e.getValue().contains("Scheme E")).map(Map.Entry::getKey)
                .findFirst().orElse(null);
        Verify.assertTrue(gsId != null, "No Scheme E holding imported. Imported: " + headings.values());
        Verify.assertTrue(transactions.get(gsId).stream().anyMatch(r -> r.contains("Scheme Pref Change Credit") && r.contains("10,975.3449")),
                "Scheme E must show a Scheme Pref Change Credit of 10,975.3449 units: " + transactions.get(gsId));
    }

    @Test(priority = 4, groups = "import", description = "TC-36944-047c | REQ-04 | Mixed file: the ACTIVE POP scheme (C) is imported as its non-GS holding; suffix assertion is separate: PM decision pending")
    public void tc047c_activePopSchemeKeepsPopSuffix() {
        useImported(MIXED);
        String id = popHoldingIdByHeading("Scheme C"); // POP = the non-GS holding, found without the suffix
        Verify.assertTrue(id != null, "No non-GS (POP) Scheme C holding imported. Imported: " + headings.values());
        Verify.assertTrue(headings.get(id).contains("POP"), "[PM decision pending] Active POP scheme should be named with the POP suffix: " + headings.get(id));
    }

    // =========================================================================================
    // Scenario 5 - Multi-NAV file with Debit/Credit narrations and contributions (3 POP + 3 GS)
    // =========================================================================================

    @Test(priority = 5, groups = "import", description = "TC-36944-015 | REQ-04 | Pre-MNF schemes exist as POP holdings (found as 'the non-GS holding with the Out/Debit leg'); "
            + "suffix assertion is separate: PM decision pending")
    public void tc015_popSuffixOnPreMnfSchemes() {
        useImported(MNF_WITH_CONTRIBUTIONS);
        List<String> popIds = popHoldingIdsFrom(transactions, headings);
        // 1) POP holdings exist (identified by 'not GS', not by name): product bug B-4 when missing
        Verify.assertEquals(popIds.size(), 3, "POP holdings (E, C, G: non-GS holdings with a Scheme Pref Change Debit). Imported: " + headings.values());
        // 2) the 'POP' suffix itself - PM decision pending
        List<String> names = popIds.stream().map(headings::get).toList();
        Verify.assertTrue(names.stream().allMatch(n -> n.contains("POP")),
                "[PM decision pending] POP holdings should carry the 'POP' suffix in their name: " + names);
    }

    @Test(priority = 5, groups = "import", description = "TC-36944-041 | REQ-04/05 | With 'Display investments' (fully sold) ON, POP holdings (non-GS holdings with the Out leg) are listed with "
            + "their Scheme Preference Change - Out (B-4); suffix assertion is separate: PM decision pending")
    public void tc041_popHoldingsVisibleWhenSoldInvestmentsDisplayed() {
        useImported(MNF_WITH_CONTRIBUTIONS);
        boolean original = portfolio.isFullySoldDisplayed();
        try {
            portfolio.setFullySoldDisplayed(true);
            portfolio.openOverview();
            Map<String, List<String>> rowsById = new LinkedHashMap<>();
            Map<String, String> namesById = new LinkedHashMap<>();
            for (String id : portfolio.currentHoldingIds()) {
                rowsById.put(id, portfolio.transactionsOf(id));
                namesById.put(id, portfolio.transactionsPageHeading());
            }
            List<String> popIds = popHoldingIdsFrom(rowsById, namesById);
            Verify.assertEquals(popIds.size(), 3, "POP holdings (E, C, G) listed when fully sold investments are displayed. Listed: " + namesById.values());
            int debitRows = 0;
            for (String id : popIds) {
                debitRows += (int) rowsById.get(id).stream().filter(r -> r.contains("Scheme Pref Change Debit")).count();
            }
            Verify.assertEquals(debitRows, 3, "'Scheme Pref Change' (Out/Debit) rows on the POP holdings");
            List<String> names = popIds.stream().map(namesById::get).toList();
            Verify.assertTrue(names.stream().allMatch(n -> n.contains("POP")),
                    "[PM decision pending] POP holdings should carry the 'POP' suffix in their name: " + names);
        } finally {
            portfolio.setFullySoldDisplayed(original);
        }
    }

    @Test(priority = 5, groups = "import", description = "TC-36944-017 | REQ-05 | 'Debit of units due to Multiple NAV Framework' is imported as Scheme Preference Change - Out")
    public void tc017_debitNarrationIsSchemePrefChangeOut() {
        useImported(MNF_WITH_CONTRIBUTIONS);
        int debitRows = 0;
        for (List<String> rows : transactions.values()) {
            for (String row : rows) {
                if (row.contains("Scheme Pref Change Debit")) {
                    debitRows++;
                }
            }
        }
        Verify.assertEquals(debitRows, 3, "Number of 'Scheme Pref Change Debit' rows (POP E, C, G)");
    }

    @Test(priority = 5, groups = "import", description = "TC-36944-018 | REQ-06 | 'Credit of units due to Multiple NAV Framework' is imported as Scheme Preference Change - In")
    public void tc018_creditNarrationIsSchemePrefChangeIn() {
        useImported(MNF_WITH_CONTRIBUTIONS);
        List<String> creditRows = new ArrayList<>();
        for (List<String> rows : transactions.values()) {
            for (String row : rows) {
                if (row.contains("Scheme Pref Change Credit")) {
                    creditRows.add(row);
                }
            }
        }
        Verify.assertEquals(creditRows.size(), 3, "Number of 'Scheme Pref Change Credit' rows (GS E, C, G): " + creditRows);
        Verify.assertTrue(creditRows.stream().anyMatch(r -> r.contains("01-Apr-2026") && r.contains("42,153.4316")),
                "Scheme E credit of 42153.4316 units on 01-Apr-2026 expected: " + creditRows);
    }

    @Test(priority = 5, groups = "import", description = "TC-36944-019 | REQ-05/06 | Units debited from POP equal units credited to GS")
    public void tc019_debitAndCreditUnitsNetToZero() {
        useImported(MNF_WITH_CONTRIBUTIONS);
        double credit = 0;
        double debit = 0;
        for (List<String> rows : transactions.values()) {
            for (String row : rows) {
                Matcher m = SPC_ROW.matcher(row);
                if (m.find()) {
                    if ("Credit".equals(m.group(1))) {
                        credit += units(m.group(3));
                    } else {
                        debit += units(m.group(3));
                    }
                }
            }
        }
        Verify.assertTrue(credit > 0, "Some Scheme Pref Change Credit units expected");
        Verify.assertEquals(Math.round(debit * 10000), Math.round(credit * 10000),
                "POP debit units (" + debit + ") must equal GS credit units (" + credit + ")");
    }

    // =========================================================================================
    // Scenario 6 - State Government files (non Multi-NAV regression)
    // =========================================================================================

    @Test(priority = 6, groups = "import", description = "TC-36944-048 | REQ-13 | State Govt files (FY25-26 then FY26-27) import and the LIC, SBI and UTI holdings end at the file closing units")
    public void tc048_stateGovtFilesImport() {
        use(STATE_GOVT);
        Verify.assertEquals(importStatuses, List.of("SUCCESS", "SUCCESS"), "Import statuses of the two State Govt files");
        Map<String, String> expected = Map.of("LIC", "11,417.5158", "SBI", "11,680.0649", "UTI", "10,847.3980");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            List<String> rows = rowsByHeading(e.getKey() + " Pension Fund");
            Verify.assertTrue(!rows.isEmpty(), "No imported State Govt holding for " + e.getKey() + ". Imported: " + headings.values());
            Verify.assertEquals(closingBalanceOf(rows), e.getValue(), "Closing units of " + e.getKey() + " State Govt holding");
        }
    }

    @Test(priority = 6, groups = "import", description = "TC-36944-020 | REQ-05/06 | Ordinary contribution narrations are NOT treated as Scheme Preference Change")
    public void tc020_ordinaryNarrationsAreNotSchemePrefChange() {
        useImported(STATE_GOVT);
        Verify.assertTrue(!transactions.isEmpty(), "No holdings imported, nothing to check");
        for (Map.Entry<String, List<String>> e : transactions.entrySet()) {
            Verify.assertTrue(e.getValue().stream().anyMatch(r -> r.contains("Investment in NPS")),
                    "Holding " + headings.get(e.getKey()) + " must contain ordinary contribution rows");
            Verify.assertTrue(e.getValue().stream().noneMatch(r -> r.contains("Scheme Pref Change")),
                    "Ordinary narrations must not become Scheme Pref Change in " + headings.get(e.getKey()));
        }
    }

    // =========================================================================================
    // Scenario 7 - automatic POP -> GS switch on 31-Mar-2026 (clean investor, Display investments ON)
    // =========================================================================================

    private List<Txn> eTxns() {
        return txns("Scheme E");
    }

    private List<String> switchPopIds() {
        return headings.entrySet().stream().filter(e -> e.getValue().contains("Scheme E") && !isGsHeading(e.getValue()))
                .map(Map.Entry::getKey).toList();
    }

    private List<Txn> spc(String direction) {
        return eTxns().stream()
                .filter(t -> t.isSchemePrefChange() && t.type().endsWith(direction) && t.date().equals("31-Mar-2026"))
                .toList();
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-022 | REQ-07 | Auto Scheme Preference Change dated 31-Mar-2026 POP -> GS is added")
    public void tc022_autoSwitchAdded() {
        useImported(POP_TO_GS);
        Verify.assertEquals(importStatuses, List.of("SUCCESS", "SUCCESS"), "Both synthetic files must import");
        Verify.assertEquals(spc("Debit").size(), 1, "'Scheme Pref Change Debit' (POP out) rows dated 31-Mar-2026: " + eTxns());
        Verify.assertEquals(spc("Credit").size(), 1, "'Scheme Pref Change Credit' (GS in) rows dated 31-Mar-2026: " + eTxns());
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-028 | REQ-08 | Full POP units are debited and the POP scheme closes at 0.0000")
    public void tc028_popClosesAtZero() {
        useImported(POP_TO_GS);
        List<String> popIds = switchPopIds();
        Assert.assertFalse(popIds.isEmpty(), "No POP holding exists (B-4). Headings: " + headings.values());
        Verify.assertEquals(units(closingBalanceOf(transactions.get(popIds.get(0)))), 0.0, "POP closing balance");
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-029 | REQ-08 | The same units are credited to the matching GS scheme")
    public void tc029_sameUnitsCreditedToGs() {
        useImported(POP_TO_GS);
        List<Txn> credit = spc("Credit");
        Assert.assertEquals(credit.size(), 1, "Expected one SPC credit on 31-Mar-2026: " + eTxns());
        Verify.assertEquals(credit.get(0).units(), SWITCH_UNITS, "Units credited to GS");
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-030 | REQ-09 | Debit and credit both use the POP NAV of 31-Mar-2026 (49.5635)")
    public void tc030_popNavUsedForBothLegs() {
        useImported(POP_TO_GS);
        List<Txn> debit = spc("Debit");
        List<Txn> credit = spc("Credit");
        Assert.assertFalse(debit.isEmpty() || credit.isEmpty(), "SPC legs missing: " + eTxns());
        Verify.assertEquals(debit.get(0).nav(), SWITCH_NAV, "Debit NAV");
        Verify.assertEquals(credit.get(0).nav(), SWITCH_NAV, "Credit NAV");
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-031 | REQ-09 | The GS starting NAV equals the POP NAV (49.5635)")
    public void tc031_gsStartingNavEqualsPopNav() {
        useImported(POP_TO_GS);
        List<Txn> credit = spc("Credit");
        Assert.assertFalse(credit.isEmpty(), "No SPC credit on 31-Mar-2026: " + eTxns());
        Verify.assertEquals(credit.get(0).nav(), SWITCH_NAV, "GS starting NAV");
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-032 | REQ-10 | The switch leaves holding value unchanged: debit amount equals credit amount")
    public void tc032_valueUnchangedBySwitch() {
        useImported(POP_TO_GS);
        List<Txn> debit = spc("Debit");
        List<Txn> credit = spc("Credit");
        Assert.assertFalse(debit.isEmpty() || credit.isEmpty(), "SPC legs missing: " + eTxns());
        Verify.assertEquals(Math.round(Math.abs(debit.get(0).amount()) * 100), Math.round(credit.get(0).amount() * 100),
                "Debit amount must equal credit amount");
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-033 | REQ-10 | Switch amounts are not counted as contributions: only real contributions are 'Investment in NPS'")
    public void tc033_switchNotCountedAsContribution() {
        useImported(POP_TO_GS);
        double invested = eTxns().stream().filter(t -> t.type().equals("Investment in NPS")).mapToDouble(Txn::amount).sum();
        Verify.assertEquals(Math.round(invested * 100), SWITCH_INVESTED_PAISE,
                "Sum of 'Investment in NPS' amounts (opening/switch balances must not be counted): " + eTxns());
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-035 | REQ-11 | Transactions after the switch use the GS NAV: units = amount / NAV")
    public void tc035_postSwitchUnitsUseGsNav() {
        useImported(POP_TO_GS);
        List<Txn> after = eTxns().stream().filter(t -> t.date().equals("04-May-2026")).toList();
        Assert.assertFalse(after.isEmpty(), "No post-switch transaction found: " + eTxns());
        for (Txn t : after) {
            Verify.assertTrue(Math.abs(t.units() - t.amount() / t.nav()) < 0.0002,
                    "units (" + t.units() + ") must equal amount / NAV (" + t.amount() / t.nav() + ") in " + t.raw());
        }
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-036 | REQ-11 | No transactions after the switch on the POP scheme")
    public void tc036_noPopTransactionsAfterSwitch() {
        useImported(POP_TO_GS);
        List<String> popIds = switchPopIds();
        Assert.assertFalse(popIds.isEmpty(), "No POP holding exists (B-4). Headings: " + headings.values());
        for (String id : popIds) {
            for (String row : transactions.get(id)) {
                LocalDate date = LocalDate.parse(parseTxn(row).date(), DATE_FORMAT);
                Verify.assertFalse(date.isAfter(LocalDate.of(2026, 3, 31)),
                        "POP scheme must have no transaction after 31-Mar-2026: " + row);
            }
        }
    }

    @Test(priority = 7, groups = "import", description = "TC-36944-037 | REQ-08/09 | Four-decimal precision: POP closes at exactly 0.0000 units")
    public void tc037_popClosesAtExactlyFourDecimals() {
        useImported(POP_TO_GS);
        List<String> popIds = switchPopIds();
        Assert.assertFalse(popIds.isEmpty(), "No POP holding exists (B-4). Headings: " + headings.values());
        Verify.assertEquals(closingBalanceOf(transactions.get(popIds.get(0))), "0.0000", "POP closing balance text");
    }

    // =========================================================================================
    // Scenarios 8-10 - situations where NO automatic switch may be added (own import per test, clean investor)
    // NOTE: negative checks; while the automatic switch does not exist (TC-022 fails) they pass trivially.
    // =========================================================================================

    private long spcRows() {
        return txns(null).stream().filter(Txn::isSchemePrefChange).count();
    }

    @Test(priority = 8, groups = "import", description = "TC-36944-024 | REQ-07 | No automatic SPC when there is no closing balance on 31-Mar-2026 (FY26-27 file only)")
    public void tc024_noSwitchWithoutClosingBalance() {
        useImported(NO_CLOSING);
        Verify.assertEquals(spcRows(), 0L, "Scheme Preference Change rows: " + txns(null));
    }

    @Test(priority = 9, groups = "import", description = "TC-36944-025 | REQ-07 | No automatic SPC when the GS opening balance is 0")
    public void tc025_noSwitchWhenGsOpeningZero() {
        useImported(GS_OPEN_ZERO);
        Verify.assertEquals(spcRows(), 0L, "Scheme Preference Change rows: " + txns(null));
    }

    @Test(priority = 10, groups = "import", description = "TC-36944-027 | REQ-07 | Re-uploading the FY26-27 file does not add a second automatic SPC")
    public void tc027_reuploadAddsNoSecondSwitch() {
        useImported(REUPLOAD_FY2627);
        long credits = txns(null).stream().filter(t -> t.isSchemePrefChange() && t.type().endsWith("Credit")).count();
        // An empty list must not pass: first prove that the automatic switch exists at all (B-9), then that it is not doubled.
        Verify.assertTrue(credits >= 1, "No Scheme Pref Change credit exists after B1 + B2, so 'no second switch' cannot be shown (B-9): " + txns(null));
        Verify.assertTrue(credits <= 1, "More than one SPC credit after re-upload: " + txns(null));
    }

    // =========================================================================================
    // Scenario 11 - POP -> GS goes only to the matching GS (PM Q-04), v2 B1 + B2 (E / C / G)
    // =========================================================================================

    private static final Object[][] POP_CLOSINGS = {{"Scheme E", 10975.3449}, {"Scheme C", 1319.8267}, {"Scheme G", 4903.9878}};

    @Test(priority = 11, groups = "import", description = "TC-36944-042a | REQ-07/08 | Each POP scheme (E, C, G) is switched to its own GS scheme: one Scheme Pref Change credit equal to its POP closing units")
    public void tc042a_eachPopSchemeSwitchesToItsOwnGs() {
        useImported(MATCHING);
        for (Object[] e : POP_CLOSINGS) {
            List<Txn> c = credits((String) e[0]);
            Verify.assertEquals(c.size(), 1, (String) e[0] + ": number of Scheme Pref Change credits. Imported: " + headings.values());
            Verify.assertEquals(Math.round(c.get(0).units() * 10000), Math.round((Double) e[1] * 10000),
                    (String) e[0] + ": credited units must equal the POP closing units");
        }
    }

    @Test(priority = 11, groups = "import", description = "TC-36944-042b | REQ-07/08 | No Scheme Pref Change credit lands in a GS scheme of another type (no cross-scheme credit)")
    public void tc042b_noCrossSchemeCredit() {
        useImported(MATCHING);
        int total = 0;
        for (Object[] e : POP_CLOSINGS) {
            for (Txn t : credits((String) e[0])) {
                total++;
                Verify.assertEquals(Math.round(t.units() * 10000), Math.round((Double) e[1] * 10000),
                        "Credit " + t.raw() + " in " + e[0] + " does not match that scheme's own POP closing units");
            }
        }
        Verify.assertTrue(total > 0, "No Scheme Pref Change credit exists at all, so matching cannot be shown (B-9)");
    }

    // =========================================================================================
    // Scenario 12 - narrations + switch conditions: no duplicate switch (PM Q-03)
    // =========================================================================================

    @Test(priority = 12, groups = "import", description = "TC-36944-026a | REQ-07 | Narrations + switch conditions: exactly one Scheme Pref Change credit for the scheme (no duplicate)")
    public void tc026a_oneSwitchPerScheme() {
        useImported(NARRATION_PLUS_SWITCH);
        Verify.assertEquals(credits("Scheme E").size(), 1, "Scheme Pref Change credits for Scheme E: " + rowsByHeading("Scheme E"));
    }

    @Test(priority = 12, groups = "import", description = "TC-36944-026b | REQ-07 | Narrations + switch conditions: the credited units are not doubled and no extra 31-Mar-2026 switch is added")
    public void tc026b_unitsNotDoubled() {
        useImported(NARRATION_PLUS_SWITCH);
        List<Txn> c = credits("Scheme E");
        Verify.assertTrue(!c.isEmpty(), "The narration credit must be imported as Scheme Pref Change: " + rowsByHeading("Scheme E"));
        Verify.assertEquals(Math.round(c.get(0).units() * 10000), 10000000L, "Credited units (1,000.0000 expected, not doubled)");
        Verify.assertTrue(rowsByHeading("Scheme E").stream().noneMatch(r -> r.contains("31-Mar-2026") && r.contains("Scheme Pref Change")),
                "No automatic 31-Mar-2026 switch may be added when the narrations already show the switch");
    }

    // =========================================================================================
    // Scenario 13 - POP scheme WITHOUT a matching GS (G has no GS), v2 B1 + SYNTHETIC_P1
    // =========================================================================================

    @Test(priority = 13, groups = "import", description = "TC-36944-045a | REQ-07/08 | Schemes WITH a matching GS (E, C) are switched with exactly their own POP closing units")
    public void tc045a_matchedSchemesAreSwitched() {
        useImported(POP_WITHOUT_GS);
        Object[][] expected = {{"Scheme E", 109753449L}, {"Scheme C", 13198267L}};
        for (Object[] e : expected) {
            List<Txn> c = credits((String) e[0]);
            Verify.assertEquals(c.size(), 1, e[0] + ": Scheme Pref Change credits. Imported: " + headings.values());
            Verify.assertEquals(Math.round(c.get(0).units() * 10000), (Long) e[1], e[0] + ": credited units");
        }
    }

    @Test(priority = 13, groups = "import", description = "TC-36944-045b | REQ-07/08 | The POP scheme without a matching GS (G) is not switched into another scheme; its units stay (OQ-3 for the message)")
    public void tc045b_unmatchedSchemeIsNotMovedElsewhere() {
        useImported(POP_WITHOUT_GS);
        for (String scheme : List.of("Scheme E", "Scheme C")) {
            Verify.assertTrue(credits(scheme).stream().noneMatch(t -> Math.round(t.units() * 10000) == 49039878L),
                    "G's units (4,903.9878) must not be credited to " + scheme);
        }
        List<String> g = rowsByHeading("Scheme G");
        Verify.assertTrue(!g.isEmpty(), "The Scheme G holding must still exist. Imported: " + headings.values());
        Verify.assertEquals(closingBalanceOf(g), "4,903.9878", "Scheme G units must stay with the POP scheme when no matching GS exists");
    }

    // =========================================================================================
    // Scenario 14 - header "All-Time Returns" equals the NPS table "Total Return" (clean investor)
    // =========================================================================================

    @Test(priority = 14, groups = "import", description = "TC-36944-043a | REQ-10 | Header 'All-Time Returns' equals the NPS table 'Total Return' (control file 2026-27.csv)")
    public void tc043a_headerEqualsTableForControlFile() {
        useImported(RETURNS_CONTROL);
        assertHeaderEqualsTable();
    }

    @Test(priority = 15, groups = "import", description = "TC-36944-043b | REQ-10 | Header 'All-Time Returns' equals the NPS table 'Total Return' (POP -> GS switch files B1 + B2)")
    public void tc043b_headerEqualsTableForSwitchFiles() {
        useImported(RETURNS_SWITCH);
        assertHeaderEqualsTable();
    }

    // =========================================================================================
    // Disabled placeholders (documented coverage intent - do not delete, do not fake locators)
    // =========================================================================================

    @Test(enabled = false, description = "TC-36944-026 | REQ-07 | No duplicate SPC when narrations also exist | covered by TC-026a/b (PM Q-03 resolved)")
    public void tc026_noDuplicateSpc() { }

    @Test(enabled = false, description = "TC-36944-034 | REQ-10 | XIRR unaffected by the switch | BLOCKED: sample file missing (and needs reference calculation)")
    public void tc034_xirrUnaffected() { }
}
