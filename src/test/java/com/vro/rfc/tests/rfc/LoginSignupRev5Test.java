package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import com.vro.rfc.base.Verify;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.pages.LoginSignupPage;
import com.vro.rfc.utils.ImapOtpReader;
import com.vro.rfc.utils.TestDataUtils;
import org.openqa.selenium.WebDriver;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Properties;

/**
 * RFC - Login / Sign-up, "Revision 5" UX (PRD tab "Revision 5 changes", prototype v11).
 * Target: https://qa.valueresearch.in/ -> header "Sign Up" -> modal (ids lsm-*).
 *
 * Isolation from the other RFCs (see CLAUDE.md lifecycle):
 *  - drives its OWN logged-out browser (DriverManager.createIsolatedDriver), never the shared authenticated one;
 *  - uses only the throwaway identity from testdata/login-signup.properties, never the shared QA user;
 *  - runs from its own suite XML (src/test/resources/rfc-login-signup.xml), not from testng.xml.
 *
 * OTP requests are rationed (QA allows 5 per hour per identifier): the OTP-screen tests share one request, and the
 * door tests never submit a valid identifier. Tests that read the OTP need LOGIN_SIGNUP_APP_PASSWORD (.env) and are SKIPPED,
 * never faked, without it.
 *
 * Test IDs: TC-LS5-NNN. Disabled tests are PRD coverage that has no verified locators/flow yet, or would send real
 * messages / payments / lock an identifier for 24 hours - they stay disabled on purpose (CLAUDE.md "Writing tests for a PRD").
 */
public class LoginSignupRev5Test extends BaseTest {

    private static final String MAILBOX_KEY = "LOGIN_SIGNUP_MAILBOX";
    private static final String PASSWORD_KEY = "LOGIN_SIGNUP_APP_PASSWORD";

    private WebDriver isolated;
    private LoginSignupPage page;
    private Properties data;
    private ImapOtpReader otpReader;
    /** Millis noted right BEFORE the last OTP request, for the mail reader. */
    private long otpRequestedAt;

    @BeforeClass(alwaysRun = true)
    public void initIsolatedBrowser() throws Exception {
        data = TestDataUtils.loadProperties("login-signup.properties");
        isolated = DriverManager.createIsolatedDriver();
        page = new LoginSignupPage(isolated);
        // Its OWN mailbox keys (not the Hangout ones): LOGIN_SIGNUP_MAILBOX (optional, defaults to the throwaway address itself) and LOGIN_SIGNUP_APP_PASSWORD.
        String mailbox = data.getProperty("throwaway.email");
        if (ImapOtpReader.isConfigured(MAILBOX_KEY, PASSWORD_KEY, mailbox)) {
            otpReader = new ImapOtpReader(MAILBOX_KEY, PASSWORD_KEY, mailbox);
        }
    }

    @AfterClass(alwaysRun = true)
    public void closeIsolatedBrowser() {
        if (isolated != null) {
            isolated.quit();
        }
    }

    /** This RFC never needs the shared dashboard session; BaseTest must not navigate the shared browser for it. */
    @Override
    protected boolean requiresAuthenticatedSession() {
        return false;
    }

    // ===================================================================== Door

    @Test(priority = 1, description = "TC-LS5-001 Door: Google, Apple and the email-or-mobile field; Facebook is gone")
    public void door_showsGoogleAppleAndNoFacebook() {
        logStep("TC-LS5-001 open the sign-up modal");
        page.openDoor();
        Verify.assertEquals(page.heading(), "Sign in or create your free account", "door headline");
        Verify.assertTrue(page.isGoogleBlockShown(), "Google sign-in block is shown");
        Verify.assertTrue(page.isAppleButtonShown(), "'Continue with Apple' is shown");
        Verify.assertEquals(page.appleButtonText(), "Continue with Apple", "Apple button label");
        Verify.assertFalse(page.isFacebookPresent(), "Facebook sign-in is removed from the door");
        Verify.assertEquals(page.identifierPlaceholder(), "you@example.com or 98765 43210", "identifier placeholder");
    }

    @Test(priority = 2, description = "TC-LS5-002 Door: Continue stays disabled while the field is empty")
    public void door_continueDisabledWhenEmpty() {
        page.openDoor();
        Verify.assertFalse(page.isContinueEnabled(), "Continue is disabled for an empty field");
    }

    @Test(priority = 3, description = "TC-LS5-003 Door: a mobile number shows +91 and the SMS helper line")
    public void door_mobileShowsPrefixAndSmsHelper() {
        page.openDoor();
        page.typeIdentifier(data.getProperty("valid.format.mobile"));
        Verify.assertTrue(page.isPrefix91Shown(), "+91 prefix appears for a mobile number");
        Verify.assertEquals(page.inputMessage(), "We'll send an OTP by SMS.", "SMS helper under the field");
        Verify.assertTrue(page.isContinueEnabled(), "Continue is enabled for a 10-digit number");
        // nothing is submitted: no OTP is sent
    }

    @Test(priority = 4, description = "TC-LS5-004 Door: an email shows no SMS helper and no +91")
    public void door_emailHasNoSmsHelper() {
        page.openDoor();
        page.typeIdentifier(data.getProperty("throwaway.email"));
        Verify.assertFalse(page.isPrefix91Shown(), "no +91 prefix for an email");
        Verify.assertFalse(page.inputMessage().contains("SMS"), "no SMS helper for an email");
        Verify.assertTrue(page.isContinueEnabled(), "Continue is enabled for a valid email");
    }

    @Test(priority = 5, description = "TC-LS5-005 Door: an incomplete mobile number cannot be submitted")
    public void door_incompleteMobileBlocked() {
        page.openDoor();
        page.typeIdentifier(data.getProperty("too.short.mobile"));
        Verify.assertFalse(page.isContinueEnabled(), "Continue is disabled for '" + data.getProperty("too.short.mobile") + "'");
    }

    @Test(priority = 6, description = "TC-LS5-006 Door: an email without a dot-domain cannot be submitted")
    public void door_malformedEmailBlocked() {
        page.openDoor();
        page.typeIdentifier(data.getProperty("invalid.email"));
        Verify.assertFalse(page.isContinueEnabled(), "Continue is disabled for '" + data.getProperty("invalid.email") + "'");
    }

    @Test(priority = 7, description = "TC-LS5-007 Door: small print agrees to Terms and Conditions only")
    public void door_termsLine() {
        page.openDoor();
        Verify.assertEquals(page.termsLine(), "By continuing, you agree to our Terms and Conditions.", "small print");
        Verify.assertTrue(page.termsLinkPresent(), "'Terms and Conditions' is a link");
    }

    @Test(priority = 8, description = "TC-LS5-008 'Trouble signing in?' carries the former-Facebook line")
    public void door_troubleSigningIn_facebookLine() {
        page.openDoor();
        page.toggleHelp();
        String help = page.helpText();
        Verify.assertTrue(help.contains("Used Facebook before? We no longer offer Facebook sign-in."),
                "help text explains Facebook sign-in is gone");
        Verify.assertTrue(page.isDataDrawerLinkShown(), "'How we handle your data' link is present");
    }

    @Test(priority = 9, description = "TC-LS5-009 'Trouble signing in?' says 'You do not need a password' (PRD v9)")
    public void door_troubleSigningIn_noPasswordWording() {
        page.openDoor();
        page.toggleHelp();
        String help = page.helpText();
        // PRD v9: the line "There is no password" was replaced because the username screen contradicts it.
        Verify.assertFalse(help.contains("There is no password"), "legacy wording 'There is no password' is gone");
        Verify.assertTrue(help.contains("You do not need a password"), "PRD wording 'You do not need a password'");
    }

    // ===================================================================== OTP screen (email)

    @Test(priority = 20, description = "TC-LS5-020 OTP screen: 'Enter the OTP' for an email, six boxes, identical wording")
    public void otp_screenForEmail() {
        requestOtpToThrowaway();
        Verify.assertEquals(page.heading(), "Enter the OTP", "OTP screen headline (never says new or existing)");
        Verify.assertEquals(page.subline(),
                "Sent to " + data.getProperty("throwaway.email") + ". Not there in a minute? Check spam. Change",
                "email sub-line");
        Verify.assertEquals(page.otpBoxCount(), 6, "six OTP boxes");
        Verify.assertFalse(page.subline().toLowerCase().contains("account"), "no hint whether an account exists");
    }

    @Test(priority = 21, dependsOnMethods = "otp_screenForEmail",
            description = "TC-LS5-021 OTP screen: countdown, then 'Try another way' at 15 s, 'Resend OTP' at 30 s")
    public void otp_timersAndTryAnotherWay() {
        ensureOtpScreen();
        Verify.assertTrue(page.resendLineText().contains("Resend OTP in"), "countdown 'Resend OTP in Ns' while waiting");
        Verify.assertTrue(page.waits().waitUntil(d -> page.isTryAnotherWayShown(), 25, "'Try another way' to appear"),
                "'Try another way' appears by ~15 seconds");
        Verify.assertFalse(page.isTryAnotherWayListOpen(), "its list stays closed until tapped");
        Verify.assertTrue(page.waits().waitUntil(d -> page.isResendEnabled(), 30, "'Resend OTP' to become available"),
                "'Resend OTP' is available by ~30 seconds");
    }

    @Test(priority = 22, dependsOnMethods = "otp_screenForEmail",
            description = "TC-LS5-022 Try another way (typed an email): only 'Use mobile number instead'")
    public void otp_tryAnotherWay_emailOffersMobileOnly() {
        ensureOtpScreen();
        page.waits().waitUntil(d -> page.isTryAnotherWayShown(), 25, "'Try another way' to appear");
        page.openTryAnotherWay();
        List<String> options = page.tryAnotherWayOptions();
        Verify.assertEquals(options.size(), 1, "exactly one way is offered for an email");
        Verify.assertEquals(options.get(0), "Use mobile number instead", "the only option");
        page.closeTryAnotherWay();
        Verify.assertFalse(page.isTryAnotherWayListOpen(), "closing puts the buttons back");
    }

    @Test(priority = 23, dependsOnMethods = "otp_screenForEmail",
            description = "TC-LS5-023 Wrong OTP: 'That OTP is not right. 4 attempts left.'")
    public void otp_wrongOtpMessage() {
        ensureOtpScreen();
        page.enterOtp(data.getProperty("wrong.otp"));
        // PRD Revision 5: "That OTP is not right. 4 attempts left."  Live QA on 2026-12-09 shows "Invalid OTP. Please check your OTP."
        Verify.assertEquals(page.waitForOtpMessage(), "That OTP is not right. 4 attempts left.", "wrong-OTP message with attempts left");
    }

    @Test(priority = 24, dependsOnMethods = "otp_screenForEmail",
            description = "TC-LS5-024 Try another way > Use mobile number instead: field and its two errors (nothing is sent)")
    public void otp_swapToMobile_fieldAndErrors() {
        ensureOtpScreen();
        page.waits().waitUntil(d -> page.isTryAnotherWayShown(), 25, "'Try another way' to appear");
        page.openTryAnotherWay();
        page.chooseTryAnotherWay("Use mobile number instead");
        Verify.assertTrue(page.isSwapMobileFieldShown(), "a 'Mobile number' field opens on the same screen");
        Verify.assertFalse(page.isSwapEmailFieldShown(), "the field takes only a mobile number");
        page.clickSwapSend();
        Verify.assertEquals(page.swapMessage(), "Enter your mobile number.", "empty field error");
        page.typeSwapMobile(data.getProperty("too.short.mobile"));
        page.clickSwapSend();
        Verify.assertEquals(page.swapMessage(), "Enter a 10-digit Indian mobile number starting with 6 to 9.",
                "short number error");
        // Deliberately never submit a 10-digit number here: it would send a real SMS to that number.
    }

    // ===================================================================== OTP screen (needs the mailbox)

    @Test(priority = 40, description = "TC-LS5-040 Correct OTP signs the throwaway identity in (Welcome for a brand-new account)")
    public void otp_correctOtpSignsIn() throws Exception {
        requireMailbox();
        page.openDoor();
        requestOtpToThrowaway();
        String otp = otpReader.waitForOtp(data.getProperty("otp.sender"), data.getProperty("throwaway.email"),
                otpRequestedAt, Integer.parseInt(data.getProperty("otp.timeout.sec")));
        page.enterOtp(otp);
        boolean welcome = page.waitForWelcome();
        if (welcome) {
            logStep("New account: Welcome is shown");
            Verify.assertEquals(page.picksLabel(), "What do you want to do?", "Welcome question");
            Verify.assertEquals(page.picksHint(), "Choose as many as you like.", "Welcome hint");
            Verify.assertTrue(page.isFirstNameFieldShown(), "'First name (optional)' field");
            page.skipWelcome();
        } else {
            logStep("Existing account: no Welcome");
        }
        Verify.assertTrue(page.waitUntilSignedIn(20), "header shows the signed-in Account Menu");
    }

    // ===================================================================== Not executed (documented coverage)

    @Test(enabled = false, description = "TC-LS5-050 Apple Hide My Email: 'Add your email (optional)', Skip for now creates the account")
    public void apple_hiddenEmail_optionalStep() { /* real Apple IdP + real account; no verified locators beyond #lsm-apple-*. */ }

    @Test(enabled = false, description = "TC-LS5-051 Try another way (typed a mobile): WhatsApp for the same number, 'Use email instead'")
    public void otp_tryAnotherWay_mobileOffersWhatsappAndEmail() { /* needs a real mobile number: would send a real SMS. */ }

    @Test(enabled = false, description = "TC-LS5-052 Five wrong OTPs: 'Too many wrong attempts, so this OTP no longer works.'")
    public void otp_fiveWrongOtpsExhaustsCode() { /* uses up the throwaway's attempts; message text not verified live yet. */ }

    @Test(enabled = false, description = "TC-LS5-053 Fifteen wrong OTPs in 24 h: 'OTPs are paused' screen")
    public void otp_pauseScreenAfterFifteenWrong() { /* locks an identifier for 24 h; needs a disposable address per run and a verified pause screen. */ }

    @Test(enabled = false, description = "TC-LS5-054 Email on several accounts: 'Sign in with username' (ids lsm-username*)")
    public void door_multipleAccounts_usernameScreen() { /* needs an email that is on several QA accounts - test data not available. */ }

    @Test(enabled = false, description = "TC-LS5-055 Newsletters: email confirmed by OTP, Link accounts / Keep them separate")
    public void newsletters_emailConfirmByOtp_andLinking() { /* needs a signed-in account with no email plus a second account; ids lsm-nl-* and lsm-merge-*. */ }

    @Test(enabled = false, description = "TC-LS5-056 Checkout (pay-first), order confirmation page and advice route")
    public void checkout_payFirstAndOrderConfirmation() { /* real payment: out of scope. Advice route is not in the prototype. */ }

    @Test(enabled = false, description = "TC-LS5-057 Outside India: 'Outside India? Use your email address to sign in.'")
    public void door_foreignNumberError() { /* the live door only disables Continue for +1 numbers; the message was not reproduced. */ }

    // ===================================================================== helpers

    private void requestOtpToThrowaway() {
        page.openDoor();
        otpRequestedAt = System.currentTimeMillis();
        page.requestOtpFor(data.getProperty("throwaway.email"));
    }

    /** Reuses the open OTP screen; if a previous test left it, requests a new OTP (counts toward the hourly limit). */
    private void ensureOtpScreen() {
        if (!page.isOtpScreenShown()) {
            requestOtpToThrowaway();
        }
    }

    private void requireMailbox() {
        if (otpReader == null) {
            throw new SkipException("Blocked: LOGIN_SIGNUP_APP_PASSWORD not configured, cannot read the OTP mail");
        }
    }
}
