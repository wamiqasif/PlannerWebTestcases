package com.vro.rfc.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.function.IntPredicate;

/**
 * Investors' Hangout — landing page at /videos/investors-hangout/
 * PRD: #36815 — Investors' Hangout Page Optimization (v1.0 · 01-Sep-2026)
 *
 * ── LOCATOR AUDIT ───────────────────────────────────────────────────────────
 * Audited 2026-11-26 against the LIVE dev5 DOM via Playwright
 * (document.evaluate on every XPath, element tag/text/state checked):
 *   https://dev5.valueresearch.in/videos/investors-hangout/
 *   https://dev5.valueresearch.in/videos/investors-hangout/reserve-spot/
 *
 * Status legend (each constant below carries "exp" = expected matches,
 * "act" = matches observed on the live DOM):
 *   VERIFIED           act == exp AND the matched element's tag / text / state
 *                      was inspected and is the intended element. A non-zero
 *                      match alone never earns this status.
 *   NEEDS_VERIFICATION element exists, but a state or flow was NOT exercised
 *                      (OTP step, Confirm click, content that varies by date).
 *   NOT_PRESENT        absent from the current dev5 DOM (act = 0). Locator is
 *                      kept only because the PRD names the feature; its tests
 *                      must stay disabled until the feature ships.
 *
 * Conventions: no class-based selectors, no "//*[contains(normalize-space())]"
 * (that form also matches &lt;html&gt;/&lt;body&gt; and every ancestor).
 * Anchors used: ids, aria-label / aria-labelledby / aria-controls, @datetime,
 * @type, @role, @href, and leaf-text ("not(*)") matches scoped to a region.
 * ────────────────────────────────────────────────────────────────────────────
 */
public class InvestorHangoutPage extends BasePage {

    // =========================================================================
    // Main page /videos/investors-hangout/ — A.1 Hero
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 — h1 "Investors' Hangout". */
    private static final By H1_TITLE = By.xpath("//h1[normalize-space()=\"Investors' Hangout\"]");

    /** [VERIFIED] exp=1 act=1 — p directly after the h1 ("Weekly live sessions…"). */
    private static final By HERO_SUBTITLE =
            By.xpath("//h1[normalize-space()=\"Investors' Hangout\"]/following-sibling::p[1]");

    /**
     * [VERIFIED] exp=1 act=1 — leaf span "450+ episodes".
     * Old locator matched 10 nodes starting at &lt;html&gt;.
     */
    private static final By HERO_META_EPISODES =
            By.xpath("//main//span[not(*) and contains(normalize-space(),'episodes')]");

    /**
     * [VERIFIED] exp=1 act=1 — leaf "Sponsored by" label (DOM text; CSS renders it uppercase).
     * There is no text badge "Aditya Birla Capital"; the sponsor is the label + logo.
     */
    private static final By SPONSOR_LABEL =
            By.xpath("//main//*[not(*) and normalize-space()='Sponsored by']");

    /** [VERIFIED] exp=1 act=1 — sponsor logo img, alt="Aditya Birla Capital". */
    private static final By SPONSOR_LOGO = By.xpath("//main//img[@alt='Aditya Birla Capital']");

    /** [VERIFIED] exp=1 act=1 — the only article on the page = latest-episode feature card. */
    private static final By LATEST_CARD = By.xpath("//main//article");

    /** [VERIFIED] exp=1 act=1 — h3 inside the latest-episode article. */
    private static final By LATEST_TITLE = By.xpath("//main//article//h3");

    /** [VERIFIED] exp=1 act=1 — &lt;time datetime="2026-11-20"&gt; in the latest-episode article. */
    private static final By LATEST_DATE = By.xpath("//main//article//time[@datetime]");

    /** [VERIFIED] exp=1 act=1 — play link, aria-label "Play video: …", href /videos/watch/{id}/{slug}/. */
    private static final By LATEST_LINK =
            By.xpath("//main//article//a[starts-with(@aria-label,'Play video')]");

    // =========================================================================
    // Main page — A.2 Upcoming-episode / register widget (<aside>)
    // =========================================================================

    /**
     * [NEEDS_VERIFICATION] exp=1 act=1 (today) — badge span "Live this Friday".
     * Wording is schedule-driven; only today's value was observed.
     */
    private static final By LIVE_BADGE = By.xpath("//aside//span[normalize-space()='Live this Friday']");

    /** [VERIFIED] exp=1 act=1 — upcoming episode title (h2 in aside). Replaces data-testid guess (absent). */
    private static final By UPCOMING_TITLE = By.xpath("//aside//h2");

    /** [VERIFIED] exp=1 act=1 — host name &lt;b&gt;Dhirendra Kumar&lt;/b&gt; in aside. Old locator matched 19 nodes. */
    private static final By HOST_NAME = By.xpath("//aside//b[normalize-space()='Dhirendra Kumar']");

    /**
     * [VERIFIED] exp=1 act=1 — "Sign up with Google" button.
     * Element is aria-hidden + pointer-events:none under a Google-owned iframe:
     * presence check only, never click it.
     */
    private static final By GOOGLE_BUTTON = By.xpath("//aside//button[normalize-space()='Sign up with Google']");

    /** [VERIFIED] exp=1 act=1 — "Or register with your email" button (reveals the inline form). */
    private static final By OR_REGISTER_BUTTON =
            By.xpath("//aside//button[normalize-space()='Or register with your email']");

    /** [VERIFIED] exp=1 act=1 (after OR_REGISTER_BUTTON click) — input#ih-email, type=email. */
    private static final By INLINE_EMAIL = By.xpath("//aside//input[@id='ih-email' and @type='email']");

    /**
     * [NEEDS_VERIFICATION] exp=1 act=1 — "Confirm" submit button of the inline form.
     * Click outcome (OTP / email / navigation) NOT exercised: it would send real mail.
     */
    private static final By INLINE_CONFIRM = By.xpath("//aside//form//button[@type='submit']");

    /** [VERIFIED] exp=1 act=1 — "Join 45,000+ investors who tune in every week". Old locator matched 10 nodes. */
    private static final By SOCIAL_PROOF = By.xpath(
            "//aside//span[starts-with(normalize-space(),'Join ') and contains(normalize-space(),'investors')]");

    // =========================================================================
    // /reserve-spot/ route — signup modal (hidden until "Add to Calendar" is clicked)
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 (hidden until modal open; visible after) — email input#mail-check. */
    private static final By RS_EMAIL = By.xpath("//input[@id='mail-check' and @type='email']");

    /**
     * [VERIFIED] exp=1 act=1 — button#stories-signup "Get OTP"; disabled until the email is valid.
     * Click outcome NOT exercised (sends OTP).
     */
    private static final By RS_GET_OTP = By.xpath("//button[@id='stories-signup']");

    /** [NEEDS_VERIFICATION] exp=1 act=1 — input#signup-otp; hidden, appears only after OTP request (not exercised). */
    private static final By RS_OTP = By.xpath("//input[@id='signup-otp']");

    /** [NEEDS_VERIFICATION] exp=1 act=1 — button#submit-otp; hidden + disabled until OTP step (not exercised). */
    private static final By RS_SUBMIT = By.xpath("//button[@id='submit-otp']");

    /**
     * [VERIFIED] exp=1 act=1 — "Add to Calendar" link (&lt;a href="#signup-modal__vr" data-toggle="modal"&gt;).
     * Is a modal trigger, not a calendar download. Old locator also allowed a button (absent).
     */
    private static final By RS_ADD_TO_CALENDAR =
            By.xpath("//a[@href='#signup-modal__vr' and normalize-space()='Add to Calendar']");

    // -------------------------------------------------------------------------
    // MAIN PAGE OTP step — radix dialog "Verify your email" (opens after inline "Confirm").
    // Audited 2026-11-27 live on dev5. This UI has NO ids (#signup-otp etc. exist only on
    // /reserve-spot/); anchors are role / data-slot / aria-label / button text.
    // -------------------------------------------------------------------------

    /** [VERIFIED] exp=1 act=1 — h2 "Verify your email" (data-slot=dialog-title). */
    private static final By OTP_DIALOG_TITLE = By.xpath(
            "//*[@role='dialog']//h2[@data-slot='dialog-title' and normalize-space()='Verify your email']");

    /** [VERIFIED] exp=1 act=1 — input[data-slot=input-otp] aria-label="Verification code", type=text, inputmode=numeric, maxlength=6. */
    private static final By OTP_DIALOG_INPUT = By.xpath(
            "//*[@role='dialog']//input[@data-slot='input-otp' and @aria-label='Verification code']");

    /** [VERIFIED] exp=1 act=1 — submit button "Verify & reserve my spot" (enabled even when empty; text becomes "Verifying…" while the request runs). */
    private static final By OTP_DIALOG_VERIFY = By.xpath("//*[@role='dialog']//form//button[@type='submit']");

    /**
     * [VERIFIED] exp=1 act=1 — p[role=alert] inside the dialog; empty at rest.
     * Texts observed: "Enter all 6 digits." (empty submit) and
     * "Invalid OTP. Please check your OTP." (wrong OTP; older builds showed
     * "Invalid credentials or OTP. You are left with 3 more attempt.").
     */
    private static final By OTP_DIALOG_ALERT = By.xpath("//*[@role='dialog']//p[@role='alert']");

    /** [VERIFIED] exp=1 act=1 — "Resend code (Ns)" button; disabled during the countdown, label becomes "Resend code" when enabled. */
    private static final By OTP_DIALOG_RESEND =
            By.xpath("//*[@role='dialog']//button[starts-with(normalize-space(),'Resend code')]");

    /** [VERIFIED] exp=1 act=1 — dialog close button, aria-label="Close". */
    private static final By OTP_DIALOG_CLOSE = By.xpath("//*[@role='dialog']//button[@aria-label='Close']");

    /**
     * main page: [NOT_PRESENT] exp=1 act=0.
     * /reserve-spot/: [VERIFIED] exp=1 act=1 — "All past Investors' Hangout" → /videos/investors-hangout/.
     */
    private static final By ALL_PAST_LINK = By.xpath("//a[starts-with(normalize-space(),\"All past Investors'\")]");

    // =========================================================================
    // Main page — A.3 Video library (section[aria-labelledby='ih-videos-heading'])
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 — h2#ih-videos-heading. */
    private static final By LIB_HEADING = By.xpath("//h2[@id='ih-videos-heading']");

    /** [VERIFIED] exp>=1 act=9 (first page of results) — one li per library card. */
    private static final By LIB_CARDS = By.xpath("//section[@aria-labelledby='ih-videos-heading']//ul/li");

    /** [VERIFIED] exp=1 per card (act=9 total, 1 per card) — "Watch Now" link, aria-label "Watch now: …". */
    private static final By LIB_WATCH_NOW =
            By.xpath("//section[@aria-labelledby='ih-videos-heading']//a[normalize-space()='Watch Now']");

    /** [VERIFIED] exp>=1 act=27 — any /videos/watch/ link inside a library card (3 per card: thumbnail, title, Watch Now). */
    private static final By LIB_EPISODE_LINK = By.xpath(
            "//section[@aria-labelledby='ih-videos-heading']//li//a[contains(@href,'/videos/watch/')]");

    /** [VERIFIED] exp=1 act=1 — "Load more" button. */
    private static final By LOAD_MORE = By.xpath("//button[normalize-space()='Load more']");

    // Relative to a LIB_CARDS li — each [VERIFIED] exp=1 act=1 on the first card.
    /** thumbnail img (alt=""). */
    private static final By CARD_THUMBNAIL_REL = By.xpath(".//img");
    /** h3 episode title. */
    private static final By CARD_TITLE_REL = By.xpath(".//h3");
    /** time[@datetime]. */
    private static final By CARD_DATE_REL = By.xpath(".//time[@datetime]");
    /** first non-decorative span after the time element = duration ("10 mins"). */
    private static final By CARD_DURATION_REL =
            By.xpath(".//time/following-sibling::span[not(@aria-hidden)][1]");
    /** second non-decorative span after the time element = views ("20,976"). */
    private static final By CARD_VIEWS_REL =
            By.xpath(".//time/following-sibling::span[not(@aria-hidden)][2]");
    /** "Watch Now" link. */
    private static final By CARD_WATCHNOW_REL = By.xpath(".//a[normalize-space()='Watch Now']");

    // =========================================================================
    // Main page — A.4 Search
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 — input[type=search][aria-label="Search episodes"]. */
    private static final By SEARCH_INPUT =
            By.xpath("//input[@type='search' and @aria-label='Search episodes']");

    /**
     * [VERIFIED] exp=0 at rest / exp=1 after a no-match query — act=0 / 1.
     * Text: "No episodes match your search. Try a different keyword."
     * Old locator ("No results"/"no episodes") never matched the real text.
     * Search is debounced: the message (and the card count drop) lands ~1.8s after typing.
     */
    private static final By SEARCH_EMPTY_STATE = By.xpath(
            "//section[@aria-labelledby='ih-videos-heading']/p[starts-with(normalize-space(),'No episodes match')]");

    // [NOT_PRESENT] search clear button: the search section holds no button at rest or
    // with text typed (act=0). No locator is defined; clearSearch() clears the input.

    // =========================================================================
    // Main page — A.7 Testimonials (plain divs; no blockquote/cite/semantic hooks)
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 — h2 "What our viewers say". */
    private static final By TESTIMONIALS_HEADING =
            By.xpath("//h2[normalize-space()='What our viewers say']");

    /** [VERIFIED] exp=3 act=3 — div (p quote + span author) after the heading. Structural: no semantic markup exists. */
    private static final By TESTIMONIAL_ITEMS =
            By.xpath("//h2[normalize-space()='What our viewers say']/following-sibling::div[p]");

    /** [VERIFIED] exp=1 per item (act=1 on each of 3) — author span, relative to a TESTIMONIAL_ITEMS div. */
    private static final By TESTIMONIAL_ATTRIBUTION_REL = By.xpath("./span");

    // =========================================================================
    // Main page — A.8 FAQ accordion
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 — h2#ih-faq-heading. */
    private static final By FAQ_HEADING = By.xpath("//h2[@id='ih-faq-heading']");

    /** [VERIFIED] exp=3 act=3 — accordion buttons (aria-controls + aria-expanded). */
    private static final By FAQ_TRIGGERS = By.xpath(
        "//h2[@id='ih-faq-heading']/following-sibling::*//button[@aria-controls and @aria-expanded]");

    /**
     * [VERIFIED] exp=0 collapsed / exp=1 after expanding one item — act=0 / 1.
     * Answer panel (p[role=region]) found through the open trigger's aria-controls.
     * Old locator (following-sibling::div) never matched: the panel is a p.
     */
    private static final By FAQ_EXPANDED_ANSWER = By.xpath(
        "//*[@role='region' and @id=//button[@aria-expanded='true']/@aria-controls]");

    // =========================================================================
    // SEO (head elements; invisible, read via findElements)
    // =========================================================================

    /** [VERIFIED] exp=1 act=1 — meta[name=description], non-empty. */
    private static final By META_DESCRIPTION = By.xpath("//meta[@name='description']");

    /** [VERIFIED] exp=1 act=1 — link[rel=canonical]; href = https://www.valueresearchonline.com/videos/investors-hangout/. */
    private static final By CANONICAL_LINK = By.xpath("//link[@rel='canonical']");

    // =========================================================================
    // Constructor
    // =========================================================================

    public InvestorHangoutPage(WebDriver driver) {
        super(driver);
    }

    // =========================================================================
    // Page load
    // =========================================================================

    public void waitUntilLoaded() {
        step("Waiting for the Investors' Hangout page to load");
        wait.waitForVisible(H1_TITLE);
        logger.info("Investors' Hangout page loaded");
    }

    /** Non-throwing session-recovery check. */
    public boolean isLoaded() {
        step("Checking the Investors' Hangout page is loaded");
        return wait.isPresentWithin(H1_TITLE, 5);
    }

    // =========================================================================
    // A.1 · Hero
    // =========================================================================

    public String getPageHeadingText() { return read("page heading text", wait.waitForVisible(H1_TITLE).getText()); }

    public boolean isSubtitleVisible() { return check("subtitle visible", wait.isPresentWithin(HERO_SUBTITLE, 5)); }

    public String getCredibilityMetaLineText() { return read("credibility meta line text", wait.waitForVisible(HERO_META_EPISODES).getText()); }

    /** Sponsor block: the "Sponsored by" label (logo is checked by isAdityaBirlaLogoVisible). */
    public boolean isSponsorBadgeVisible() { return check("sponsor badge visible", wait.isPresentWithin(SPONSOR_LABEL, 5)); }

    public boolean isAdityaBirlaLogoVisible() { return check("aditya birla logo visible", wait.isPresentWithin(SPONSOR_LOGO, 5)); }

    public boolean isLatestEpisodeCardVisible() { return check("latest episode card visible", wait.isPresentWithin(LATEST_CARD, 5)); }

    public String getLatestEpisodeTitleText() { return read("latest episode title text", wait.waitForVisible(LATEST_TITLE).getText()); }

    public boolean isLatestEpisodePublishDateVisible() { return check("latest episode publish date visible", wait.isPresentWithin(LATEST_DATE, 5)); }

    public String getLatestEpisodeCardHref() { return read("latest episode card href", wait.waitForVisible(LATEST_LINK).getAttribute("href")); }

    // =========================================================================
    // A.2 · Register widget
    // =========================================================================

    public boolean isLiveThisFridayBadgeVisible() { return check("live this friday badge visible", wait.isPresentWithin(LIVE_BADGE, 5)); }

    public boolean isUpcomingEpisodeTitleVisible() { return check("upcoming episode title visible", wait.isPresentWithin(UPCOMING_TITLE, 5)); }

    public boolean isHostNameVisible() { return check("host name visible", wait.isPresentWithin(HOST_NAME, 5)); }

    /** Presence only — the Google button is non-interactive (aria-hidden, pointer-events:none). */
    public boolean isGoogleOneTapButtonPresent() { return check("google one tap button present", wait.isPresentWithin(GOOGLE_BUTTON, 5)); }

    public String getSocialProofText() { return read("social proof text", wait.waitForVisible(SOCIAL_PROOF).getText()); }

    /** True on /reserve-spot/ (modal-based form); false on the main page (inline form). */
    private boolean onReserveSpotRoute() {
        String url = driver.getCurrentUrl();
        return url != null && url.contains("/reserve-spot/");
    }

    private By emailLocator() { return onReserveSpotRoute() ? RS_EMAIL : INLINE_EMAIL; }

    /**
     * Opens the email form if it is not already visible: clicks "Add to Calendar"
     * on /reserve-spot/ (opens the modal) or "Or register with your email" on the
     * main page (reveals the inline form). Enters and submits nothing.
     */
    private void revealEmailForm() {
        if (wait.isPresentWithin(emailLocator(), 1)) return;
        clickRobustly(wait.waitForClickable(onReserveSpotRoute() ? RS_ADD_TO_CALENDAR : OR_REGISTER_BUTTON));
    }

    /** Reveals the email form (see revealEmailForm) and reports whether the email input is visible. */
    public boolean isEmailInputPresent() {
        step("Opening the email form and checking the email input is visible");
        revealEmailForm();
        return wait.isPresentWithin(emailLocator(), 5);
    }

    /**
     * Types the email and clicks "Get OTP" (/reserve-spot/) or "Confirm" (main page).
     * WARNING: this triggers real OTP/email delivery — only call with a mailbox you control.
     */
    public void enterEmailAndClickGetOtp(String email) {
        step("Entering email " + email + " and requesting the OTP (Get OTP / Confirm)");
        revealEmailForm();
        WebElement field = wait.waitForVisible(emailLocator());
        field.clear();
        field.sendKeys(email);
        clickRobustly(wait.waitForClickable(onReserveSpotRoute() ? RS_GET_OTP : INLINE_CONFIRM));
    }

    /** The OTP input of whichever flow is active (dialog on the main page, #signup-otp on /reserve-spot/). */
    private By otpInputLocator() { return onReserveSpotRoute() ? RS_OTP : OTP_DIALOG_INPUT; }

    private By otpSubmitLocator() { return onReserveSpotRoute() ? RS_SUBMIT : OTP_DIALOG_VERIFY; }

    /** Visible only after an OTP has been requested. */
    public boolean isOtpInputPresent() { return check("otp input present", wait.isPresentWithin(otpInputLocator(), 5)); }

    /** Main page only: the "Verify your email" dialog heading is visible. */
    public boolean isOtpDialogPresent() { return check("otp dialog present", wait.isPresentWithin(OTP_DIALOG_TITLE, 10)); }

    /** Types the OTP and clicks the submit button of the active flow. */
    public void enterOtpAndSubmit(String otp) {
        step("Entering the OTP (masked) and clicking submit");
        enterOtp(otp);
        clickRobustly(wait.waitForClickable(otpSubmitLocator()));
    }

    /** Types the OTP without submitting. */
    public void enterOtp(String otp) {
        step("Typing the OTP (masked) into the OTP input");
        WebElement field = wait.waitForVisible(otpInputLocator());
        field.clear();
        field.sendKeys(otp);
    }

    /** Clicks submit without typing anything (main page: button is enabled when empty). */
    public void clickVerifyWithEmptyOtp() {
        step("Clicking submit/verify with the OTP input left empty");
        clickRobustly(wait.waitForClickable(otpSubmitLocator()));
    }

    /**
     * Text of the OTP error/validation message, waiting up to 10s for it to be non-empty.
     * Main page: p[role=alert]. /reserve-spot/: #custom-msg (visibility not verified there).
     */
    public String getOtpErrorText() {
        step("Waiting for the OTP error / validation message");
        By alert = onReserveSpotRoute() ? By.id("custom-msg") : OTP_DIALOG_ALERT;
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> {
                List<WebElement> els = d.findElements(alert);
                if (els.isEmpty()) return null;
                String t = els.get(0).getText().trim();
                return t.isEmpty() ? null : t;
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return "";
        }
    }

    /** Main page: true once the resend button's countdown is over (label "Resend code", enabled). */
    public boolean waitForResendEnabled() {
        step("Waiting for the Resend code countdown to finish");
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(40)).until(d -> {
                List<WebElement> b = d.findElements(OTP_DIALOG_RESEND);
                return !b.isEmpty() && b.get(0).isEnabled();
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public void clickResendOtp() { step("Clicking Resend code"); clickRobustly(wait.waitForClickable(OTP_DIALOG_RESEND)); }

    /** Main page: true while the resend button shows its countdown (disabled). */
    public boolean isResendCoolingDown() {
        List<WebElement> b = driver.findElements(OTP_DIALOG_RESEND);
        return !b.isEmpty() && !b.get(0).isEnabled();
    }

    /**
     * After a correct OTP is submitted the OTP step goes away. [NEEDS_VERIFICATION — on dev5 the
     * valid-OTP login request hung (>50s "Verifying…") during the 2026-11-27 audit, so the real
     * post-verification UI was NOT observed; an invalid OTP leaves the input visible, so this
     * still fails for a rejected code.] False if the OTP input is still visible after the wait.
     */
    public boolean isOtpStepClosed() {
        step("Waiting for the OTP step to close after submit");
        try { return wait.waitForInvisible(otpInputLocator()); }
        catch (org.openqa.selenium.TimeoutException e) { return false; }
    }

    public boolean isSubmitButtonPresent() { return check("submit button present", wait.isPresentWithin(otpSubmitLocator(), 5)); }

    /** /reserve-spot/ only — absent from the main page. */
    public boolean isAddToCalendarPresent() { return check("add to calendar present", wait.isPresentWithin(RS_ADD_TO_CALENDAR, 5)); }

    // =========================================================================
    // A.3 · Video library
    // =========================================================================

    public boolean isVideoLibraryHeadingVisible() { return check("video library heading visible", wait.isPresentWithin(LIB_HEADING, 5)); }

    public boolean isAnyEpisodeLinkPresent() { return check("any episode link present", wait.isPresentWithin(LIB_EPISODE_LINK, 5)); }

    public int getVideoCardCount() { return read("video card count", driver.findElements(LIB_CARDS).size()); }

    /** True when a "Load more" button exists AND is enabled (clickable). Observed: at the end it is removed from the DOM. */
    public boolean isLoadMoreEnabled() {
        for (int attempt = 0; attempt < 3; attempt++) {
            try {
                List<WebElement> b = driver.findElements(LOAD_MORE);
                return !b.isEmpty() && b.get(0).isEnabled();
            } catch (org.openqa.selenium.StaleElementReferenceException e) {
                // the button is re-rendered after each load; look it up again
            }
        }
        return false;
    }

    /** Waits until the Load more request is done (button idle or gone) and the card count is stable across two polls. */
    private int waitForLoadSettled() {
        final int[] last = {-1};
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(15)).until(d -> {
                boolean idle;
                try {
                    List<WebElement> b = driver.findElements(LOAD_MORE);
                    idle = b.isEmpty() || !"true".equals(b.get(0).getAttribute("aria-busy"));
                } catch (org.openqa.selenium.StaleElementReferenceException e) {
                    return null; // re-rendering; poll again
                }
                int n = getVideoCardCount();
                boolean stable = n == last[0];
                last[0] = n;
                return idle && stable ? n : null;
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return getVideoCardCount();
        }
    }

    /** Clicks "Load more" and returns the card count once it grows beyond {@code before}; -1 if it never did (10s). */
    public int clickLoadMoreAndWaitForMoreCards(int before) {
        step("Clicking Load more (cards before: " + before + ")");
        WebElement btn = wait.waitForClickable(LOAD_MORE);
        // Centre it first: at the page bottom a sticky bar/overlay can intercept a plain click.
        ((org.openqa.selenium.JavascriptExecutor) driver)
                .executeScript("arguments[0].scrollIntoView({block:'center'});", btn);
        try {
            btn.click();
        } catch (org.openqa.selenium.ElementClickInterceptedException e) {
            step("Click intercepted by an overlay; retrying with a JS click");
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].click();", btn);
        }
        int grown = waitForCardCount(c -> c > before);
        return grown < 0 ? grown : waitForLoadSettled();
    }

    public boolean isLoadMoreButtonPresent() { return check("load more button present", wait.isPresentWithin(LOAD_MORE, 5)); }

    public boolean isWatchNowLinkPresent() { return check("watch now link present", wait.isPresentWithin(LIB_WATCH_NOW, 5)); }

    /** main page: NOT_PRESENT. Exists on /reserve-spot/ only. */
    public boolean isAllPastEpisodesLinkPresent() { return check("all past episodes link present", wait.isPresentWithin(ALL_PAST_LINK, 5)); }

    public int getWatchNowLinkCount() { return read("watch now link count", driver.findElements(LIB_WATCH_NOW).size()); }

    public void clickFirstWatchNow() { step("Clicking Watch Now on the first library card"); clickRobustly(wait.waitForClickable(LIB_WATCH_NOW)); }

    // =========================================================================
    // A.4 · Search
    // =========================================================================

    public boolean isSearchBoxPresent() { return check("search box present", wait.isPresentWithin(SEARCH_INPUT, 5)); }

    public void enterSearchQuery(String query) {
        step("Typing search query \"" + query + "\"");
        WebElement field = wait.waitForVisible(SEARCH_INPUT);
        field.clear();
        field.sendKeys(query);
    }

    /** [VERIFIED] placeholder = "Search episodes, e.g. retirement, SIP". */
    public String getSearchPlaceholder() {
        return read("search placeholder", wait.waitForVisible(SEARCH_INPUT).getAttribute("placeholder"));
    }

    public String getSearchInputValue() {
        return read("search input value", wait.waitForVisible(SEARCH_INPUT).getAttribute("value"));
    }

    public boolean isEmptyStateVisible() { return check("empty state visible", wait.isPresentWithin(SEARCH_EMPTY_STATE, 5)); }

    /**
     * Types the query, then waits for the (debounced, ~1.8s) result update to settle:
     * the card count must satisfy {@code expected}. Returns the settled count, or -1
     * if it never did within 10s (callers assert on the value, never on a race).
     */
    public int searchAndWaitForCards(String query, IntPredicate expected) {
        step("Searching for \"" + query + "\" and waiting for the card count to settle");
        enterSearchQuery(query);
        return waitForCardCount(expected);
    }

    /** Clears the search input and waits for the card count to satisfy {@code expected}. */
    public int clearSearchAndWaitForCards(IntPredicate expected) {
        step("Clearing the search and waiting for the card count to settle");
        clearSearch();
        return waitForCardCount(expected);
    }

    /** Polls the library card count up to 10s; returns the count that matched, else -1. */
    public int waitForCardCount(IntPredicate expected) {
        step("Waiting for the library card count to match the expectation");
        try {
            return new WebDriverWait(driver, Duration.ofSeconds(10)).until(d -> {
                int n = getVideoCardCount();
                return expected.test(n) ? n : null;
            });
        } catch (org.openqa.selenium.TimeoutException e) {
            return -1;
        }
    }

    /** Waits (10s) until at least one library card is rendered; returns the count (0 if none). */
    public int waitForLibraryCards() {
        step("Waiting for library cards to render");
        int n = waitForCardCount(c -> c > 0);
        return Math.max(n, 0);
    }

    // =========================================================================
    // A.7 · Testimonials
    // =========================================================================

    public boolean isTestimonialsSectionVisible() { return check("testimonials section visible", wait.isPresentWithin(TESTIMONIALS_HEADING, 5)); }

    public int getTestimonialCount() { return read("testimonial count", driver.findElements(TESTIMONIAL_ITEMS).size()); }

    public boolean allTestimonialsHaveAttributions() {
        List<WebElement> items = driver.findElements(TESTIMONIAL_ITEMS);
        if (items.isEmpty()) return false;
        for (WebElement item : items) {
            if (item.findElements(TESTIMONIAL_ATTRIBUTION_REL).isEmpty()) return false;
        }
        return true;
    }

    // =========================================================================
    // A.8 · FAQ
    // =========================================================================

    public boolean isFaqSectionVisible() { return check("faq section visible", wait.isPresentWithin(FAQ_HEADING, 5)); }

    public int getFaqItemCount() { return read("faq item count", driver.findElements(FAQ_TRIGGERS).size()); }

    /** Matches the accordion button only (old locator also matched every ancestor of the text). */
    public boolean isFaqQuestionPresent(String questionFragment) {
        return wait.isPresentWithin(By.xpath(
            "//button[@aria-controls and contains(normalize-space()," + xpathLiteral(questionFragment) + ")]"), 5);
    }

    public void clickFirstFaqItem() {
        step("Clicking the first FAQ question");
        List<WebElement> triggers = driver.findElements(FAQ_TRIGGERS);
        if (triggers.isEmpty()) throw new IllegalStateException("No FAQ accordion triggers found");
        clickRobustly(wait.waitForClickable(triggers.get(0)));
    }

    /** True while any accordion item is expanded and its aria-controls panel is visible. */
    public boolean isFirstFaqAnswerVisible() { return check("first faq answer visible", wait.isPresentWithin(FAQ_EXPANDED_ANSWER, 3)); }

    // =========================================================================
    // Non-functional / SEO helpers
    // =========================================================================

    /**
     * Real 375x812 viewport. Headed Chrome enforces a minimum window width, so a plain
     * window.setSize cannot reach 375px; use CDP device-metrics emulation where available.
     */
    public void setMobileViewport() {
        step("Switching to the mobile viewport (375x812)");
        if (driver instanceof ChromiumDriver) {
            ((ChromiumDriver) driver).executeCdpCommand("Emulation.setDeviceMetricsOverride",
                    Map.of("width", 375, "height", 812, "deviceScaleFactor", 2, "mobile", true));
        } else {
            driver.manage().window().setSize(new Dimension(375, 812));
        }
    }
    public void setTabletViewport()      { step("Switching to the tablet viewport (768x1024)"); driver.manage().window().setSize(new Dimension(768, 1024)); }
    public void restoreDesktopViewport() {
        step("Restoring the desktop viewport");
        if (driver instanceof ChromiumDriver) {
            ((ChromiumDriver) driver).executeCdpCommand("Emulation.clearDeviceMetricsOverride", Map.of());
        } else {
            driver.manage().window().setSize(new Dimension(1440, 900));
        }
    }

    /** Chromium only: blocks requests matching the URL patterns (CDP Network.setBlockedURLs). */
    public boolean blockUrls(List<String> patterns) {
        step("Blocking URLs " + patterns + " via CDP");
        if (!(driver instanceof ChromiumDriver)) return false;
        ChromiumDriver cd = (ChromiumDriver) driver;
        cd.executeCdpCommand("Network.enable", Map.of());
        cd.executeCdpCommand("Network.setBlockedURLs", Map.of("urls", patterns));
        return true;
    }

    public void unblockUrls() {
        step("Unblocking all URLs");
        if (!(driver instanceof ChromiumDriver)) return;
        ChromiumDriver cd = (ChromiumDriver) driver;
        cd.executeCdpCommand("Network.setBlockedURLs", Map.of("urls", List.of()));
        cd.executeCdpCommand("Network.disable", Map.of());
    }

    /** Waits for the browser URL to contain the fragment; false on timeout. */
    public boolean waitForUrlFragment(String fragment) {
        step("Waiting for the URL to contain \"" + fragment + "\"");
        try { return wait.waitForUrlContains(fragment); }
        catch (org.openqa.selenium.TimeoutException e) { return false; }
    }
    public String getBrowserTitle()      { return read("browser title", driver.getTitle()); }

    public String getMetaDescription() {
        List<WebElement> m = driver.findElements(META_DESCRIPTION);
        if (m.isEmpty()) return "";
        String c = m.get(0).getAttribute("content");
        return c == null ? "" : c;
    }

    public boolean hasCanonicalUrl(String expectedUrl) {
        List<WebElement> links = driver.findElements(CANONICAL_LINK);
        if (links.isEmpty()) return false;
        String href = links.get(0).getAttribute("href");
        return href != null && normalise(href).equals(normalise(expectedUrl));
    }

    public long getBodyScrollWidth() {
        return (Long) ((JavascriptExecutor) driver).executeScript("return document.body.scrollWidth;");
    }

    public long getWindowInnerWidth() {
        return (Long) ((JavascriptExecutor) driver).executeScript("return window.innerWidth;");
    }

    // =========================================================================
    // Utilities
    // =========================================================================

    private static String normalise(String url) {
        return url.toLowerCase().replaceAll("/$", "");
    }

    private static String xpathLiteral(String value) {
        if (!value.contains("'")) return "'" + value + "'";
        if (!value.contains("\"")) return "\"" + value + "\"";
        String[] parts = value.split("'", -1);
        StringBuilder sb = new StringBuilder("concat(");
        for (int i = 0; i < parts.length; i++) {
            sb.append("'").append(parts[i]).append("'");
            if (i != parts.length - 1) sb.append(", \"'\", ");
        }
        return sb.append(")").toString();
    }

    // =========================================================================
    // Method aliases used by InvestorHangoutTest
    // =========================================================================

    /** Alias of enterEmailAndClickGetOtp. Triggers real OTP/email delivery. */
    public void enterEmailAndSubmit(String email) { enterEmailAndClickGetOtp(email); }

    /** True when the OTP input is visible. [NEEDS_VERIFICATION — OTP step not exercised] */
    public boolean isOtpModalPresent() { return check("otp modal present", isOtpInputPresent()); }

    /** Count of OTP inputs of the active flow currently in the DOM. */
    public int getOtpInputCount() { return read("otp input count", driver.findElements(otpInputLocator()).size()); }

    /** True when any library episode link is visible. */
    public boolean isVideoLibraryVisible() { return check("video library visible", isAnyEpisodeLinkPresent()); }

    /** First library card has thumbnail, title, date, duration, views and a Watch Now link. */
    public boolean firstVideoCardHasAllRequiredFields() {
        List<WebElement> cards = driver.findElements(LIB_CARDS);
        if (cards.isEmpty()) return false;
        WebElement card = cards.get(0);
        return !card.findElements(CARD_THUMBNAIL_REL).isEmpty()
            && !card.findElements(CARD_TITLE_REL).isEmpty()
            && !card.findElements(CARD_DATE_REL).isEmpty()
            && !card.findElements(CARD_DURATION_REL).isEmpty()
            && !card.findElements(CARD_VIEWS_REL).isEmpty()
            && !card.findElements(CARD_WATCHNOW_REL).isEmpty();
    }

    public void clickWatchNowOnFirstCard() { clickFirstWatchNow(); }

    /** Clears the search input (the search UI has no clear button). */
    public void clearSearch() {
        step("Clearing the search input");
        List<WebElement> inputs = driver.findElements(SEARCH_INPUT);
        if (inputs.isEmpty()) return;
        WebElement field = inputs.get(0);
        field.sendKeys(org.openqa.selenium.Keys.chord(org.openqa.selenium.Keys.CONTROL, "a"),
                       org.openqa.selenium.Keys.BACK_SPACE);
    }

    /** True if every FAQ trigger exposes aria-expanded as exactly "true" or "false". */
    public boolean allFaqTriggersHaveAriaExpandedState() {
        List<WebElement> triggers = driver.findElements(FAQ_TRIGGERS);
        if (triggers.isEmpty()) return false;
        for (WebElement t : triggers) {
            String v = t.getAttribute("aria-expanded");
            if (!"true".equals(v) && !"false".equals(v)) return false;
        }
        return true;
    }

    /** Library cards that have a title (h3) and a Watch Now link — used when media cannot load. */
    public int countCardsWithTitleAndWatchNow() {
        int n = 0;
        for (WebElement card : driver.findElements(LIB_CARDS)) {
            if (!card.findElements(CARD_TITLE_REL).isEmpty()
                    && !card.findElements(CARD_WATCHNOW_REL).isEmpty()) n++;
        }
        return n;
    }

}
