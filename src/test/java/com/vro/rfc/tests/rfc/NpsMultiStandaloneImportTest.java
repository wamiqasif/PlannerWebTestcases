package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/** RFC #36944 REQ-02: more than one standalone scheme in one file, each a separate entry (synthetic SYNTHETIC_S2). */
public class NpsMultiStandaloneImportTest extends NpsImportTestBase {

    @Override
    protected String realFileName() {
        return "SYNTHETIC_S2_two_standalone_schemes.csv";
    }

    @Test(groups = "import", description = "TC-36944-012 | REQ-02 | Two standalone holdings are each imported as a separate entry with 100% of their own contribution")
    public void tc012_multipleStandaloneHoldingsSeparate() {
        requireImported();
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
}
