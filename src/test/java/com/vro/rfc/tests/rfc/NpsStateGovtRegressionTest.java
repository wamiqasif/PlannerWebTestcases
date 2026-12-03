package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Map;

/**
 * Regression: State Government (non Multi-NAV) Protean files must keep importing as before. FY25-26 file then FY26-27
 * file of the same PRAN (110103016475): LIC, SBI and UTI State Govt schemes, ordinary "By Contribution" narrations.
 */
public class NpsStateGovtRegressionTest extends NpsImportTestBase {

    @Override
    protected List<String> fileNames() {
        return List.of("protean-state-gs-110103016475.csv", "protean-state-gs-110103016475 (1).csv");
    }

    @Test(groups = "import", description = "TC-36944-048 | REQ-13 | State Govt files (FY25-26 then FY26-27) import and the LIC, SBI and UTI holdings end at the file closing units")
    public void tc048_stateGovtFilesImport() {
        ensureScenario();
        Verify.assertEquals(importStatuses, List.of("SUCCESS", "SUCCESS"), "Import statuses of the two State Govt files");
        Map<String, String> expected = Map.of("LIC", "11,417.5158", "SBI", "11,680.0649", "UTI", "10,847.3980");
        for (Map.Entry<String, String> e : expected.entrySet()) {
            List<String> rows = rowsByHeading(e.getKey() + " Pension Fund");
            Verify.assertTrue(!rows.isEmpty(), "No imported State Govt holding for " + e.getKey() + ". Imported: " + headings.values());
            Verify.assertEquals(closingBalanceOf(rows), e.getValue(), "Closing units of " + e.getKey() + " State Govt holding");
        }
    }

    @Test(groups = "import", description = "TC-36944-020 | REQ-05/06 | Ordinary contribution narrations are NOT treated as Scheme Preference Change")
    public void tc020_ordinaryNarrationsAreNotSchemePrefChange() {
        requireImported();
        Verify.assertTrue(!transactions.isEmpty(), "No holdings imported, nothing to check");
        for (Map.Entry<String, List<String>> e : transactions.entrySet()) {
            Verify.assertTrue(e.getValue().stream().anyMatch(r -> r.contains("Investment in NPS")),
                    "Holding " + headings.get(e.getKey()) + " must contain ordinary contribution rows");
            Verify.assertTrue(e.getValue().stream().noneMatch(r -> r.contains("Scheme Pref Change")),
                    "Ordinary narrations must not become Scheme Pref Change in " + headings.get(e.getKey()));
        }
    }
}
