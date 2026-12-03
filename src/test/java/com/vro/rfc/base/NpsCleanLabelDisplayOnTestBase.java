package com.vro.rfc.base;

import org.testng.annotations.AfterClass;

/**
 * Base for scenarios that run on the CLEAN investor (label 89660729, no NPS data before the run, override with
 * -Dnps.clean.label.id) with the account setting "Display investments" switched ON for the scenario, so zero-unit
 * POP holdings would be visible if they were stored. The original setting is restored afterwards.
 */
public abstract class NpsCleanLabelDisplayOnTestBase extends NpsImportTestBase {

    protected static final String CLEAN_LABEL = System.getProperty("nps.clean.label.id", "89660729");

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
        runScenario(fileNames());
    }

    @AfterClass(alwaysRun = true)
    public void cleanAndRestoreDisplaySetting() {
        try {
            cleanupScenario();
        } finally {
            if (displayChanged) {
                portfolio.setFullySoldDisplayed(originalDisplaySold);
            }
        }
    }
}
