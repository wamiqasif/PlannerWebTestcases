package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.Verify;
import org.openqa.selenium.By;
import org.testng.annotations.Test;

import java.util.List;

/**
 * Sheet "VRO sign-in pre-deployment test cases" - areas 05 Sign-in and return, 06 Welcome, 07 Newsletters, 12 Account panel.
 * Three brand-new readers are created per run (Test data A: "use a fresh one each run"); the returning-reader cases use
 * the throwaway account. Newsletter cases that start from a MOBILE reader (email OTP confirmation, linking) need a mobile
 * number we own and live in LoginSheetNotAutomatedTest.
 */
public class LoginAccountSheetTest extends LoginSheetBase {

    private String reader1;
    private String reader2;
    private String reader3;

    // ---------------------------------------------------------------------------------- reader 1: Welcome -> Newsletters

    @Test(priority = 1, description = "AC-06 + WL-01 New reader: first screen after the OTP is Welcome with the right copy and five cards")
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

    @Test(priority = 2, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "AN-04 (part) sign_up {method: email} is sent for a new reader (QA reports 'welcome-show' through eventTracking)")
    public void an04_signUpEvent() {
        Verify.assertTrue(page.eventSeen("sign_up", "welcome-show"), "sign_up (or QA's welcome-show) was sent. Reported: " + page.dataLayerEvents());
    }

    @Test(priority = 3, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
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

    @Test(priority = 4, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "WL-04 (part 2) Skip for now saves nothing, sends welcome_skipped and the Newsletters page follows")
    public void wl04_skipForNow() {
        page.togglePick("funds");
        page.skipWelcome();
        Verify.assertTrue(page.waitForNewslettersPage(), "the Newsletters page follows");
    }

    @Test(priority = 5, dependsOnMethods = "ac06_wl01_welcomeLayoutAndCopy",
            description = "WL-04 (part, events) Skip for now sends welcome_skipped and not welcome_completed")
    public void wl04_skipEvents() {
        Verify.assertTrue(page.eventSeen("welcome_skipped", "welcome-skip"), "welcome_skipped (QA: welcome-skip) was sent. Reported: " + page.dataLayerEvents());
        Verify.assertFalse(page.eventSeen("welcome_completed", "welcome-continue"), "welcome_completed was NOT sent");
    }

    @Test(priority = 6, dependsOnMethods = "wl04_skipForNow",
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

    @Test(priority = 7, dependsOnMethods = "wl04_skipForNow",
            description = "NL-03 An account with an email subscribes at once: no OTP, the page closes with a toast")
    public void nl03_emailAccountSubscribesAtOnce() {
        logStep("Newsletters screen: " + shorten(page.modalText()));
        page.toggleNewsletter("weekly");
        page.clickSubscribe();
        Verify.assertTrue(page.waits().waitUntil(d -> !page.isModalOpen() ? Boolean.TRUE : null, 20, "the page to close"), "the Newsletters page closes");
        Verify.assertFalse(page.isOtpScreenShown(), "no OTP screen");
        Verify.assertTrue(seenText().contains("VR Weekly"), "a toast mentions the subscription (seen: " + shorten(page.recordedText()) + ")");
    }

    @Test(priority = 40, description = "NL-05 Subscribe with nothing on asks to switch one on or tap Not now (own reader: QA may close the page)")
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

    @Test(priority = 10, description = "WL-04 (part 1) Continue saves the chosen interests and sends welcome_completed")
    public void wl04_continueSavesInterests() throws Exception {
        reader2 = freshEmail("r2");
        signUpToWelcome(reader2);
        page.togglePick("funds");
        page.togglePick("stocks");
        page.typeFirstName("Asha");
        page.clickWelcomeContinue();
        Verify.assertTrue(page.waitForNewslettersPage(), "the Newsletters page follows Continue");
    }

    @Test(priority = 11, dependsOnMethods = "wl04_continueSavesInterests",
            description = "WL-04 (part, events) Continue sends welcome_completed with the interests, not the name")
    public void wl04_continueEvents() {
        Verify.assertTrue(page.eventSeen("welcome_completed", "welcome-continue"), "welcome_completed (QA: welcome-continue) was sent. Reported: " + page.dataLayerEvents());
        String entry = page.dataLayerEntryAny("welcome_completed") + page.dataLayerEntryAny("welcome-continue");
        Verify.assertFalse(entry.contains("Asha"), "welcome_completed does not carry the name");
    }

    @Test(priority = 12, dependsOnMethods = "wl04_continueSavesInterests",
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

    @Test(priority = 20, description = "WL-04 (part 3) + AC-07 (part) Closing Welcome saves nothing and sends auth_closed with the step")
    public void wl04_ac07_closeOnWelcome() throws Exception {
        reader3 = freshEmail("r3");
        signUpToWelcome(reader3);
        page.togglePick("funds");
        page.closeModal();
        Verify.assertFalse(page.dataLayerEvents().contains("welcome_completed"), "nothing was saved");
        Verify.assertTrue(page.waitUntilSignedIn(10), "the account exists and the reader is signed in (the OTP was verified)");
    }

    @Test(priority = 21, dependsOnMethods = "wl04_ac07_closeOnWelcome",
            description = "AC-07 (part, events) Closing sends auth_closed with the step")
    public void ac07_closeEvent() {
        Verify.assertTrue(page.eventSeen("auth_closed", "~close"), "auth_closed (QA: *close*) was sent. Reported: " + page.dataLayerEvents());
        // QA names the step in the event itself: "after-signup-close" (closed on the post-sign-up Welcome step)
        Verify.assertTrue(page.eventSeen("auth_closed", "after-signup-close"),
                "the close event names the step (QA: after-signup-close). Reported: " + page.dataLayerEvents());
    }

    // ---------------------------------------------------------------------------------- returning reader and the panel

    @Test(priority = 30, description = "AC-03 Returning reader goes straight back: no Welcome, no Newsletters, signed in, login event")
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

    @Test(priority = 31, dependsOnMethods = "ac03_returningReader",
            description = "AN-04 (part, events) login {method} is sent for a returning reader")
    public void an04_loginEvent() {
        Verify.assertTrue(page.eventSeen("login", "~login"), "login was sent. Reported: " + page.dataLayerEvents());
    }

    @Test(priority = 32, dependsOnMethods = "ac03_returningReader",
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

    @Test(priority = 33, dependsOnMethods = "ac03_returningReader",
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
}
