package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

/**
 * RFC #36944 - Multi-NAV file WITHOUT contributions (20260506_093019_…csv, LIC Scheme G + HDFC E/C POP/GS).
 * Imported once in @BeforeClass; the test only verifies. Reproduces bug B-1 (see bugs.md).
 */
public class NpsMnfNoContributionsTest extends NpsImportTestBase {

    @Override
    protected String realFileName() {
        return "20260506_093019_89290_110163222021_4.csv";
    }

    @Test(groups = "import", description = "TC-36944-040 | REQ-05/06/13 | Multi-NAV file WITHOUT contributions imports (bug B-1 repro; expected not FAILED)")
    public void tc040_mnfFileWithoutContributionsImports() {
        ensureScenario();
        Verify.assertTrue(!"FAILED".equals(importStatus),
                "Import of " + realFileName() + " ended as " + importStatus + " (RFC: reduce upload failures)");
    }
}
