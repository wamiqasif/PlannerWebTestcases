package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.List;

/**
 * RFC #36944 AC "do not ignore standalone holdings even if totals exceed 100%" / "new standalone holdings are separate
 * entries with 100% contribution" (REQ-01, 02, 03). Synthetic NSDL file SYNTH_A2 (v2): POP-named E/C/G (May-Jul
 * contributions split 75/5/20) plus a standalone "NPS EQUITY ADVANTAGE FUND" that receives 100% of the August
 * contribution (27,652). Imported once; tests only verify.
 */
public class NpsStandaloneImportTest extends NpsImportTestBase {

    private static final String STANDALONE = "equity advantage";

    @Override
    protected String realFileName() {
        return "SYNTH_A2_standalone_EquityAdvantage_protean_style_name.csv";
    }

    private List<Txn> txnsOf(String heading) {
        return rowsByHeading(heading).stream().map(NpsImportTestBase::parseTxn).toList();
    }

    @Test(groups = "import", description = "TC-36944-006 | REQ-13 | NSDL file in the new MSF format (split + standalone) imports completely")
    public void tc006_msfFormatImports() {
        requireImported();
        Verify.assertEquals(importStatus, "SUCCESS", "Import status (PARTIAL = something was skipped silently)");
        for (String scheme : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I", STANDALONE)) {
            Verify.assertTrue(holdingIdByHeading(scheme) != null, "No imported holding for '" + scheme + "'. Imported: " + headings.values());
        }
    }

    @Test(groups = "import", description = "TC-36944-009 | REQ-01 | The standalone holding is kept although E+C+G (100%) + standalone (100%) exceed 100%")
    public void tc009_standaloneHoldingKept() {
        requireImported();
        Verify.assertTrue(holdingIdByHeading(STANDALONE) != null,
                "Standalone 'Equity Advantage Fund' holding was dropped. Imported: " + headings.values());
    }

    @Test(groups = "import", description = "TC-36944-010 | REQ-01 | A total above 100% does not fail or partially fail the import")
    public void tc010_over100DoesNotFailImport() {
        ensureScenario();
        Verify.assertEquals(importStatus, "SUCCESS", "Import status of a file whose allocation exceeds 100%");
    }

    @Test(groups = "import", description = "TC-36944-011 | REQ-02 | The standalone holding is a separate entry that carries 100% of its contribution (August 27,652.00)")
    public void tc011_standaloneSeparateWith100Percent() {
        requireImported();
        List<Txn> sa = txnsOf(STANDALONE);
        Verify.assertTrue(!sa.isEmpty(), "No standalone holding imported. Imported: " + headings.values());
        Verify.assertTrue(sa.stream().anyMatch(t -> t.date().equals("14-Aug-2026") && Math.round(t.amount() * 100) == 2765200L),
                "Standalone must hold the full August contribution of 27,652.00: " + sa);
        for (String s : List.of("Scheme E - TIER I", "Scheme C - TIER I", "Scheme G - TIER I")) {
            Verify.assertTrue(txnsOf(s).stream().noneMatch(t -> t.date().equals("14-Aug-2026")),
                    s + " must not receive any part of the standalone August contribution");
        }
    }

    @Test(groups = "import", description = "TC-36944-013 | REQ-03 | E/C/G keep their 75/5/20 split and units next to the standalone holding")
    public void tc013_splitKeptNextToStandalone() {
        requireImported();
        Object[][] expected = {{"Scheme E - TIER I", 909600L, "11,488.3544"}, {"Scheme C - TIER I", 60640L, "1,379.6371"},
                {"Scheme G - TIER I", 242560L, "5,160.1994"}};
        for (Object[] e : expected) {
            String scheme = (String) e[0];
            List<Txn> t = txnsOf(scheme);
            Verify.assertTrue(!t.isEmpty(), "No holding for " + scheme);
            Verify.assertTrue(t.stream().anyMatch(x -> x.date().equals("04-May-2026") && Math.round(x.amount() * 100) == (Long) e[1]),
                    scheme + " May contribution must be its share of the 12,128 split: " + t);
            Verify.assertEquals(closingBalanceOf(rowsByHeading(scheme)), e[2], "Closing units of " + scheme);
        }
    }

    @Test(groups = "import", description = "TC-36944-016 | REQ-04 | The standalone/new scheme does NOT get the POP suffix")
    public void tc016_standaloneHasNoPopSuffix() {
        requireImported();
        String id = holdingIdByHeading(STANDALONE);
        Verify.assertTrue(id != null, "No standalone holding to check. Imported: " + headings.values());
        Verify.assertFalse(headings.get(id).contains("POP"), "Standalone holding must not carry the POP suffix: " + headings.get(id));
    }
}
