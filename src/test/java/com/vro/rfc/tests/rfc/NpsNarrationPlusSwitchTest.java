package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsCleanLabelDisplayOnTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/**
 * PM rule (Q-03, 2026-12-01): no duplicate switch. The FY26-27 file already carries the Multi-NAV debit/credit
 * narrations (so the switch is shown) AND the FY25-26 file closed on 31-Mar-2026: the automatic switch must not be
 * added again - one Scheme Preference Change per scheme, units not doubled.
 * Files (own PRAN 110999000601, so they never merge into data kept on the account): SYNTHETIC_B1_HDFC-E_..._PRAN601 (closing
 * 1,000.0000) then SYNTHETIC_N1_..._PRAN601 (narrations: debit/credit of 1,000.0000 on 01-Apr-2026).
 */
public class NpsNarrationPlusSwitchTest extends NpsCleanLabelDisplayOnTestBase {

    @Override
    protected List<String> fileNames() {
        return List.of("SYNTHETIC_B1_HDFC-E_FY25-26_PRAN601.csv", "SYNTHETIC_N1_narrations_plus_switch_conditions_PRAN601.csv");
    }

    private List<Txn> spcCredits() {
        return rowsByHeading("Scheme E").stream().map(r -> parseTxn(r))
                .filter(t -> t.isSchemePrefChange() && t.type().endsWith("Credit")).toList();
    }

    @Test(groups = "import", description = "TC-36944-026a | REQ-07 | Narrations + switch conditions: exactly one Scheme Pref Change credit for the scheme (no duplicate)")
    public void tc026a_oneSwitchPerScheme() {
        requireImported();
        Verify.assertEquals(spcCredits().size(), 1, "Scheme Pref Change credits for Scheme E: " + rowsByHeading("Scheme E"));
    }

    @Test(groups = "import", description = "TC-36944-026b | REQ-07 | Narrations + switch conditions: the credited units are not doubled and no extra 31-Mar-2026 switch is added")
    public void tc026b_unitsNotDoubled() {
        requireImported();
        List<Txn> c = spcCredits();
        Verify.assertTrue(!c.isEmpty(), "The narration credit must be imported as Scheme Pref Change: " + rowsByHeading("Scheme E"));
        Verify.assertEquals(Math.round(c.get(0).units() * 10000), 10000000L, "Credited units (1,000.0000 expected, not doubled)");
        Verify.assertTrue(rowsByHeading("Scheme E").stream().noneMatch(r -> r.contains("31-Mar-2026") && r.contains("Scheme Pref Change")),
                "No automatic 31-Mar-2026 switch may be added when the narrations already show the switch");
    }
}
