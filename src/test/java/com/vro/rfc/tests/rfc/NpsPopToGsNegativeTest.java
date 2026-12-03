package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.util.List;

/**
 * RFC #36944 REQ-07 - situations where NO automatic POP -> GS Scheme Preference Change may be added.
 * Each test imports its own scenario into the CLEAN investor (label 89660729) and the holdings are removed
 * after every test, so the tests are independent.
 *
 * NOTE: these are negative checks. While the automatic switch does not exist at all (TC-022 fails), they pass
 * trivially; they only become meaningful once TC-022 passes.
 */
public class NpsPopToGsNegativeTest extends NpsImportTestBase {

    private static final String CLEAN_LABEL = System.getProperty("nps.clean.label.id", "89660729");
    private static final String B1 = "SYNTHETIC_B1_HDFC-E_FY25-26_POP_closing_31Mar.csv";
    private static final String B2 = "SYNTHETIC_B2_HDFC-E_FY26-27_POP_open0_GS_open_positive.csv";
    private static final String B2_GS_OPEN0 = "SYNTHETIC_B2_HDFC-E_GS-open0_FY26-27.csv";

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

    private long spcRows() {
        return txns(null).stream().filter(Txn::isSchemePrefChange).count();
    }

    @Test(groups = "import", description = "TC-36944-024 | REQ-07 | No automatic SPC when there is no closing balance on 31-Mar-2026 (FY26-27 file only)")
    public void tc024_noSwitchWithoutClosingBalance() {
        runScenario(List.of(B2));
        requireImported();
        Verify.assertEquals(spcRows(), 0L, "Scheme Preference Change rows: " + txns(null));
    }

    @Test(groups = "import", description = "TC-36944-025 | REQ-07 | No automatic SPC when the GS opening balance is 0")
    public void tc025_noSwitchWhenGsOpeningZero() {
        runScenario(List.of(B1, B2_GS_OPEN0));
        requireImported();
        Verify.assertEquals(spcRows(), 0L, "Scheme Preference Change rows: " + txns(null));
    }

    @Test(groups = "import", description = "TC-36944-027 | REQ-07 | Re-uploading the FY26-27 file does not add a second automatic SPC")
    public void tc027_reuploadAddsNoSecondSwitch() {
        runScenario(List.of(B1, B2, B2));
        requireImported();
        long credits = txns(null).stream().filter(t -> t.isSchemePrefChange() && t.type().endsWith("Credit")).count();
        // An empty list must not pass: first prove that the automatic switch exists at all (B-9), then that it is not doubled.
        Verify.assertTrue(credits >= 1, "No Scheme Pref Change credit exists after B1 + B2, so 'no second switch' cannot be shown (B-9): " + txns(null));
        Verify.assertTrue(credits <= 1, "More than one SPC credit after re-upload: " + txns(null));
    }
}
