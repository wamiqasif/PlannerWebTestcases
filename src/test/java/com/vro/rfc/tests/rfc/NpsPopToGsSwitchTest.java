package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import com.vro.rfc.pages.NpsPortfolioPage;
import org.testng.Assert;
import org.testng.annotations.AfterClass;
import org.testng.annotations.Test;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * RFC #36944 REQ-07 to REQ-11 - automatic POP -> GS Scheme Preference Change dated 31-Mar-2026.
 *
 * Scenario (HDFC Scheme E, synthetic files, imported into the CLEAN investor, label 89660729 / "wamiq"):
 *   1. SYNTHETIC_B1_HDFC-E_FY25-26...  : closing balance 1,000.0000 units on 31-Mar-2026 (NAV 49.5635)
 *   2. SYNTHETIC_B2_HDFC-E_FY26-27...  : POP opening balance on 1-Apr-2026 = 0, GS opening balance 1,000.0000
 * RFC: the system must add a Scheme Preference Change dated 31-Mar-2026 (POP out, GS in) with POP NAV.
 *
 * The account setting "Display investments" is switched to "Display investments" for the scenario so the
 * zero-unit POP holding can be seen, and is restored afterwards. LIC Scheme G is avoided on purpose (B-1).
 * Imported once in @BeforeClass; tests only verify the cached result.
 */
public class NpsPopToGsSwitchTest extends NpsImportTestBase {

    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("dd-MMM-yyyy", Locale.ENGLISH);
    private static final String CLEAN_LABEL = System.getProperty("nps.clean.label.id", "89660729");

    /** File set: "hdfc" (HDFC-E synthetic pair, default) or "v2" (user's SYNTH_B1/B2, PRAN 110999000201, E/C/G). */
    private static final String SET = System.getProperty("nps.pop.set", "hdfc");
    private static final boolean V2 = SET.equals("v2");
    private static final double EXPECTED_UNITS = V2 ? 10975.3449 : 1000.0;
    private static final double EXPECTED_NAV = 49.5635;
    /** Sum of 'Investment in NPS' of Scheme E, in paise (real contributions only). */
    private static final long EXPECTED_INVESTED_PAISE = V2 ? 15717900L : 1819200L;

    private boolean originalDisplaySold;
    private boolean displayChanged;

    @Override
    protected String labelId() {
        return CLEAN_LABEL;
    }

    @Override
    protected boolean requiresEmptyInvestor() {
        return true;
    }

    @Override
    protected void doScenario() {
        originalDisplaySold = portfolio.isFullySoldDisplayed();
        portfolio.setFullySoldDisplayed(true);
        displayChanged = !originalDisplaySold;
        runScenario(V2
                ? List.of("SYNTH_B1_FY25-26_POP_closing_31Mar2026.csv", "SYNTH_B2_FY26-27_POP_open0_GS_open_with_POP_zero_sections.csv")
                : List.of("SYNTHETIC_B1_HDFC-E_FY25-26_POP_closing_31Mar.csv", "SYNTHETIC_B2_HDFC-E_FY26-27_POP_open0_GS_open_positive.csv"));
    }

    @AfterClass(alwaysRun = true)
    public void cleanAndRestoreSetting() {
        try {
            cleanupScenario();
        } finally {
            if (displayChanged) {
                portfolio.setFullySoldDisplayed(originalDisplaySold);
            }
        }
    }

    private List<Txn> eTxns() {
        return txns("Scheme E");
    }

    private List<String> popIds() {
        return headings.entrySet().stream().filter(e -> e.getValue().contains("Scheme E") && !isGsHeading(e.getValue()))
                .map(java.util.Map.Entry::getKey).toList();
    }

    private List<Txn> spc(String direction) {
        return eTxns().stream()
                .filter(t -> t.isSchemePrefChange() && t.type().endsWith(direction) && t.date().equals("31-Mar-2026"))
                .toList();
    }

    @Test(groups = "import", description = "TC-36944-022 | REQ-07 | Auto Scheme Preference Change dated 31-Mar-2026 POP -> GS is added")
    public void tc022_autoSwitchAdded() {
        requireImported();
        Verify.assertEquals(importStatuses, List.of("SUCCESS", "SUCCESS"), "Both synthetic files must import");
        Verify.assertEquals(spc("Debit").size(), 1, "'Scheme Pref Change Debit' (POP out) rows dated 31-Mar-2026: " + eTxns());
        Verify.assertEquals(spc("Credit").size(), 1, "'Scheme Pref Change Credit' (GS in) rows dated 31-Mar-2026: " + eTxns());
    }

    @Test(groups = "import", description = "TC-36944-028 | REQ-08 | Full POP units are debited and the POP scheme closes at 0.0000")
    public void tc028_popClosesAtZero() {
        requireImported();
        List<String> popIds = popIds();
        Assert.assertFalse(popIds.isEmpty(), "No POP holding exists (B-4). Headings: " + headings.values());
        Verify.assertEquals(units(closingBalanceOf(transactions.get(popIds.get(0)))), 0.0, "POP closing balance");
    }

    @Test(groups = "import", description = "TC-36944-029 | REQ-08 | The same units (1,000.0000) are credited to the matching GS scheme")
    public void tc029_sameUnitsCreditedToGs() {
        requireImported();
        List<Txn> credit = spc("Credit");
        Assert.assertEquals(credit.size(), 1, "Expected one SPC credit on 31-Mar-2026: " + eTxns());
        Verify.assertEquals(credit.get(0).units(), EXPECTED_UNITS, "Units credited to GS");
    }

    @Test(groups = "import", description = "TC-36944-030 | REQ-09 | Debit and credit both use the POP NAV of 31-Mar-2026 (49.5635)")
    public void tc030_popNavUsedForBothLegs() {
        requireImported();
        List<Txn> debit = spc("Debit");
        List<Txn> credit = spc("Credit");
        Assert.assertFalse(debit.isEmpty() || credit.isEmpty(), "SPC legs missing: " + eTxns());
        Verify.assertEquals(debit.get(0).nav(), EXPECTED_NAV, "Debit NAV");
        Verify.assertEquals(credit.get(0).nav(), EXPECTED_NAV, "Credit NAV");
    }

    @Test(groups = "import", description = "TC-36944-031 | REQ-09 | The GS starting NAV equals the POP NAV (49.5635)")
    public void tc031_gsStartingNavEqualsPopNav() {
        requireImported();
        List<Txn> credit = spc("Credit");
        Assert.assertFalse(credit.isEmpty(), "No SPC credit on 31-Mar-2026: " + eTxns());
        Verify.assertEquals(credit.get(0).nav(), EXPECTED_NAV, "GS starting NAV");
    }

    @Test(groups = "import", description = "TC-36944-032 | REQ-10 | The switch leaves holding value unchanged: debit amount equals credit amount")
    public void tc032_valueUnchangedBySwitch() {
        requireImported();
        List<Txn> debit = spc("Debit");
        List<Txn> credit = spc("Credit");
        Assert.assertFalse(debit.isEmpty() || credit.isEmpty(), "SPC legs missing: " + eTxns());
        Verify.assertEquals(Math.round(Math.abs(debit.get(0).amount()) * 100), Math.round(credit.get(0).amount() * 100),
                "Debit amount must equal credit amount");
    }

    @Test(groups = "import", description = "TC-36944-033 | REQ-10 | Switch amounts are not counted as contributions: only real contributions are 'Investment in NPS'")
    public void tc033_switchNotCountedAsContribution() {
        requireImported();
        double invested = eTxns().stream().filter(t -> t.type().equals("Investment in NPS")).mapToDouble(Txn::amount).sum();
        // Real contributions in the two files: 9,096.00 (31-Mar-2026) + 9,096.00 (04-May-2026)
        Verify.assertEquals(Math.round(invested * 100), EXPECTED_INVESTED_PAISE,
                "Sum of 'Investment in NPS' amounts (opening/switch balances must not be counted): " + eTxns());
    }

    @Test(groups = "import", description = "TC-36944-035 | REQ-11 | Transactions after the switch use the GS NAV: units = amount / NAV")
    public void tc035_postSwitchUnitsUseGsNav() {
        requireImported();
        List<Txn> after = eTxns().stream().filter(t -> t.date().equals("04-May-2026")).toList();
        Assert.assertFalse(after.isEmpty(), "No post-switch transaction found: " + eTxns());
        for (Txn t : after) {
            Verify.assertTrue(Math.abs(t.units() - t.amount() / t.nav()) < 0.0002,
                    "units (" + t.units() + ") must equal amount / NAV (" + t.amount() / t.nav() + ") in " + t.raw());
        }
    }

    @Test(groups = "import", description = "TC-36944-036 | REQ-11 | No transactions after the switch on the POP scheme")
    public void tc036_noPopTransactionsAfterSwitch() {
        requireImported();
        List<String> popIds = popIds();
        Assert.assertFalse(popIds.isEmpty(), "No POP holding exists (B-4). Headings: " + headings.values());
        for (String id : popIds) {
            for (String row : transactions.get(id)) {
                LocalDate date = LocalDate.parse(parseTxn(row).date(), DATE_FORMAT);
                Verify.assertFalse(date.isAfter(LocalDate.of(2026, 3, 31)),
                        "POP scheme must have no transaction after 31-Mar-2026: " + row);
            }
        }
    }

    @Test(groups = "import", description = "TC-36944-037 | REQ-08/09 | Four-decimal precision: POP closes at exactly 0.0000 units")
    public void tc037_popClosesAtExactlyFourDecimals() {
        requireImported();
        List<String> popIds = popIds();
        Assert.assertFalse(popIds.isEmpty(), "No POP holding exists (B-4). Headings: " + headings.values());
        Verify.assertEquals(closingBalanceOf(transactions.get(popIds.get(0))), "0.0000", "POP closing balance text");
    }

}
