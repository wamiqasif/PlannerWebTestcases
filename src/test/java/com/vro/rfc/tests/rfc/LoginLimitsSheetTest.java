package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.Verify;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.pages.LoginSignupPage;
import com.vro.rfc.utils.ImapOtpReader;
import org.openqa.selenium.WebDriver;
import org.testng.annotations.Test;

/**
 * Sheet area 04 OTP limits. Every case runs on its OWN disposable identities (plus-addresses), never on the throwaway
 * account the other classes sign in with: wrong OTPs lock an identifier for 24 hours.
 * Light cases (SE-01..03) need about 5 OTP sends; the pause cases (SE-04..06, SE-08) need 15-20 and are heavy
 * (-Dheavy.tests=true).
 */
public class LoginLimitsSheetTest extends LoginSheetBase {

    private static final String EXHAUSTED = "Too many wrong attempts, so this OTP no longer works. Send a new OTP.";

    /** An account that exists (created in setup). */
    private String account;
    private long wrongEntriesStartedAt;
    private String exhaustedScreenForAccount;
    private String pauseScreenForAccount;

    @Test(priority = 0, description = "SETUP Create the disposable account used by SE-01 and SE-04")
    public void setupAccount() throws Exception {
        requireMailbox();
        account = freshEmail("se");
        signUpToWelcome(account);
        page.skipWelcome();
        page.waitForNewslettersPage();
        page.closeModal();
        logout();
    }

    @Test(priority = 1, dependsOnMethods = "setupAccount",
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

    @Test(priority = 2, dependsOnMethods = "se01_fiveWrongStopTheOtp",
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

    @Test(priority = 3, dependsOnMethods = "se01_fiveWrongStopTheOtp",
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

    @Test(priority = 10, dependsOnMethods = "se01_fiveWrongStopTheOtp",
            description = "SE-04 15 wrong entries in 24 hours pause OTPs: screen, Google/Apple, different identifier link")
    public void se04_fifteenWrongPause() {
        requireHeavy("about 10 more wrong entries across three OTPs");
        requestOtp(account);
        for (int cycle = 0; cycle < 2; cycle++) {
            for (int i = 0; i < 5; i++) {
                submitWrongOtp();
            }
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

    @Test(priority = 11, dependsOnMethods = "se04_fifteenWrongPause",
            description = "SE-05 Pause screen identical for known and unknown identifiers")
    public void se05_pauseIdentical() {
        requireHeavy("15 wrong entries for a second identifier");
        String unknown = freshEmail("px");
        requestOtp(unknown);
        for (int cycle = 0; cycle < 3; cycle++) {
            for (int i = 0; i < 5; i++) {
                submitWrongOtp();
            }
            if (cycle < 2) {
                resendWhenAvailable();
                page.waitForOtpMessage();
            }
        }
        page.waits().waitUntil(d -> page.heading().equals("OTPs are paused") ? Boolean.TRUE : null, 20, "the pause screen");
        Verify.assertEquals(page.modalText().replace(unknown, "<ID>").replaceAll("until .*", "until <TIME>"), pauseScreenForAccount,
                "the pause screen for an unknown identifier equals the one for a real account");
    }

    @Test(priority = 12, dependsOnMethods = "se04_fifteenWrongPause",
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

    @Test(priority = 13, description = "SE-08 A correct OTP clears the wrong-entry count (10 wrong, correct, 10 wrong: no pause)")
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
}
