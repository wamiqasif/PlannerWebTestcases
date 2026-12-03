package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsCleanLabelDisplayOnTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/**
 * PM rule (Q-04, 2026-12-01): the automatic POP -> GS switch happens within the same fund manager and the same scheme
 * type (POP E -> GS E, C -> C, G -> G). v2 B1 (closing E 10,975.3449 / C 1,319.8267 / G 4,903.9878 on 31-Mar-2026)
 * then v2 B2 (POP opening 0, GS opening = the same units).
 */
public class NpsPopToGsMatchingTest extends NpsCleanLabelDisplayOnTestBase {

    private static final Object[][] POP_CLOSINGS = {{"Scheme E", 10975.3449}, {"Scheme C", 1319.8267}, {"Scheme G", 4903.9878}};

    @Override
    protected List<String> fileNames() {
        return List.of("SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv", "SYNTH_B2_FY26-27_POP_open0_GS_open_with_POP_zero_sections.csv");
    }

    private List<Txn> credits(String scheme) {
        return rowsByHeading(scheme).stream().map(r -> parseTxn(r))
                .filter(t -> t.isSchemePrefChange() && t.type().endsWith("Credit")).toList();
    }

    @Test(groups = "import", description = "TC-36944-042a | REQ-07/08 | Each POP scheme (E, C, G) is switched to its own GS scheme: one Scheme Pref Change credit equal to its POP closing units")
    public void tc042a_eachPopSchemeSwitchesToItsOwnGs() {
        requireImported();
        for (Object[] e : POP_CLOSINGS) {
            List<Txn> c = credits((String) e[0]);
            Verify.assertEquals(c.size(), 1, (String) e[0] + ": number of Scheme Pref Change credits. Imported: " + headings.values());
            Verify.assertEquals(Math.round(c.get(0).units() * 10000), Math.round((Double) e[1] * 10000),
                    (String) e[0] + ": credited units must equal the POP closing units");
        }
    }

    @Test(groups = "import", description = "TC-36944-042b | REQ-07/08 | No Scheme Pref Change credit lands in a GS scheme of another type (no cross-scheme credit)")
    public void tc042b_noCrossSchemeCredit() {
        requireImported();
        int total = 0;
        for (Object[] e : POP_CLOSINGS) {
            for (Txn t : credits((String) e[0])) {
                total++;
                Verify.assertEquals(Math.round(t.units() * 10000), Math.round((Double) e[1] * 10000),
                        "Credit " + t.raw() + " in " + e[0] + " does not match that scheme's own POP closing units");
            }
        }
        Verify.assertTrue(total > 0, "No Scheme Pref Change credit exists at all, so matching cannot be shown (B-9)");
    }
}
