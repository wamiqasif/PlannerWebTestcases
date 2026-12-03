package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import com.vro.rfc.pages.NpsPortfolioPage;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.util.List;

/**
 * The header "All-Time Returns" of Portfolio > Overview must equal the "Total Return" of the NPS table. Runs on the
 * CLEAN investor (label 89660729), which holds only NPS, so both numbers cover the same holdings. Two scenarios, each
 * imported and removed per test: the control file and the POP -> GS switch files.
 */
public class NpsReturnsHeaderTest extends NpsImportTestBase {

    private static final String CLEAN_LABEL = System.getProperty("nps.clean.label.id", "89660729");

    @Override
    protected String labelId() {
        return CLEAN_LABEL;
    }

    @Override
    protected boolean requiresEmptyInvestor() {
        return true;
    }

    @AfterMethod(alwaysRun = true)
    public void cleanAfterEachScenario() {
        cleanupScenario();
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

    @Test(groups = "import", description = "TC-36944-043a | REQ-10 | Header 'All-Time Returns' equals the NPS table 'Total Return' (control file 2026-27.csv)")
    public void tc043a_headerEqualsTableForControlFile() {
        runScenario(List.of("2026-27.csv"));
        requireImported();
        assertHeaderEqualsTable();
    }

    @Test(groups = "import", description = "TC-36944-043b | REQ-10 | Header 'All-Time Returns' equals the NPS table 'Total Return' (POP -> GS switch files B1 + B2)")
    public void tc043b_headerEqualsTableForSwitchFiles() {
        runScenario(List.of("SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv",
                "SYNTH_B2_FY26-27_POP_open0_GS_open_with_POP_zero_sections.csv"));
        requireImported();
        assertHeaderEqualsTable();
    }
}
