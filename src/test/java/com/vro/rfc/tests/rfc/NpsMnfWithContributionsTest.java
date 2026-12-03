package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.annotations.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RFC #36944 - Multi-NAV file with Debit/Credit narrations on 01-Apr-2026 AND contributions after the
 * switch (20260506_102843_…csv, 3 POP + 3 GS schemes). Imported once in @BeforeClass; tests only verify.
 */
public class NpsMnfWithContributionsTest extends NpsImportTestBase {

    private static final Pattern SPC_ROW =
            Pattern.compile("Scheme Pref Change (Credit|Debit) ([\\d,.]+) ([\\d,.]+) ([\\d,.]+)");

    @Override
    protected String realFileName() {
        return "20260506_102843_82355487_110153966257_15.csv";
    }

    /** POP holding of a Multi-NAV file = a non-GS holding with a 'Scheme Pref Change Debit' row (identified without the suffix). */
    private List<String> popHoldingIdsFrom(java.util.Map<String, List<String>> txnsById, java.util.Map<String, String> names) {
        List<String> ids = new ArrayList<>();
        for (java.util.Map.Entry<String, List<String>> e : txnsById.entrySet()) {
            if (!isGsHeading(names.get(e.getKey())) && e.getValue().stream().anyMatch(r -> r.contains("Scheme Pref Change Debit"))) {
                ids.add(e.getKey());
            }
        }
        return ids;
    }

    @Test(groups = "import", description = "TC-36944-015 | REQ-04 | Pre-MNF schemes exist as POP holdings (found as 'the non-GS holding with the Out/Debit leg'); "
            + "suffix assertion is separate: PM decision pending")
    public void tc015_popSuffixOnPreMnfSchemes() {
        requireImported();
        List<String> popIds = popHoldingIdsFrom(transactions, headings);
        // 1) POP holdings exist (identified by 'not GS', not by name): product bug B-4 when missing
        Verify.assertEquals(popIds.size(), 3, "POP holdings (E, C, G: non-GS holdings with a Scheme Pref Change Debit). Imported: " + headings.values());
        // 2) the 'POP' suffix itself - PM decision pending
        List<String> names = popIds.stream().map(headings::get).toList();
        Verify.assertTrue(names.stream().allMatch(n -> n.contains("POP")),
                "[PM decision pending] POP holdings should carry the 'POP' suffix in their name: " + names);
    }

    @Test(groups = "import", description = "TC-36944-041 | REQ-04/05 | With 'Display investments' (fully sold) ON, POP holdings (non-GS holdings with the Out leg) are listed with "
            + "their Scheme Preference Change - Out (B-4); suffix assertion is separate: PM decision pending")
    public void tc041_popHoldingsVisibleWhenSoldInvestmentsDisplayed() {
        requireImported();
        boolean original = portfolio.isFullySoldDisplayed();
        try {
            portfolio.setFullySoldDisplayed(true);
            portfolio.openOverview();
            java.util.Map<String, List<String>> rowsById = new java.util.LinkedHashMap<>();
            java.util.Map<String, String> namesById = new java.util.LinkedHashMap<>();
            for (String id : portfolio.currentHoldingIds()) {
                rowsById.put(id, portfolio.transactionsOf(id));
                namesById.put(id, portfolio.transactionsPageHeading());
            }
            List<String> popIds = popHoldingIdsFrom(rowsById, namesById);
            Verify.assertEquals(popIds.size(), 3, "POP holdings (E, C, G) listed when fully sold investments are displayed. Listed: " + namesById.values());
            int debitRows = 0;
            for (String id : popIds) {
                debitRows += (int) rowsById.get(id).stream().filter(r -> r.contains("Scheme Pref Change Debit")).count();
            }
            Verify.assertEquals(debitRows, 3, "'Scheme Pref Change' (Out/Debit) rows on the POP holdings");
            List<String> names = popIds.stream().map(namesById::get).toList();
            Verify.assertTrue(names.stream().allMatch(n -> n.contains("POP")),
                    "[PM decision pending] POP holdings should carry the 'POP' suffix in their name: " + names);
        } finally {
            portfolio.setFullySoldDisplayed(original);
        }
    }

    @Test(groups = "import", description = "TC-36944-017 | REQ-05 | 'Debit of units due to Multiple NAV Framework' is imported as Scheme Preference Change - Out")
    public void tc017_debitNarrationIsSchemePrefChangeOut() {
        requireImported();
        int debitRows = 0;
        for (List<String> rows : transactions.values()) {
            for (String row : rows) {
                if (row.contains("Scheme Pref Change Debit")) {
                    debitRows++;
                }
            }
        }
        Verify.assertEquals(debitRows, 3, "Number of 'Scheme Pref Change Debit' rows (POP E, C, G)");
    }

    @Test(groups = "import", description = "TC-36944-018 | REQ-06 | 'Credit of units due to Multiple NAV Framework' is imported as Scheme Preference Change - In")
    public void tc018_creditNarrationIsSchemePrefChangeIn() {
        requireImported();
        List<String> creditRows = new ArrayList<>();
        for (List<String> rows : transactions.values()) {
            for (String row : rows) {
                if (row.contains("Scheme Pref Change Credit")) {
                    creditRows.add(row);
                }
            }
        }
        Verify.assertEquals(creditRows.size(), 3, "Number of 'Scheme Pref Change Credit' rows (GS E, C, G): " + creditRows);
        Verify.assertTrue(creditRows.stream().anyMatch(r -> r.contains("01-Apr-2026") && r.contains("42,153.4316")),
                "Scheme E credit of 42153.4316 units on 01-Apr-2026 expected: " + creditRows);
    }

    @Test(groups = "import", description = "TC-36944-019 | REQ-05/06 | Units debited from POP equal units credited to GS")
    public void tc019_debitAndCreditUnitsNetToZero() {
        requireImported();
        double credit = 0;
        double debit = 0;
        for (List<String> rows : transactions.values()) {
            for (String row : rows) {
                Matcher m = SPC_ROW.matcher(row);
                if (m.find()) {
                    if ("Credit".equals(m.group(1))) {
                        credit += units(m.group(3));
                    } else {
                        debit += units(m.group(3));
                    }
                }
            }
        }
        Verify.assertTrue(credit > 0, "Some Scheme Pref Change Credit units expected");
        Verify.assertEquals(Math.round(debit * 10000), Math.round(credit * 10000),
                "POP debit units (" + debit + ") must equal GS credit units (" + credit + ")");
    }
}
