package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.LoginSignupBase;
import com.vro.rfc.base.Verify;
import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.pages.LoginSignupPage;
import com.vro.rfc.utils.ImapOtpReader;
import com.vro.rfc.utils.TestDataUtils;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.chromium.ChromiumNetworkConditions;
import org.openqa.selenium.chromium.HasCdp;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * RFC - Login / Sign-up (Revision 5): the whole RFC in ONE test class, built on ONE page object ({@link LoginSignupPage}).
 *
 * Sections (each keeps its own test-id prefix; priorities are grouped so they run in this order):
 *  TC-LS5 PRD revision 5 | DR/FB/CD sheet door + OTP | SE limits | NL/AC account | PF platform
 *  PS prototype screens | TR triggers | CB prototype combinations | NOT AUTOMATED placeholders
 *
 * Isolation (CLAUDE.md lifecycle): drives its OWN logged-out browser, uses only throwaway identities and never touches
 * the shared authenticated session. Run it only from src/test/resources/rfc-login-signup.xml, never from testng.xml.
 * QA rations OTPs (5/hour per identifier, 20/hour per IP): heavy tests need -Dheavy.tests=true, the 10-minute expiry
 * test -Dlong.tests=true; without them they SKIP (never faked).
 */
public class LoginSignupTest extends LoginSignupBase {
    // ##########################################################################################
    // SECTION Rev5
    // ##########################################################################################
    /* RFC - Login / Sign-up, "Revision 5" UX (PRD tab "Revision 5 changes", prototype v11).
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
     * messages / payments / lock an identifier for 24 hours - they stay disabled on purpose (CLAUDE.md "Writing tests for a PRD"). */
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
        ensureThrowawayOtpScreen();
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
        ensureThrowawayOtpScreen();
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
        ensureThrowawayOtpScreen();
        page.enterOtp(data.getProperty("wrong.otp"));
        // PRD Revision 5: "That OTP is not right. 4 attempts left."  Live QA on 2026-12-09 shows "Invalid OTP. Please check your OTP."
        Verify.assertEquals(page.waitForOtpMessage(), "That OTP is not right. 4 attempts left.", "wrong-OTP message with attempts left");
    }

    @Test(priority = 24, dependsOnMethods = "otp_screenForEmail",
            description = "TC-LS5-024 Try another way > Use mobile number instead: field and its two errors (nothing is sent)")
    public void otp_swapToMobile_fieldAndErrors() {
        ensureThrowawayOtpScreen();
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
        String otp = mail.waitForOtp(data.getProperty("otp.sender"), data.getProperty("throwaway.email"),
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
    private void ensureThrowawayOtpScreen() {
        if (!page.isOtpScreenShown()) {
            requestOtpToThrowaway();
        }
    }


    // ##########################################################################################
    // SECTION Door
    // ##########################################################################################
    /* Sheet "VRO sign-in pre-deployment test cases" - areas 01 Door, 02 OTP screen, 03 Try another way.
     * Each @Test carries the sheet's case ID first in its description. Steps that need a real phone, a mobile number we
     * own, Google/Apple, payment or a second device are NOT in this class (see LoginSheetNotAutomatedTest and
     * docs/LOGIN-SIGNUP-SHEET-COVERAGE.md); where only part of a case can run, the description says "(part)".
     * 
     * Identity use: the throwaway account (existing) for sign-in cases; a fresh plus-address per OTP-screen scenario so
     * wrong-OTP counts never touch the throwaway account. */


    /** Fresh identity whose OTP screen is shared by the OTP-screen cases below (one send for many checks). */
    private String screenId;

    private void ensureOtpScreen() {
        if (screenId == null) {
            screenId = freshEmail("a");
        }
        if (!page.isOtpScreenShown()) {
            requestOtp(screenId);
        }
    }

    // =========================================================================================== 01 Door

    @Test(priority = 101, description = "DR-01 (part) Header sign-in opens the door with its own headline")
    public void dr01_headerTriggerHeadline() {
        page.openDoor();
        Verify.assertEquals(page.heading(), "Sign in or create your free account", "header trigger headline");
        // The other triggers (registration wall, watchlist, comment, report, event, VRA, magic link) are not reachable from here.
    }

    @Test(priority = 102, description = "DR-03 Door order: Google, Apple, 'or', 'Email or mobile number', Continue; no Facebook")
    public void dr03_doorOrderAndNoFacebook() {
        page.openDoor();
        String text = page.modalText();
        int apple = text.indexOf("Continue with Apple");
        int field = text.indexOf("Email or mobile number");
        int cont = text.lastIndexOf("Continue");
        Verify.assertTrue(page.isGoogleBlockShown(), "Google block is first");
        Verify.assertTrue(apple >= 0, "'Continue with Apple' is shown");
        Verify.assertTrue(text.toLowerCase().contains("or"), "an 'or' divider is shown");
        Verify.assertTrue(field > apple, "a field labelled 'Email or mobile number' follows Apple. Modal text: " + text.replace('\n', '|'));
        Verify.assertTrue(cont > field, "'Continue' comes last");
        Verify.assertFalse(page.isFacebookPresent(), "no Facebook button");
    }

    @Test(priority = 103, description = "DR-04 Field switches to mobile mode on a digit, back on a letter")
    public void dr04_mobileModeOnDigit() {
        page.openDoor();
        page.typeIdentifier("9");
        Verify.assertTrue(page.isPrefix91Shown(), "+91 prefix shows for a digit");
        Verify.assertEquals(page.inputMessage(), "We'll send an OTP by SMS.", "SMS helper for a digit");
        page.typeIdentifier("a");
        Verify.assertFalse(page.isPrefix91Shown(), "+91 prefix goes for a letter");
        Verify.assertEquals(page.inputMessage(), "", "helper goes for a letter");
        // The number keypad on phones is a device check (not automated).
    }

    @Test(priority = 104, description = "DR-05 (part) Mobile formats are accepted by the field (nothing is submitted: no SMS)")
    public void dr05_mobileFormatsAccepted() {
        page.openDoor();
        List<String> refused = new java.util.ArrayList<>();
        for (String f : new String[]{"98765 43210", "09876543210", "+91 98765 43210", "919876543210"}) {
            page.typeIdentifier(f);
            boolean enabled;
            try { // QA validates after a short delay: give Continue a few seconds before calling it refused
                enabled = page.waits().waitUntil(d -> page.isContinueEnabled() ? Boolean.TRUE : null, 4, "Continue to enable");
            } catch (RuntimeException notEnabled) { enabled = false; }
            String shownValue = String.valueOf(((org.openqa.selenium.JavascriptExecutor) isolated).executeScript(
                    "return document.getElementById('lsm-mail-check').value"));
            if (!enabled) refused.add(f + " (field shows '" + shownValue + "', helper: " + page.inputMessage() + ")");
        }
        Verify.assertTrue(refused.isEmpty(), "Continue is enabled for every accepted format; refused: " + refused);
        // Submitting needs a mobile number we own (a real SMS); the stored value 9876543210 and "+91 98••• ••210" are not checked.
    }

    @Test(priority = 105, description = "DR-06 Invalid mobile numbers are refused (never submitted)")
    public void dr06_invalidMobileRefused() {
        page.openDoor();
        for (String bad : new String[]{"5876543210", "98765"}) {
            page.typeIdentifier(bad);
            boolean refused = !page.isContinueEnabled()
                    || page.inputMessage().equals("Enter a 10-digit Indian mobile number starting with 6 to 9.");
            Verify.assertTrue(refused, "'" + bad + "' is refused (Continue disabled or the 6-to-9 error shown); helper reads: " + page.inputMessage());
        }
    }

    @Test(priority = 106, description = "DR-07 Number from outside India: 'Outside India? Use your email address to sign in.'")
    public void dr07_outsideIndia() {
        page.openDoor();
        page.typeIdentifier("+44 7911 123456");
        Verify.assertEquals(page.inputMessage(), "Outside India? Use your email address to sign in.", "outside-India message");
    }

    @Test(priority = 107, description = "DR-08 Empty field and bad email show their messages; Continue is never disabled")
    public void dr08_emptyAndBadEmail() {
        page.openDoor();
        Verify.assertTrue(page.isContinueEnabled(), "Continue is enabled even with an empty field");
        if (page.isContinueEnabled()) {
            page.clickContinue();
            Verify.assertEquals(page.inputMessage(), "Enter your email or mobile number.", "empty-field message");
        }
        page.typeIdentifier("ravi@gmail");
        Verify.assertTrue(page.isContinueEnabled(), "Continue is enabled for 'ravi@gmail'");
        if (page.isContinueEnabled()) {
            page.clickContinue();
            Verify.assertEquals(page.inputMessage(), "That does not look like an email address. Check for a missing @ or dot.", "bad-email message");
        }
    }

    @Test(priority = 108, description = "DR-10 The door does not open on its own on the first page view")
    public void dr10_doorNotOpenOnFirstView() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        Verify.assertFalse(page.waits().isPresentWithin(org.openqa.selenium.By.id("lsm-mail-check"), 1)
                && isolated.findElement(org.openqa.selenium.By.id("lsm-mail-check")).isDisplayed(), "no door on the first page view");
    }

    @Test(priority = 109, description = "DR-11 (part) Close button on the header door; closing sends auth_closed")
    public void dr11_closeButton() {
        page.openDoor();
        Verify.assertTrue(page.isCloseButtonShown(), "close button is present");
        page.closeModal();
        Verify.assertFalse(page.isModalOpen(), "the door is closed and the page is unchanged");
        Verify.assertTrue(page.eventSeen("auth_closed", "~close"), "auth_closed was sent (QA reports through eventTracking). Reported: " + page.dataLayerEvents());
        // "No close button on the hard paywall" needs a subscribers-only story + checkout.
    }

    @Test(priority = 110, description = "DR-13 Consent line and Terms link (opens in a new tab, door kept)")
    public void dr13_consentAndTermsLink() {
        page.openDoor();
        Verify.assertEquals(page.termsLine(), "By continuing, you agree to our Terms and Conditions.", "consent line");
        Verify.assertTrue(page.isTermsLinkOpeningNewTab(), "the Terms link opens in a new tab");
        String original = isolated.getWindowHandle();
        page.waits().waitForClickable(org.openqa.selenium.By.xpath("//div[@id='login-form-wrapper']//a[normalize-space()='Terms and Conditions']")).click();
        page.waits().waitUntil(d -> d.getWindowHandles().size() > 1, 10, "the Terms tab to open");
        Set<String> handles = isolated.getWindowHandles();
        for (String h : handles) {
            if (!h.equals(original)) {
                isolated.switchTo().window(h);
                page.waits().waitUntil(d -> !d.getCurrentUrl().equals("about:blank") ? Boolean.TRUE : null, 15, "the Terms page to load");
                String url = isolated.getCurrentUrl();
                String terms = String.valueOf(((org.openqa.selenium.JavascriptExecutor) isolated).executeScript("return document.body.innerText")).toLowerCase();
                Verify.assertTrue(url.contains("qa.valueresearch.in") && terms.contains("terms"), "the Terms page opens (" + url + ")");
                isolated.close();
            }
        }
        isolated.switchTo().window(original);
        Verify.assertTrue(page.isModalOpen(), "the door is still open");
    }

    @Test(priority = 111, description = "DR-14 'Trouble signing in?' opens and closes, six lines, former-Facebook line")
    public void dr14_troubleSigningIn() {
        page.openDoor();
        page.toggleHelp();
        Verify.assertTrue(page.isHelpExpanded(), "aria-expanded is true after the first tap");
        String help = page.helpText();
        Verify.assertEquals(page.helpLineCount(), 6, "six lines");
        Verify.assertTrue(help.contains("You do not need a password"), "line 'You do not need a password...'");
        Verify.assertTrue(help.toLowerCase().contains("more than one account") || help.toLowerCase().contains("several accounts"), "the several-accounts line");
        Verify.assertTrue(help.contains("Used Facebook before? We no longer offer Facebook sign-in. Enter the email on that account and we'll send an OTP."),
                "former-Facebook line (straight apostrophe)");
        page.toggleHelp();
        Verify.assertFalse(page.isHelpExpanded(), "aria-expanded is false after the second tap");
    }

    @Test(priority = 112, description = "DR-15 'How we handle your data': notice names VRIPL, IAPL; Escape/Back close only the notice")
    public void dr15_dataNotice() {
        page.openDoor();
        page.openDataNotice();
        String notice = page.dataNoticeText();
        Verify.assertTrue(notice.contains("VRIPL") && notice.contains("IAPL"), "notice names VRIPL and IAPL. Notice: " + notice.replace('\n', '|'));
        Verify.assertTrue(notice.toLowerCase().contains("apple") && notice.toLowerCase().contains("optional"), "notice says the Apple email is optional");
        page.pressEscape();
        Verify.assertTrue(page.isModalOpen(), "Escape does not close the door");
        if (page.isDataNoticeShown()) {
            page.clickDataNoticeBack();
        }
        Verify.assertTrue(page.waits().waitUntil(d -> !page.isDataNoticeShown() ? Boolean.TRUE : null, 5, "the notice to close"), "the notice is closed");
        Verify.assertTrue(page.isModalOpen(), "the door stays open after closing the notice");
    }

    @Test(priority = 113, description = "DR-18 Same answer for known and unknown identifiers (screen text and OTP mail subject)")
    public void dr18_sameAnswerForKnownAndUnknown() throws Exception {
        requireMailbox();
        String unknown = freshEmail("u");
        requestOtp(throwaway());
        long knownAt = otpRequestedAt;
        String knownScreen = page.modalText().replace(throwaway(), "<ID>");
        com.vro.rfc.utils.ImapOtpReader.Mail knownMail = mail.waitForMail(OTP_SENDER, throwaway(), knownAt - 9 * 60 * 1000L, OTP_WAIT_SEC, m -> isOtpMail(m.subject)); // QA re-issues an unused OTP without a new mail
        requestOtp(unknown);
        long unknownAt = otpRequestedAt;
        String unknownScreen = page.modalText().replace(unknown, "<ID>");
        com.vro.rfc.utils.ImapOtpReader.Mail unknownMail = mail.waitForMail(OTP_SENDER, unknown, unknownAt, OTP_WAIT_SEC, m -> isOtpMail(m.subject));
        Verify.assertEquals(unknownScreen, knownScreen, "the OTP screen is identical for a known and an unknown identifier");
        Verify.assertEquals(unknownMail.subject, knownMail.subject,
                "the OTP mail subject must not reveal whether an account exists (known: '" + knownMail.subject + "', unknown: '" + unknownMail.subject + "')");
        // Response bodies and timing of /auth/start are not visible from the UI.
    }

    @Test(priority = 114, description = "DR-19 Network failure on Continue: 'No connection. Check your network and try again.'")
    public void dr19_networkFailureOnContinue() {
        page.openDoor();
        page.typeIdentifier(freshEmail("n"));
        ChromiumDriver chromium = chromium();
        ChromiumNetworkConditions offline = new ChromiumNetworkConditions();
        offline.setOffline(true);
        offline.setLatency(java.time.Duration.ZERO);
        String before = currentMessage();
        chromium.setNetworkConditions(offline);
        try {
            page.clickContinue();
            String shown = offlineMessage(before);
            Verify.assertEquals(shown, "No connection. Check your network and try again.", "offline message");
        } finally {
            chromium.deleteNetworkConditions();
        }
        Verify.assertTrue(page.isContinueEnabled(), "Continue is back for a retry");
    }

    // =========================================================================================== 02 OTP screen

    @Test(priority = 120, description = "CD-01 (part, email) Headline, destination and Change keeps the value")
    public void cd01_headlineDestinationChange() {
        screenId = freshEmail("a");
        requestOtp(screenId);
        Verify.assertEquals(page.heading(), "Enter the OTP", "headline for a new reader");
        Verify.assertEquals(page.subline(), "Sent to " + screenId + ". Not there in a minute? Check spam. Change", "email sub-line");
        page.clickChange();
        Verify.assertTrue(page.isDoorShown(), "Change returns to the door");
        Verify.assertEquals(isolated.findElement(org.openqa.selenium.By.id("lsm-mail-check")).getAttribute("value"), screenId, "the value is kept");
        // The mobile variant ("Sent by SMS to +91 98••• ••343.") needs a mobile number we own.
        page.clickContinue();
        page.waitForOtpScreen();
    }

    @Test(priority = 121, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "CD-04 Six boxes: typing moves forward, Backspace moves back, paste fills and submits, non-digits ignored")
    public void cd04_sixBoxes() {
        ensureOtpScreen();
        page.typeInFirstOtpBox("12");
        Verify.assertEquals(page.focusedElementId(), "lsm-otp-box-3", "focus moves forward on each digit");
        page.pressBackspaceInFocusedBox();
        Verify.assertEquals(page.focusedElementId(), "lsm-otp-box-2", "Backspace from an empty box moves back");
        page.pasteIntoFirstOtpBox("123456");
        Verify.assertTrue(page.waitForOtpMessage().length() > 0, "paste of 123456 fills all six and submits on the sixth digit (a wrong-OTP message follows)");
        page.pasteIntoFirstOtpBox("12 34 56");
        Verify.assertTrue(page.waitForOtpMessage().length() > 0, "paste of '12 34 56' is accepted with the spaces ignored");
    }

    @Test(priority = 122, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "CD-08 Incomplete OTP: 4 digits and Enter shows 'Enter all six digits.'")
    public void cd08_incompleteOtp() {
        ensureOtpScreen();
        page.typeInFirstOtpBox("1234");
        page.pressEnterInFocusedBox();
        Verify.assertEquals(page.waitForOtpMessage(), "Enter all six digits.", "incomplete-OTP message");
    }

    @Test(priority = 123, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "FB-01 'Try another way' appears at ~15 s with its list closed; before that only the countdown")
    public void fb01_linkAt15Seconds() {
        ensureOtpScreen();
        Verify.assertTrue(page.resendLineText().contains("Resend OTP in"), "the countdown shows first");
        Verify.assertTrue(page.waits().waitUntil(d -> page.isTryAnotherWayShown(), 25, "'Try another way'"), "link appears by ~15 s");
        Verify.assertFalse(page.isTryAnotherWayListOpen(), "the list stays closed until tapped");
        Verify.assertEquals(isolated.findElement(org.openqa.selenium.By.id("lsm-more-btn")).getAttribute("aria-expanded"), "false", "aria-expanded=false");
    }

    @Test(priority = 124, dependsOnMethods = "fb01_linkAt15Seconds",
            description = "FB-05 Email: the list offers only 'Use mobile number instead'")
    public void fb05_emailList() {
        ensureOtpScreen();
        page.openTryAnotherWay();
        Verify.assertEquals(page.tryAnotherWayOptions(), List.of("Use mobile number instead"), "only one way for an email");
    }

    @Test(priority = 125, dependsOnMethods = "fb05_emailList",
            description = "FB-11 (part) Use mobile number instead: '+91' field; an email in it is refused (no SMS is sent)")
    public void fb11_switchToMobileField() {
        ensureOtpScreen();
        if (!page.isTryAnotherWayListOpen()) page.openTryAnotherWay();
        page.chooseTryAnotherWay("Use mobile number instead");
        Verify.assertTrue(page.isSwapMobileFieldShown(), "field 'Mobile number' with +91");
        page.typeSwapMobile("abc@x.com");
        page.clickSwapSend();
        Verify.assertEquals(page.swapMessage(), "Enter a 10-digit Indian mobile number starting with 6 to 9.", "email typed into the mobile field");
        // Step 3 (OTP by SMS to account C's number) needs a mobile number we own.
    }

    @Test(priority = 126, dependsOnMethods = "fb11_switchToMobileField",
            description = "FB-15 Closing the list restores the buttons (field hides, the list is back)")
    public void fb15_closingListRestoresButtons() {
        ensureOtpScreen();
        if (!page.isSwapFormShown()) {
            if (!page.isTryAnotherWayListOpen()) page.openTryAnotherWay();
            page.chooseTryAnotherWay("Use mobile number instead");
        }
        // QA replaces "Try another way" with a "Back" button while the field is open (the sheet says tap it twice).
        page.clickSwapBack();
        Verify.assertFalse(page.isSwapFormShown(), "the field hides");
        Verify.assertTrue(page.isTryAnotherWayShown(), "the 'Try another way' link is back");
    }

    @Test(priority = 127, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "CD-06 + FB-02 Resend countdown and resend: 'New OTP sent.', boxes clear, 'Try another way' shows at once")
    public void cd06_fb02_resend() {
        ensureOtpScreen();
        Verify.assertTrue(page.waits().waitUntil(d -> page.isResendEnabled(), 45, "'Resend OTP' to become available"), "Resend is available by ~30 s");
        page.clickResend();
        Verify.assertEquals(page.waitForOtpMessage(), "New OTP sent.", "resend confirmation (QA shows an alert toast instead)");
        Verify.assertEquals(page.otpBoxValues(), "", "boxes are cleared");
        Verify.assertTrue(page.resendLineText().contains("Resend OTP in"), "the countdown restarts");
        Verify.assertTrue(page.isTryAnotherWayShown(), "'Try another way' is visible immediately after a resend (FB-02)");
        // "The earlier OTP no longer works": QA re-issues the same OTP inside its 10 minute validity, so it is not asserted.
    }

    @Test(priority = 128, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "FB-19 Events for other ways: otp_other_ways_opened, otp_identifier_switch_opened carry no email or number")
    public void fb19_events() {
        ensureOtpScreen();
        List<String> events = page.dataLayerEvents();
        Verify.assertTrue(page.eventSeen("otp_other_ways_opened", "try-another-way-show"), "otp_other_ways_opened was sent (QA sends eventTracking try-another-way-*). Reported: " + events);
        Verify.assertTrue(page.eventSeen("otp_identifier_switch_opened", "swap-open"), "otp_identifier_switch_opened (QA: swap-open) was sent. Reported: " + events);
        Verify.assertFalse(page.dataLayerJson().contains(screenId), "no event carries the email address");
    }

    @Test(priority = 130, description = "CD-07 Wrong OTP four times: 4, 3, 2 attempts left, then '1 attempt left.'")
    public void cd07_wrongOtpCounts() {
        String id = freshEmail("w");
        requestOtp(id);
        String[] expected = {"That OTP is not right. 4 attempts left.", "That OTP is not right. 3 attempts left.",
                "That OTP is not right. 2 attempts left.", "That OTP is not right. 1 attempt left."};
        String previous = "";
        for (int i = 0; i < 4; i++) {
            page.typeInFirstOtpBox("000000");
            final String prev = previous;
            String shown = page.waits().waitUntil(d -> {
                String t = page.otpMessage();
                return t.isEmpty() || t.equals(prev) ? null : t;
            }, 20, "wrong-OTP message " + (i + 1));
            Verify.assertEquals(shown, expected[i], "wrong entry " + (i + 1));
            Verify.assertEquals(page.otpBoxValues(), "", "boxes clear after wrong entry " + (i + 1));
            Verify.assertEquals(page.focusedElementId(), "lsm-otp-box-1", "focus returns to the first box");
            previous = shown;
        }
    }

    @Test(priority = 131, description = "CD-09 (part) 'Open Gmail' shortcut for a gmail.com address, none for another domain")
    public void cd09_gmailShortcut() {
        String gmail = "wmqasif+ls" + (System.currentTimeMillis() % 100000000L) + "@gmail.com"; // the user's own OTP mailbox
        requestOtp(gmail);
        Verify.assertTrue(!isolated.findElements(org.openqa.selenium.By.xpath("//div[@id='login-form-wrapper']//*[self::a or self::button][normalize-space()='Open Gmail']")).isEmpty(),
                "'Open Gmail' button for gmail.com");
        requestOtp(freshEmail("v"));
        Verify.assertTrue(isolated.findElements(org.openqa.selenium.By.xpath("//div[@id='login-form-wrapper']//*[self::a or self::button][starts-with(normalize-space(),'Open ')]")).isEmpty(),
                "no 'Open ...' shortcut for valueresearch.in");
        // outlook.com and rediffmail.com need addresses we do not own: they would email strangers.
    }

    @Test(priority = 132, description = "CD-10 OTP email: subject 'Your Value Research OTP is NNNNNN', 10 minutes, do not share, sign-in link")
    public void cd10_otpEmailContent() throws Exception {
        requireMailbox();
        String id = freshEmail("m");
        requestOtp(id);
        com.vro.rfc.utils.ImapOtpReader.Mail m = mail.waitForMail(OTP_SENDER, id, otpRequestedAt, OTP_WAIT_SEC, x -> isOtpMail(x.subject));
        Verify.assertTrue(Pattern.matches("Your Value Research OTP is \\d{6}", m.subject), "subject is 'Your Value Research OTP is NNNNNN' but was '" + m.subject + "'");
        String body = m.body.toLowerCase();
        Verify.assertTrue(body.contains("10 minutes"), "body says valid for 10 minutes");
        Verify.assertTrue(body.contains("do not share") || body.contains("don't share"), "body says do not share");
        Verify.assertTrue(body.contains("ignore") || body.contains("did not initiate") || body.contains("did not ask"), "body says ignore if you did not ask");
        Verify.assertTrue(body.contains("click") && body.contains("link") || body.contains("http"), "body carries the one-tap sign-in link");
    }

    @Test(priority = 133, description = "CD-02 Correct OTP signs in; the same OTP is refused after sign-out")
    public void cd02_otpSingleUse() throws Exception {
        requireMailbox();
        requestOtp(throwaway());
        String otp = readOtp(throwaway());
        page.enterOtp(otp);
        Verify.assertTrue(page.waitUntilSignedIn(40), "the correct OTP signs in");
        logout();
        requestOtp(throwaway());
        page.enterOtp(otp); // the earlier, already used OTP
        String message = page.waitForOtpMessage();
        Verify.assertFalse(page.waitUntilSignedIn(5), "the used OTP is refused (message: " + message + ")");
    }

    @Test(priority = 134, description = "CD-12 Network failure while verifying: 'No connection...' and the OTP is not used up")
    public void cd12_networkFailureWhileVerifying() throws Exception {
        requireMailbox();
        requestOtp(throwaway());
        String otp = readOtp(throwaway());
        ChromiumDriver chromium = chromium();
        ChromiumNetworkConditions offline = new ChromiumNetworkConditions();
        offline.setOffline(true);
        offline.setLatency(java.time.Duration.ZERO);
        String before = currentMessage();
        chromium.setNetworkConditions(offline);
        try {
            page.enterOtp(otp);
            String shown = offlineMessage(before);
            Verify.assertEquals(shown, "No connection. Check your network and try again.", "offline message while verifying");
        } finally {
            chromium.deleteNetworkConditions();
        }
        page.enterOtp(otp);
        Verify.assertTrue(page.waitUntilSignedIn(40), "the same OTP still works after the network returns (not used up)");
    }

    // =========================================================================================== heavy / long

    @Test(priority = 140, description = "CD-03 OTP expires after 10 minutes: 'This OTP has expired. We have sent a new one.'")
    public void cd03_otpExpires() throws Exception {
        requireLong();
        requireMailbox();
        String id = freshEmail("x");
        requestOtp(id);
        String otp = readOtp(id);
        long until = System.currentTimeMillis() + 10 * 60 * 1000L + 15_000L;
        page.waits().waitUntil(d -> System.currentTimeMillis() >= until ? Boolean.TRUE : null, 660, 15, "10 minutes to pass");
        page.enterOtp(otp);
        Verify.assertEquals(page.waitForOtpMessage(), "This OTP has expired. We have sent a new one.", "expiry message");
    }

    @Test(priority = 141, description = "FB-16 'Continue with Google' is added to the list after the third send")
    public void fb16_googleAfterThirdSend() {
        requireHeavy("three sends with two 30 s waits");
        String id = freshEmail("g");
        requestOtp(id);
        for (int i = 0; i < 2; i++) {
            page.waits().waitUntil(d -> page.isResendEnabled(), 45, "'Resend OTP'");
            page.clickResend();
            page.waitForOtpMessage();
        }
        page.waits().waitUntil(d -> page.isTryAnotherWayShown(), 10, "'Try another way'");
        page.openTryAnotherWay();
        Verify.assertTrue(isolated.findElements(org.openqa.selenium.By.xpath("//div[@id='lsm-more-box']//*[normalize-space()='Continue with Google']")).size() > 0,
                "'Continue with Google' is in the list after the third send");
    }

    @Test(priority = 142, description = "FB-18 Send limit: the 6th OTP in an hour is refused with '5 OTPs sent in the past hour...'")
    public void fb18_sendLimit() {
        requireHeavy("five sends, each 30 s apart");
        String id = freshEmail("l");
        requestOtp(id);
        for (int i = 0; i < 4; i++) {
            page.waits().waitUntil(d -> page.isResendEnabled(), 45, "'Resend OTP'");
            page.clickResend();
            page.waitForOtpMessage();
        }
        page.waits().waitUntil(d -> page.isResendEnabled(), 45, "'Resend OTP' for the 6th send");
        page.clickResend();
        String limitMsg = page.waitForOtpMessage();
        String seen = page.recordedText();
        Verify.assertTrue(limitMsg.startsWith("5 OTPs sent in the past hour.") || seen.contains("5 OTPs sent in the past hour."),
                "limit message: '" + limitMsg + "'; toast/page texts seen: " + (seen.length() > 400 ? "..." + seen.substring(seen.length() - 400) : seen));
    }

    // =========================================================================================== helpers

    private static boolean isOtpMail(String subject) {
        String s = subject.toLowerCase();
        return s.contains("otp") || s.contains("one time password");
    }

    /** First "connection/unable" style message shown after a request fails (QA says "Unable to process your request..."). */
    /** Message (or alert toast) currently on screen: the baseline to ignore, e.g. QA's "OTP has been sent to your mail." */
    private String currentMessage() {
        String t = page.inputMessage().isEmpty() ? page.otpMessage() : page.inputMessage();
        return t.isEmpty() ? page.toastText() : t;
    }

    /** Waits for a message that is NEW since {@code before} (a stale message from the previous step is not the answer). */
    private String offlineMessage(String before) {
        return page.waits().waitUntil(d -> {
            String t = currentMessage();
            return t.isEmpty() || t.equals(before) ? null : t;
        }, 20, "a new message after the request fails offline");
    }

    private ChromiumDriver chromium() {
        WebDriver d = isolated;
        if (d instanceof ChromiumDriver) {
            return (ChromiumDriver) d;
        }
        throw new SkipException("Network-failure cases need Chrome/Edge (-Dbrowser=chrome)");
    }

    // ##########################################################################################
    // SECTION Limits
    // ##########################################################################################
    /* Sheet area 04 OTP limits. Every case runs on its OWN disposable identities (plus-addresses), never on the throwaway
     * account the other classes sign in with: wrong OTPs lock an identifier for 24 hours.
     * Light cases (SE-01..03) need about 5 OTP sends; the pause cases (SE-04..06, SE-08) need 15-20 and are heavy
     * (-Dheavy.tests=true). */


    private static final String EXHAUSTED = "Too many wrong attempts, so this OTP no longer works. Send a new OTP.";

    /** An account that exists (created in setup). */
    private String account;
    private long wrongEntriesStartedAt;
    private String exhaustedScreenForAccount;
    private String pauseScreenForAccount;

    /** QA's legacy rule locks the identifier for 30 minutes after 5 wrong entries, which stops the 15-in-24h pause flow. */
    private void assertNotLegacyLockedOut(String where) {
        String seen = page.recordedText() + " | " + page.toastText() + " | " + page.modalText();
        Verify.assertFalse(seen.contains("locked out for the next"),
                where + ": QA's legacy lockout ('You have been locked out for the next 30 minutes...') stops the flow before the PRD's 15-wrong/24 h pause can be reached. Seen: "
                        + (seen.length() > 300 ? seen.substring(seen.length() - 300) : seen));
    }

    @Test(priority = 200, description = "SETUP Create the disposable account used by SE-01 and SE-04")
    public void setupAccount() throws Exception {
        requireMailbox();
        account = freshEmail("se");
        signUpToWelcome(account);
        page.skipWelcome();
        page.waitForNewslettersPage();
        page.closeModal();
        logout();
    }

    @Test(priority = 201, dependsOnMethods = "setupAccount",
            description = "SE-01 5 wrong entries stop the OTP: message, boxes disabled, otp_code_exhausted")
    public void se01_fiveWrongStopTheOtp() {
        requestOtp(account);
        wrongEntriesStartedAt = System.currentTimeMillis();
        String last = "";
        for (int i = 1; i <= 5; i++) {
            last = submitWrongOtp();
            if (i < 5) {
                Verify.assertTrue(last.startsWith("That OTP is not right."), "entry " + i + " shows the wrong-OTP message: " + last);
            }
        }
        Verify.assertEquals(last, EXHAUSTED, "after the 5th wrong entry");
        Verify.assertTrue(page.areOtpBoxesDisabled(), "boxes are disabled, so the correct OTP can no longer be entered");
        Verify.assertTrue(page.dataLayerEvents().contains("otp_code_exhausted"), "otp_code_exhausted was sent. Events: " + page.dataLayerEvents());
        exhaustedScreenForAccount = page.modalText().replace(account, "<ID>");
    }

    @Test(priority = 202, dependsOnMethods = "setupAccount", alwaysRun = true,
            description = "SE-02 (part, email) Owner alert after 5 wrong entries: nobody signed in, nothing on screen")
    public void se02_ownerAlert() throws Exception {
        ImapOtpReader.Mail alert = mail.waitForMail(null, account, wrongEntriesStartedAt, OTP_WAIT_SEC,
                m -> !m.subject.toLowerCase().contains("one time password") && !m.subject.toLowerCase().contains("your value research otp"));
        String body = alert.body.toLowerCase();
        Verify.assertTrue(body.contains("wrong"), "alert says wrong OTPs were entered. Subject '" + alert.subject + "'");
        Verify.assertTrue(body.contains("nobody signed in") || body.contains("no one signed in") || body.contains("not signed in"), "alert says nobody signed in");
        Verify.assertFalse(exhaustedScreenForAccount.toLowerCase().contains("alert"), "nothing about the alert is shown on screen");
        // The SMS to the owner's mobile number needs a mobile on the account.
    }

    @Test(priority = 203, dependsOnMethods = "setupAccount", alwaysRun = true,
            description = "SE-03 No alert when no account exists, and the screen is identical to SE-01")
    public void se03_noAlertWhenNoAccount() {
        String unknown = freshEmail("nx");
        requestOtp(unknown);
        long started = System.currentTimeMillis();
        String last = "";
        for (int i = 1; i <= 5; i++) {
            last = submitWrongOtp();
        }
        Verify.assertEquals(last, EXHAUSTED, "after the 5th wrong entry for an unknown identifier");
        Verify.assertEquals(page.modalText().replace(unknown, "<ID>"), exhaustedScreenForAccount, "screen identical to the one for a real account");
        boolean alertArrived;
        try {
            mail.waitForMail(null, unknown, started, 60,
                    m -> !m.subject.toLowerCase().contains("one time password") && !m.subject.toLowerCase().contains("your value research otp"));
            alertArrived = true;
        } catch (Exception noMail) {
            alertArrived = false;
        }
        Verify.assertFalse(alertArrived, "no mail other than the OTP is sent when no account exists");
    }

    // No dependency on SE-01: its failure is a QA deviation, not a missing precondition.
    @Test(priority = 210, dependsOnMethods = "setupAccount", alwaysRun = true,
            description = "SE-04 15 wrong entries in 24 hours pause OTPs: screen, Google/Apple, different identifier link")
    public void se04_fifteenWrongPause() {
        requireHeavy("about 10 more wrong entries across three OTPs");
        requestOtp(account);
        for (int cycle = 0; cycle < 2; cycle++) {
            for (int i = 0; i < 5; i++) {
                submitWrongOtp();
            }
            assertNotLegacyLockedOut("SE-04 after 5 wrong entries (cycle " + (cycle + 1) + ")");
            if (cycle == 0) {
                resendWhenAvailable();
                page.waitForOtpMessage();
            }
        }
        page.waits().waitUntil(d -> page.heading().equals("OTPs are paused") ? Boolean.TRUE : null, 20, "the pause screen");
        String text = page.modalText();
        Verify.assertEquals(page.heading(), "OTPs are paused", "pause headline");
        Verify.assertTrue(text.contains("Too many wrong OTPs were entered for this email. We will not send or accept OTPs for it until"), "pause explanation. Text: " + text.replace('\n', '|'));
        Verify.assertTrue(text.contains("You can still sign in another way"), "other ways line");
        Verify.assertTrue(text.contains("Continue with Google") && text.contains("Continue with Apple"), "Google and Apple are offered");
        Verify.assertTrue(text.contains("Use a different email or mobile number"), "link to a different identifier");
        pauseScreenForAccount = text.replace(account, "<ID>").replaceAll("until .*", "until <TIME>");
    }

    @Test(priority = 211, alwaysRun = true,
            description = "SE-05 Pause screen identical for known and unknown identifiers")
    public void se05_pauseIdentical() {
        requireHeavy("15 wrong entries for a second identifier");
        String unknown = freshEmail("px");
        requestOtp(unknown);
        for (int cycle = 0; cycle < 3; cycle++) {
            for (int i = 0; i < 5; i++) {
                submitWrongOtp();
            }
            assertNotLegacyLockedOut("SE-05 after 5 wrong entries (cycle " + (cycle + 1) + ")");
            if (cycle < 2) {
                resendWhenAvailable();
                page.waitForOtpMessage();
            }
        }
        page.waits().waitUntil(d -> page.heading().equals("OTPs are paused") ? Boolean.TRUE : null, 20, "the pause screen");
        Verify.assertEquals(page.modalText().replace(unknown, "<ID>").replaceAll("until .*", "until <TIME>"), pauseScreenForAccount,
                "the pause screen for an unknown identifier equals the one for a real account");
    }

    @Test(priority = 212, dependsOnMethods = "setupAccount", alwaysRun = true,
            description = "SE-06 (part) Pause is enforced on the server: a new browser goes straight to the pause screen, no OTP sent")
    public void se06_pauseEnforcedOnServer() throws Exception {
        requireHeavy("needs the paused identifier from SE-04");
        WebDriver second = DriverManager.createIsolatedDriver();
        try {
            LoginSignupPage other = new LoginSignupPage(second);
            long before = System.currentTimeMillis();
            other.openDoor();
            other.typeIdentifier(account);
            other.clickContinue();
            other.waits().waitUntil(d -> other.heading().equals("OTPs are paused") ? Boolean.TRUE : null, 30, "the pause screen in a new browser");
            Verify.assertEquals(other.heading(), "OTPs are paused", "straight to the pause screen");
            boolean otpSent;
            try {
                mail.waitForMail(OTP_SENDER, account, before, 45, m -> m.receivedAt > before);
                otpSent = true;
            } catch (Exception none) {
                otpSent = false;
            }
            Verify.assertFalse(otpSent, "no OTP is sent while paused");
        } finally {
            second.quit();
        }
        // Incognito/other device/other network are the same server rule; they are not separately automated.
    }

    @Test(priority = 213, description = "SE-08 A correct OTP clears the wrong-entry count (10 wrong, correct, 10 wrong: no pause)")
    public void se08_correctOtpClearsCount() throws Exception {
        requireHeavy("about 7 OTP sends and 20 wrong entries");
        String id = freshEmail("cl");
        signUpToWelcome(id);
        page.skipWelcome();
        page.waitForNewslettersPage();
        page.closeModal();
        for (int round = 0; round < 2; round++) {
            logout();
            requestOtp(id);
            for (int i = 0; i < 5; i++) submitWrongOtp();
            assertNotLegacyLockedOut("SE-08 after the first 5 wrong entries (round " + (round + 1) + ")");
            resendWhenAvailable();
            page.waitForOtpMessage();
            for (int i = 0; i < 5; i++) submitWrongOtp();
            if (round == 0) {
                resendWhenAvailable();
                page.waitForOtpMessage();
                page.enterOtp(readOtp(id)); // the correct OTP clears the count
                Verify.assertTrue(page.waitUntilSignedIn(40), "the correct OTP signs in");
            }
        }
        Verify.assertFalse(page.heading().equals("OTPs are paused"), "no pause after 10 + 10 wrong entries split by a correct OTP");
    }

    // ##########################################################################################
    // SECTION Account
    // ##########################################################################################
    /* Sheet "VRO sign-in pre-deployment test cases" - areas 05 Sign-in and return, 06 Welcome, 07 Newsletters, 12 Account panel.
     * Three brand-new readers are created per run (Test data A: "use a fresh one each run"); the returning-reader cases use
     * the throwaway account. Newsletter cases that start from a MOBILE reader (email OTP confirmation, linking) need a mobile
     * number we own and live in LoginSheetNotAutomatedTest. */


    private String reader1;
    private String reader2;
    private String reader3;

    // ---------------------------------------------------------------------------------- reader 1: Welcome -> Newsletters

    @Test(priority = 301, description = "AC-06 + WL-01 New reader: first screen after the OTP is Welcome with the right copy and five cards")
    public void ac06_wl01_welcomeLayoutAndCopy() throws Exception {
        reader1 = freshEmail("r1");
        signUpToWelcome(reader1);
        Verify.assertEquals(page.welcomeHeading(), "Your account is ready", "first screen after the OTP (no separate Done screen)");
        String text = page.modalText();
        Verify.assertTrue(text.contains("Tell us what you want to do. We will show you that first."), "sub-line");
        Verify.assertEquals(page.picksLabel(), "What do you want to do?", "question");
        Verify.assertEquals(page.welcomeCardTitles(), List.of("Track all my investments", "Pick better mutual funds", "Find good stocks",
                "Plan my finances", "Start investing"), "five cards in order");
        Verify.assertTrue(text.contains("First name (optional)"), "'First name (optional)' below the cards");
        Verify.assertFalse(text.toLowerCase().contains("age"), "no age question");
    }

    @Test(priority = 302, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "AN-04 (part) sign_up {method: email} is sent for a new reader (QA reports 'welcome-show' through eventTracking)")
    public void an04_signUpEvent() {
        Verify.assertTrue(page.eventSeen("sign_up", "welcome-show"), "sign_up (or QA's welcome-show) was sent. Reported: " + page.dataLayerEvents());
    }

    @Test(priority = 303, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "WL-02 Several interests with a counter; each card is a checkbox")
    public void wl02_interestsAndCounter() {
        page.togglePick("funds");
        page.togglePick("stocks");
        Verify.assertEquals(page.picksHint(), "2 selected. Choose as many as you like.", "counter after two");
        page.togglePick("planning");
        Verify.assertEquals(page.picksHint(), "3 selected. Choose as many as you like.", "counter after three");
        page.togglePick("planning");
        Verify.assertEquals(page.picksHint(), "2 selected. Choose as many as you like.", "counter after clearing one");
        Verify.assertTrue(page.isPickChecked("funds") && page.isPickChecked("stocks") && !page.isPickChecked("planning"), "ticks follow the choices");
        page.togglePick("funds");
        page.togglePick("stocks");
        Verify.assertEquals(page.picksHint(), "Choose as many as you like.", "hint returns when nothing is chosen");
    }

    @Test(priority = 304, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "WL-04 (part 2) Skip for now saves nothing, sends welcome_skipped and the Newsletters page follows")
    public void wl04_skipForNow() {
        page.togglePick("funds");
        page.skipWelcome();
        Verify.assertTrue(page.waitForNewslettersPage(), "the Newsletters page follows");
    }

    @Test(priority = 305, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "WL-04 (part, events) Skip for now sends welcome_skipped and not welcome_completed")
    public void wl04_skipEvents() {
        Verify.assertTrue(page.eventSeen("welcome_skipped", "welcome-skip"), "welcome_skipped (QA: welcome-skip) was sent. Reported: " + page.dataLayerEvents());
        Verify.assertFalse(page.eventSeen("welcome_completed", "welcome-continue"), "welcome_completed was NOT sent");
    }

    @Test(priority = 306, dependsOnMethods = "wl04_skipForNow",
            description = "NL-01 + NL-02 Five newsletters all off; offers box unticked; no WhatsApp box for an email reader")
    public void nl01_nl02_newslettersPage() {
        Verify.assertEquals(page.newsletterCodes(), List.of("insight", "weekly", "stockidea", "fundline", "editors"), "five newsletters in order");
        for (String c : page.newsletterCodes()) {
            Verify.assertFalse(page.isNewsletterOn(c), "newsletter '" + c + "' starts off");
        }
        String text = page.modalText();
        for (String name : new String[]{"VR Daily", "VR Weekly", "Stockline", "Fundline", "Editor’s Note"}) {
            Verify.assertTrue(text.contains(name), "'" + name + "' is listed");
        }
        Verify.assertTrue(text.contains("Pick any. Unsubscribe from any issue in one tap."), "sub-line");
        Verify.assertFalse(page.isOffersChecked(), "'Send me occasional offers...' starts unticked");
        Verify.assertFalse(page.isWhatsappBoxShown(), "the WhatsApp alerts box is shown only with a mobile number");
        Verify.assertTrue(text.contains("Send me occasional offers on Value Research products."), "offers wording");
    }

    @Test(priority = 307, dependsOnMethods = "wl04_skipForNow",
            description = "NL-03 An account with an email subscribes at once: no OTP, the page closes with a toast")
    public void nl03_emailAccountSubscribesAtOnce() {
        logStep("Newsletters screen: " + shorten(page.modalText()));
        page.toggleNewsletter("weekly");
        page.clickSubscribe();
        Verify.assertTrue(page.waits().waitUntil(d -> !page.isModalOpen() ? Boolean.TRUE : null, 20, "the page to close"), "the Newsletters page closes");
        Verify.assertFalse(page.isOtpScreenShown(), "no OTP screen");
        Verify.assertTrue(seenText().contains("VR Weekly"), "a toast mentions the subscription (seen: " + shorten(page.recordedText()) + ")");
    }

    @Test(priority = 340, description = "NL-05 Subscribe with nothing on asks to switch one on or tap Not now (own reader: QA may close the page)")
    public void nl05_subscribeWithNothingOn() throws Exception {
        String reader4 = freshEmail("r4");
        signUpToWelcome(reader4);
        page.skipWelcome();
        Verify.assertTrue(page.waitForNewslettersPage(), "the Newsletters page is shown");
        page.clickSubscribe();
        boolean stillOpen = page.isModalOpen();
        String shown = stillOpen ? page.newsletterMessage() : "<the page closed with nothing subscribed>";
        if (shown.isEmpty() || !stillOpen) shown = seenText().contains("Switch on at least one newsletter, or tap Not now.") ? "Switch on at least one newsletter, or tap Not now." : shown;
        Verify.assertEquals(shown, "Switch on at least one newsletter, or tap Not now.", "nothing-on message. Screen: " + shorten(stillOpen ? page.modalText() : bodyText()));
    }

    // ---------------------------------------------------------------------------------- reader 2: Continue + Not now

    @Test(priority = 310, description = "WL-04 (part 1) Continue saves the chosen interests and sends welcome_completed")
    public void wl04_continueSavesInterests() throws Exception {
        reader2 = freshEmail("r2");
        signUpToWelcome(reader2);
        page.togglePick("funds");
        page.togglePick("stocks");
        page.typeFirstName("Asha");
        page.clickWelcomeContinue();
        Verify.assertTrue(page.waitForNewslettersPage(), "the Newsletters page follows Continue");
    }

    @Test(priority = 311, dependsOnMethods = "wl04_continueSavesInterests",
            description = "WL-04 (part, events) Continue sends welcome_completed with the interests, not the name")
    public void wl04_continueEvents() {
        Verify.assertTrue(page.eventSeen("welcome_completed", "welcome-continue"), "welcome_completed (QA: welcome-continue) was sent. Reported: " + page.dataLayerEvents());
        String entry = page.dataLayerEntryAny("welcome_completed") + page.dataLayerEntryAny("welcome-continue");
        Verify.assertFalse(entry.contains("Asha"), "welcome_completed does not carry the name");
    }

    @Test(priority = 312, dependsOnMethods = "wl04_continueSavesInterests",
            description = "NL-12 Not now subscribes nothing, sends newsletter_page_skipped; both buttons stay in view")
    public void nl12_notNow() {
        page.toggleNewsletter("weekly");
        page.toggleNewsletter("editors");
        boolean subscribeInView = (Boolean) ((org.openqa.selenium.JavascriptExecutor) isolated).executeScript(
                "var r=document.getElementById('lsm-nl-continue').getBoundingClientRect(), s=document.getElementById('lsm-nl-skip').getBoundingClientRect();"
                        + "return r.bottom<=window.innerHeight && s.bottom<=window.innerHeight;");
        Verify.assertTrue(subscribeInView, "Subscribe and Not now are in view without scrolling");
        page.clickNotNow();
        Verify.assertTrue(page.waits().waitUntil(d -> !page.isModalOpen() ? Boolean.TRUE : null, 20, "the page to close"), "the page closes");
        Verify.assertFalse(bodyText().contains("subscribed to"), "nothing was subscribed");
        Verify.assertTrue(page.eventSeen("newsletter_page_skipped", "~newsletters-skip", "~not-now"), "newsletter_page_skipped (QA: newsletters-skip) was sent. Reported: " + page.dataLayerEvents());
    }

    // ---------------------------------------------------------------------------------- reader 3: closing

    @Test(priority = 320, description = "WL-04 (part 3) + AC-07 (part) Closing Welcome saves nothing and sends auth_closed with the step")
    public void wl04_ac07_closeOnWelcome() throws Exception {
        reader3 = freshEmail("r3");
        signUpToWelcome(reader3);
        page.togglePick("funds");
        page.closeModal();
        Verify.assertFalse(page.dataLayerEvents().contains("welcome_completed"), "nothing was saved");
        Verify.assertTrue(page.waitUntilSignedIn(10), "the account exists and the reader is signed in (the OTP was verified)");
    }

    @Test(priority = 321, dependsOnMethods = "wl04_ac07_closeOnWelcome",
            description = "AC-07 (part, events) Closing sends auth_closed with the step")
    public void ac07_closeEvent() {
        Verify.assertTrue(page.eventSeen("auth_closed", "~close"), "auth_closed (QA: *close*) was sent. Reported: " + page.dataLayerEvents());
        // QA names the step in the event itself: "after-signup-close" (closed on the post-sign-up Welcome step)
        Verify.assertTrue(page.eventSeen("auth_closed", "after-signup-close"),
                "the close event names the step (QA: after-signup-close). Reported: " + page.dataLayerEvents());
    }

    // ---------------------------------------------------------------------------------- returning reader and the panel

    @Test(priority = 330, description = "AC-03 Returning reader goes straight back: no Welcome, no Newsletters, signed in, login event")
    public void ac03_returningReader() throws Exception {
        requireMailbox();
        requestOtp(throwaway());
        page.enterOtp(readOtp(throwaway()));
        // the toast is short-lived: look for it while waiting for the signed-in state
        boolean[] toastSeen = {false};
        Verify.assertTrue(page.waits().waitUntil(d -> {
            if (seenText().contains("signed in")) toastSeen[0] = true;
            return page.waitUntilSignedIn(1) ? Boolean.TRUE : null;
        }, 40, "signed in"), "signed in");
        Verify.assertFalse(page.waitForWelcome(), "no Welcome for a returning reader");
        Verify.assertFalse(page.isOtpScreenShown(), "the door is closed");
        Verify.assertTrue(toastSeen[0] || seenText().contains("signed in"), "toast \"You're signed in.\" (seen: " + shorten(page.recordedText()) + ")");
    }

    @Test(priority = 331, dependsOnMethods = "ac03_returningReader",
            description = "AN-04 (part, events) login {method} is sent for a returning reader")
    public void an04_loginEvent() {
        Verify.assertTrue(page.eventSeen("login", "~login"), "login was sent. Reported: " + page.dataLayerEvents());
    }

    @Test(priority = 332, dependsOnMethods = "ac03_returningReader",
            description = "AP-01 Account panel layout: 'Your Value Research account', Sign-in details, Messages from us, no Facebook")
    public void ap01_panelLayout() {
        isolated.get("https://qa.valueresearch.in/myaccount/");
        page.waits().waitUntil(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        String text = bodyText();
        Verify.assertTrue(text.contains("Your Value Research account"), "heading 'Your Value Research account'");
        Verify.assertTrue(text.contains("One account for VRO and Value Research Advisor"), "'One account for VRO and Value Research Advisor'");
        Verify.assertTrue(text.contains("Sign-in details"), "'Sign-in details' section");
        Verify.assertTrue(text.contains("Messages from us"), "'Messages from us' section");
        Verify.assertTrue(text.contains("Messages about your account, such as OTPs, receipts and security alerts, are always sent."), "always-sent note");
        Verify.assertFalse(text.toLowerCase().contains("facebook"), "no Facebook anywhere on the panel");
    }

    @Test(priority = 333, dependsOnMethods = "ac03_returningReader",
            description = "AP-07 Sign out shows \"You're signed out of VRO and Value Research Advisor.\"")
    public void ap07_signOut() {
        logout();
        page.waits().waitUntil(d -> !d.findElements(By.cssSelector("a[href='#login-signup-modal']")).isEmpty() ? Boolean.TRUE : null, 30, "the Sign Up link after logout");
        Verify.assertFalse(page.waitUntilSignedIn(2), "signed out of VRO");
        Verify.assertTrue(bodyText().contains("You're signed out of VRO and Value Research Advisor."),
                "sign-out toast (page text: " + shorten(bodyText()) + ")");
    }

    // ---------------------------------------------------------------------------------- helpers

    private static String shorten(String s) {
        String t = s.replaceAll("\\s+", " ");
        return t.length() > 400 ? "..." + t.substring(t.length() - 400) : t;
    }

    // ##########################################################################################
    // SECTION Platform
    // ##########################################################################################
    /* Sheet areas 14 Analytics, 15 Accessibility, 16 Security and platform, 17 SEO/speed/copy that can be checked from a
     * browser or a plain HTTP request. Server-side items (hashes, audit log, pen test), real screen readers, load tests and
     * legal sign-offs are in LoginSheetNotAutomatedTest. */


    private static final String AXE_URL = "https://cdnjs.cloudflare.com/ajax/libs/axe-core/4.9.1/axe.min.js";
    private static final By SIGN_UP = By.cssSelector("a[href='#login-signup-modal']");

    // ============================================================================ 15 Accessibility

    @Test(priority = 401, description = "AX-01 (part) Automatic axe-core scan of the door (WCAG 2.2 AA, light theme)")
    public void ax01_axeScanOfDoor() {
        page.openDoor();
        JavascriptExecutor js = (JavascriptExecutor) isolated;
        js.executeAsyncScript("var done=arguments[arguments.length-1]; if (window.axe) { done(true); return; }"
                + "var s=document.createElement('script'); s.src=arguments[0]; s.onload=function(){done(true)}; s.onerror=function(){done(false)}; document.head.appendChild(s);", AXE_URL);
        Object loaded = js.executeScript("return !!window.axe");
        Verify.assertTrue(Boolean.TRUE.equals(loaded), "axe-core could be loaded from " + AXE_URL);
        Object result = js.executeAsyncScript("var done=arguments[arguments.length-1];"
                + "axe.run('#login-signup-modal', {runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21a','wcag21aa','wcag22aa']}})"
                + ".then(function(r){ done(r.violations.map(function(v){return v.id+' ('+v.impact+') x'+v.nodes.length;}).join('; ')); })"
                + ".catch(function(e){ done('axe error: '+e); });");
        Verify.assertEquals(String.valueOf(result), "", "no axe violations on the door; found: " + result);
        // The OTP, Welcome, Newsletters, checkout and panel screens and the dark theme are not scanned here.
    }

    @Test(priority = 402, description = "AX-02 Focus moves into the door when opened by keyboard and returns to the trigger on close")
    public void ax02_focusInAndOut() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        WebElement trigger = page.waits().waitForClickable(SIGN_UP);
        for (int i = 0; i < 4 && !page.waits().isPresentWithin(By.id("lsm-mail-check"), 5); i++) {
            trigger.sendKeys(Keys.ENTER); // the first press can be a no-op before the page script is bound
        }
        page.waits().waitForVisible(By.id("lsm-mail-check"));
        boolean inside = (Boolean) ((JavascriptExecutor) isolated).executeScript(
                "var m=document.getElementById('login-signup-modal'); return !!document.activeElement && m.contains(document.activeElement);");
        Verify.assertTrue(inside, "focus moved into the door (active element: " + page.focusedElementId() + ")");
        page.closeModal();
        boolean back = (Boolean) ((JavascriptExecutor) isolated).executeScript(
                "var t=document.querySelector(\"a[href='#login-signup-modal']\"); return document.activeElement===t;");
        Verify.assertTrue(back, "focus returned to the trigger on close (active element: " + page.focusedElementId() + ")");
    }

    @Test(priority = 403, description = "AX-03 (part) Keyboard only: Tab stays inside the door, Escape closes it")
    public void ax03_tabStaysInsideAndEscapeCloses() {
        page.openDoor();
        List<String> outside = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            isolated.switchTo().activeElement().sendKeys(Keys.TAB);
            boolean inside = (Boolean) ((JavascriptExecutor) isolated).executeScript(
                    "return document.getElementById('login-signup-modal').contains(document.activeElement);");
            if (!inside) outside.add("tab " + (i + 1) + " -> " + page.focusedElementId());
        }
        Verify.assertTrue(outside.isEmpty(), "Tab stays inside the door; escaped at: " + outside);
        isolated.switchTo().activeElement().sendKeys(Keys.ESCAPE);
        Verify.assertTrue(page.waits().waitUntil(d -> !page.isModalOpen() ? Boolean.TRUE : null, 5, "Escape to close"), "Escape closes the door");
    }

    @Test(priority = 404, description = "AX-05 (part) Tap targets are at least 44 px on a phone-width door")
    public void ax05_tapTargets() {
        isolated.manage().window().setSize(new Dimension(375, 800));
        try {
            page.openDoor();
            List<String> small = new ArrayList<>();
            for (String sel : new String[]{"#lsm-stories-signup", "#lsm-apple-signin", "#login-signup-modal button[aria-label='Close']", "#lsm-help-toggle", "#lsm-drawer-open"}) {
                for (WebElement e : isolated.findElements(By.cssSelector(sel))) {
                    if (e.isDisplayed() && (e.getSize().getHeight() < 44 || e.getSize().getWidth() < 44)) {
                        small.add(sel + " = " + e.getSize().getWidth() + "x" + e.getSize().getHeight());
                    }
                }
            }
            Verify.assertTrue(small.isEmpty(), "every control is 44 px or more; too small: " + small);
            // Colour contrast is covered by the axe scan (AX-01) only for the door.
        } finally {
            isolated.manage().window().maximize();
        }
    }

    @Test(priority = 405, description = "AX-06 (part) At 320 px the door has no horizontal scroll")
    public void ax06_smallScreen() {
        isolated.manage().window().setSize(new Dimension(320, 700));
        try {
            page.openDoor();
            Object overflow = ((JavascriptExecutor) isolated).executeScript(
                    "var m=document.querySelector('#login-signup-modal .modal-dialog')||document.getElementById('login-signup-modal');"
                            + "return {doc: document.documentElement.scrollWidth - document.documentElement.clientWidth, modal: m.scrollWidth - m.clientWidth};");
            Verify.assertTrue(String.valueOf(overflow).contains("doc=0") || String.valueOf(overflow).contains("doc=-"), "no horizontal scroll on the page at 320 px: " + overflow);
            Verify.assertTrue(String.valueOf(overflow).contains("modal=0") || String.valueOf(overflow).contains("modal=-"), "no horizontal scroll inside the door at 320 px: " + overflow);
        } finally {
            isolated.manage().window().maximize();
        }
    }

    // ============================================================================ 16 Security and platform

    @Test(priority = 410, description = "SP-02 (part) Session cookie: HttpOnly, Secure, SameSite=Lax, ~90 days, new ID at each sign-in")
    public void sp02_sessionCookie() throws Exception {
        requireMailbox();
        signIn(throwaway());
        Set<Cookie> first = isolated.manage().getCookies();
        List<Cookie> httpOnly = first.stream().filter(Cookie::isHttpOnly).filter(c -> !c.getName().startsWith("cf_") && !c.getName().startsWith("__cf")).toList(); // Cloudflare cookies are not ours
        Verify.assertFalse(httpOnly.isEmpty(), "a session cookie flagged HttpOnly exists. Cookies: " + names(first));
        for (Cookie c : httpOnly) {
            Verify.assertTrue(c.isSecure(), "cookie " + c.getName() + " is Secure");
            Verify.assertEquals(String.valueOf(c.getSameSite()), "Lax", "cookie " + c.getName() + " SameSite");
        }
        long maxDays = httpOnly.stream().filter(c -> c.getExpiry() != null)
                .mapToLong(c -> (c.getExpiry().getTime() - System.currentTimeMillis()) / 86_400_000L).max().orElse(-1);
        Verify.assertTrue(maxDays >= 80 && maxDays <= 100, "the session lasts about 90 days; longest HttpOnly cookie lasts " + maxDays + " days");
        logout();
        signIn(throwaway());
        Set<Cookie> second = isolated.manage().getCookies();
        boolean changed = httpOnly.stream().anyMatch(c -> {
            Cookie n = second.stream().filter(x -> x.getName().equals(c.getName())).findFirst().orElse(null);
            return n != null && !n.getValue().equals(c.getValue());
        });
        Verify.assertTrue(changed, "a new session ID is issued at each sign-in");
        logout();
    }

    @Test(priority = 411, description = "SP-04 Security headers: CSP without unsafe-inline, frame-ancestors self, HSTS, Referrer-Policy")
    public void sp04_securityHeaders() throws Exception {
        HttpResponse<Void> r = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
                .send(HttpRequest.newBuilder(URI.create("https://qa.valueresearch.in/")).GET().build(), HttpResponse.BodyHandlers.discarding());
        String csp = r.headers().firstValue("content-security-policy").orElse("");
        Verify.assertFalse(csp.isEmpty(), "Content-Security-Policy is present");
        Verify.assertFalse(csp.contains("'unsafe-inline'") && csp.replaceAll(".*script-src([^;]*);?.*", "$1").contains("'unsafe-inline'"),
                "script-src has no 'unsafe-inline'. CSP: " + csp);
        Verify.assertTrue(csp.contains("nonce-"), "CSP uses nonces");
        Verify.assertTrue(csp.contains("frame-ancestors") && csp.replaceAll(".*frame-ancestors([^;]*);?.*", "$1").contains("'self'"), "frame-ancestors 'self'");
        Verify.assertTrue(r.headers().firstValue("strict-transport-security").isPresent(), "HSTS is present");
        Verify.assertEquals(r.headers().firstValue("referrer-policy").orElse("(none)"), "strict-origin-when-cross-origin", "Referrer-Policy");
    }

    // ============================================================================ 17 SEO, speed, copy

    @Test(priority = 420, description = "SR-01 (part) Search basics: title, H1, canonical, lang=en-IN, door data-nosnippet, sign-in URL noindex")
    public void sr01_searchBasics() throws Exception {
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        String home = client.send(HttpRequest.newBuilder(URI.create("https://qa.valueresearch.in/")).GET().build(), HttpResponse.BodyHandlers.ofString()).body();
        Verify.assertTrue(Pattern.compile("<html[^>]*lang=\"en-IN\"", Pattern.CASE_INSENSITIVE).matcher(home).find(), "html lang=\"en-IN\"");
        Verify.assertTrue(home.toLowerCase().contains("rel=\"canonical\""), "canonical link in the HTML");
        Matcher t = Pattern.compile("<title>([^<]*)</title>", Pattern.CASE_INSENSITIVE).matcher(home);
        Verify.assertTrue(t.find() && !t.group(1).toLowerCase().contains("sign in"), "page title names the page, not the door: " + (t.find(0) ? t.group(1) : "(none)"));
        Verify.assertTrue(home.contains("data-nosnippet"), "door text carries data-nosnippet");
        HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create("https://qa.valueresearch.in/login")).GET().build(), HttpResponse.BodyHandlers.ofString());
        boolean noindex = login.body().toLowerCase().matches("(?s).*<meta[^>]*robots[^>]*noindex.*")
                || login.headers().firstValue("x-robots-tag").orElse("").toLowerCase().contains("noindex");
        Verify.assertTrue(noindex, "the sign-in URL is noindex");
    }

    @Test(priority = 421, description = "PF-01 (part) Sign-in provider scripts load only when the door opens; no backdrop blur on phones")
    public void pf01_loadingAndBlur() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        String before = resourceNames();
        Verify.assertFalse(before.contains("accounts.google.com/gsi") || before.contains("appleid.cdn-apple.com"),
                "Google/Apple provider scripts are not loaded before the door opens");
        page.openDoor();
        page.waits().waitUntil(d -> resourceNames().contains("accounts.google.com/gsi") || resourceNames().contains("appleid.cdn-apple.com") ? Boolean.TRUE : null,
                15, "a provider script after the door opens");
        isolated.manage().window().setSize(new Dimension(375, 800));
        try {
            Object blur = ((JavascriptExecutor) isolated).executeScript(
                    "var els=document.querySelectorAll('.modal-backdrop,#login-signup-modal'); var out=[]; els.forEach(function(e){var s=getComputedStyle(e); var b=s.backdropFilter||s.webkitBackdropFilter||'none'; if(b!=='none') out.push(b);}); return out.join(',');");
            Verify.assertEquals(String.valueOf(blur), "", "no background blur on phones");
        } finally {
            isolated.manage().window().maximize();
        }
        // Module size (50 KB compressed) is not measured here.
    }

    @Test(priority = 422, description = "PF-02 (part) The door opens in under 200 ms after the tap")
    public void pf02_doorOpensFast() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        page.waits().waitForClickable(SIGN_UP);
        page.openDoor();      // warm-up: the first open after a page load is slow while scripts bind
        page.closeModal();
        Object ms = ((JavascriptExecutor) isolated).executeAsyncScript(
                "var done=arguments[arguments.length-1]; var link=document.querySelector(\"a[href='#login-signup-modal']\"); var t0=performance.now();"
                        + "link.click(); (function poll(){ var f=document.getElementById('lsm-mail-check'); if (f && f.offsetParent!==null && f.getBoundingClientRect().width>1) { done(performance.now()-t0); }"
                        + " else if (performance.now()-t0>5000) { done(-1); } else { requestAnimationFrame(poll); } })();");
        double took = ((Number) ms).doubleValue();
        Verify.assertTrue(took >= 0 && took < 200, "the door opens in under 200 ms; took " + Math.round(took) + " ms (-1 = it did not open)");
        // The 95% < 500 ms server answers need a load test.
    }

    @Test(priority = 423, description = "CP-01 (part) Copy sweep of the door and its help: no 'please', 'successfully', 'code', 'phone'")
    public void cp01_copySweepOfDoor() {
        page.openDoor();
        page.toggleHelp();
        String text = page.modalText();
        List<String> found = new ArrayList<>();
        for (String bad : new String[]{"please", "successfully", "code", "phone", "profile"}) {
            if (Pattern.compile("\\b" + bad + "\\b", Pattern.CASE_INSENSITIVE).matcher(text).find()) found.add(bad);
        }
        Verify.assertTrue(found.isEmpty(), "door copy avoids " + found + ". Text: " + text.replace('\n', '|'));
        // OTP, Welcome, Newsletters, emails and SMS are swept only through the assertions of the other classes.
    }

    // ============================================================================ 14 Analytics

    @Test(priority = 430, description = "AN-06 (part) No email address or mobile number in analytics events during sign-in")
    public void an06_noPiiInDataLayer() {
        String id = freshEmail("an");
        requestOtp(id);
        page.typeInFirstOtpBox("000000");
        page.waits().waitUntil(d -> page.otpBoxValues().isEmpty() ? Boolean.TRUE : null, 20, "the wrong OTP to be answered");
        String json = page.dataLayerJson();
        Verify.assertFalse(json.contains(id), "the typed email is not in the dataLayer");
        Matcher m = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+").matcher(json);
        List<String> emails = new ArrayList<>();
        while (m.find()) emails.add(m.group().replaceAll("(?<=.).(?=[^@]*@)", "*"));
        Verify.assertTrue(emails.isEmpty(), "no email address anywhere in the dataLayer; found (masked): " + emails);
        // Network calls and the mobile-number flows are not searched.
    }

    private String resourceNames() {
        return String.valueOf(((JavascriptExecutor) isolated).executeScript(
                "return performance.getEntriesByType('resource').map(function(e){return e.name}).join('\\n');"));
    }

    private static String names(Set<Cookie> cookies) {
        StringBuilder sb = new StringBuilder();
        for (Cookie c : cookies) sb.append(c.getName()).append(c.isHttpOnly() ? "(h) " : " ");
        return sb.toString();
    }

    // ##########################################################################################
    // SECTION Prototype
    // ##########################################################################################
    /* Screen-by-screen check of QA against the sign-in prototype v11 (docs/VRO-Signin-Prototype-v11-analysis.md).
     * 
     * Every test opens one screen, collects EVERY phrase the prototype shows there that QA does not, and fails once with the
     * whole list (so one run shows the full gap for the screen, not just the first difference). The phrases are copied from
     * VRO_Sign-in_Prototype-v11.html; apostrophes are compared in one style (the prototype uses typographic quotes).
     * 
     * Mobile cases go as far as the OTP screen and validate THAT screen: the OTP is delivered by SMS/WhatsApp, which the
     * framework cannot read. They need a mobile number that belongs to the tester (a real SMS goes out):
     * login.test.mobile in src/test/resources/config.properties (or -Dlogin.test.mobile, or LOGIN_SIGNUP_TEST_MOBILE in the environment/.env). Without it they are SKIPPED,
     * never run with an invented number.
     * 
     * Own browser, own throwaway identities (see LoginSheetBase); not part of the shared-session suite. */


    private static final String MOBILE_KEY = "LOGIN_SIGNUP_TEST_MOBILE";

    private String readerEmail;

    // ------------------------------------------------------------------------------------------------ helpers

    private static String norm(String s) {
        return s == null ? "" : s.replace('’', '\'').replace('‘', '\'').replace(' ', ' ').replaceAll("\\s+", " ").trim();
    }

    /** Fails once, listing every expected phrase that is missing from the screen text. */
    private void assertScreen(String screen, String screenText, String... phrases) {
        String text = norm(screenText);
        List<String> missing = new ArrayList<>();
        for (String p : phrases) {
            boolean found = isCaseOnly(p) ? text.toLowerCase().contains(norm(p).toLowerCase()) : text.contains(norm(p));
            if (!found) {
                missing.add(p);
            }
        }
        logStep(screen + ": screen text = " + shorten(text));
        Verify.assertTrue(missing.isEmpty(), screen + " - prototype text missing on QA: " + missing + " | QA shows: " + shorten(text));
    }

    /** Phrases that the prototype styles with CSS (e.g. "Most read" shown in capitals) are compared ignoring case. */
    private static boolean isCaseOnly(String phrase) {
        return phrase.equals("Most read");
    }

    private static String shortenStart(String s) {
        return s.length() > 600 ? s.substring(0, 600) + "..." : s;
    }

    private String testMobile() {
        // -Dlogin.test.mobile > config.properties (login.test.mobile) > LOGIN_SIGNUP_TEST_MOBILE in the environment/.env
        String m = ConfigReader.getProperty("login.test.mobile", "");
        if (m == null || m.isBlank()) {
            m = ConfigReader.getEnvOrDotenv(MOBILE_KEY);
        }
        if (m == null || m.isBlank()) {
            throw new SkipException("Needs a mobile number that belongs to the tester (a real SMS goes out): "
                    + "login.test.mobile in config.properties (or -Dlogin.test.mobile=<10 digits>, or " + MOBILE_KEY + " in the environment/.env)");
        }
        String digits = m.replaceAll("\\D", "");
        return digits.length() == 12 && digits.startsWith("91") ? digits.substring(2) : digits;
    }

    /** The prototype's maskMobile(): "+91 98••• ••210". */
    private static String masked(String mobile) {
        return "+91 " + mobile.substring(0, 2) + "••• ••" + mobile.substring(7);
    }

    /** Opens the "Use email instead" field, or fails with what QA offers instead (the prototype has no "Get OTP by email" for a mobile number). */
    private void openUseEmailInstead() {
        waitForTryAnotherWay();
        if (!page.isTryAnotherWayListOpen()) {
            page.openTryAnotherWay();
        }
        List<String> options = page.tryAnotherWayOptions();
        Verify.assertTrue(options.contains("Use email instead"), "'Use email instead' is offered for a mobile number; QA offers " + options);
        page.chooseTryAnotherWay("Use email instead");
    }

    private void waitForTryAnotherWay() {
        page.waits().waitUntil(d -> page.isTryAnotherWayShown() ? Boolean.TRUE : null, 45, "'Try another way' (15 s)");
    }

    /** Opens the prototype-style hand-off: returns the URL the new window/tab (or this tab) landed on. */
    private String handoff(Runnable click, String host) {
        String origin = isolated.getWindowHandle();
        Set<String> before = isolated.getWindowHandles();
        click.run();
        String landed = "";
        try {
            landed = page.waits().waitUntil(d -> {
                for (String h : isolated.getWindowHandles()) {
                    if (!before.contains(h)) {
                        isolated.switchTo().window(h);
                        String u = isolated.getCurrentUrl();
                        if (u.contains(host)) {
                            return u;
                        }
                    }
                }
                isolated.switchTo().window(origin);
                String u = isolated.getCurrentUrl();
                return u.contains(host) ? u : null;
            }, 25, "a window on " + host);
        } catch (RuntimeException e) {
            landed = "<no window on " + host + "; this tab is on " + isolated.getCurrentUrl() + ">";
        } finally {
            for (String h : isolated.getWindowHandles()) {
                if (!h.equals(origin) && !before.contains(h)) {
                    isolated.switchTo().window(h);
                    isolated.close();
                }
            }
            isolated.switchTo().window(origin);
        }
        return landed;
    }

    // ------------------------------------------------------------------------------------------------ door

    @Test(priority = 501, description = "PS-01 Door (header trigger): headline, Google, Apple, field, Continue, consent, help and data links")
    public void ps01_door() {
        page.openDoor();
        assertScreen("Door", page.modalText(),
                "Sign in or create your free account",
                "Continue with Google", "Continue with Apple",
                "Email or mobile number",
                "Continue",
                "By continuing, you agree to our Terms and Conditions.",
                "Trouble signing in?", "How we handle your data");
        Verify.assertEquals(page.identifierPlaceholder(), "you@example.com or 98765 43210", "door field placeholder (prototype)");
        Verify.assertFalse(page.isFacebookPresent(), "no Facebook anywhere on the door");
    }

    @Test(priority = 502, description = "PS-02 Door: 'Trouble signing in?' lists the six prototype lines")
    public void ps02_doorHelp() {
        page.openDoor();
        page.toggleHelp();
        assertScreen("Door help", page.helpText(),
                "You do not need a password. We send a 6-digit OTP each time, by email or SMS.",
                "If your email or mobile number is on several accounts, sign in with that account's username and password.",
                "One Value Research account works on VRO and Value Research Advisor.",
                "Used Google or Apple before? An OTP to the same email opens the same account.",
                "Used Facebook before? We no longer offer Facebook sign-in. Enter the email on that account and we'll send an OTP.",
                "No OTP? Resend it or try another way on the next screen.");
    }

    @Test(priority = 503, description = "PS-03 Door errors: the prototype's messages for a bad email, a short mobile and a number from abroad (nothing is submitted)")
    public void ps03_doorErrors() {
        page.openDoor();
        List<String> gaps = new ArrayList<>();
        String[][] cases = {
                {"abc@gmail", "That does not look like an email address. Check for a missing @ or dot."},
                {"12345", "Enter a 10-digit Indian mobile number starting with 6 to 9."},
                {"+1 4155550123", "Outside India? Use your email address to sign in."}};
        for (String[] c : cases) {
            page.typeIdentifier(c[0]);
            String shown = norm(page.inputMessage());
            logStep("typed '" + c[0] + "' -> helper/error: '" + shown + "'");
            if (!shown.equals(norm(c[1]))) {
                gaps.add("'" + c[0] + "' expected '" + c[1] + "' but QA shows '" + shown + "'");
            }
        }
        Verify.assertTrue(gaps.isEmpty(), "Door messages differ from the prototype: " + gaps);
    }

    @Test(priority = 504, description = "PS-04 Continue with Apple hands off to Apple (last reachable screen: appleid.apple.com)")
    public void ps04_appleHandoff() {
        page.openDoor();
        String landed = handoff(() -> page.clickApple(), "apple.com");
        Verify.assertTrue(landed.contains("apple.com"), "Apple sign-in opens on apple.com (landed: " + landed + ")");
    }

    @Test(priority = 505, description = "PS-05 Continue with Google hands off to Google (last reachable screen: accounts.google.com; Google blocks automated sign-in, so we stop there)")
    public void ps05_googleHandoff() {
        page.openDoor();
        String landed = handoff(() -> page.clickGoogle(), "accounts.google.com");
        Verify.assertTrue(landed.contains("accounts.google.com"), "Google sign-in opens on accounts.google.com (landed: " + landed + ")");
    }

    // ------------------------------------------------------------------------------------------------ OTP by email, Welcome, Newsletters, panel

    @Test(priority = 509, description = "SETUP for PS-10..PS-15: a new throwaway email asks for an OTP (no assertions, so a gap on one screen never hides the next screens)")
    public void ps09_requestOtpForNewEmail() {
        requireMailbox();
        readerEmail = freshEmail("ps");
        requestOtp(readerEmail);
        Verify.assertTrue(page.isOtpScreenShown(), "the OTP screen is shown for " + readerEmail);
    }

    @Test(priority = 510, dependsOnMethods = "ps09_requestOtpForNewEmail", alwaysRun = true,
            description = "PS-36 OTP screen (email): the line 'The email also has a link that signs you in with one tap.' (prototype v11, email OTP screen)")
    public void ps36_emailOtpSignInLinkLine() {
        assertScreen("OTP screen (email) sign-in link line", page.modalText(),
                "The email also has a link that signs you in with one tap.");
    }

    @Test(priority = 510, dependsOnMethods = "ps09_requestOtpForNewEmail", alwaysRun = true, description = "PS-10 OTP screen (email): headline, 'Sent to <email>. Not there in a minute? Check spam.', Change, six boxes, resend timer, 10-minute line")
    public void ps10_otpScreenEmail() {
        assertScreen("OTP screen (email)", page.modalText(),
                "Enter the OTP",
                "Sent to " + readerEmail + ". Not there in a minute? Check spam.",
                "Change",
                "Didn't get it?",
                "Resend OTP in 0:",
                "The OTP is valid for 10 minutes.");
        Verify.assertEquals(page.otpBoxCount(), 6, "six OTP boxes");
    }

    @Test(priority = 511, dependsOnMethods = "ps09_requestOtpForNewEmail", alwaysRun = true,
            description = "PS-11 Try another way (email): only 'Use mobile number instead'; its field shows 'Mobile number', +91, 'Send OTP'; empty send says 'Enter your mobile number.'")
    public void ps11_tryAnotherWayEmail() {
        waitForTryAnotherWay();
        page.openTryAnotherWay();
        String options = page.tryAnotherWayOptions().toString();
        String swapText;
        String emptyMsg;
        try { // always restore the OTP screen, so a gap here never breaks the screens that follow
            page.chooseTryAnotherWay("Use mobile number instead");
            swapText = page.modalText();
            page.clickSwapSend();
            emptyMsg = norm(page.swapMessage());
        } finally {
            if (page.isSwapFormShown()) {
                page.clickSwapBack();
            }
        }
        Verify.assertEquals(options, "[Use mobile number instead]", "the list holds only 'Use mobile number instead' for an email");
        assertScreen("Swap to mobile", swapText, "Mobile number", "+91", "Send OTP");
        Verify.assertEquals(emptyMsg, "Enter your mobile number.", "empty mobile in the swap field");
    }

    @Test(priority = 512, dependsOnMethods = "ps09_requestOtpForNewEmail", alwaysRun = true,
            description = "PS-12 Welcome: 'Your account is ready', five cards with their lines, first-name field, Continue, Skip for now, '2 selected...' counter")
    public void ps12_welcome() throws Exception {
        page.enterOtp(readOtp(readerEmail));
        Verify.assertTrue(page.waitForWelcome(), "Welcome follows the correct OTP for a new reader");
        assertScreen("Welcome", page.modalText(),
                "Your account is ready",
                "Tell us what you want to do. We will show you that first.",
                "What do you want to do?",
                "Choose as many as you like.",
                "Track all my investments", "Mutual funds, stocks and NPS in one place, valued every day",
                "Pick better mutual funds", "Ratings, returns and risk for every fund",
                "Find good stocks", "Ratings, fundamentals and valuations",
                "Plan my finances", "Goals, retirement, tax and insurance",
                "Start investing", "Simple guidance for your first steps",
                "First name (optional)", "Continue", "Skip for now");
        page.togglePick("funds");
        page.togglePick("stocks");
        assertScreen("Welcome counter", page.modalText(), "2 selected. Choose as many as you like.");
    }

    @Test(priority = 513, dependsOnMethods = "ps12_welcome", alwaysRun = true,
            description = "PS-13 Newsletters: title, sub-line, five lists with their lines and days, MOST READ tag, offers line, Not now, Subscribe")
    public void ps13_newsletters() {
        page.clickWelcomeContinue();
        Verify.assertTrue(page.waitForNewslettersPage(), "the Newsletters screen follows Welcome");
        assertScreen("Newsletters", page.modalText(),
                "Get our newsletters",
                "Pick any. Unsubscribe from any issue in one tap.",
                "VR Daily", "The day's best on funds, stocks and your money", "Every weekday", "Most read",
                "VR Weekly", "The week's top insights in one read", "Every Friday",
                "Stockline", "Stock ideas and strategies", "Every Wednesday",
                "Fundline", "Mutual fund ideas and personal finance advice", "Every Monday",
                "Editor's Note", "Dhirendra Kumar on investing well", "Every Saturday",
                "Send me occasional offers on Value Research products.",
                "Not now", "Subscribe");
        page.clickNotNow();
    }

    @Test(priority = 514, dependsOnMethods = "ps13_newsletters", alwaysRun = true,
            description = "PS-14 Account panel: heading, 'One account for VRO and Value Research Advisor', Sign-in details, Messages from us, three sign-out/delete actions")
    public void ps14_accountPanel() {
        isolated.get("https://qa.valueresearch.in/myaccount/");
        page.waits().waitUntil(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        assertScreen("Account panel", bodyText(),
                "Your Value Research account",
                "One account for VRO and Value Research Advisor",
                "Sign-in details",
                "Messages from us",
                "Messages about your account, such as OTPs, receipts and security alerts, are always sent.",
                "Sign out", "Sign out of all other devices", "Delete my account");
    }

    @Test(priority = 515, dependsOnMethods = "ps13_newsletters", alwaysRun = true,
            description = "PS-15 Signing out shows the toast \"You're signed out of VRO and Value Research Advisor.\"")
    public void ps15_signOutToast() {
        page.resetRecorder();
        logout();
        page.waits().waitUntil(d -> !d.findElements(By.cssSelector("a[href='#login-signup-modal']")).isEmpty() ? Boolean.TRUE : null, 30, "the Sign Up link after logout");
        assertScreen("Sign-out toast", seenText(), "You're signed out of VRO and Value Research Advisor.");
    }

    // ------------------------------------------------------------------------------------------------ mobile: as far as the OTP screen

    @Test(priority = 519, description = "SETUP for PS-20..PS-23: the tester's mobile number asks for an OTP (one SMS; no text assertions)")
    public void ps19_requestOtpForMobile() {
        requestOtp(testMobile());
        Verify.assertTrue(page.isOtpScreenShown(), "the OTP screen is shown after the mobile number");
    }

    @Test(priority = 520, dependsOnMethods = "ps19_requestOtpForMobile", alwaysRun = true, description = "PS-20 OTP screen after a mobile number: 'Sent by SMS to +91 98••• ••NNN.', Change, six boxes, timer (stops here: the SMS cannot be read)")
    public void ps20_otpScreenMobile() {
        String mobile = testMobile();
        assertScreen("OTP screen (mobile)", page.modalText(),
                "Enter the OTP",
                "Sent by SMS to " + masked(mobile) + ".",
                "Change",
                "Didn't get it?",
                "Resend OTP in 0:",
                "The OTP is valid for 10 minutes.");
        Verify.assertEquals(page.otpBoxCount(), 6, "six OTP boxes");
    }

    @Test(priority = 521, dependsOnMethods = "ps19_requestOtpForMobile", alwaysRun = true,
            description = "PS-21 Try another way (mobile on WhatsApp): 'Get OTP on WhatsApp' and 'Use email instead' (FB-03)")
    public void ps21_tryAnotherWayMobile() {
        waitForTryAnotherWay();
        page.openTryAnotherWay();
        List<String> options = page.tryAnotherWayOptions();
        logStep("options for a mobile: " + options);
        // The number may not be on WhatsApp (then the WhatsApp option is hidden, FB-04): report which case this number is.
        Verify.assertTrue(options.contains("Use email instead"), "'Use email instead' is offered for a mobile number: " + options);
        Verify.assertTrue(options.contains("Get OTP on WhatsApp") || !options.contains("Get OTP by SMS"),
                "'Get OTP on WhatsApp' is offered when the number is on WhatsApp (options: " + options + ")");
    }

    @Test(priority = 522, dependsOnMethods = "ps19_requestOtpForMobile", alwaysRun = true,
            description = "PS-22 'Use email instead' field (FB-08): 'Email address', 'Send OTP'; empty -> 'Enter your email address.'; a number -> 'Enter an email address here.'")
    public void ps22_useEmailInstead() {
        openUseEmailInstead();
        Verify.assertTrue(page.isSwapEmailFieldShown(), "the 'Email address' field is shown");
        assertScreen("Swap to email", page.modalText(), "Email address", "Send OTP");
        page.clickSwapSend();
        List<String> gaps = new ArrayList<>();
        if (!norm(page.swapMessage()).equals("Enter your email address.")) {
            gaps.add("empty: expected 'Enter your email address.' but QA shows '" + norm(page.swapMessage()) + "'");
        }
        page.typeSwapEmail("98765 43210");
        page.clickSwapSend();
        if (!norm(page.swapMessage()).equals("Enter an email address here.")) {
            gaps.add("a number: expected 'Enter an email address here.' but QA shows '" + norm(page.swapMessage()) + "'");
        }
        Verify.assertTrue(gaps.isEmpty(), "Swap-to-email messages differ from the prototype: " + gaps);
    }

    @Test(priority = 523, dependsOnMethods = "ps19_requestOtpForMobile", alwaysRun = true,
            description = "PS-23 Switch to a NEW email (FB-09): the OTP screen shows the new email, the old SMS OTP is cancelled, the OTP arrives by mail and creates the account (Welcome)")
    public void ps23_switchToNewEmail() throws Exception {
        if (!page.isSwapEmailFieldShown()) {
            openUseEmailInstead();
        }
        String newEmail = freshEmail("sw");
        otpRequestedAt = System.currentTimeMillis();
        page.typeSwapEmail(newEmail);
        page.clickSwapSend();
        page.waits().waitUntil(d -> norm(page.modalText()).contains("Sent to " + newEmail) ? Boolean.TRUE : null, 30, "the OTP screen for the new email");
        assertScreen("OTP screen after the switch", page.modalText(), "Enter the OTP", "Sent to " + newEmail + ". Not there in a minute? Check spam.");
        page.enterOtp(readOtp(newEmail));
        Verify.assertTrue(page.waitForWelcome(), "a new email creates the account: Welcome follows");
    }

    @Test(priority = 524, alwaysRun = true,
            description = "PS-24 'Get OTP on WhatsApp' (FB-06/FB-07): the OTP screen says 'Sent on WhatsApp to +91 98••• ••NNN.' and the list now offers 'Get OTP by SMS' (sends one WhatsApp message to the tester's number)")
    public void ps24_whatsappOtp() {
        String mobile = testMobile();
        page.openDoor();
        requestOtp(mobile);
        waitForTryAnotherWay();
        page.openTryAnotherWay();
        if (!page.tryAnotherWayOptions().contains("Get OTP on WhatsApp")) {
            throw new SkipException("This number is not on WhatsApp (FB-04 case): the WhatsApp option is hidden, as the prototype says");
        }
        page.chooseTryAnotherWay("Get OTP on WhatsApp");
        try {
            page.waits().waitUntil(d -> norm(page.modalText()).contains("Sent on WhatsApp") ? Boolean.TRUE : null, 30, "the WhatsApp OTP screen");
        } catch (RuntimeException notShown) {
            Verify.assertTrue(false, "'Get OTP on WhatsApp' did not lead to a 'Sent on WhatsApp to " + masked(mobile) + ".' screen. QA shows: " + shortenStart(norm(page.modalText())) + " | toast: " + page.toastText());
        }
        assertScreen("OTP screen (WhatsApp)", page.modalText(), "Enter the OTP", "Sent on WhatsApp to " + masked(mobile) + ".",
                "Tap \"Copy code\" in the message, then paste it here.");
        page.openTryAnotherWay();
        Verify.assertTrue(page.tryAnotherWayOptions().contains("Get OTP by SMS"), "after WhatsApp the list offers 'Get OTP by SMS': " + page.tryAnotherWayOptions());
    }

    // ------------------------------------------------------------------------------------------------ screens that cannot be reached here

    @Test(enabled = false, description = "PS-30 'OTPs are paused' screen (title, 'until <day and time>', Google/Apple, 'Use a different email or mobile number', three help lines): QA applies a 30-minute lock after 5 wrong OTPs and never reaches the 15-wrong pause (B-21)")
    public void ps30_pausedScreen() { }

    @Test(enabled = false, description = "PS-31 Username path ('This email is linked to more than one account', 'Sign in with username', 'Sign in with your username', Username/Password/Sign in): needs an identifier that sits on several accounts (test data D, not available)")
    public void ps31_usernamePath() { }

    @Test(enabled = false, description = "PS-32 Apple email step ('Add your email (optional)', 'Skip for now', 'Why add it'): needs a real Apple ID using Hide My Email, and Apple blocks automation")
    public void ps32_appleEmailStep() { }

    @Test(enabled = false, description = "PS-33 Merge screen ('This email is already on another account', Link accounts / Keep them separate): needs an older account holding a portfolio plus a second account")
    public void ps33_mergeScreen() { }

    @Test(enabled = false, description = "PS-34 Checkout, Razorpay pop-up and Order confirmation ('Checkout', 'Pay securely now', 'Level 2 is active', 'Read now'): the QA entry point was not agreed; skipped on 2026-12-10")
    public void ps34_checkoutAndConfirmation() { }

    @Test(enabled = false, description = "PS-35 In-app browser banner ('Google and Apple sign-in do not work inside this app's browser...'): needs a real WhatsApp/Instagram in-app browser")
    public void ps35_inAppBanner() { }

    // ##########################################################################################
    // SECTION Triggers
    // ##########################################################################################
    /* The sign-in door opened from the places the prototype calls "triggers" (prototype v11, side panel "Trigger").
     * 
     * Which triggers exist on QA was read from QA's own script (script-v2.js: header, event "hangout", newsletter cards
     * via NEWSLETTER_CONTEXTS, free fund/stock report via data-lsm-download, portfolio + knowledge-center pages). The
     * prototype's other triggers (registration wall, save to watchlist, calculator, comment, Subscribe plan page, hard
     * paywall, month-two pricing, Value Research Advisor, magic link) have no door entry on QA; they are listed as
     * disabled placeholders at the end.
     * 
     * Each test only OPENS the door and validates what it shows (headline, sub-line, eyebrow, Continue label, field type):
     * nothing is submitted, so no OTP is sent. A mismatch lists every wrong part at once. */


    private static final String SUB = "Free account: watchlists, portfolio tracking, fund alerts and our newsletters.";
    private static final String HOME = "https://qa.valueresearch.in/";

    private void load(String url) {
        isolated.get(url);
        page.waits().waitUntil(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        // a signed-in leftover would hide the guest triggers
        if (!isolated.findElements(By.cssSelector("button[aria-label='Account Menu']")).isEmpty()) {
            isolated.get(LOGOUT_URL);
            isolated.get(url);
        }
    }

    /** Compares what the open door shows with the expectation; one failure listing every difference. */
    private void assertDoor(String trigger, String heading, String sub, String eyebrowContains, String continueLabel, String fieldType) {
        List<String> gaps = new ArrayList<>();
        check(gaps, "headline", heading, norm(page.heading()));
        if (sub != null) check(gaps, "sub-line", sub, norm(page.subline()));
        String eyebrow = norm(page.eyebrow());
        if (eyebrowContains != null) {
            for (String part : eyebrowContains.split("\\|")) {
                if (!eyebrow.contains(norm(part))) gaps.add("eyebrow should contain '" + part + "' but shows '" + eyebrow + "'");
            }
        } else if (!eyebrow.isEmpty()) {
            gaps.add("no eyebrow expected but the door shows '" + eyebrow + "'");
        }
        if (continueLabel != null) check(gaps, "Continue label", continueLabel, norm(page.continueLabel()));
        if (fieldType != null) check(gaps, "field type", fieldType, page.identifierFieldType());
        Verify.assertTrue(gaps.isEmpty(), trigger + ": door differs from the expectation: " + gaps);
    }

    private static void check(List<String> gaps, String what, String expected, String actual) {
        if (!norm(expected).equals(actual)) gaps.add(what + " expected '" + expected + "' but QA shows '" + actual + "'");
    }

    // ---------------------------------------------------------------------------------------------- header and portfolio

    @Test(priority = 601, description = "TR-01 Header 'Sign Up' on the home page: default headline, no eyebrow, 'Continue', e-mail-or-mobile field (prototype trigger: Header)")
    public void tr01_header() {
        load(HOME);
        page.openDoorFrom(By.cssSelector("a.login_btn[href='#login-signup-modal']"));
        assertDoor("Header", "Sign in or create your free account", SUB, null, "Continue", "text");
    }

    @Test(priority = 602, description = "TR-02 Header link on the knowledge-center page: 'Sign in to track your portfolio' (prototype trigger: Portfolio tool / calculator)")
    public void tr02_knowledgeCenter() {
        load(HOME + "knowledge-center/");
        page.openDoorFrom(By.cssSelector("a.login_btn[href='#login-signup-modal']"));
        assertDoor("Knowledge center", "Sign in to track your portfolio", SUB, null, "Continue", "text");
    }

    // ---------------------------------------------------------------------------------------------- newsletter cards (home page)

    private void newsletterCard(String cardClass, String heading, String eyebrow) {
        load(HOME);
        By card = By.cssSelector(".newsletter-modal." + cardClass);
        if (isolated.findElements(card).isEmpty()) {
            throw new SkipException("The home page has no '" + cardClass + "' newsletter card for a guest");
        }
        page.openDoorFrom(card);
        // e-mail only: no mobile, so the field is an e-mail field
        assertDoor("Newsletter card " + cardClass, heading, SUB, eyebrow, "Continue", "email");
    }

    @Test(priority = 603, description = "TR-03 Weekly card: 'Stay updated on the latest insights', badge W / Weekly (prototype trigger: Newsletter box)")
    public void tr03_weekly() {
        newsletterCard("weekly_sub_modal", "Stay updated on the latest insights", "W|Weekly|Free newsletter on funds, finance & stocks");
    }

    @Test(priority = 604, description = "TR-04 Editor's Note card: 'Investing wisdom from Dhirendra Kumar'")
    public void tr04_editorsNote() {
        newsletterCard("editor-note_sub_modal", "Investing wisdom from Dhirendra Kumar", "E|Editor's Note|Free weekly letter with timeless advice");
    }

    @Test(priority = 605, description = "TR-05 Fundline card: 'Smarter ways to manage your money'")
    public void tr05_fundline() {
        newsletterCard("fundline_sub_modal", "Smarter ways to manage your money", "F|Fundline|Free newsletter on mutual funds & money");
    }

    @Test(priority = 606, description = "TR-06 Stock Insight card: 'Simple strategies for stock success'")
    public void tr06_stockInsight() {
        newsletterCard("stock-insight_sub_modal", "Simple strategies for stock success", "S|Stock Insight|Free newsletter on stock ideas & wealth");
    }

    @Test(priority = 607, description = "TR-07 The same newsletter card opened a second time on one page still shows ITS headline (not the default door)")
    public void tr07_secondOpenKeepsContext() {
        load(HOME);
        By card = By.cssSelector(".newsletter-modal.fundline_sub_modal");
        if (isolated.findElements(card).isEmpty()) {
            throw new SkipException("No Fundline card on the home page");
        }
        page.openDoorFrom(card);
        page.closeModal();
        page.openDoorFrom(card);
        assertDoor("Fundline card, second open", "Smarter ways to manage your money", SUB, "F|Fundline", "Continue", "email");
    }

    // ---------------------------------------------------------------------------------------------- free fund report

    @Test(priority = 608, description = "TR-08 'Fund Card' button on a fund page: 'Should you own <fund>?', eyebrow 'Free fund report', button 'Read the report' (prototype trigger: Free report download)")
    public void tr08_fundReport() {
        load(HOME + "funds/15741/aditya-birla-sun-life-flexi-cap-fund-direct-plan/");
        By btn = By.xpath("(//*[@data-lsm-download='fund-card' and normalize-space()='Fund Card'])[1]");
        if (isolated.findElements(btn).isEmpty()) {
            throw new SkipException("The fund page has no 'Fund Card' report button for a guest");
        }
        page.openDoorFrom(btn);
        String heading = norm(page.heading());
        List<String> gaps = new ArrayList<>();
        if (!heading.startsWith("Should you own ") || !heading.endsWith("?")) gaps.add("headline should read 'Should you own <fund>?' but shows '" + heading + "'");
        if (!norm(page.eyebrow()).contains("Free fund report")) gaps.add("eyebrow should be 'Free fund report' but shows '" + norm(page.eyebrow()) + "'");
        if (!norm(page.continueLabel()).equals("Read the report")) gaps.add("button should be 'Read the report' but shows '" + norm(page.continueLabel()) + "'");
        if (norm(page.subline()).isEmpty()) gaps.add("sub-line is empty");
        Verify.assertTrue(gaps.isEmpty(), "Fund report trigger differs: " + gaps);
    }

    // ---------------------------------------------------------------------------------------------- event

    @Test(priority = 609, description = "TR-09 Investors' Hangout 'Add to Calendar / Reserve' on the home page: 'Sign in to reserve your seat', eyebrow with the event name, e-mail only (prototype trigger: Event registration)")
    public void tr09_hangout() {
        load(HOME);
        By trigger = By.cssSelector("a[data-lsm-context='hangout']");
        List<org.openqa.selenium.WebElement> found = isolated.findElements(trigger);
        if (found.isEmpty() || !found.get(0).isDisplayed()) {
            throw new SkipException("No visible Hangout reserve button on the home page today (the event may be over)");
        }
        page.openDoorFrom(trigger);
        assertDoor("Hangout", "Sign in to reserve your seat", SUB, "Investors' Hangout", "Continue", "email");
    }

    // ---------------------------------------------------------------------------------------------- prototype triggers QA does not have

    @Test(enabled = false, description = "TR-20 Registration wall ('Create a free account to keep reading', story unlocked, 3 premium stories a month): QA has no registration wall door")
    public void tr20_registrationWall() { }

    @Test(enabled = false, description = "TR-21 Save to watchlist ('Sign in to save this fund to your watchlist'): the fund page's watchlist star opens no door with that headline on QA (needs a signed-in-only action probe)")
    public void tr21_saveToWatchlist() { }

    @Test(enabled = false, description = "TR-22 Comment ('Sign in to join the conversation'): QA has no comment box on the pages checked")
    public void tr22_comment() { }

    @Test(enabled = false, description = "TR-23 Subscribe (plan page) and hard paywall ('Sign in for your member price'): sign-in comes after payment on QA; the checkout entry point was not agreed")
    public void tr23_subscribeAndPaywall() { }

    @Test(enabled = false, description = "TR-24 Month-two portfolio pricing: no QA entry point found")
    public void tr24_monthTwoPricing() { }

    @Test(enabled = false, description = "TR-25 Value Research Advisor sign-in: the Advisor site sends a guest to its own landing page, not this door")
    public void tr25_advisorSignIn() { }

    @Test(enabled = false, description = "TR-26 Magic link from a newsletter: needs a real newsletter e-mail")
    public void tr26_magicLink() { }

    // ##########################################################################################
    // SECTION Combinations
    // ##########################################################################################
    /* Prototype v11 shows some screens only after a specific COMBINATION in its side panel (e.g. "Last time you used
     * Google" ticked, "In-app browser" ticked, Mobile / iPad / Desktop view). This class recreates the same combination on
     * QA and checks that the same screen appears:
     * 
     *  - prototype switch "Last time you used Google"  -> QA keeps it in the cookie llm (email | phone | google | apple)
     *  - prototype switch "In-app browser"             -> the in-app browsers announce themselves in the user agent
     *  - prototype device buttons Mobile / iPad / Desktop -> browser window size
     * 
     * Combinations that need an identity or an external account (Apple Hide-My-Email, Google One Tap, several accounts on
     * one e-mail, an account 2 wrong OTPs from its limit, a number that is not on WhatsApp, the typo hint) are disabled
     * placeholders with the reason. Nothing here submits an identifier, so no OTP or SMS is sent. */


    private static final String DESKTOP_UA_MARKER = "Mozilla/5.0";

    private void freshHome() {
        isolated.get(HOME);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        if (!isolated.findElements(By.cssSelector("button[aria-label='Account Menu']")).isEmpty()) {
            isolated.get(LOGOUT_URL);
            isolated.get(HOME);
        }
    }

    private void openHeaderDoor() {
        page.openDoorFrom(By.cssSelector("a.login_btn[href='#login-signup-modal']"));
    }

    private String visibleText(By by) {
        List<WebElement> els = isolated.findElements(by);
        return els.isEmpty() || !els.get(0).isDisplayed() ? "" : norm(els.get(0).getText());
    }

    /** Puts the browser back to its normal state after a combination (cookie, user agent, window size). */
    @AfterMethod(alwaysRun = true)
    public void restoreBrowser() {
        if (!combinationTouchedBrowser) {
            return;
        }
        combinationTouchedBrowser = false;
        try {
            isolated.manage().deleteCookieNamed("llm");
            ((HasCdp) isolated).executeCdpCommand("Network.setUserAgentOverride", Map.of("userAgent", defaultUserAgent));
            isolated.manage().window().maximize();
        } catch (RuntimeException ignored) {
            // best effort
        }
    }

    private String defaultUserAgent = DESKTOP_UA_MARKER;
    /** Set by the CB-* tests that change cookie, user agent or window size, so the restore runs only after them. */
    private boolean combinationTouchedBrowser;

    @Test(priority = 700, description = "SETUP remember the browser's normal user agent")
    public void setupUserAgent() {
        isolated.get(HOME);
        defaultUserAgent = String.valueOf(((JavascriptExecutor) isolated).executeScript("return navigator.userAgent"));
    }

    // ---------------------------------------------------------------------------------------------- "Last time you used ..."

    private void lastUsed(String cookieValue, String expectedText, boolean underGoogle) {
        combinationTouchedBrowser = true;
        freshHome();
        isolated.manage().addCookie(new Cookie("llm", cookieValue, "qa.valueresearch.in", "/", null));
        isolated.navigate().refresh();
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        openHeaderDoor();
        String social = visibleText(By.id("lsm-last-used-social"));
        String field = visibleText(By.id("lsm-last-used-field"));
        List<String> gaps = new ArrayList<>();
        String shown = underGoogle ? social : field;
        String other = underGoogle ? field : social;
        if (!shown.equals(expectedText)) gaps.add("hint " + (underGoogle ? "above the Google button" : "next to the field") + " should read '" + expectedText + "' but shows '" + shown + "'");
        if (!other.isEmpty()) gaps.add("the other hint spot should be empty but shows '" + other + "'");
        Verify.assertTrue(gaps.isEmpty(), "Cookie llm=" + cookieValue + ": " + gaps);
    }

    @Test(priority = 701, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-01 Prototype switch 'Last time you used Google' (QA: cookie llm=google): 'Last time you used Google' above 'Continue with Google'")
    public void cb01_lastUsedGoogle() {
        lastUsed("google", "Last time you used Google", true);
    }

    @Test(priority = 702, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-02 Apple variant (QA: llm=apple): 'Last time you used Apple'")
    public void cb02_lastUsedApple() {
        lastUsed("apple", "Last time you used Apple", true);
    }

    @Test(priority = 703, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-03 E-mail variant (QA: llm=email): 'Last time you used email' next to the e-mail field (not in the prototype: QA-only behaviour)")
    public void cb03_lastUsedEmail() {
        lastUsed("email", "Last time you used email", false);
    }

    @Test(priority = 704, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-04 No llm cookie: no 'Last time you used' hint anywhere (prototype switch off)")
    public void cb04_noLastUsed() {
        freshHome();
        openHeaderDoor();
        Verify.assertEquals(visibleText(By.id("lsm-last-used-social")) + visibleText(By.id("lsm-last-used-field")), "", "no hint without the cookie");
    }

    // ---------------------------------------------------------------------------------------------- in-app browser

    private void inApp(String name, String userAgent) {
        combinationTouchedBrowser = true;
        ((HasCdp) isolated).executeCdpCommand("Network.setUserAgentOverride", Map.of("userAgent", userAgent));
        freshHome();
        openHeaderDoor();
        String text = norm(page.modalText());
        List<String> gaps = new ArrayList<>();
        if (!text.contains("Google and Apple sign-in do not work inside this app's browser. Use your email or mobile number, or open this page in Chrome or Safari.")) {
            gaps.add("banner 'Google and Apple sign-in do not work inside this app's browser. Use your email or mobile number, or open this page in Chrome or Safari.' is missing");
        }
        // in the prototype the e-mail-or-mobile field comes first and Google/Apple last in this combination
        Verify.assertTrue(gaps.isEmpty(), name + " in-app browser: " + gaps + " | QA door shows: " + text);
    }

    @Test(priority = 705, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-05 Prototype switch 'In-app browser' (Instagram user agent): banner 'Google and Apple sign-in do not work inside this app's browser...' with the field first")
    public void cb05_inAppInstagram() {
        inApp("Instagram", "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36 Instagram 300.0.0.29.110 Android");
    }

    @Test(priority = 706, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-06 In-app browser, Facebook app user agent (FBAN/FBAV): same banner")
    public void cb06_inAppFacebook() {
        inApp("Facebook", "Mozilla/5.0 (iPhone; CPU iPhone OS 16_5 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko) Mobile/15E148 [FBAN/FBIOS;FBAV/430.0.0.0.0;FBBV/1;FBDV/iPhone14,2;FBMD/iPhone;FBSN/iOS;FBSV/16.5;FBSS/3;FBID/phone;FBLC/en_US]");
    }

    // ---------------------------------------------------------------------------------------------- device view buttons

    private void deviceView(String name, int width, int height, int minTap) {
        combinationTouchedBrowser = true;
        isolated.manage().window().setSize(new org.openqa.selenium.Dimension(width, height));
        freshHome();
        openHeaderDoor();
        JavascriptExecutor js = (JavascriptExecutor) isolated;
        @SuppressWarnings("unchecked")
        Map<String, Object> m = (Map<String, Object>) js.executeScript(
                "var f=document.getElementById('lsm-mail-check').getBoundingClientRect(), c=document.getElementById('lsm-stories-signup').getBoundingClientRect(),"
                        + "g=document.getElementById('lsm-login-heading').getBoundingClientRect();"
                        + "return {docW:document.documentElement.scrollWidth, winW:window.innerWidth, fieldRight:f.right, fieldLeft:f.left, contH:c.height,"
                        + " contRight:c.right, headLeft:g.left, headRight:g.right};");
        double docW = ((Number) m.get("docW")).doubleValue();
        double winW = ((Number) m.get("winW")).doubleValue();
        List<String> gaps = new ArrayList<>();
        if (docW > winW + 1) gaps.add("the page scrolls sideways (" + docW + " px wide in a " + winW + " px window)");
        if (((Number) m.get("fieldRight")).doubleValue() > winW + 1 || ((Number) m.get("fieldLeft")).doubleValue() < -1) gaps.add("the e-mail field does not fit the window");
        if (((Number) m.get("contH")).doubleValue() < minTap) gaps.add("Continue is " + m.get("contH") + " px high (prototype: at least " + minTap + " px to tap)");
        if (((Number) m.get("headRight")).doubleValue() > winW + 1) gaps.add("the headline runs outside the window");
        Verify.assertTrue(gaps.isEmpty(), name + " view (" + width + "x" + height + "): " + gaps);
    }

    @Test(priority = 707, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-07 Prototype 'Mobile' button (375 x 812): the door fits, no sideways scroll, Continue at least 44 px high")
    public void cb07_mobileView() {
        deviceView("Mobile", 375, 812, 44);
    }

    @Test(priority = 708, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-08 Prototype 'iPad' button (768 x 1024): the door fits, no sideways scroll, Continue at least 44 px high")
    public void cb08_ipadView() {
        deviceView("iPad", 768, 1024, 44);
    }

    @Test(priority = 709, dependsOnMethods = "setupUserAgent", alwaysRun = true,
            description = "CB-09 Prototype 'Desktop' button (1366 x 768): the door fits, no sideways scroll")
    public void cb09_desktopView() {
        deviceView("Desktop", 1366, 768, 36);
    }

    // ---------------------------------------------------------------------------------------------- combinations that cannot be reproduced here

    @Test(enabled = false, description = "CB-20 Typo hint (name@gmial.com -> 'Did you mean name@gmail.com? Tap to fix, or press Continue to keep what you typed.'): QA's script has no typo list, and pressing Continue would send an OTP to a real gmial.com mailbox")
    public void cb20_typoHint() { }

    @Test(enabled = false, description = "CB-21 Apple + 'Share My Email' off (Hide My Email): the optional e-mail step; needs a real Apple ID, and Apple blocks automation")
    public void cb21_appleHideMyEmail() { }

    @Test(enabled = false, description = "CB-22 Google One Tap on the page: needs a browser signed in to a Google account")
    public void cb22_oneTap() { }

    @Test(enabled = false, description = "CB-23 e-mail or mobile on several accounts (firm@example.com): username screen; needs an identifier with several legacy accounts (test data D)")
    public void cb23_severalAccounts() { }

    @Test(enabled = false, description = "CB-24 'Account is 2 wrong OTPs from its daily limit': needs the 15-wrong rule; QA locks for 30 minutes after 5 wrong OTPs instead (B-21)")
    public void cb24_nearDailyLimit() { }

    @Test(enabled = false, description = "CB-25 'Number is not on WhatsApp' (hides the WhatsApp option): needs a mobile number we own that is not on WhatsApp")
    public void cb25_notOnWhatsApp() { }

    @Test(enabled = false, description = "CB-26 'Buyer already has an account' / 'Fail the next request once' on checkout: checkout entry point not agreed (skipped 2026-12-10)")
    public void cb26_checkoutSwitches() { }

    @Test(enabled = false, description = "CB-27 Dark theme: QA has no dark theme to compare with the prototype's Light/Dark buttons")
    public void cb27_darkTheme() { }

    // ##########################################################################################
    // SECTION NotAutomated
    // ##########################################################################################
    /* GENERATED from the sheet "VRO sign-in pre-deployment test cases": every case that cannot be run by this framework.
     * Each placeholder is disabled on purpose (CLAUDE.md "Writing tests for a PRD") and carries the reason. Cases that CAN run
     * are in LoginDoorSheetTest, LoginLimitsSheetTest, LoginAccountSheetTest and LoginPlatformSheetTest.
     * See docs/LOGIN-SIGNUP-SHEET-COVERAGE.md. */


    @Test(enabled = false, description = "DR-02 Subscribe and the hard paywall open checkout, not the door - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void dr_02() { }

    @Test(enabled = false, description = "DR-09 Email domain typo is caught - NOT AUTOMATED: a miss would send mail to a stranger at gmial.com / gamil.com / yaho.com...; needs mail domains we own")
    public void dr_09() { }

    @Test(enabled = false, description = "DR-12 In-app browser layout - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void dr_12() { }

    @Test(enabled = false, description = "DR-16 \"Last time you used Google\" hint - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void dr_16() { }

    @Test(enabled = false, description = "DR-17 Google One Tap on the page - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void dr_17() { }

    @Test(enabled = false, description = "DR-20 Magic link from a newsletter - NOT AUTOMATED: needs a real newsletter e-mail (magic link / unsubscribe / SPF-DKIM headers)")
    public void dr_20() { }

    @Test(enabled = false, description = "CD-05 SMS OTP autofill - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void cd_05() { }

    @Test(enabled = false, description = "CD-11 OTP SMS content and sender - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void cd_11() { }

    @Test(enabled = false, description = "CD-13 Sign-in link opened in another browser - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void cd_13() { }

    @Test(enabled = false, description = "FB-03 Mobile number on WhatsApp: list - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_03() { }

    @Test(enabled = false, description = "FB-04 Mobile number not on WhatsApp: list - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_04() { }

    @Test(enabled = false, description = "FB-06 OTP on WhatsApp - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_06() { }

    @Test(enabled = false, description = "FB-07 WhatsApp message format - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_07() { }

    @Test(enabled = false, description = "FB-08 \"Use email instead\" field - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_08() { }

    @Test(enabled = false, description = "FB-09 Switch to a new email creates the account on it - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_09() { }

    @Test(enabled = false, description = "FB-10 Switch to an email that has an account - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_10() { }

    @Test(enabled = false, description = "FB-12 Switch to an identifier on several accounts - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void fb_12() { }

    @Test(enabled = false, description = "FB-13 Switch to a paused identifier - NOT AUTOMATED: needs a paused identifier plus a server clock moved 24 hours (test data I)")
    public void fb_13() { }

    @Test(enabled = false, description = "FB-14 No OTP to a detail the reader did not type - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void fb_14() { }

    @Test(enabled = false, description = "FB-17 No switch after payment or on the Apple email step - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void fb_17() { }

    @Test(enabled = false, description = "SE-07 Google and Apple still work in a pause - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void se_07() { }

    @Test(enabled = false, description = "SE-09 Pause ends after 24 hours - NOT AUTOMATED: needs a paused identifier plus a server clock moved 24 hours (test data I)")
    public void se_09() { }

    @Test(enabled = false, description = "SE-10 Pause after payment - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void se_10() { }

    @Test(enabled = false, description = "SE-11 Send limits per IP address and device - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void se_11() { }

    @Test(enabled = false, description = "SE-12 Invisible CAPTCHA and SMS cost cap - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void se_12() { }

    @Test(enabled = false, description = "AC-01 New reader: account, pending action, Welcome - NOT AUTOMATED: needs the watchlist/story/calculator/comment/report/event triggers on their own pages")
    public void ac_01() { }

    @Test(enabled = false, description = "AC-02 Pending action completes for every trigger - NOT AUTOMATED: needs the watchlist/story/calculator/comment/report/event triggers on their own pages")
    public void ac_02() { }

    @Test(enabled = false, description = "AC-04 Newsletter box: new reader with email - NOT AUTOMATED: needs the VR Daily box flow (a mobile or email reader from the newsletter box); not verified live")
    public void ac_04() { }

    @Test(enabled = false, description = "AC-05 Newsletter box: new reader with mobile number - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void ac_05() { }

    @Test(enabled = false, description = "WL-03 Name prefilled from Google or Apple - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void wl_03() { }

    @Test(enabled = false, description = "NL-04 Email field appears for a mobile reader - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_04() { }

    @Test(enabled = false, description = "NL-06 Email OTP screen - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_06() { }

    @Test(enabled = false, description = "NL-07 Change keeps the choices - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_07() { }

    @Test(enabled = false, description = "NL-08 New email: added and subscribed - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_08() { }

    @Test(enabled = false, description = "NL-09 Existing email, new empty mobile account: linked without asking - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_09() { }

    @Test(enabled = false, description = "NL-10 Existing email, older mobile account: asked first - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_10() { }

    @Test(enabled = false, description = "NL-11 Closing the email OTP screen - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_11() { }

    @Test(enabled = false, description = "NL-13 Wrong OTPs on the email OTP screen - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_13() { }

    @Test(enabled = false, description = "NL-14 Separate consent records - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void nl_14() { }

    @Test(enabled = false, description = "NL-15 Newsletter emails: unsubscribe and senders - NOT AUTOMATED: needs a real newsletter e-mail (magic link / unsubscribe / SPF-DKIM headers)")
    public void nl_15() { }

    @Test(enabled = false, description = "SO-01 Google: new reader - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_01() { }

    @Test(enabled = false, description = "SO-02 Google: email matches an account - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_02() { }

    @Test(enabled = false, description = "SO-03 Google: already linked - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_03() { }

    @Test(enabled = false, description = "SO-04 Apple sharing email: same three cases - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_04() { }

    @Test(enabled = false, description = "SO-05 Token checks on the server - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void so_05() { }

    @Test(enabled = false, description = "SO-06 Pop-up blocked - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_06() { }

    @Test(enabled = false, description = "SO-07 Provider fails - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_07() { }

    @Test(enabled = false, description = "SO-08 Apple keeps the name from the first sign-in - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_08() { }

    @Test(enabled = false, description = "SO-09 Old Facebook records cannot sign in - NOT AUTOMATED: not automatable from the web UI of QA")
    public void so_09() { }

    @Test(enabled = false, description = "SO-10 iPhone apps offer Sign in with Apple - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void so_10() { }

    @Test(enabled = false, description = "AH-01 Hide My Email: optional email screen - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_01() { }

    @Test(enabled = false, description = "AH-02 Field refuses relay addresses and numbers - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_02() { }

    @Test(enabled = false, description = "AH-03 Email given: OTP then account - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_03() { }

    @Test(enabled = false, description = "AH-04 Email of an existing account - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_04() { }

    @Test(enabled = false, description = "AH-05 Skip for now - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_05() { }

    @Test(enabled = false, description = "AH-06 Closing the email or OTP step = skip - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_06() { }

    @Test(enabled = false, description = "AH-07 Apple-only account in the panel - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_07() { }

    @Test(enabled = false, description = "AH-08 Relay address not stored as an identifier - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void ah_08() { }

    @Test(enabled = false, description = "MU-01 Identifier on several accounts - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_01() { }

    @Test(enabled = false, description = "MU-02 Username and password sign-in - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_02() { }

    @Test(enabled = false, description = "MU-03 Username not tied to this identifier - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_03() { }

    @Test(enabled = false, description = "MU-04 Username lockout - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_04() { }

    @Test(enabled = false, description = "MG-01 Merge moves everything to the older account - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void mg_01() { }

    @Test(enabled = false, description = "MG-02 Merge notice and summary - NOT AUTOMATED: needs an older account and a mobile-only account holding data (test data B/C) - not available")
    public void mg_02() { }

    @Test(enabled = false, description = "MG-03 Refused merge attaches nothing - NOT AUTOMATED: needs an older account and a mobile-only account holding data (test data B/C) - not available")
    public void mg_03() { }

    @Test(enabled = false, description = "MG-04 Merge screen cannot be dismissed by accident - NOT AUTOMATED: needs an older account and a mobile-only account holding data (test data B/C) - not available")
    public void mg_04() { }

    @Test(enabled = false, description = "CK-01 Checkout page content - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_01() { }

    @Test(enabled = false, description = "CK-02 Typo check before payment - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_02() { }

    @Test(enabled = false, description = "CK-03 Email with an account at checkout - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_03() { }

    @Test(enabled = false, description = "CK-04 Sign in from checkout and come back - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_04() { }

    @Test(enabled = false, description = "CK-05 Failed payment - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_05() { }

    @Test(enabled = false, description = "CK-06 Plan granted by the server callback - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_06() { }

    @Test(enabled = false, description = "CK-07 Duplicate callbacks - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_07() { }

    @Test(enabled = false, description = "CK-08 Order confirmation page - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_08() { }

    @Test(enabled = false, description = "CK-09 Read now as a guest - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_09() { }

    @Test(enabled = false, description = "CK-10 New buyer: confirm the email - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_10() { }

    @Test(enabled = false, description = "CK-11 Buyer whose email has an account - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_11() { }

    @Test(enabled = false, description = "CK-12 Payment never signs anyone in - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_12() { }

    @Test(enabled = false, description = "CK-13 Wrong email? Change it - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_13() { }

    @Test(enabled = false, description = "CK-14 Receipt and its link - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_14() { }

    @Test(enabled = false, description = "CK-15 Go to my subscription - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_15() { }

    @Test(enabled = false, description = "CK-16 Pay with a mobile number - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_16() { }

    @Test(enabled = false, description = "CK-17 Unconfirmed identifier gets no marketing - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_17() { }

    @Test(enabled = false, description = "CK-18 App card - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_18() { }

    @Test(enabled = false, description = "CK-19 Fund Advisor and Stock Advisor route - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_19() { }

    @Test(enabled = false, description = "CK-20 Order keeps the identifier and campaign tags - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void ck_20() { }

    @Test(enabled = false, description = "AP-02 Add an email or mobile number - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_02() { }

    @Test(enabled = false, description = "AP-03 Cannot remove the last identifier - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_03() { }

    @Test(enabled = false, description = "AP-04 Change of email - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_04() { }

    @Test(enabled = false, description = "AP-05 Connect and disconnect Google and Apple - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void ap_05() { }

    @Test(enabled = false, description = "AP-06 Unsubscribe from all - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_06() { }

    @Test(enabled = false, description = "AP-07 Sign out - NOT AUTOMATED: not automatable from the web UI of QA")
    public void ap_07() { }

    @Test(enabled = false, description = "AP-08 Sign out of all other devices - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_08() { }

    @Test(enabled = false, description = "AP-09 Delete my account - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_09() { }

    @Test(enabled = false, description = "SA-01 One sign-in for VRO and VRA - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void sa_01() { }

    @Test(enabled = false, description = "SA-02 Advisory onboarding only when advice is first taken - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void sa_02() { }

    @Test(enabled = false, description = "APP-01 App screens follow the same rules - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void app_01() { }

    @Test(enabled = false, description = "APP-02 App links and biometric unlock - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void app_02() { }

    @Test(enabled = false, description = "APP-03 WhatsApp autofill in the Android app - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void app_03() { }

    @Test(enabled = false, description = "AN-01 Campaign tags read and cleaned - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_01() { }

    @Test(enabled = false, description = "AN-02 Tags kept for the visit and on every event - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_02() { }

    @Test(enabled = false, description = "AN-03 Tags stored on account, order and OTP request - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void an_03() { }

    @Test(enabled = false, description = "AN-05 Every event has source, surface and product - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_05() { }

    @Test(enabled = false, description = "AN-07 Tag manager waits for consent - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_07() { }

    @Test(enabled = false, description = "AN-08 Full event list - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_08() { }

    @Test(enabled = false, description = "AX-04 Screen readers - NOT AUTOMATED: needs VoiceOver and TalkBack on real devices")
    public void ax_04() { }

    @Test(enabled = false, description = "SP-01 OTPs and tokens stored as hashes - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_01() { }

    @Test(enabled = false, description = "SP-03 New-device notice - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_03() { }

    @Test(enabled = false, description = "SP-05 No review-harness code in production - NOT AUTOMATED: needs the production bundle and postMessage protocol of the review harness")
    public void sp_05() { }

    @Test(enabled = false, description = "SP-06 Unused mobile number rules - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_06() { }

    @Test(enabled = false, description = "SP-07 Sensitive actions - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_07() { }

    @Test(enabled = false, description = "SP-08 Audit log - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_08() { }

    @Test(enabled = false, description = "SP-09 Penetration test - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_09() { }

    @Test(enabled = false, description = "SR-02 Paywall structured data - NOT AUTOMATED: needs Google's Rich Results Test")
    public void sr_02() { }

    @Test(enabled = false, description = "PF-03 OTP delivery time - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void pf_03() { }

    @Test(enabled = false, description = "PF-04 Monitoring and availability - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void pf_04() { }

    @Test(enabled = false, description = "PC-01 DLT and WhatsApp registrations - NOT AUTOMATED: process sign-offs (DLT/WhatsApp registrations, legal approval) - not testable by UI automation")
    public void pc_01() { }

    @Test(enabled = false, description = "PC-02 Legal sign-offs - NOT AUTOMATED: process sign-offs (DLT/WhatsApp registrations, legal approval) - not testable by UI automation")
    public void pc_02() { }

    @Test(enabled = false, description = "XB-01 Sign-in matrix - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void xb_01() { }

    @Test(enabled = false, description = "XB-02 Pay-first matrix - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void xb_02() { }

}
