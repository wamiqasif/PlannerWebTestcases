package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/**
 * RFC #36944: one file mixing an ACTIVE POP scheme (C), a GS scheme with the Multi-NAV narrations (E; its POP
 * counterpart carries the debit) and a standalone scheme (synthetic SYNTHETIC_M1). Imported once; tests only verify.
 */
public class NpsMixedFileTest extends NpsImportTestBase {

    @Override
    protected String realFileName() {
        return "SYNTHETIC_M1_mixed_POP_GS_standalone.csv";
    }

    @Test(groups = "import", description = "TC-36944-047a | REQ-01/02 | Mixed file: the standalone holding is imported as a separate entry")
    public void tc047a_standaloneImportedInMixedFile() {
        requireImported();
        List<String> rows = rowsByHeading("equity advantage");
        Verify.assertTrue(!rows.isEmpty(), "Standalone holding missing from the mixed-file import (status " + importStatus
                + "). Imported: " + headings.values());
        Verify.assertTrue(rows.stream().map(NpsImportTestBase::parseTxn).anyMatch(t -> Math.round(t.amount() * 100) == 2765200L),
                "Standalone must hold its August contribution of 27,652.00: " + rows);
    }

    @Test(groups = "import", description = "TC-36944-047b | REQ-05/06 | Mixed file: the GS scheme shows the Multi-NAV credit as Scheme Preference Change In")
    public void tc047b_gsSchemeHasSchemePrefChangeCredit() {
        requireImported();
        String gsId = headings.entrySet().stream().filter(e -> e.getValue().contains("Scheme E")).map(java.util.Map.Entry::getKey)
                .findFirst().orElse(null);
        Verify.assertTrue(gsId != null, "No Scheme E holding imported. Imported: " + headings.values());
        Verify.assertTrue(transactions.get(gsId).stream().anyMatch(r -> r.contains("Scheme Pref Change Credit") && r.contains("10,975.3449")),
                "Scheme E must show a Scheme Pref Change Credit of 10,975.3449 units: " + transactions.get(gsId));
    }

    @Test(groups = "import", description = "TC-36944-047c | REQ-04 | Mixed file: the ACTIVE POP scheme (C) is imported as its non-GS holding; suffix assertion is separate: PM decision pending")
    public void tc047c_activePopSchemeKeepsPopSuffix() {
        requireImported();
        String id = popHoldingIdByHeading("Scheme C"); // POP = the non-GS holding, found without the suffix
        Verify.assertTrue(id != null, "No non-GS (POP) Scheme C holding imported. Imported: " + headings.values());
        Verify.assertTrue(headings.get(id).contains("POP"), "[PM decision pending] Active POP scheme should be named with the POP suffix: " + headings.get(id));
    }
}
