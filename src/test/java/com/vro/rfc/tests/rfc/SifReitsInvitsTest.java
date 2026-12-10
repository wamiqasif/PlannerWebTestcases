package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import com.vro.rfc.base.Verify;
import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.pages.SifFundPage;
import com.vro.rfc.pages.SifFundPage.SifPortfolio;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;

/**
 * PRD "REITs inclusion in top holdings listing on fund/SIF pages" - the SIF half (REITSInvitsTest covers mutual funds).
 * Test IDs: TC-SIF-REIT-NNN, requirement ids R1..R18 from docs/REIT-InvIT-PRD-traceability.md.
 * READ-ONLY, public SIF details pages on VRO web (qa.valueresearch.in/sif/&lt;name&gt;-&lt;plan id&gt;/).
 *
 * No SIF holds REITs/InvITs today (PM Q9), so two groups exist:
 *  - TEXT checks (sif.funds in config.properties): labels, absence of the REIT table below the 20 % threshold,
 *    table order, no REIT/InvIT leaking into the equity/debt tables.
 *  - REIT checks (sif.reit.funds, empty now): threshold table, order, format. They SKIP until a SIF that really holds
 *    REITs/InvITs is listed there. Value format: comma separated "&lt;name-slug&gt;-&lt;plan id&gt;", e.g.
 *    apex-hybrid-long-short-fund-direct-plan-5000124
 */
public class SifReitsInvitsTest extends BaseTest {

    private static final double REIT_TABLE_THRESHOLD = 20.0;
    private static final Pattern REIT_WORDS = Pattern.compile("\\bREIT|InvIT|Real Estate Investment Trust|Infrastructure Investment Trust",
            Pattern.CASE_INSENSITIVE);
    private static final List<String> EXPECTED_ORDER = Arrays.asList(SifFundPage.HEADING_EQUITY, SifFundPage.HEADING_DEBT,
            SifFundPage.HEADING_REIT);

    private SifFundPage page;
    private final Map<String, SifPortfolio> cache = new HashMap<>();

    @BeforeClass(alwaysRun = true)
    public void initPage() {
        page = new SifFundPage(driver);
    }

    @Override
    protected void onBrowserRestarted() {
        page = new SifFundPage(driver);
    }

    private static List<String> configured(String key, String def) {
        String raw = System.getProperty(key, ConfigReader.getProperty(key, def));
        List<String> out = new ArrayList<>();
        for (String s : raw.split(",")) {
            if (!s.trim().isEmpty()) {
                out.add(s.trim());
            }
        }
        return out;
    }

    private static List<String> textSifs() {
        return configured("sif.funds", "apex-hybrid-long-short-fund-direct-plan-5000124");
    }

    private static List<String> reitSifs() {
        return configured("sif.reit.funds", "");
    }

    private SifPortfolio sif(String slug) {
        SifPortfolio p = cache.get(slug);
        if (p == null) {
            p = page.read(slug);
            cache.put(slug, p);
            logStep("SIF " + slug + ": allocation=" + p.assetAllocation + " headings=" + p.holdingHeadings
                    + " concentration=" + p.concentration.keySet());
        }
        return p;
    }

    private static List<String> reitSifsOrSkip() {
        List<String> l = reitSifs();
        if (l.isEmpty()) {
            throw new SkipException("No SIF that holds REITs/InvITs yet (PM Q9). Add one to sif.reit.funds in config.properties");
        }
        return l;
    }

    // ---- text checks (no REIT-holding SIF needed) --------------------------------------------------------------------

    @Test(description = "TC-SIF-REIT-001 | R1 | SIF Asset Allocation must not use the old class names 'Real Estate' / 'Alternatives' (PRODUCT FINDING if it fails)")
    public void tc001_oldAssetClassNameGone() {
        for (String slug : textSifs()) {
            for (String label : sif(slug).assetAllocation.keySet()) {
                Verify.assertFalse(label.equalsIgnoreCase("Real Estate") || label.equalsIgnoreCase("Alternatives"),
                        "SIF " + slug + " Asset Allocation still shows the old class '" + label + "' (PRD: 'REITs & InvITs'); labels=" + sif(slug).assetAllocation.keySet());
            }
        }
    }

    @Test(description = "TC-SIF-REIT-002 | R3/R5 | Below the 20 % threshold no 'Top REITs & InvITs Holdings' heading/table is shown on a SIF page")
    public void tc002_belowThresholdNoReitTable() {
        for (String slug : textSifs()) {
            SifPortfolio p = sif(slug);
            if (p.reitExposure() >= REIT_TABLE_THRESHOLD) {
                logStep("SIF " + slug + " has " + p.reitExposure() + " % REIT/InvIT, threshold rule covered by TC-SIF-REIT-005");
                continue;
            }
            Verify.assertFalse(p.hasReitTable(), "SIF " + slug + " has " + p.reitExposure() + " % REIT/InvIT (< 20 %) but shows '" + SifFundPage.HEADING_REIT + "'");
        }
    }

    @Test(description = "TC-SIF-REIT-003 | R4/R6 | Top holdings tables keep the PRD order: Equity, then Debt, then REITs & InvITs; each table shown once")
    public void tc003_tableOrder() {
        for (String slug : textSifs()) {
            List<String> headings = sif(slug).holdingHeadings;
            int last = -1;
            for (String h : headings) {
                int idx = EXPECTED_ORDER.indexOf(h);
                if (idx < 0) {
                    continue;   // e.g. a Commodity table: PRD says no change
                }
                Verify.assertTrue(idx > last, "SIF " + slug + " table order wrong: " + headings);
                last = idx;
            }
            Verify.assertTrue(!headings.isEmpty(), "SIF " + slug + " shows at least one 'Top ... Holdings' table");
        }
    }

    @Test(description = "TC-SIF-REIT-004 | R9 | Each top-holdings table has only its own asset class: no REIT/InvIT row in the Equity or Debt table")
    public void tc004_reitsNotInEquityOrDebtTables() {
        for (String slug : textSifs()) {
            SifPortfolio p = sif(slug);
            for (String heading : Arrays.asList(SifFundPage.HEADING_EQUITY, SifFundPage.HEADING_DEBT)) {
                List<String> rows = p.holdingRowText.get(heading);
                if (rows == null) {
                    continue;
                }
                for (String row : rows) {
                    Verify.assertFalse(REIT_WORDS.matcher(row).find(), "SIF " + slug + " '" + heading + "' contains a REIT/InvIT row: " + row);
                }
            }
        }
    }

    @Test(description = "TC-SIF-REIT-006 | R15/R16 | If the SIF page has an Equity Concentration block it carries the new 'Category' column")
    public void tc006_equityConcentrationCategoryColumn() {
        boolean seen = false;
        for (String slug : textSifs()) {
            for (Map.Entry<String, List<String>> e : sif(slug).concentration.entrySet()) {
                if (e.getKey().contains("Equity")) {
                    seen = true;
                    Verify.assertTrue(e.getValue().contains("Category"), "SIF " + slug + " '" + e.getKey() + "' header cells " + e.getValue() + " lack 'Category'");
                }
            }
        }
        if (!seen) {
            throw new SkipException("The SIF pages in sif.funds have no Equity Concentration block");
        }
    }

    // ---- REIT-holding SIF checks (skip until sif.reit.funds is filled) -------------------------------------------------

    @Test(description = "TC-SIF-REIT-005 | R3 | SIF with >= 20 % REIT/InvIT shows 'Top REITs & InvITs Holdings', below 20 % it does not")
    public void tc005_thresholdRule() {
        for (String slug : reitSifsOrSkip()) {
            SifPortfolio p = sif(slug);
            boolean expected = p.reitExposure() >= REIT_TABLE_THRESHOLD;
            Verify.assertEquals(p.hasReitTable(), expected, "SIF " + slug + " REIT table shown vs exposure " + p.reitExposure() + " %");
        }
    }

    @Test(description = "TC-SIF-REIT-007 | R1 | SIF holding REITs/InvITs lists 'REITs & InvITs' in Asset Allocation")
    public void tc007_assetAllocationNewName() {
        for (String slug : reitSifsOrSkip()) {
            Verify.assertTrue(sif(slug).assetAllocation.containsKey("REITs & InvITs"),
                    "SIF " + slug + " Asset Allocation must contain 'REITs & InvITs', found " + sif(slug).assetAllocation.keySet());
        }
    }

    @Test(description = "TC-SIF-REIT-008 | R8 | SIF REIT table has the same columns as the Top Equity Holdings table and only REIT/InvIT rows")
    public void tc008_reitTableFormat() {
        for (String slug : reitSifsOrSkip()) {
            SifPortfolio p = sif(slug);
            if (!p.hasReitTable()) {
                logStep("SIF " + slug + " shows no REIT table (below threshold), format not applicable");
                continue;
            }
            Verify.assertEquals(p.holdingHeaders.get(SifFundPage.HEADING_REIT), p.holdingHeaders.get(SifFundPage.HEADING_EQUITY),
                    "SIF " + slug + " REIT table columns equal Equity table columns");
            for (String row : p.holdingRowText.get(SifFundPage.HEADING_REIT)) {
                Verify.assertTrue(REIT_WORDS.matcher(row).find(), "SIF " + slug + " REIT table row is not a REIT/InvIT: " + row);
            }
        }
    }
}
