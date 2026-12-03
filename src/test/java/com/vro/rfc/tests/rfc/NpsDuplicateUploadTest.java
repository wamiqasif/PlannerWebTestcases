package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/** Same file uploaded TWICE (2026-27.csv): no duplicate holdings and no duplicated transactions. */
public class NpsDuplicateUploadTest extends NpsImportTestBase {

    @Override
    protected List<String> fileNames() {
        return List.of("2026-27.csv", "2026-27.csv");
    }

    @Test(groups = "import", description = "TC-36944-046a | REQ-13 | Uploading the same file twice does not create duplicate holdings (one holding per scheme)")
    public void tc046a_noDuplicateHoldings() {
        requireImported();
        Verify.assertEquals(importStatuses.size(), 2, "Both uploads must have finished");
        for (String scheme : List.of("Scheme C - TIER I", "Scheme E - TIER I", "Scheme G - TIER I")) {
            long count = headings.values().stream().filter(h -> h.contains(scheme)).count();
            Verify.assertEquals(count, 1L, "Holdings named '" + scheme + "' after the same file was uploaded twice: " + headings.values());
        }
    }

    @Test(groups = "import", description = "TC-36944-046b | REQ-13 | Uploading the same file twice does not duplicate transactions or units")
    public void tc046b_noDuplicateTransactions() {
        requireImported();
        Object[][] expected = {{"Scheme E - TIER I", "11,865.0057"}, {"Scheme C - TIER I", "1,424.2742"}, {"Scheme G - TIER I", "5,349.6847"}};
        for (Object[] e : expected) {
            List<String> rows = rowsByHeading((String) e[0]);
            Verify.assertTrue(!rows.isEmpty(), "No holding for " + e[0]);
            Verify.assertEquals(rows.size(), 5, "Transaction rows of " + e[0] + " (opening + 4 contributions, once): " + rows);
            Verify.assertEquals(closingBalanceOf(rows), e[1], "Closing units of " + e[0] + " must not double");
        }
    }
}
