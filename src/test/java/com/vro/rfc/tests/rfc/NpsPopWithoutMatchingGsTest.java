package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsCleanLabelDisplayOnTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/**
 * POP scheme WITHOUT a matching GS scheme in the file. v2 B1 closes POP E, C and G on 31-Mar-2026; SYNTHETIC_P1 then
 * opens GS only for E and C (G's GS is missing). Per PM Q-04 a switch goes only to the same fund manager + same scheme
 * type, so G must NOT be switched into E or C. What the product should show for G is open question OQ-3.
 */
public class NpsPopWithoutMatchingGsTest extends NpsCleanLabelDisplayOnTestBase {

    @Override
    protected List<String> fileNames() {
        return List.of("SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv", "SYNTHETIC_P1_POP_EG_without_matching_GS_for_G_FY26-27.csv");
    }

    private List<Txn> credits(String scheme) {
        return rowsByHeading(scheme).stream().map(r -> parseTxn(r))
                .filter(t -> t.isSchemePrefChange() && t.type().endsWith("Credit")).toList();
    }

    @Test(groups = "import", description = "TC-36944-045a | REQ-07/08 | Schemes WITH a matching GS (E, C) are switched with exactly their own POP closing units")
    public void tc045a_matchedSchemesAreSwitched() {
        requireImported();
        Object[][] expected = {{"Scheme E", 109753449L}, {"Scheme C", 13198267L}};
        for (Object[] e : expected) {
            List<Txn> c = credits((String) e[0]);
            Verify.assertEquals(c.size(), 1, e[0] + ": Scheme Pref Change credits. Imported: " + headings.values());
            Verify.assertEquals(Math.round(c.get(0).units() * 10000), (Long) e[1], e[0] + ": credited units");
        }
    }

    @Test(groups = "import", description = "TC-36944-045b | REQ-07/08 | The POP scheme without a matching GS (G) is not switched into another scheme; its units stay (OQ-3 for the message)")
    public void tc045b_unmatchedSchemeIsNotMovedElsewhere() {
        requireImported();
        for (String scheme : List.of("Scheme E", "Scheme C")) {
            Verify.assertTrue(credits(scheme).stream().noneMatch(t -> Math.round(t.units() * 10000) == 49039878L),
                    "G's units (4,903.9878) must not be credited to " + scheme);
        }
        List<String> g = rowsByHeading("Scheme G");
        Verify.assertTrue(!g.isEmpty(), "The Scheme G holding must still exist. Imported: " + headings.values());
        Verify.assertEquals(closingBalanceOf(g), "4,903.9878", "Scheme G units must stay with the POP scheme when no matching GS exists");
    }
}
