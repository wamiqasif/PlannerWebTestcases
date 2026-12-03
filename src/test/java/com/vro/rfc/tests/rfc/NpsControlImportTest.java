package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/**
 * RFC #36944 - control file WITHOUT Multi-NAV narrations (2026-27.csv, POP-named schemes, POP opening
 * balance on 1-Apr-2026 is not 0). Imported once in @BeforeClass; tests only verify.
 */
public class NpsControlImportTest extends NpsImportTestBase {

    @Override
    protected String realFileName() {
        return "2026-27.csv";
    }

    @Test(groups = "import", description = "TC-36944-005 | REQ-13 | Valid NSDL file without Multi-NAV narrations still imports (control)")
    public void tc005_validNsdlFileImports() {
        ensureScenario();
        Verify.assertEquals(importStatus, "SUCCESS", "Import status of " + realFileName());
        // Match each holding by SCHEME NAME and check ITS OWN closing units (file 2026-27.csv, PRAN 110145633862).
        // No count of holdings is asserted: a count depends on baseline / merged rows and can hide a missing scheme.
        String[][] expected = {
                {"Scheme C", "1,424.2742"},
                {"Scheme E", "11,865.0057"},
                {"Scheme G", "5,349.6847"}};
        for (String[] e : expected) {
            String scheme = e[0];
            String holdingId = headings.entrySet().stream()
                    .filter(h -> h.getValue().contains(scheme + " - TIER I") && !h.getValue().contains("Government"))
                    .map(java.util.Map.Entry::getKey).findFirst().orElse(null);
            Verify.assertTrue(holdingId != null,
                    "No imported holding named '" + scheme + " - TIER I'. Imported: " + headings.values());
            Verify.assertEquals(closingBalanceOf(transactions.get(holdingId)), e[1],
                    "Closing units of " + scheme + " (holding " + holdingId + ")");
        }
    }

    @Test(groups = "import", description = "TC-36944-023 | REQ-07 | No automatic Scheme Preference Change when POP opening balance on 1-Apr-2026 is not 0")
    public void tc023_noAutoSwitchWhenPopOpeningNonZero() {
        requireImported();
        Verify.assertTrue(!transactions.isEmpty(), "Holdings must have been imported, otherwise there is nothing to check");
        for (List<String> rows : transactions.values()) {
            Verify.assertTrue(!rows.isEmpty(), "Imported holding without transactions");
            for (String row : rows) {
                Verify.assertFalse(row.contains("Scheme Pref Change"), "Unexpected Scheme Pref Change row: " + row);
            }
        }
    }

    @Test(groups = "import", description = "TC-36944-014 | REQ-03 | Split-only file (E/C/G, total 100%): each month's contribution is split across E, C and G exactly as in the statement")
    public void tc014_splitOnlyFileUnchanged() {
        requireImported();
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

    @Test(groups = "import", description = "TC-36944-044 | REQ-04 | ACTIVE POP holdings (non-GS holdings with units) exist and carry the POP suffix; suffix assertion is separate: PM decision pending")
    public void tc044_activePopHoldingsHavePopSuffix() {
        requireImported();
        for (String scheme : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I")) {
            String id = popHoldingIdByHeading(scheme); // POP = the non-GS holding of that scheme, found without the suffix
            Verify.assertTrue(id != null, "No non-GS (POP) holding for " + scheme + ". Imported: " + headings.values());
            Verify.assertTrue(units(closingBalanceOf(transactions.get(id))) > 0, "Active POP holding " + scheme + " must have units");
            Verify.assertTrue(headings.get(id).contains("POP"),
                    "[PM decision pending] Active POP holding should be named with the POP suffix, but it is: " + headings.get(id));
        }
    }
}
