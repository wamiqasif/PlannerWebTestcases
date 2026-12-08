package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.pages.MfiPage;
import org.openqa.selenium.WebDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;

/**
 * MFI checkout as a SIGNED-IN reader (PRD s6 "Logged-in user": known fields prefilled, saved addresses for print).
 * Runs in its own isolated browser so the anonymous MfiTest browser and the shared suite session are untouched.
 * Purchases use the QA Razorpay TEST mode (click the UPI QR = success, no real money).
 *
 * A successful purchase makes the account an active subscriber, after which the page no longer offers Subscribe
 * (PRD s5 "already subscribed"): the tests then SKIP with that reason instead of failing.
 */
public class MfiLoggedInTest extends BaseTest {

    private WebDriver web;
    private MfiPage mfi;
    private String username;

    @Override
    protected boolean requiresAuthenticatedSession() {
        return false;
    }

    @BeforeClass(alwaysRun = true)
    public void loginInOwnBrowser() {
        username = ConfigReader.getUsername();
        String password = ConfigReader.getPassword();
        if (username.isEmpty() || password.isEmpty() || password.startsWith("${")) {
            throw new SkipException("Login credentials are not configured (username / password env vars)");
        }
        web = DriverManager.createIsolatedDriver();
        mfi = new MfiPage(web);
        mfi.loginViaSso(username, password);
    }

    @AfterClass(alwaysRun = true)
    public void quitOwnBrowser() {
        if (web != null) {
            web.quit();
            web = null;
        }
    }

    @BeforeMethod(alwaysRun = true)
    public void logTestIntro(java.lang.reflect.Method method) {
        Test t = method.getAnnotation(Test.class);
        if (t != null) {
            logStep("Verifying: " + t.description());
        }
    }

    private void openOrSkip() {
        mfi.open();
        if (!mfi.hasPlansSubscribe()) {
            throw new SkipException("No Subscribe button for " + username
                    + ": the account probably has an active MFI subscription now (PRD s5 'already subscribed')");
        }
    }

    @Test(description = "TC-MFI-040 | Signed-in, Digital: Email, Mobile and Name are prefilled from the account")
    public void tc040_digitalPrefilled() {
        openOrSkip();
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.emailValue().equalsIgnoreCase(username), "Email not prefilled with the account: " + mfi.emailValue());
        Assert.assertFalse(mfi.mobileValue().isBlank(), "Mobile not prefilled");
        Assert.assertFalse(mfi.nameValue().isBlank(), "Name not prefilled");
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹2,160");
        mfi.closeCheckout();
    }

    @Test(description = "TC-MFI-041 | Signed-in, Print + Digital: saved addresses are listed (open on desktop, first one selected) and can be switched")
    public void tc041_printSavedAddresses() {
        openOrSkip();
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"));
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.emailValue().equalsIgnoreCase(username), "Email not prefilled: " + mfi.emailValue());
        int count = mfi.savedAddressCount();
        logStep("Saved addresses found: " + count);
        if (count == 0) {
            throw new SkipException("The account has no saved addresses");
        }
        Assert.assertTrue(mfi.isSavedAddressListOpen(), "Saved address list should be open by default on desktop");
        Assert.assertTrue(mfi.isSavedAddressSelected(0), "First saved address should be preselected");
        logStep("Selected address: " + mfi.savedAddressText(0));
        if (count > 1) {
            mfi.selectSavedAddress(1);
            Assert.assertTrue(mfi.isSavedAddressSelected(1), "Second address did not get selected");
            Assert.assertFalse(mfi.isSavedAddressSelected(0), "First address must be deselected");
        }
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,620");
        mfi.closeCheckout();
    }

    /**
     * DISABLED: for a signed-in reader (known contact) Razorpay shows a different screen, where a plain QR image is
     * displayed and clicking it does NOT simulate a payment (verified live 2026-12-08; the click-to-success QR exists only
     * for anonymous checkouts, see MfiTest TC-MFI-038). Enable when QA offers another simulated-success path here
     * (e.g. the Razorpay test UPI id, or a test card), then reuse MfiPage.paySandboxWithUpiQr's confirmation assertions.
     */
    @Test(enabled = false, description = "TC-MFI-042 | Signed-in reader buys Print + Digital 1y with a saved address in the sandbox (needs a simulated-success path for known contacts)",
          dependsOnMethods = {"tc040_digitalPrefilled", "tc041_printSavedAddresses"})
    public void tc042_printPurchaseWithSavedAddress() {
        openOrSkip();
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"));
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.savedAddressCount() > 0, "No saved address to deliver to");
        logStep("Delivering to: " + mfi.savedAddressText(0));
        mfi.paySandboxWithUpiQr();

        String page = mfi.confirmationText();
        Assert.assertTrue(page.contains("Order placed successfully!"), page);
        Assert.assertTrue(page.contains("Print"), "Print plan missing: " + page);
        Assert.assertTrue(page.contains("₹1,620.00"), "Amount missing: " + page);
        Assert.assertTrue(page.toLowerCase().contains(username.toLowerCase()), "Account email missing: " + page);
        Assert.assertTrue(mfi.hasReadNowLink(), "'Read Now' link missing");
    }
}
