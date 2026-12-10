package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import com.vro.rfc.base.Verify;
import com.vro.rfc.listeners.TestListener;
import com.vro.rfc.pages.NpsPortfolioPage;
import com.vro.rfc.pages.REITSInvitsPage;
import com.vro.rfc.pages.REITSInvitsPage.ConcentrationBlock;
import com.vro.rfc.pages.REITSInvitsPage.FundPortfolio;
import com.vro.rfc.pages.REITSInvitsPage.TrackerTab;
import org.testng.ITestResult;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * PRD: "REITs inclusion in top holdings listing on fund/SIF pages and rectification of Equity Concentration data".
 * Test IDs: TC-REIT-NNN (the RFC number is not known yet; rename the prefix when it is). The requirement ids
 * R1..R18 are those of docs/REIT-InvIT-PRD-traceability.md, one test per requirement facet.
 *
 * READ-ONLY: this class never creates, edits or deletes an investment. It reads public fund pages and the tracker of
 * investors that docs/REIT-InvIT-test-data.md prepared (explicit ?label-ids= everywhere, because the account
 * remembers the last selected investor; the remembered investor is restored in @AfterClass so the other RFC classes
 * that share this browser session are not affected).
 *
 * Several tests are expected to FAIL today because they assert the PRD and QA2 does not match it yet (marked
 * "PRODUCT FINDING" in the description). They are real bug reports, not framework problems.
 *
 * Disabled tests are deliberate placeholders for PRD cases that cannot be executed with the data available
 * (no fund at exactly 20 % / 19.99 % REIT exposure, no debt/hybrid fund with >= 20 % REIT, no SIF fund page, and the
 * mobile apps which Selenium cannot drive).
 */
public class REITSInvitsTest extends BaseTest {

    // ---- fund ids (VRO plan ids; Reg/Direct of one scheme have identical portfolios) ----------------------------
    /** >= 20 % REIT/InvIT AND the REIT holdings table is rendered. */
    private static final int[] REIT_TABLE_FUNDS = {46152 /*WhiteOak Dividend Yield Dir*/, 46305 /*HDFC BSE REITs idx Dir*/,
            46142 /*Edelweiss Nifty REITs & Realty Dir*/};
    private static final int WHITEOAK_DY = 46152;
    private static final int HDFC_BSE_REIT_IDX = 46305;
    private static final int EDELWEISS_REIT_IDX = 46142;
    /** >= 20 % REIT/InvIT but no REIT table on QA2 (Motilal index: no REIT holding rows; Mahindra: fund of funds). */
    private static final int MOTILAL_REIT_IDX = 46321;
    private static final int MAHINDRA_REIT_FOF = 41762;
    /** 0 < REIT < 20 %. */
    private static final int FRANKLIN_DY = 16782;       // 10.2 %
    private static final int PP_ELSS = 40105;            // 5.31 %
    /** Equity funds with 0 % REIT. */
    private static final int EDELWEISS_TECH = 44122;
    private static final int ABSL_LARGE_MID = 27;
    private static final int NAVI_REIT_IDX = 46272;      // name says REIT, exposure 0 %
    /** Debt funds that hold some REIT/InvIT (< 20 %). */
    private static final int[] DEBT_WITH_REIT = {395 /*HDFC Dynamic Term*/, 25074 /*HDFC Credit Risk*/, 29947 /*ABSL Credit Risk Dir*/};
    private static final int DEBT_NO_REIT = 15748;       // Axis Liquid Dir
    /** Hybrid funds (Equity + Debt layout), all < 20 % REIT. */
    private static final int[] HYBRIDS = {3906, 2668, 16453, 686, 16055, 31784, 17136, 2882, 17359};
    /** Funds used for the Top 10 / Top 5 maths: plain equity, foreign equity (Parag Parikh), futures (arbitrage). */
    private static final int[] EQUITY_CONCENTRATION_FUNDS = {ABSL_LARGE_MID, EDELWEISS_TECH, PP_ELSS, 19701 /*PP Flexi: foreign equity*/,
            WHITEOAK_DY, FRANKLIN_DY};
    private static final int COMMODITY_FUND = 44662;     // Groww Gold ETF FoF Dir

    // ---- tracker investors (docs/REIT-InvIT-test-data.md) -------------------------------------------------------
    /** Vikas Vardhan: only 3 direct REIT/InvIT holdings. */
    private static final String LABEL_REIT_ONLY = System.getProperty("reit.label.only", "89660731");
    /** My Investment - 2: ~26 mutual funds incl. the REIT funds above. */
    private static final String LABEL_MF_WITH_REIT_FUNDS = System.getProperty("reit.label.mf", "89660280");
    /** Vinit Sharma: MFs + 1 direct REIT. Manish Khatri: MFs + NPS + 1 direct REIT. */
    private static final String LABEL_MF_PLUS_REIT = System.getProperty("reit.label.mixed", "89660287");
    private static final String LABEL_MF_NPS_REIT = System.getProperty("reit.label.manish", "89660304");

    private static final double REIT_TABLE_THRESHOLD = 20.0;
    private static final double TOLERANCE = 0.15;

    private REITSInvitsPage page;
    private final Map<Integer, FundPortfolio> cache = new HashMap<>();

    @BeforeClass(alwaysRun = true)
    public void initPage() {
        page = new REITSInvitsPage(driver);
    }

    /** The shared browser was replaced after a crash: the page object still holds the dead driver. */
    @Override
    protected void onBrowserRestarted() {
        page = new REITSInvitsPage(driver);
    }

    /** The account remembers the last investor opened; hand it back to the one the other RFC classes expect. */
    /** On a failed test, embed a whole-page screenshot (failing area outlined) in the report. Tests that attach their own evidence set {@code evidenceAttached}. */
    @AfterMethod(alwaysRun = true)
    public void attachFailureEvidence(ITestResult result) {
        try {
            if (result.getStatus() == ITestResult.FAILURE && !evidenceAttached) {
                TestListener.attachScreenshot("Failure screenshot (whole page, failing area outlined) | " + driver.getCurrentUrl(), page.fullPageEvidence());
            }
        } catch (RuntimeException e) {
            // A dead browser must not turn this @AfterMethod into a configuration failure (TestNG would skip the rest of the class)
            logStep("No failure screenshot (browser not reachable): " + e.getClass().getSimpleName());
        } finally {
            evidenceAttached = false;
        }
    }

    private boolean evidenceAttached;

    @AfterClass(alwaysRun = true)
    public void restoreRememberedInvestor() {
        try {
            driver.get(NpsPortfolioPage.overviewUrl());
        } catch (RuntimeException e) {
            logStep("Could not restore the remembered investor: " + e.getMessage());
        }
    }

    private FundPortfolio fund(int id) {
        FundPortfolio fp = cache.get(id);
        if (fp == null) {
            logStep("Read Portfolio tab of fund " + id);
            fp = page.readFundPortfolio(id);
            cache.put(id, fp);
            logStep("Fund " + id + ": allocation=" + fp.assetAllocation + " tables=" + fp.holdingTableIds
                    + " headings=" + fp.holdingHeadings);
        }
        return fp;
    }

    private static boolean isEquityLayout(FundPortfolio fp) {
        return fp.holdingTableIds.contains(REITSInvitsPage.TABLE_EQUITY) && !fp.holdingTableIds.contains(REITSInvitsPage.TABLE_DEBT);
    }

    private static boolean isHybridLayout(FundPortfolio fp) {
        return fp.holdingTableIds.contains(REITSInvitsPage.TABLE_EQUITY) && fp.holdingTableIds.contains(REITSInvitsPage.TABLE_DEBT);
    }

    private static boolean isDebtLayout(FundPortfolio fp) {
        return fp.holdingTableIds.contains(REITSInvitsPage.TABLE_DEBT) && !fp.holdingTableIds.contains(REITSInvitsPage.TABLE_EQUITY);
    }

    private static String norm(String s) {
        return s.toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").trim();
    }

    /** Security names that QA2 itself lists as REIT/InvIT holdings (union over the funds that show the REIT table). */
    private Set<String> knownReitSecurityNames() {
        Set<String> names = new LinkedHashSet<>();
        for (int id : REIT_TABLE_FUNDS) {
            for (String n : fund(id).holdingNames(REITSInvitsPage.TABLE_REIT)) {
                names.add(norm(n));
            }
        }
        return names;
    }

    // =============================================================================================================
    // R1 - asset class renamed "Real Estate" -> "REITs & InvITs" (fund page, Asset Allocation)
    // =============================================================================================================

    @DataProvider(name = "reitExposureFunds")
    public Object[][] reitExposureFunds() {
        return new Object[][]{{WHITEOAK_DY}, {HDFC_BSE_REIT_IDX}, {EDELWEISS_REIT_IDX}, {MOTILAL_REIT_IDX}, {MAHINDRA_REIT_FOF},
                {FRANKLIN_DY}, {PP_ELSS}, {DEBT_WITH_REIT[0]}, {HYBRIDS[0]}};
    }

    @Test(dataProvider = "reitExposureFunds", description = "TC-REIT-001 | R1 | Fund page Asset Allocation names the class 'REITs & InvITs'")
    public void tc001_assetAllocationUsesNewName(int fundId) {
        FundPortfolio fp = fund(fundId);
        boolean found = false;
        for (String name : fp.assetAllocation.keySet()) {
            if (name.equals("REITs & InvITs")) {
                found = true;
            }
        }
        Verify.assertTrue(found, "Fund " + fundId + " Asset Allocation must contain 'REITs & InvITs', found " + fp.assetAllocation.keySet());
    }

    @Test(description = "TC-REIT-002 | R1 | No fund page still shows 'Real Estate' (or Alternatives) as an Asset Allocation class")
    public void tc002_oldAssetClassNameGone() {
        List<Integer> all = new ArrayList<>(Arrays.asList(WHITEOAK_DY, HDFC_BSE_REIT_IDX, EDELWEISS_REIT_IDX, MOTILAL_REIT_IDX,
                MAHINDRA_REIT_FOF, FRANKLIN_DY, PP_ELSS, EDELWEISS_TECH, NAVI_REIT_IDX, DEBT_NO_REIT, COMMODITY_FUND));
        for (int id : DEBT_WITH_REIT) {
            all.add(id);
        }
        for (int id : HYBRIDS) {
            all.add(id);
        }
        for (int id : all) {
            for (String name : fund(id).assetAllocation.keySet()) {
                Verify.assertFalse(name.equalsIgnoreCase("Real Estate") || name.equalsIgnoreCase("Alternatives"),
                        "Fund " + id + " still shows the old asset class '" + name + "'");
            }
        }
    }

    @Test(description = "TC-REIT-003 | R1 | REITs & InvITs is its own class, not folded into Equity: allocation adds up to ~100 %")
    public void tc003_reitIsSeparateFromEquity() {
        for (int id : new int[]{WHITEOAK_DY, HDFC_BSE_REIT_IDX, EDELWEISS_REIT_IDX, FRANKLIN_DY}) {
            FundPortfolio fp = fund(id);
            double sum = 0;
            for (double v : fp.assetAllocation.values()) {
                sum += v;
            }
            Verify.assertTrue(Math.abs(sum - 100.0) <= 1.0, "Fund " + id + " allocation should add up to ~100 but is " + sum + " " + fp.assetAllocation);
            Verify.assertTrue(fp.reitExposure() > 0, "Fund " + id + " should list a separate REITs & InvITs share");
            Verify.assertTrue(fp.assetAllocation.containsKey("Equity"), "Fund " + id + " should still list Equity separately");
        }
    }

    // =============================================================================================================
    // R2 / R18 - portfolio tracker nomenclature ("Alternatives" -> "REITs & InvITs"), every place
    // =============================================================================================================

    @DataProvider(name = "trackerLabelsWithReit")
    public Object[][] trackerLabelsWithReit() {
        return new Object[][]{{LABEL_REIT_ONLY}, {LABEL_MF_PLUS_REIT}, {LABEL_MF_NPS_REIT}};
    }

    @Test(dataProvider = "trackerLabelsWithReit", description = "TC-REIT-004 | R2 | Dashboard asset-class legend calls REIT/InvIT holdings 'REITs & InvITs', not 'Alternatives'")
    public void tc004_dashboardAssetClassName(String label) {
        page.openTracker(TrackerTab.DASHBOARD, label);
        List<String> names = page.dashboardAssetClassNames();
        logStep("Dashboard asset classes for " + label + ": " + names);
        Verify.assertTrue(names.contains("REITs & InvITs"), "Dashboard of " + label + " should list 'REITs & InvITs', found " + names);
        Verify.assertFalse(names.contains("Alternatives"), "Dashboard of " + label + " must not list 'Alternatives', found " + names);
        Verify.assertFalse(names.contains("Real Estate"), "Dashboard of " + label + " must not list 'Real Estate', found " + names);
    }

    @Test(description = "TC-REIT-005 | R2 | Overview: 'REITs & InvITs' tab and holdings section (3 holdings for the REIT-only investor)")
    public void tc005_overviewNomenclature() {
        page.openTracker(TrackerTab.OVERVIEW, LABEL_REIT_ONLY);
        Verify.assertTrue(page.waitForPageText("REITs & InvITs (", 30), "Overview should show a 'REITs & InvITs (n)' holdings section");
        List<String> tabs = page.trackerTabNames();
        Verify.assertTrue(tabs.contains("REITs & InvITs"), "Overview tab bar should have 'REITs & InvITs', found " + tabs);
        Verify.assertFalse(tabs.contains("Alternatives"), "Overview tab bar must not have 'Alternatives', found " + tabs);
        Verify.assertEquals(page.overviewReitSectionHeading(), "REITs & InvITs (3)", "REIT section heading / holding count");
        Verify.assertFalse(page.pageText().contains("Alternatives"), "Overview must not mention 'Alternatives' for REIT/InvIT holdings");
    }

    @DataProvider(name = "trackerTabsForNomenclature")
    public Object[][] trackerTabsForNomenclature() {
        return new Object[][]{{TrackerTab.DASHBOARD}, {TrackerTab.OVERVIEW}, {TrackerTab.PERFORMANCE}, {TrackerTab.TRANSACTIONS}, {TrackerTab.ANALYSIS}};
    }

    @Test(dataProvider = "trackerTabsForNomenclature", description = "TC-REIT-006 | R2,R18 | No tracker tab says 'Alternatives' for REIT/InvIT holdings (change at all places)")
    public void tc006_noAlternativesAnywhereInTracker(TrackerTab tab) {
        for (String label : new String[]{LABEL_REIT_ONLY, LABEL_MF_PLUS_REIT}) {
            page.openTracker(tab, label);
            if (tab == TrackerTab.OVERVIEW) {
                page.waitForPageText("REITs & InvITs", 30);
            }
            String text = page.pageText();
            Verify.assertFalse(text.contains("Alternatives"), tab + " of " + label + " still shows 'Alternatives'");
            if (tab != TrackerTab.ANALYSIS) { // Analysis legitimately lists the sector "Real Estate"
                Verify.assertFalse(text.contains("Real Estate"), tab + " of " + label + " still shows 'Real Estate'");
            }
        }
    }

    @Test(description = "TC-REIT-007 | R2 | Performance and Transactions tabs name the REIT/InvIT group 'REITs & InvITs'")
    public void tc007_performanceAndTransactionsNomenclature() {
        for (TrackerTab tab : new TrackerTab[]{TrackerTab.PERFORMANCE, TrackerTab.TRANSACTIONS}) {
            page.openTracker(tab, LABEL_REIT_ONLY);
            Verify.assertTrue(page.waitForPageText("REITs & InvITs", 30), tab + " should show 'REITs & InvITs'");
        }
    }

    // =============================================================================================================
    // R3 - "Top REITs & InvITs Holdings" only when combined REIT/InvIT exposure >= 20 %
    // =============================================================================================================

    @DataProvider(name = "reitTableFunds")
    public Object[][] reitTableFunds() {
        return new Object[][]{{WHITEOAK_DY}, {HDFC_BSE_REIT_IDX}, {EDELWEISS_REIT_IDX}};
    }

    @Test(dataProvider = "reitTableFunds", description = "TC-REIT-008 | R3 | >= 20 % REIT/InvIT: 'Top REITs & InvITs Holdings' table is shown, with rows")
    public void tc008_reitTableShownAboveThreshold(int fundId) {
        FundPortfolio fp = fund(fundId);
        Verify.assertTrue(fp.reitExposure() >= REIT_TABLE_THRESHOLD, "Test data: fund " + fundId + " should have >= 20 % REIT but has " + fp.reitExposure());
        Verify.assertTrue(fp.hasReitTable(), "Fund " + fundId + " (REIT " + fp.reitExposure() + " %) must show the REIT table, tables=" + fp.holdingTableIds);
        Verify.assertEquals(fp.holdingHeadings.get(REITSInvitsPage.TABLE_REIT), "Top REITs & InvITs Holdings", "REIT table heading");
        Verify.assertTrue(fp.holdings.get(REITSInvitsPage.TABLE_REIT).size() > 0, "REIT table should list holdings");
    }

    @Test(description = "TC-REIT-009 | R3 | PRODUCT FINDING: Motilal Oswal Nifty REITs & Realty Index has 60 % REIT but no 'Top REITs & InvITs Holdings' table")
    public void tc009_motilalIndexShowsReitTable() {
        FundPortfolio fp = fund(MOTILAL_REIT_IDX);
        Verify.assertTrue(fp.reitExposure() >= REIT_TABLE_THRESHOLD, "Test data: Motilal index should have >= 20 % REIT, has " + fp.reitExposure());
        Verify.assertTrue(fp.hasReitTable(), "Motilal index (REIT " + fp.reitExposure() + " %) must show the REIT table, tables=" + fp.holdingTableIds);
    }

    /** PM answer Q1 (2026-12-04): for FoF pages VRO lists the underlying funds as holdings; the REIT table does not apply. Not a bug (BUG-2 closed). */
    @Test(description = "TC-REIT-010 | R3 | PM-confirmed: Mahindra Manulife Asia Pacific REITs FoF (99 % REIT) lists its underlying fund in holdings and shows NO 'Top REITs & InvITs Holdings' table")
    public void tc010_mahindraFofShowsUnderlyingFundNotReitTable() {
        FundPortfolio fp = fund(MAHINDRA_REIT_FOF);
        Verify.assertTrue(fp.reitExposure() >= REIT_TABLE_THRESHOLD, "Test data: Mahindra FoF should have >= 20 % REIT, has " + fp.reitExposure());
        Verify.assertFalse(fp.hasReitTable(), "FoF page must not show the REIT table (PM Q1), tables=" + fp.holdingTableIds);
        Verify.assertTrue(fp.holdings.containsKey(REITSInvitsPage.TABLE_EQUITY) && fp.holdings.get(REITSInvitsPage.TABLE_EQUITY).size() > 0,
                "FoF page should list the underlying fund(s) in its holdings table, tables=" + fp.holdingTableIds);
    }

    @DataProvider(name = "thresholdRuleFunds")
    public Object[][] thresholdRuleFunds() {
        List<Object[]> rows = new ArrayList<>();
        for (int id : new int[]{WHITEOAK_DY, HDFC_BSE_REIT_IDX, EDELWEISS_REIT_IDX, MOTILAL_REIT_IDX, FRANKLIN_DY, PP_ELSS, EDELWEISS_TECH,
                ABSL_LARGE_MID, NAVI_REIT_IDX, DEBT_NO_REIT, COMMODITY_FUND}) {
            rows.add(new Object[]{id});
        }
        for (int id : DEBT_WITH_REIT) {
            rows.add(new Object[]{id});
        }
        for (int id : HYBRIDS) {
            rows.add(new Object[]{id});
        }
        return rows.toArray(new Object[0][]);
    }

    @Test(dataProvider = "thresholdRuleFunds", description = "TC-REIT-011 | R3,R3a | REIT table is present exactly when REIT >= 20 % on an equity/hybrid page")
    public void tc011_thresholdRule(int fundId) {
        FundPortfolio fp = fund(fundId);
        boolean eligibleLayout = isEquityLayout(fp) || isHybridLayout(fp);
        boolean expected = eligibleLayout && fp.reitExposure() >= REIT_TABLE_THRESHOLD;
        Verify.assertEquals(fp.hasReitTable(), expected, "Fund " + fundId + " REIT exposure " + fp.reitExposure()
                + " % layout(equity/hybrid=" + eligibleLayout + ") -> REIT table expected=" + expected + ", tables=" + fp.holdingTableIds);
    }

    @Test(description = "TC-REIT-012 | R3a | Below 20 %: neither the table nor an empty 'Top REITs & InvITs Holdings' heading is rendered")
    public void tc012_belowThresholdNoTableNoHeading() {
        for (int id : new int[]{FRANKLIN_DY, PP_ELSS, DEBT_WITH_REIT[0], HYBRIDS[0], HYBRIDS[1]}) {
            FundPortfolio fp = fund(id);
            Verify.assertTrue(fp.reitExposure() > 0 && fp.reitExposure() < REIT_TABLE_THRESHOLD,
                    "Test data: fund " + id + " should have 0 < REIT < 20, has " + fp.reitExposure());
            Verify.assertFalse(fp.hasReitTable(), "Fund " + id + " (REIT " + fp.reitExposure() + " %) must NOT show the REIT table");
            Verify.assertFalse(fp.holdingHeadings.containsValue("Top REITs & InvITs Holdings"), "Fund " + id + " must not show an orphan REIT heading");
        }
    }

    @Test(description = "TC-REIT-013 | R3a | Zero REIT exposure (equity funds, REIT-named index with 0 %): no REIT table")
    public void tc013_zeroExposureNoTable() {
        for (int id : new int[]{EDELWEISS_TECH, ABSL_LARGE_MID, NAVI_REIT_IDX}) {
            FundPortfolio fp = fund(id);
            Verify.assertEquals(fp.reitExposure(), 0.0, "Test data: fund " + id + " REIT exposure");
            Verify.assertFalse(fp.hasReitTable(), "Fund " + id + " has no REIT exposure and must not show the REIT table");
        }
    }

    @Test(enabled = false, description = "TC-REIT-014 | R3a | Boundary: fund with exactly 20.00 % REIT/InvIT shows the table (SKIPPED per PM Q10: no such fund, dev will not seed)")
    public void tc014_exactlyTwentyPercentShowsTable() {
        // No fund at exactly 20.00 % exists on QA2 - ask dev to seed one, then assert hasReitTable() == true.
    }

    @Test(enabled = false, description = "TC-REIT-015 | R3a | Boundary: fund with 19.99 % REIT/InvIT hides the table (SKIPPED per PM Q10: no such fund, dev will not seed)")
    public void tc015_justBelowTwentyPercentHidesTable() {
        // No fund at 19.99 % exists on QA2 - ask dev to seed one, then assert hasReitTable() == false.
    }

    // =============================================================================================================
    // R4..R7 - order of the tables per fund type
    // =============================================================================================================

    @Test(dataProvider = "reitTableFunds", description = "TC-REIT-016 | R4 | Equity fund page order: Top (Equity) Holdings first, then Top REITs & InvITs Holdings, nothing else")
    public void tc016_equityPageOrder(int fundId) {
        FundPortfolio fp = fund(fundId);
        Verify.assertTrue(isEquityLayout(fp), "Fund " + fundId + " should use the equity page layout, tables=" + fp.holdingTableIds);
        Verify.assertEquals(fp.holdingTableIds, Arrays.asList(REITSInvitsPage.TABLE_EQUITY, REITSInvitsPage.TABLE_REIT),
                "Equity page table order for fund " + fundId);
    }

    @Test(description = "TC-REIT-017 | R5 | Debt fund page: only 'Top Debt Holdings', no REIT table (REIT < 20 % funds)")
    public void tc017_debtPageUnchanged() {
        List<Integer> debt = new ArrayList<>();
        for (int id : DEBT_WITH_REIT) {
            debt.add(id);
        }
        debt.add(DEBT_NO_REIT);
        for (int id : debt) {
            FundPortfolio fp = fund(id);
            Verify.assertTrue(isDebtLayout(fp), "Fund " + id + " should use the debt page layout, tables=" + fp.holdingTableIds);
            Verify.assertEquals(fp.holdingTableIds, Arrays.asList(REITSInvitsPage.TABLE_DEBT), "Debt page tables for fund " + id);
        }
    }

    @Test(enabled = false, description = "TC-REIT-018 | R5 | Debt fund with >= 20 % REIT/InvIT still shows only the Debt table (SKIPPED per PM Q10: no such fund)")
    public void tc018_debtPageWithHighReitStillNoReitTable() {
        // No debt fund with >= 20 % REIT exists on QA2.
    }

    @Test(description = "TC-REIT-019 | R6 | Hybrid fund page order: Top Equity Holdings, then Top Debt Holdings; no REIT table below 20 %")
    public void tc019_hybridPageOrder() {
        for (int id : HYBRIDS) {
            FundPortfolio fp = fund(id);
            Verify.assertTrue(isHybridLayout(fp), "Fund " + id + " should use the hybrid page layout, tables=" + fp.holdingTableIds);
            Verify.assertEquals(fp.holdingTableIds, Arrays.asList(REITSInvitsPage.TABLE_EQUITY, REITSInvitsPage.TABLE_DEBT), "Hybrid page order for fund " + id);
            Verify.assertEquals(fp.holdingHeadings.get(REITSInvitsPage.TABLE_EQUITY), "Top Equity Holdings", "Hybrid equity heading, fund " + id);
            Verify.assertEquals(fp.holdingHeadings.get(REITSInvitsPage.TABLE_DEBT), "Top Debt Holdings", "Hybrid debt heading, fund " + id);
        }
    }

    @Test(enabled = false, description = "TC-REIT-020 | R6 | Hybrid fund with >= 20 % REIT/InvIT: Equity, Debt, then REITs & InvITs (SKIPPED per PM Q10: no such fund)")
    public void tc020_hybridPageOrderWithReitTable() {
        // No hybrid-layout fund with >= 20 % REIT exists on QA2 (WhiteOak Dividend Yield renders with the equity layout).
    }

    @Test(description = "TC-REIT-021 | R7 | Commodity (gold) fund page: no REIT table, one holdings table, unchanged")
    public void tc021_commodityPageUnchanged() {
        FundPortfolio fp = fund(COMMODITY_FUND);
        Verify.assertFalse(fp.hasReitTable(), "Commodity fund must not show a REIT table");
        Verify.assertEquals(fp.holdingTableIds.size(), 1, "Commodity fund should keep its single holdings table, tables=" + fp.holdingTableIds);
        logStep("Commodity fund heading (informational): " + fp.holdingHeadings);
    }

    /** PM answer Q6 (2026-12-04): renaming "Top Holdings" to "Top Equity Holdings" / "Top Commodity Holdings" is wanted ("better to rename"). Fails until done (BUG-5). */
    @Test(dataProvider = "reitTableFunds", description = "TC-REIT-044 | R4 | PM Q6: equity fund page heading of the first holdings table is 'Top Equity Holdings'")
    public void tc044_equityHoldingsHeadingRenamed(int fundId) {
        FundPortfolio fp = fund(fundId);
        Verify.assertEquals(fp.holdingHeadings.get(REITSInvitsPage.TABLE_EQUITY), "Top Equity Holdings", "Equity page holdings heading, fund " + fundId);
    }

    @Test(description = "TC-REIT-045 | R7 | PM Q6: commodity fund page heading is 'Top Commodity Holdings'")
    public void tc045_commodityHoldingsHeadingRenamed() {
        FundPortfolio fp = fund(COMMODITY_FUND);
        Verify.assertTrue(fp.holdingHeadings.containsValue("Top Commodity Holdings"), "Commodity page heading, found " + fp.holdingHeadings);
    }

    // =============================================================================================================
    // R8 - REIT table format == Top Equity Holdings format
    // =============================================================================================================

    @Test(dataProvider = "reitTableFunds", description = "TC-REIT-022 | R8 | REIT table has the same columns as the Top Equity Holdings table")
    public void tc022_reitTableSameColumnsAsEquity(int fundId) {
        FundPortfolio fp = fund(fundId);
        Verify.assertTrue(fp.hasReitTable(), "Fund " + fundId + " should show the REIT table");
        Verify.assertEquals(fp.holdingHeaders.get(REITSInvitsPage.TABLE_REIT), fp.holdingHeaders.get(REITSInvitsPage.TABLE_EQUITY),
                "REIT table columns vs equity table columns, fund " + fundId);
    }

    @Test(dataProvider = "reitTableFunds", description = "TC-REIT-023 | R8 | REIT table rows: named, numeric % Assets > 0, sorted high to low")
    public void tc023_reitTableRowsWellFormed(int fundId) {
        FundPortfolio fp = fund(fundId);
        List<REITSInvitsPage.HoldingRow> rows = fp.holdings.get(REITSInvitsPage.TABLE_REIT);
        Verify.assertTrue(rows != null && !rows.isEmpty(), "Fund " + fundId + " REIT table should have rows");
        double previous = Double.MAX_VALUE;
        for (REITSInvitsPage.HoldingRow r : rows) {
            Verify.assertTrue(!r.name.isEmpty(), "REIT row has a name");
            Verify.assertTrue(!Double.isNaN(r.percent) && r.percent > 0, "REIT row '" + r.name + "' needs a numeric % Assets > 0, got " + r.percent);
            Verify.assertTrue(r.percent <= previous + 0.0001, "REIT rows must be sorted high to low; '" + r.name + "' " + r.percent + " after " + previous);
            previous = r.percent;
        }
    }

    @Test(dataProvider = "reitTableFunds", description = "TC-REIT-024 | R8 | REIT table has the same extras as the equity table: 'Holding Trend' month selector and 'As on' date")
    public void tc024_reitTableHasTrendSelectorAndDate(int fundId) {
        FundPortfolio fp = fund(fundId);
        Verify.assertTrue(fp.reitTrendDropdownPresent, "Fund " + fundId + " REIT table should have its Holding Trend month selector");
        Verify.assertTrue(fp.asOfDate.startsWith("As on"), "Fund " + fundId + " should show the 'As on <date>' note, got '" + fp.asOfDate + "'");
    }

    // =============================================================================================================
    // R9 / R10 - every table holds its own asset class only
    // =============================================================================================================

    @Test(description = "TC-REIT-025 | R9 | REIT/InvIT securities are not listed in 'Top Debt Holdings' of debt and hybrid funds")
    public void tc025_noReitInTopDebtHoldings() {
        Set<String> reitNames = knownReitSecurityNames();
        Verify.assertTrue(!reitNames.isEmpty(), "Test data: need REIT security names from the REIT tables");
        List<Integer> funds = new ArrayList<>();
        for (int id : DEBT_WITH_REIT) {
            funds.add(id);
        }
        for (int id : HYBRIDS) {
            funds.add(id);
        }
        for (int id : funds) {
            FundPortfolio fp = fund(id);
            for (String n : fp.holdingNames(REITSInvitsPage.TABLE_DEBT)) {
                Verify.assertFalse(reitNames.contains(norm(n)), "Fund " + id + " 'Top Debt Holdings' lists the REIT/InvIT '" + n + "'");
            }
        }
    }

    @Test(description = "TC-REIT-026 | R9 | REIT/InvIT securities are not listed in 'Top (Equity) Holdings'; REIT table has no equity shares")
    public void tc026_noReitInTopEquityHoldings() {
        Set<String> reitNames = knownReitSecurityNames();
        for (int id : REIT_TABLE_FUNDS) {
            FundPortfolio fp = fund(id);
            for (String n : fp.holdingNames(REITSInvitsPage.TABLE_EQUITY)) {
                Verify.assertFalse(reitNames.contains(norm(n)), "Fund " + id + " 'Top Holdings' (equity) lists the REIT/InvIT '" + n + "'");
            }
        }
        for (int id : new int[]{FRANKLIN_DY, PP_ELSS}) {
            for (String n : fund(id).holdingNames(REITSInvitsPage.TABLE_EQUITY)) {
                Verify.assertFalse(reitNames.contains(norm(n)), "Fund " + id + " (REIT < 20 %) 'Top Holdings' lists the REIT/InvIT '" + n + "'");
            }
        }
    }

    @Test(description = "TC-REIT-027 | R10 | MF holdings are classed by the fund's primary category: equity-category REIT index funds are not in the Analysis 'Fixed Income Investments' list")
    public void tc027_mfClassifiedByPrimaryCategory() {
        page.openTracker(TrackerTab.ANALYSIS, LABEL_MF_WITH_REIT_FUNDS);
        List<List<String>> rows = page.debtInvestmentRows();
        Verify.assertTrue(!rows.isEmpty(), "Fixed income list of " + LABEL_MF_WITH_REIT_FUNDS + " should not be empty");
        for (List<String> r : rows) {
            String n = norm(r.get(0));
            Verify.assertFalse(n.contains("reits & realty index") || n.contains("reits and commercial real estate index")
                    || n.contains("asia pacific reits fof"), "Equity-category REIT mutual fund listed as a fixed income investment: " + r);
        }
    }

    // =============================================================================================================
    // R11 / R12 / R13 - Portfolio Analysis
    // =============================================================================================================

    @Test(description = "TC-REIT-028 | R11 | Debt Credit Rating only has the standard rating buckets - no REIT/InvIT bucket")
    public void tc028_debtCreditRatingBuckets() {
        page.openTracker(TrackerTab.ANALYSIS, LABEL_MF_WITH_REIT_FUNDS);
        Verify.assertTrue(page.isDebtCreditRatingCardPresent(), "Debt Credit Rating card should be shown for a portfolio with debt");
        List<String> buckets = page.debtCreditRatingBuckets();
        logStep("Debt Credit Rating buckets: " + buckets);
        List<String> allowed = Arrays.asList("High", "Medium", "Low", "Not Applicable");
        Verify.assertTrue(!buckets.isEmpty(), "Debt Credit Rating should list rating buckets");
        for (String b : buckets) {
            Verify.assertTrue(allowed.contains(b), "Unexpected Debt Credit Rating bucket '" + b + "' (REITs & InvITs must not be rated debt)");
        }
    }

    @Test(description = "TC-REIT-029 | R11,R13 | A portfolio with only REITs/InvITs has no Debt Credit Rating card and no Asset Allocation card")
    public void tc029_reitOnlyPortfolioHasNoDebtCards() {
        page.openTracker(TrackerTab.ANALYSIS, LABEL_REIT_ONLY);
        Verify.assertFalse(page.isDebtCreditRatingCardPresent(), "REIT-only portfolio must not show 'Debt Credit Rating'");
        Verify.assertFalse(page.isAnalysisAssetAllocationCardPresent(), "REIT-only portfolio must not show an Asset Allocation card (REITs & InvITs are not analysed yet)");
    }

    @Test(description = "TC-REIT-030 | R12 | PRODUCT FINDING: 'See Debt Investments' list must not include REIT/InvIT instruments")
    public void tc030_seeDebtInvestmentsHasNoReit() {
        // PM Q5: debt securities ISSUED by a REIT/InvIT (e.g. Altius Telecom Infrastructure Trust bonds, type Bonds/Debentures) stay in the list; only REIT/InvIT units must be absent.
        page.openTracker(TrackerTab.ANALYSIS, LABEL_MF_WITH_REIT_FUNDS);
        Verify.assertTrue(page.isSeeDebtInvestmentsLinkPresent(), "'See Debt Investments' link should exist for this portfolio");
        List<List<String>> rows = page.debtInvestmentRows();
        Verify.assertTrue(!rows.isEmpty(), "Debt investments list should not be empty");
        for (List<String> r : rows) {
            String type = norm(r.get(1));
            boolean reit = type.contains("real estate investment trust") || type.contains("infrastructure investment trust")
                    || type.contains("reit") || type.contains("invit");
            if (reit && !evidenceAttached) {
                TestListener.attachScreenshot("See Debt Investments modal, offending row highlighted", page.debtRowEvidence(r.get(0)));
                evidenceAttached = true;
            }
            Verify.assertFalse(reit, "'See Debt Investments' lists a REIT/InvIT instrument: " + r);
        }
    }

    @Test(description = "TC-REIT-031 | R12 | REIT-only portfolio: no 'See Debt Investments' link at all")
    public void tc031_reitOnlyPortfolioNoDebtInvestmentsLink() {
        page.openTracker(TrackerTab.ANALYSIS, LABEL_REIT_ONLY);
        Verify.assertFalse(page.isSeeDebtInvestmentsLinkPresent(), "REIT-only portfolio must not offer 'See Debt Investments'");
    }

    @DataProvider(name = "analysisLabels")
    public Object[][] analysisLabels() {
        return new Object[][]{{LABEL_REIT_ONLY}, {LABEL_MF_WITH_REIT_FUNDS}, {LABEL_MF_PLUS_REIT}};
    }

    @Test(dataProvider = "analysisLabels", description = "TC-REIT-032 | R13 | Analysis tab has no REITs & InvITs card and the Asset Allocation card does not mention them")
    public void tc032_noReitCardInAnalysis(String label) {
        page.openTracker(TrackerTab.ANALYSIS, label);
        for (String heading : page.analysisCardHeadings()) {
            String h = heading.toLowerCase(Locale.ROOT);
            Verify.assertFalse(h.contains("reit") || h.contains("invit") || h.contains("real estate") || h.contains("alternative"),
                    "Analysis of " + label + " must not have a REIT/InvIT card, found heading '" + heading + "'");
        }
        String allocation = page.analysisAssetAllocationText().toLowerCase(Locale.ROOT);
        Verify.assertFalse(allocation.contains("reit") || allocation.contains("invit") || allocation.contains("real estate") || allocation.contains("alternative"),
                "Analysis Asset Allocation card of " + label + " must not mention REITs/InvITs: " + allocation);
    }

    // =============================================================================================================
    // R14 / R15 / R16 - Equity Concentration
    // =============================================================================================================

    @DataProvider(name = "concentrationFunds")
    public Object[][] concentrationFunds() {
        List<Object[]> rows = new ArrayList<>();
        for (int id : EQUITY_CONCENTRATION_FUNDS) {
            rows.add(new Object[]{id});
        }
        for (int id : new int[]{HYBRIDS[0], HYBRIDS[1], HYBRIDS[6]}) { // BAF, aggressive hybrid, arbitrage (futures)
            rows.add(new Object[]{id});
        }
        return rows.toArray(new Object[0][]);
    }

    @Test(dataProvider = "concentrationFunds", description = "TC-REIT-033 | R14 | Top 10 / Top 5 Stocks equal the sum of the top 10 / 5 equity holdings (equity shares, futures and foreign equity included)")
    public void tc033_topTenTopFiveMatchHoldings(int fundId) {
        FundPortfolio fp = fund(fundId);
        ConcentrationBlock block = fp.equityConcentration();
        Verify.assertTrue(block != null, "Fund " + fundId + " should have an equity concentration block");
        double top10 = block.fundValue("Top 10");
        double top5 = block.fundValue("Top 5");
        Verify.assertTrue(!Double.isNaN(top10) && !Double.isNaN(top5), "Fund " + fundId + " Top 10 / Top 5 should be numbers: " + block.rows.size() + " rows");
        double listed10 = fp.sumTopEquityHoldings(10);
        double listed5 = fp.sumTopEquityHoldings(5);
        Verify.assertTrue(Math.abs(top10 - listed10) <= TOLERANCE, "Fund " + fundId + " Top 10 = " + top10 + " but top 10 listed holdings add up to " + listed10);
        Verify.assertTrue(Math.abs(top5 - listed5) <= TOLERANCE, "Fund " + fundId + " Top 5 = " + top5 + " but top 5 listed holdings add up to " + listed5);
        Verify.assertTrue(top10 >= top5, "Top 10 must be >= Top 5 for fund " + fundId);
    }

    @DataProvider(name = "equityAndHybridFunds")
    public Object[][] equityAndHybridFunds() {
        List<Object[]> rows = new ArrayList<>();
        for (int id : new int[]{ABSL_LARGE_MID, EDELWEISS_TECH, WHITEOAK_DY, FRANKLIN_DY, HDFC_BSE_REIT_IDX}) {
            rows.add(new Object[]{id});
        }
        for (int id : HYBRIDS) {
            rows.add(new Object[]{id});
        }
        return rows.toArray(new Object[0][]);
    }

    @Test(dataProvider = "equityAndHybridFunds", description = "TC-REIT-034 | R15 | Equity Concentration has a 'Category' column next to 'Fund', filled for the numeric metrics")
    public void tc034_categoryColumn(int fundId) {
        FundPortfolio fp = fund(fundId);
        ConcentrationBlock block = fp.equityConcentration();
        Verify.assertTrue(block != null, "Fund " + fundId + " should have an equity concentration block");
        Verify.assertEquals(block.headers, Arrays.asList("", "Fund", "Category"), "Concentration column headers, fund " + fundId);
        for (String prefix : new String[]{"No. of Stocks", "Top 10", "Top 5"}) {
            Verify.assertTrue(!Double.isNaN(block.categoryValue(prefix)), "Fund " + fundId + " should show a category figure for '" + prefix + "'");
        }
    }

    @DataProvider(name = "hybridFunds")
    public Object[][] hybridFunds() {
        List<Object[]> rows = new ArrayList<>();
        for (int id : HYBRIDS) {
            rows.add(new Object[]{id});
        }
        return rows.toArray(new Object[0][]);
    }

    @Test(dataProvider = "hybridFunds", description = "TC-REIT-035 | R16 | Hybrid page Equity Concentration has no bond metrics (Number of bonds / securities, Maturity, Duration, Yield, Credit Rating)")
    public void tc035_hybridEquityConcentrationHasNoBondMetrics(int fundId) {
        ConcentrationBlock block = fund(fundId).equityConcentration();
        Verify.assertTrue(block != null, "Fund " + fundId + " should have an equity concentration block");
        for (String label : block.labels()) {
            String l = label.toLowerCase(Locale.ROOT);
            Verify.assertFalse(l.contains("bond") || l.contains("securities") || l.contains("maturity") || l.contains("duration")
                    || l.contains("yield") || l.contains("credit rating"), "Fund " + fundId + " Equity Concentration shows the bond metric '" + label + "'");
        }
    }

    /** PM answer Q4 (2026-12-04): "Top 10 Stocks" or "Top 10 Holdings" are both fine (ideally same as equity pages). BUG-4 downgraded to a cosmetic note. */
    @Test(dataProvider = "hybridFunds", description = "TC-REIT-036 | R16 | Hybrid Equity Concentration structure matches the Equity pages (PM Q4: 'Top 10 Holdings' accepted in place of 'Top 10 Stocks')")
    public void tc036_hybridEquityConcentrationSameAsEquityPages(int fundId) {
        List<String> equityPageLabels = fund(ABSL_LARGE_MID).equityConcentration().labels();
        List<String> hybridLabels = new ArrayList<>();
        for (String l : fund(fundId).equityConcentration().labels()) {
            hybridLabels.add(l.replace("Top 10 Holdings", "Top 10 Stocks").replace("Top 5 Holdings", "Top 5 Stocks"));
        }
        Verify.assertEquals(hybridLabels, equityPageLabels, "Hybrid fund " + fundId + " Equity Concentration labels vs equity page labels (Holdings/Stocks wording tolerated)");
    }

    @Test(dataProvider = "hybridFunds", description = "TC-REIT-037 | R16 | Hybrid pages keep the bond metrics in a separate 'Debt Concentration' block (not removed)")
    public void tc037_hybridKeepsDebtConcentration(int fundId) {
        FundPortfolio fp = fund(fundId);
        ConcentrationBlock debt = fp.debtConcentration();
        Verify.assertTrue(debt != null, "Hybrid fund " + fundId + " should still have a 'Debt Concentration' block");
        Verify.assertEquals(fp.equityConcentration().heading, "Equity Concentration", "Hybrid equity block heading, fund " + fundId);
        List<String> debtLabels = debt.labels();
        Verify.assertTrue(debtLabels.contains("Average Maturity (yrs)"), "Debt Concentration of fund " + fundId + " keeps 'Average Maturity (yrs)': " + debtLabels);
    }

    @Test(description = "TC-REIT-038 | R16 | Equity pages show a single 'Concentration' block with the equity metrics only (unchanged)")
    public void tc038_equityPagesKeepSingleConcentration() {
        for (int id : new int[]{ABSL_LARGE_MID, EDELWEISS_TECH, PP_ELSS, WHITEOAK_DY}) {
            FundPortfolio fp = fund(id);
            Verify.assertEquals(fp.concentration.size(), 1, "Equity page " + id + " should have one concentration block");
            Verify.assertEquals(fp.equityConcentration().heading, "Concentration", "Equity page " + id + " block heading");
            Verify.assertEquals(fp.equityConcentration().labels(),
                    Arrays.asList("No. of Stocks", "Top 10 Stocks", "Top 5 Stocks", "Top 3 Sectors", "Portfolio P/B Ratio", "Portfolio P/E Ratio"),
                    "Equity page " + id + " concentration metrics");
        }
    }

    // =============================================================================================================
    // R17 - all platforms
    // =============================================================================================================

    @Test(description = "TC-REIT-039 | R17 | Advisor web (advisorqa2): fund page and tracker both reflect the change (smoke across both surfaces)")
    public void tc039_advisorWebBothSurfaces() {
        Verify.assertTrue(fund(WHITEOAK_DY).hasReitTable(), "Advisor web fund page shows the REIT table");
        page.openTracker(TrackerTab.DASHBOARD, LABEL_REIT_ONLY);
        Verify.assertTrue(page.dashboardAssetClassNames().contains("REITs & InvITs"), "Advisor web tracker shows 'REITs & InvITs'");
    }

    @Test(enabled = false, description = "TC-REIT-040 | R17 | VRO web (non-advisor host): fund page + tracker reflect the change")
    public void tc040_vroWeb() {
        // The suite account is served by the advisorqa2 host. Point -Dreit.base.url at the VRO web QA host and re-run
        // this class once its host/credentials are known.
    }

    @Test(enabled = false, description = "TC-REIT-041 | R17 | VRO App: REIT table, Concentration, tracker label (mobile app, not drivable by Selenium)")
    public void tc041_vroApp() {
        // Manual / Appium scope.
    }

    @Test(enabled = false, description = "TC-REIT-042 | R17 | Advisor App: REIT table, Concentration, tracker label (mobile app, not drivable by Selenium)")
    public void tc042_advisorApp() {
        // Manual / Appium scope.
    }

    @Test(enabled = false, description = "TC-REIT-043 | R17 | SIF details pages follow the same table order and threshold rule (N/A for now per PM Q9: no SIF holds REITs/InvITs; text checks live in SifReitsInvitsTest)")
    public void tc043_sifPages() {
        // PM Q9: no SIF currently holds REIT/InvIT securities, so nothing to verify. Re-enable when one does: add the SIF ids to the dataproviders above (same assertions apply).
    }
}
