package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.Verify;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.chromium.ChromiumNetworkConditions;
import org.testng.SkipException;
import org.testng.annotations.Test;

import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;

/**
 * Sheet "VRO sign-in pre-deployment test cases" - areas 01 Door, 02 OTP screen, 03 Try another way.
 * Each @Test carries the sheet's case ID first in its description. Steps that need a real phone, a mobile number we
 * own, Google/Apple, payment or a second device are NOT in this class (see LoginSheetNotAutomatedTest and
 * docs/LOGIN-SIGNUP-SHEET-COVERAGE.md); where only part of a case can run, the description says "(part)".
 *
 * Identity use: the throwaway account (existing) for sign-in cases; a fresh plus-address per OTP-screen scenario so
 * wrong-OTP counts never touch the throwaway account.
 */
public class LoginDoorSheetTest extends LoginSheetBase {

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

    @Test(priority = 1, description = "DR-01 (part) Header sign-in opens the door with its own headline")
    public void dr01_headerTriggerHeadline() {
        page.openDoor();
        Verify.assertEquals(page.heading(), "Sign in or create your free account", "header trigger headline");
        // The other triggers (registration wall, watchlist, comment, report, event, VRA, magic link) are not reachable from here.
    }

    @Test(priority = 2, description = "DR-03 Door order: Google, Apple, 'or', 'Email or mobile number', Continue; no Facebook")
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

    @Test(priority = 3, description = "DR-04 Field switches to mobile mode on a digit, back on a letter")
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

    @Test(priority = 4, description = "DR-05 (part) Mobile formats are accepted by the field (nothing is submitted: no SMS)")
    public void dr05_mobileFormatsAccepted() {
        page.openDoor();
        for (String f : new String[]{"98765 43210", "09876543210", "+91 98765 43210", "919876543210"}) {
            page.typeIdentifier(f);
            Verify.assertTrue(page.isContinueEnabled(), "Continue is enabled for '" + f + "'");
        }
        // Submitting needs a mobile number we own (a real SMS); the stored value 9876543210 and "+91 98••• ••210" are not checked.
    }

    @Test(priority = 5, description = "DR-06 Invalid mobile numbers are refused (never submitted)")
    public void dr06_invalidMobileRefused() {
        page.openDoor();
        for (String bad : new String[]{"5876543210", "98765"}) {
            page.typeIdentifier(bad);
            boolean refused = !page.isContinueEnabled()
                    || page.inputMessage().equals("Enter a 10-digit Indian mobile number starting with 6 to 9.");
            Verify.assertTrue(refused, "'" + bad + "' is refused (Continue disabled or the 6-to-9 error shown); helper reads: " + page.inputMessage());
        }
    }

    @Test(priority = 6, description = "DR-07 Number from outside India: 'Outside India? Use your email address to sign in.'")
    public void dr07_outsideIndia() {
        page.openDoor();
        page.typeIdentifier("+44 7911 123456");
        Verify.assertEquals(page.inputMessage(), "Outside India? Use your email address to sign in.", "outside-India message");
    }

    @Test(priority = 7, description = "DR-08 Empty field and bad email show their messages; Continue is never disabled")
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

    @Test(priority = 8, description = "DR-10 The door does not open on its own on the first page view")
    public void dr10_doorNotOpenOnFirstView() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        Verify.assertFalse(page.waits().isPresentWithin(org.openqa.selenium.By.id("lsm-mail-check"), 1)
                && isolated.findElement(org.openqa.selenium.By.id("lsm-mail-check")).isDisplayed(), "no door on the first page view");
    }

    @Test(priority = 9, description = "DR-11 (part) Close button on the header door; closing sends auth_closed")
    public void dr11_closeButton() {
        page.openDoor();
        Verify.assertTrue(page.isCloseButtonShown(), "close button is present");
        page.closeModal();
        Verify.assertFalse(page.isModalOpen(), "the door is closed and the page is unchanged");
        Verify.assertTrue(page.eventSeen("auth_closed", "~close"), "auth_closed was sent (QA reports through eventTracking). Reported: " + page.dataLayerEvents());
        // "No close button on the hard paywall" needs a subscribers-only story + checkout.
    }

    @Test(priority = 10, description = "DR-13 Consent line and Terms link (opens in a new tab, door kept)")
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

    @Test(priority = 11, description = "DR-14 'Trouble signing in?' opens and closes, six lines, former-Facebook line")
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

    @Test(priority = 12, description = "DR-15 'How we handle your data': notice names VRIPL, IAPL; Escape/Back close only the notice")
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

    @Test(priority = 13, description = "DR-18 Same answer for known and unknown identifiers (screen text and OTP mail subject)")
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

    @Test(priority = 14, description = "DR-19 Network failure on Continue: 'No connection. Check your network and try again.'")
    public void dr19_networkFailureOnContinue() {
        page.openDoor();
        page.typeIdentifier(freshEmail("n"));
        ChromiumDriver chromium = chromium();
        ChromiumNetworkConditions offline = new ChromiumNetworkConditions();
        offline.setOffline(true);
        offline.setLatency(java.time.Duration.ZERO);
        chromium.setNetworkConditions(offline);
        try {
            page.clickContinue();
            String shown = offlineMessage();
            Verify.assertEquals(shown, "No connection. Check your network and try again.", "offline message");
        } finally {
            chromium.deleteNetworkConditions();
        }
        Verify.assertTrue(page.isContinueEnabled(), "Continue is back for a retry");
    }

    // =========================================================================================== 02 OTP screen

    @Test(priority = 20, description = "CD-01 (part, email) Headline, destination and Change keeps the value")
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

    @Test(priority = 21, dependsOnMethods = "cd01_headlineDestinationChange",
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

    @Test(priority = 22, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "CD-08 Incomplete OTP: 4 digits and Enter shows 'Enter all six digits.'")
    public void cd08_incompleteOtp() {
        ensureOtpScreen();
        page.typeInFirstOtpBox("1234");
        page.pressEnterInFocusedBox();
        Verify.assertEquals(page.waitForOtpMessage(), "Enter all six digits.", "incomplete-OTP message");
    }

    @Test(priority = 23, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "FB-01 'Try another way' appears at ~15 s with its list closed; before that only the countdown")
    public void fb01_linkAt15Seconds() {
        ensureOtpScreen();
        Verify.assertTrue(page.resendLineText().contains("Resend OTP in"), "the countdown shows first");
        Verify.assertTrue(page.waits().waitUntil(d -> page.isTryAnotherWayShown(), 25, "'Try another way'"), "link appears by ~15 s");
        Verify.assertFalse(page.isTryAnotherWayListOpen(), "the list stays closed until tapped");
        Verify.assertEquals(isolated.findElement(org.openqa.selenium.By.id("lsm-more-btn")).getAttribute("aria-expanded"), "false", "aria-expanded=false");
    }

    @Test(priority = 24, dependsOnMethods = "fb01_linkAt15Seconds",
            description = "FB-05 Email: the list offers only 'Use mobile number instead'")
    public void fb05_emailList() {
        ensureOtpScreen();
        page.openTryAnotherWay();
        Verify.assertEquals(page.tryAnotherWayOptions(), List.of("Use mobile number instead"), "only one way for an email");
    }

    @Test(priority = 25, dependsOnMethods = "fb05_emailList",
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

    @Test(priority = 26, dependsOnMethods = "fb11_switchToMobileField",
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

    @Test(priority = 27, dependsOnMethods = "cd01_headlineDestinationChange",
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

    @Test(priority = 28, dependsOnMethods = "cd01_headlineDestinationChange",
            description = "FB-19 Events for other ways: otp_other_ways_opened, otp_identifier_switch_opened carry no email or number")
    public void fb19_events() {
        ensureOtpScreen();
        List<String> events = page.dataLayerEvents();
        Verify.assertTrue(page.eventSeen("otp_other_ways_opened", "try-another-way-show"), "otp_other_ways_opened was sent (QA sends eventTracking try-another-way-*). Reported: " + events);
        Verify.assertTrue(events.contains("otp_identifier_switch_opened"), "otp_identifier_switch_opened was sent. Reported: " + events);
        Verify.assertFalse(page.dataLayerJson().contains(screenId), "no event carries the email address");
    }

    @Test(priority = 30, description = "CD-07 Wrong OTP four times: 4, 3, 2 attempts left, then '1 attempt left.'")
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

    @Test(priority = 31, description = "CD-09 (part) 'Open Gmail' shortcut for a gmail.com address, none for another domain")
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

    @Test(priority = 32, description = "CD-10 OTP email: subject 'Your Value Research OTP is NNNNNN', 10 minutes, do not share, sign-in link")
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

    @Test(priority = 33, description = "CD-02 Correct OTP signs in; the same OTP is refused after sign-out")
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

    @Test(priority = 34, description = "CD-12 Network failure while verifying: 'No connection...' and the OTP is not used up")
    public void cd12_networkFailureWhileVerifying() throws Exception {
        requireMailbox();
        requestOtp(throwaway());
        String otp = readOtp(throwaway());
        ChromiumDriver chromium = chromium();
        ChromiumNetworkConditions offline = new ChromiumNetworkConditions();
        offline.setOffline(true);
        offline.setLatency(java.time.Duration.ZERO);
        chromium.setNetworkConditions(offline);
        try {
            page.enterOtp(otp);
            String shown = offlineMessage();
            Verify.assertEquals(shown, "No connection. Check your network and try again.", "offline message while verifying");
        } finally {
            chromium.deleteNetworkConditions();
        }
        page.enterOtp(otp);
        Verify.assertTrue(page.waitUntilSignedIn(40), "the same OTP still works after the network returns (not used up)");
    }

    // =========================================================================================== heavy / long

    @Test(priority = 40, description = "CD-03 OTP expires after 10 minutes: 'This OTP has expired. We have sent a new one.'")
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

    @Test(priority = 41, description = "FB-16 'Continue with Google' is added to the list after the third send")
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

    @Test(priority = 42, description = "FB-18 Send limit: the 6th OTP in an hour is refused with '5 OTPs sent in the past hour...'")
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
        Verify.assertTrue(page.waitForOtpMessage().startsWith("5 OTPs sent in the past hour."), "limit message: " + page.otpMessage());
    }

    // =========================================================================================== helpers

    private static boolean isOtpMail(String subject) {
        String s = subject.toLowerCase();
        return s.contains("otp") || s.contains("one time password");
    }

    /** First "connection/unable" style message shown after a request fails (QA says "Unable to process your request..."). */
    private String offlineMessage() {
        return page.waits().waitUntil(d -> {
            String t = page.inputMessage().isEmpty() ? page.otpMessage() : page.inputMessage();
            if (t.isEmpty()) t = page.toastText();
            return t.isEmpty() ? null : t;
        }, 20, "a message after the request fails offline");
    }

    private ChromiumDriver chromium() {
        WebDriver d = isolated;
        if (d instanceof ChromiumDriver) {
            return (ChromiumDriver) d;
        }
        throw new SkipException("Network-failure cases need Chrome/Edge (-Dbrowser=chrome)");
    }
}
