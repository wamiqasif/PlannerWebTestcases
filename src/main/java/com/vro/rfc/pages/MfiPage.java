package com.vro.rfc.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import com.vro.rfc.utils.StepLogger;

import java.util.List;

/**
 * Mutual Fund Insight (MFI) — magazine landing page
 * https://shopqa.valueresearch.in/magazines-books/mfi/mutual-fund-insight/
 *
 * Locators audited 2026-11-26 against the LIVE shopdev8 DOM (re-verified on shopqa 2026-12-08) via Playwright
 * (match counts + tag/text/state inspected). The page is public (no login).
 * Anchors: ids (#plans, #main-content), aria-label / aria-pressed, role=dialog,
 * semantic tags (details/summary, figure) and leaf heading/button text.
 * No class-based selectors.
 */
public class MfiPage extends BasePage {

    /** Host is overridable per run: -Dmfi.base.url=https://<qa-shop-host>.valueresearch.in (or mfi.base.url in config.properties). */
    private static final String BASE = System.getProperty("mfi.base.url",
            com.vro.rfc.config.ConfigReader.getProperty("mfi.base.url", "https://shopqa.valueresearch.in"))
            .replaceAll("/+$", "");

    public static final String URL = BASE + "/magazines-books/mfi/mutual-fund-insight/";

    // ---- Hero --------------------------------------------------------------
    private static final By H1 = By.xpath("//main//h1[normalize-space()='Mutual Fund Insight']");
    private static final By HERO_TAGLINE =
            By.xpath("//main//h2[normalize-space()='Informed fund ideas, better judgment. Every month.']");
    private static final By VR_LOGO = By.xpath("//main//a[@href='https://shop.valueresearchonline.com/']//*[@role='img' and @aria-label='Value Research']");
    private static final By SKIP_LINK = By.xpath("//a[@href='#main-content' and normalize-space()='Skip to main content']");
    private static final By MAIN_CONTENT = By.id("main-content");

    // ---- Value propositions ------------------------------------------------
    private static final By VALUE_HEADING =
            By.xpath("//main//h2[normalize-space()='Take charge. Know more. Keep more.']");
    private static final By VALUE_PILLARS = By.xpath(
            "//h2[normalize-space()='Take charge. Know more. Keep more.']/ancestor::*[.//h3][1]//h3");

    // ---- Plans (#plans) ----------------------------------------------------
    private static final By PLANS = By.id("plans");
    private static final By PLANS_HEADING = By.xpath("//section[@id='plans']//h2[normalize-space()='Be a better investor.']");
    private static final By PLAN_DIGITAL = By.xpath("//section[@id='plans']//button[normalize-space()='Digital']");
    private static final By PLAN_PRINT_DIGITAL = By.xpath("//section[@id='plans']//button[normalize-space()='Print + Digital']");
    private static final By TERM_SWITCH = By.xpath("//section[@id='plans']//button[starts-with(normalize-space(),'Switch to')]");
    private static final By PLANS_SUBSCRIBE = By.xpath("//section[@id='plans']//button[normalize-space()='Subscribe']");
    private static final By ALL_SUBSCRIBE = By.xpath("//main//button[normalize-space()='Subscribe']");

    // ---- What you get / issue preview -------------------------------------
    private static final By WHAT_YOU_GET = By.xpath("//main//h2[normalize-space()='What you get.']");
    private static final By ENLARGE_BUTTONS = By.xpath("//main//figure//button[starts-with(@aria-label,'Enlarge:')]");
    private static final By DIALOG = By.xpath("//*[@role='dialog']");
    private static final By DIALOG_CLOSE = By.xpath("//*[@role='dialog']//button[@aria-label='Close']");
    private static final By DIALOG_IMG = By.xpath("//*[@role='dialog']//img");
    private static final By GIFT_HEADING = By.xpath("//main//h3[normalize-space()='A gift, yours to keep.']");
    private static final By GIFT_TITLE = By.xpath("//main//p[normalize-space()='The Right SIP']");
    private static final By GIFT_LIST_ITEMS =
            By.xpath("//h3[normalize-space()='A gift, yours to keep.']/following::ol[1]/li");

    // ---- Archive -----------------------------------------------------------
    private static final By ARCHIVE_HEADING = By.xpath("//main//h2[normalize-space()='Every month since October 2002.']");
    private static final By ARCHIVE_IMGS = By.xpath("//main//img[contains(@alt,'first issue') or contains(@alt,'anniversary issue')]");

    // ---- FAQ ---------------------------------------------------------------
    private static final By FAQ_HEADING = By.xpath("//main//h2[normalize-space()='Your questions, answered.']");
    private static final By FAQ_ITEMS = By.xpath("//main//details");
    private static final By FAQ_SUMMARIES = By.xpath("//main//details/summary");

    // ---- Footer ------------------------------------------------------------
    private static final By FOOTER_PRIVACY = By.xpath("//footer//a[normalize-space()='Privacy']");
    private static final By FOOTER_TERMS = By.xpath("//footer//a[normalize-space()='Terms']");
    private static final By FOOTER_CONTACT = By.xpath("//footer//a[normalize-space()='Contact']");
    private static final By FOOTER_REFUND_BTN = By.xpath("//footer//button[normalize-space()='Refunds and cancellation']");
    private static final By REFUND_DIALOG = By.xpath("//dialog[@open]");
    private static final By REFUND_DIALOG_CLOSE = By.xpath("//dialog[@open]//button[@aria-label='Close']");

    public MfiPage(WebDriver driver) {
        super(driver);
    }

    // =========================================================================
    // Navigation / presence
    // =========================================================================

    private static String clip(String text) {
        return text == null ? "" : (text.length() > 160 ? text.substring(0, 160) + "..." : text);
    }

    public void open() {
        StepLogger.log("Open MFI landing page: " + URL);
        driver.get(URL);
        waitForHydration();
        // The page remembers the chosen plan across loads; a previous test may have left Print + Digital selected.
        java.util.List<WebElement> print = driver.findElements(PLAN_PRINT_DIGITAL);
        if (!print.isEmpty() && "true".equals(print.get(0).getAttribute("aria-pressed"))) {
            StepLogger.log("Previous plan selection (Print + Digital) was remembered by the page - resetting to Digital");
            selectDigital();
            wait.waitForText(PLANS, "Billed ₹2,160 for three years");
        }
    }

    /** The H1 is server-rendered; plan tabs, Subscribe buttons and copy appear only once the client has hydrated. */
    private void waitForHydration() {
        wait.waitForVisible(H1);
        try {
            awaitHydrated(15);
        } catch (org.openqa.selenium.TimeoutException e) {
            // QA occasionally leaves the first load of a fresh browser un-hydrated: reload once.
            driver.navigate().refresh();
            wait.waitForVisible(H1);
            awaitHydrated(25);
        }
    }

    private void awaitHydrated(int seconds) {
        wait.waitUntil(d -> {
            java.util.List<WebElement> tab = d.findElements(PLAN_DIGITAL);
            return !tab.isEmpty() && tab.get(0).getAttribute("aria-pressed") != null
                    && !d.findElements(ALL_SUBSCRIBE).isEmpty() ? Boolean.TRUE : null;
        }, seconds, "page hydration (plan tabs + Subscribe buttons)");
    }

    public boolean isH1Visible() { return wait.isPresentWithin(H1, 10); }
    public String h1Text() { return wait.waitForVisible(H1).getText().trim(); }
    /** Sections fade in on scroll (opacity 0 counts as not displayed), so bring the element into view first. */
    private void reveal(By locator) {
        java.util.List<WebElement> els = driver.findElements(locator);
        if (!els.isEmpty()) {
            ((org.openqa.selenium.JavascriptExecutor) driver)
                    .executeScript("arguments[0].scrollIntoView({block:'center',behavior:'instant'});", els.get(0));
        }
    }

    /** Click that survives the fade-in animation / page loader briefly covering the element. */
    private void clickWhenReady(java.util.function.Supplier<WebElement> element) {
        final String[] last = {""};
        try {
            wait.waitUntil(d -> {
                try {
                    WebElement el = element.get();
                    ((org.openqa.selenium.JavascriptExecutor) d).executeScript("arguments[0].scrollIntoView({block:'center',behavior:'instant'});", el);
                    el.click();
                    return Boolean.TRUE;
                } catch (org.openqa.selenium.StaleElementReferenceException
                         | org.openqa.selenium.ElementNotInteractableException
                         | java.lang.IndexOutOfBoundsException e) {
                    last[0] = String.valueOf(e.getMessage()).split("\\n")[0];
                    return null;
                }
            }, 10, "click to succeed");
        } catch (org.openqa.selenium.TimeoutException e) {
            throw new AssertionError("Click never succeeded. Last error: " + last[0], e);
        }
    }

    public boolean isHeroTaglineVisible() { return wait.isPresentWithin(HERO_TAGLINE, 5); }
    public boolean isLogoPresent() { return wait.isPresentWithin(VR_LOGO, 5); }
    public boolean isSkipLinkPresent() { return !driver.findElements(SKIP_LINK).isEmpty(); }
    public boolean isMainContentLandmarkPresent() { return !driver.findElements(MAIN_CONTENT).isEmpty(); }
    public boolean isValueHeadingVisible() { reveal(VALUE_HEADING); return wait.isPresentWithin(VALUE_HEADING, 5); }
    public int valuePillarCount() { return driver.findElements(VALUE_PILLARS).size(); }
    public boolean isWhatYouGetVisible() { reveal(WHAT_YOU_GET); return wait.isPresentWithin(WHAT_YOU_GET, 5); }
    public boolean isGiftSectionPresent() {
        return !driver.findElements(GIFT_HEADING).isEmpty() && !driver.findElements(GIFT_TITLE).isEmpty();
    }
    public int giftListCount() { return driver.findElements(GIFT_LIST_ITEMS).size(); }
    public boolean isArchiveHeadingPresent() { return !driver.findElements(ARCHIVE_HEADING).isEmpty(); }
    public int archiveImageCount() { return driver.findElements(ARCHIVE_IMGS).size(); }
    public boolean isFaqHeadingPresent() { return !driver.findElements(FAQ_HEADING).isEmpty(); }

    // =========================================================================
    // Plans
    // =========================================================================

    public boolean isPlansSectionVisible() { reveal(PLANS_HEADING); return wait.isPresentWithin(PLANS_HEADING, 5); }
    /** The plan tabs hydrate a moment after the heading shows, so give aria-pressed a few seconds to settle on true. */
    private boolean isPressedSoon(By locator) {
        reveal(locator);
        try {
            return wait.waitUntil(d -> "true".equals(d.findElement(locator).getAttribute("aria-pressed")) ? Boolean.TRUE : null,
                    5, "tab to be pressed");
        } catch (org.openqa.selenium.TimeoutException e) {
            return false;
        }
    }

    public boolean isDigitalSelected() { return isPressedSoon(PLAN_DIGITAL); }
    public boolean isPrintDigitalSelected() { return isPressedSoon(PLAN_PRINT_DIGITAL); }
    public void selectDigital() { StepLogger.log("Click plan tab: Digital"); clickWhenReady(() -> driver.findElement(PLAN_DIGITAL)); }
    public void selectPrintDigital() { StepLogger.log("Click plan tab: Print + Digital"); clickWhenReady(() -> driver.findElement(PLAN_PRINT_DIGITAL)); }
    public String termSwitchLabel() { reveal(TERM_SWITCH); return wait.waitForVisible(TERM_SWITCH).getText().trim(); }
    public void clickTermSwitch() { StepLogger.log("Click term switch (\"" + termSwitchLabel() + "\")"); clickWhenReady(() -> driver.findElement(TERM_SWITCH)); }
    public boolean isPlansSubscribeVisible() { reveal(PLANS_SUBSCRIBE); return wait.isPresentWithin(PLANS_SUBSCRIBE, 5); }
    public int subscribeButtonCount() { return driver.findElements(ALL_SUBSCRIBE).size(); }

    /** Whole #plans text (price, "a month", billing line) — normalised whitespace. */
    public String plansText() {
        String text = wait.waitForVisible(PLANS).getText().replaceAll("\\s+", " ").trim();
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Print \\+ Digital (.*?) Includes").matcher(text);
        StepLogger.log("Plan price shown: " + (m.find() ? m.group(1) : clip(text)));
        return text;
    }

    /** Waits until #plans text contains the fragment (price updates after a toggle). */
    public boolean waitForPlansText(String fragment) {
        return wait.waitForText(PLANS, fragment);
    }

    // =========================================================================
    // Checkout dialog (opened by the #plans Subscribe button)
    // Audited live: role=dialog containing a "Pay ₹…" submit button; fields have
    // stable ids (mfi-checkout-*). Print + Digital adds street/city/pin.
    // The Pay button is NEVER clicked by tests (real payment).
    // =========================================================================

    private static final By CHECKOUT = By.xpath("//*[@role='dialog'][.//button[@type='submit' and starts-with(normalize-space(),'Pay')]]");
    private static final By CHECKOUT_CLOSE = By.xpath("//*[@role='dialog'][.//button[@type='submit']]//button[@aria-label='Close']");
    private static final By CHECKOUT_PAY = By.xpath("//*[@role='dialog']//button[@type='submit' and starts-with(normalize-space(),'Pay')]");
    private static final By EMAIL = By.id("mfi-checkout-email");
    private static final By MOBILE = By.id("mfi-checkout-mobile");
    private static final By FULL_NAME = By.id("mfi-checkout-name");
    private static final By COUNTRY = By.id("mfi-checkout-countryId");
    private static final By STATE = By.id("mfi-checkout-stateId");
    private static final By STREET = By.id("mfi-checkout-street");
    private static final By CITY = By.id("mfi-checkout-city");
    private static final By PIN = By.id("mfi-checkout-pin");

    public void clickPlansSubscribe() {
        StepLogger.log("Click Subscribe in the plans section");
        // A click that lands before the client handler is attached does nothing: click again if no drawer shows up.
        for (int attempt = 1; attempt <= 3; attempt++) {
            if (!driver.findElements(CHECKOUT).isEmpty()) {
                break; // already open (slow slide-in): clicking again would hit the drawer overlay
            }
            clickWhenReady(() -> driver.findElement(PLANS_SUBSCRIBE));
            if (wait.isPresentWithin(CHECKOUT, 12)) {
                break;
            }
        }
        wait.waitForVisible(CHECKOUT);
        wait.waitForVisible(EMAIL); // the drawer slides in before its form is rendered
    }

    public boolean isCheckoutOpen() { return wait.isPresentWithin(CHECKOUT, 5); }
    public String checkoutText() {
        String text = wait.waitForVisible(CHECKOUT).getText().replaceAll("\\s+", " ").trim();
        StepLogger.log("Checkout drawer text: " + clip(text.replaceAll("Afghanistan.*Zimbabwe", "[country list]")));
        return text;
    }
    public String payButtonText() {
        String t = wait.waitForVisible(CHECKOUT_PAY).getText().trim();
        StepLogger.log("Pay button reads: " + t);
        return t;
    }
    public boolean hasShippingFields() { return !driver.findElements(STREET).isEmpty(); }

    public void fillEmail(String v) { StepLogger.log("Enter email: " + v); type(EMAIL, v); }
    public void fillMobile(String v) { StepLogger.log("Enter mobile number: " + v); type(MOBILE, v); }
    public void fillName(String v) { StepLogger.log("Enter full name: " + v); type(FULL_NAME, v); }
    public void selectState(String visibleText) {
        StepLogger.log("Select state: " + visibleText);
        new org.openqa.selenium.support.ui.Select(wait.waitForVisible(STATE)).selectByVisibleText(visibleText);
    }
    public void fillStreet(String v) { StepLogger.log("Enter street address: " + v); type(STREET, v); }
    public void fillCity(String v) { StepLogger.log("Enter city: " + v); type(CITY, v); }
    public void fillPin(String v) { StepLogger.log("Enter PIN code: " + v); type(PIN, v); }

    public String emailValue() { return driver.findElement(EMAIL).getAttribute("value"); }
    public String mobileValue() { return driver.findElement(MOBILE).getAttribute("value"); }
    public String nameValue() { return driver.findElement(FULL_NAME).getAttribute("value"); }
    public String countryText() {
        return new org.openqa.selenium.support.ui.Select(driver.findElement(COUNTRY)).getFirstSelectedOption().getText().trim();
    }
    public String stateText() {
        return new org.openqa.selenium.support.ui.Select(driver.findElement(STATE)).getFirstSelectedOption().getText().trim();
    }
    public String streetValue() { return driver.findElement(STREET).getAttribute("value"); }
    public String cityValue() { return driver.findElement(CITY).getAttribute("value"); }
    public String pinValue() { return driver.findElement(PIN).getAttribute("value"); }

    public void closeCheckout() {
        StepLogger.log("Close the checkout drawer without paying");
        wait.waitForClickable(CHECKOUT_CLOSE).click();
        wait.waitForInvisible(CHECKOUT);
    }

    public boolean isCheckoutClosed() { return wait.waitForInvisible(CHECKOUT); }

    private void type(By locator, String value) {
        WebElement el = wait.waitForVisible(locator);
        el.clear();
        el.sendKeys(value);
    }

    // =========================================================================
    // PRD additions (verified live on shopdev8 + shopqa, 2026-12-08 via Playwright MCP).
    // Segment variants (?seg=), checkout validation, PIN lookup, preferences.
    // =========================================================================

    private static final By ROBOTS_META = By.xpath("//meta[@name='robots']");
    private static final By PLANS_H2 = By.xpath("//section[@id='plans']//h2");
    private static final By CHECKOUT_TITLE = By.xpath("//*[@role='dialog']//*[normalize-space()='Complete your subscription']");
    private static final By CHECKOUT_SUBHEAD = By.xpath("//*[@role='dialog']//*[normalize-space()='Your details, then a secure payment.']");
    private static final By EMAIL_ERR = By.id("mfi-checkout-email-error");
    private static final By MOBILE_ERR = By.id("mfi-checkout-mobile-error");
    private static final By NAME_ERR = By.id("mfi-checkout-name-error");
    private static final By STREET_ERR = By.id("mfi-checkout-street-error");
    private static final By PIN_ERR = By.id("mfi-checkout-pin-error");
    private static final By AUTO_RENEW = By.xpath("//*[@role='dialog']//button[@role='checkbox'][contains(normalize-space(),'Enable Auto Renewal')]");
    private static final By WHATSAPP = By.xpath("//*[@role='dialog']//button[@role='checkbox'][contains(normalize-space(),'Get updates via WhatsApp')]");
    private static final By PIN_FIELD_WRAPPER = By.xpath("//input[@id='mfi-checkout-pin']/parent::*");
    private static final By CHECKOUT_REFUND_LINK = By.xpath("//*[@role='dialog']//*[self::a or self::button][normalize-space()='Refund policy']");
    private static final By CHECKOUT_TERMS_LINK = By.xpath("//*[@role='dialog']//a[normalize-space()='Terms of Service']");
    private static final By CHECKOUT_PRIVACY_LINK = By.xpath("//*[@role='dialog']//a[normalize-space()='Privacy Policy']");
    private static final By FOOTER = By.xpath("//footer");

    public void openWithSegment(String seg) {
        StepLogger.log("Open MFI landing page with segment parameter: " + URL + "?seg=" + seg);
        driver.get(URL + "?seg=" + seg);
        waitForHydration();
    }

    public String robotsContent() {
        String c = driver.findElement(ROBOTS_META).getAttribute("content");
        StepLogger.log("Meta robots = " + c);
        return c;
    }
    /** Segment-specific headline inside #plans (LP1 "Be a better investor." etc.). */
    public String plansHeadline() {
        String t = wait.waitForVisible(PLANS_H2).getText().trim();
        StepLogger.log("Plans headline = \"" + t + "\"");
        return t;
    }
    public String bodyText() { return driver.findElement(By.tagName("body")).getText(); }
    public String footerText() {
        reveal(FOOTER);
        String t = wait.waitForVisible(FOOTER).getText().replaceAll("\\s+", " ").trim();
        StepLogger.log("Footer text: " + clip(t));
        return t;
    }

    public boolean hasCheckoutTitle() { return wait.isPresentWithin(CHECKOUT_TITLE, 5); }
    public boolean hasCheckoutSubhead() { return wait.isPresentWithin(CHECKOUT_SUBHEAD, 5); }

    /** Clicks Pay. Only ever used with an INVALID form, where client-side validation blocks submission. */
    public void clickPayWithInvalidForm() { StepLogger.log("Click Pay with an invalid/incomplete form (validation must block it; no payment is made)"); wait.waitForClickable(CHECKOUT_PAY).click(); }

    public String emailError() { return errorText(EMAIL_ERR); }
    public String mobileError() { return errorText(MOBILE_ERR); }
    public String nameError() { return errorText(NAME_ERR); }
    public String streetError() { return errorText(STREET_ERR); }
    public String pinError() { return errorText(PIN_ERR); }
    public boolean isEmailMarkedInvalid() { return "true".equals(driver.findElement(EMAIL).getAttribute("aria-invalid")); }

    private String errorText(By locator) {
        String t = wait.isPresentWithin(locator, 3) ? driver.findElement(locator).getText().trim() : "";
        StepLogger.log("Inline error [" + locator.toString().replace("By.id: ", "") + "]: " + (t.isEmpty() ? "(none)" : t));
        return t;
    }

    public boolean isAutoRenewChecked() { return "true".equals(wait.waitForVisible(AUTO_RENEW).getAttribute("aria-checked")); }
    public String autoRenewText() { return wait.waitForVisible(AUTO_RENEW).getText().replaceAll("\\s+", " ").trim(); }
    public boolean isWhatsAppChecked() { return "true".equals(wait.waitForVisible(WHATSAPP).getAttribute("aria-checked")); }
    public String whatsAppText() { return wait.waitForVisible(WHATSAPP).getText().replaceAll("\\s+", " ").trim(); }

    /** Text of the PIN field's wrapper, which carries the "City, State" line after lookup. */
    public String pinWrapperText() { return driver.findElement(PIN_FIELD_WRAPPER).getText().replaceAll("\\s+", " ").trim(); }
    public boolean waitForPinWrapperText(String fragment) { return wait.waitForText(PIN_FIELD_WRAPPER, fragment); }
    public boolean hasCityField() { return !driver.findElements(CITY).isEmpty(); }
    public boolean hasStateField() { return !driver.findElements(STATE).isEmpty(); }
    public boolean hasCountryField() { return !driver.findElements(COUNTRY).isEmpty(); }
    public boolean waitForUnknownPinFields() { return wait.isPresentWithin(CITY, 8); }

    public boolean hasCheckoutRefundLink() { return wait.isPresentWithin(CHECKOUT_REFUND_LINK, 3); }
    public String checkoutTermsHref() { return driver.findElement(CHECKOUT_TERMS_LINK).getAttribute("href"); }
    public String checkoutPrivacyHref() { return driver.findElement(CHECKOUT_PRIVACY_LINK).getAttribute("href"); }

    public void pressEscape() {
        StepLogger.log("Press Escape");
        driver.switchTo().activeElement().sendKeys(org.openqa.selenium.Keys.ESCAPE);
    }

    // =========================================================================
    // Sandbox payment (Razorpay TEST mode on QA: clicking the UPI QR code simulates a successful payment,
    // no real money moves), confirmation screen, logged-in prefilled checkout. Verified live 2026-12-08.
    // =========================================================================

    /** SSO login that returns to the MFI page (site-code=shop), same login form the suite uses. */
    public static final String LOGIN_URL = System.getProperty("mfi.login.url", com.vro.rfc.config.ConfigReader.getProperty("mfi.login.url",
            "https://qa.valueresearch.in/login/?site-code=shop&target=%2Fmagazines-books%2Fmfi%2Fmutual-fund-insight%2F"));

    private static final By RZP_FRAME = By.cssSelector("iframe.razorpay-checkout-frame");
    private static final By RZP_SIDEBAR = By.xpath("//*[@data-testid='nav-sidebar']");
    private static final By RZP_UPI_QR_TAB = By.xpath("//*[@data-testid='nav-sidebar']//*[contains(normalize-space(.),'UPI QR') and not(.//*[contains(normalize-space(.),'UPI QR')])]");
    private static final By RZP_SHOW_QR = By.xpath("//*[contains(normalize-space(.),'Show QR') and not(.//*[contains(normalize-space(.),'Show QR')])]");
    private static final By RZP_QR_CONTAINER = By.xpath("//*[@data-testid='upi-qr-container']");
    private static final By BODY = By.tagName("body");
    private static final By READ_NOW = By.xpath("//a[normalize-space()='Read Now']");
    private static final By CLOSING_PRICE = By.xpath("//main//*[contains(normalize-space(text()),'a month, billed') and not(*)]");
    private static final By ADDRESS_RADIOS = By.name("mfi-checkout-address");
    private static final By ADDRESS_TRIGGER = By.xpath("//*[@role='dialog']//button[@aria-expanded]");

    /** Logs the browser in through the shop SSO page and waits until the MFI page is shown for the signed-in user. */
    public void loginViaSso(String username, String password) {
        StepLogger.log("Open QA login (shop SSO): " + LOGIN_URL);
        driver.get(LOGIN_URL);
        new LoginPage(driver).login(username, password);
        StepLogger.log("Login submitted as " + username + ", waiting to be returned to the MFI page");
        try {
            wait.waitUntil(d -> d.getCurrentUrl().contains("/magazines-books/mfi/") ? Boolean.TRUE : null, 40, "redirect to the MFI page after login");
        } catch (org.openqa.selenium.TimeoutException e) {
            StepLogger.log("Not redirected (landed on " + driver.getCurrentUrl() + "): opening the SSO link again");
            driver.get(LOGIN_URL);
            wait.waitUntil(d -> d.getCurrentUrl().contains("/magazines-books/mfi/") ? Boolean.TRUE : null, 40, "redirect to the MFI page after login");
        }
        waitForHydration();
    }

    public boolean hasPlansSubscribe() { return wait.isPresentWithin(PLANS_SUBSCRIBE, 8); }

    /** Pays through Razorpay TEST mode: UPI QR -> Show QR -> click the QR. Lands on the confirmation page. */
    public void paySandboxWithUpiQr() {
        StepLogger.log("Click Pay (Razorpay TEST mode on QA, no real money)");
        wait.waitForClickable(CHECKOUT_PAY).click();
        driver.switchTo().frame(wait.waitForVisible(RZP_FRAME));
        try {
            // Wide windows show a sidebar of payment methods; narrow ones (headless default 800x600) open the UPI QR
            // screen directly. Handle both: wait for the QR option or the Show QR button, whichever appears.
            try {
                wait.waitUntil(d -> anyDisplayed(d, RZP_UPI_QR_TAB) || anyDisplayed(d, RZP_SHOW_QR) || anyDisplayed(d, RZP_QR_CONTAINER)
                        ? Boolean.TRUE : null, 30, "Razorpay payment options");
            } catch (org.openqa.selenium.TimeoutException e) {
                StepLogger.log("Razorpay did not show the payment options. Window "
                        + driver.manage().window().getSize() + ", frame text: "
                        + clip(driver.findElement(BODY).getText().replaceAll("\\s+", " ")));
                throw e;
            }
            if (anyDisplayed(driver, RZP_SIDEBAR)) {
                StepLogger.log("Razorpay: open the 'UPI QR' option");
                clickFirstDisplayed(RZP_UPI_QR_TAB);
            }
            // The QR is generated by Razorpay a moment after the screen opens and is blurred behind "Show QR".
            // Some sessions (e.g. signed-in users) get the QR shown straight away, without the Show QR step.
            boolean showQr;
            try {
                showQr = wait.waitUntil(d -> anyDisplayed(d, RZP_SHOW_QR) || anyDisplayed(d, RZP_QR_CONTAINER) ? Boolean.TRUE : null,
                        30, "QR screen") != null && anyDisplayed(driver, RZP_SHOW_QR);
            } catch (org.openqa.selenium.TimeoutException e) {
                showQr = false;
            }
            if (showQr) {
                StepLogger.log("Razorpay: click 'Show QR'");
                clickFirstDisplayed(RZP_SHOW_QR);
            } else {
                StepLogger.log("Razorpay: the QR is already shown (no 'Show QR' step)");
            }
            wait.waitForVisible(RZP_QR_CONTAINER);
            StepLogger.log("Razorpay test mode: click the QR code to simulate a successful payment");
            wait.waitUntil(d -> {
                WebElement qr = (WebElement) ((org.openqa.selenium.JavascriptExecutor) d).executeScript(
                        "var c=document.querySelector(\"[data-testid='upi-qr-container']\");"
                        + "if(!c){return null;}"
                        // signed-in sessions: the QR is a plain <img>; anonymous ones: a 160px block behind "Show QR"
                        + "var img=Array.prototype.find.call(c.querySelectorAll('img'),function(x){return x.getBoundingClientRect().width>100;});"
                        + "if(img){return img;}"
                        + "return Array.prototype.find.call(c.querySelectorAll('div'),function(x){"
                        + "return Math.round(x.getBoundingClientRect().width)===160;}) || null;"); // the QR block, as in the Playwright runs
                if (qr == null) { return null; }
                try {
                    qr.click();
                    return Boolean.TRUE;
                } catch (org.openqa.selenium.WebDriverException e) {
                    return null; // still covered by the reveal animation: retry
                }
            }, 20, "QR code to be clickable");
        } finally {
            try { driver.switchTo().defaultContent(); } catch (org.openqa.selenium.WebDriverException ignored) { }
        }
        StepLogger.log("Waiting for the order confirmation page");
        wait.waitUntil(d -> d.getCurrentUrl().contains("/confirmation/") ? Boolean.TRUE : null, 90, "redirect to the confirmation page after the sandbox payment");
    }

    private static boolean anyDisplayed(WebDriver d, By by) {
        for (WebElement el : d.findElements(by)) {
            try { if (el.isDisplayed()) { return true; } } catch (org.openqa.selenium.StaleElementReferenceException ignored) { }
        }
        return false;
    }

    private void clickFirstDisplayed(By by) {
        wait.waitUntil(d -> {
            for (WebElement el : d.findElements(by)) {
                try { if (el.isDisplayed()) { el.click(); return Boolean.TRUE; } } catch (org.openqa.selenium.WebDriverException ignored) { }
            }
            return null;
        }, 15, "element to be clickable: " + by);
    }

    /** Text of the confirmation page (after waiting for the success heading). */
    public String confirmationText() {
        wait.waitForText(BODY, "Order placed successfully!");
        String t = driver.findElement(BODY).getText().replaceAll("\\s+", " ").trim();
        StepLogger.log("Confirmation page: " + clip(t.length() > 400 ? t.substring(t.indexOf("Order placed")) : t));
        return t;
    }

    public boolean hasReadNowLink() { return wait.isPresentWithin(READ_NOW, 5); }

    // ---- closing CTA, keyboard, preference toggles, logged-in checkout ------

    public String closingPriceLine() {
        java.util.List<WebElement> els = driver.findElements(CLOSING_PRICE);
        if (els.isEmpty()) { return ""; }
        reveal(CLOSING_PRICE);
        String t = els.get(0).getText().trim();
        StepLogger.log("Closing CTA price line: " + t);
        return t;
    }

    /** Presses Tab once on a freshly loaded page and returns the focused element's text and href. */
    public String firstTabStop() {
        driver.findElement(BODY).sendKeys(org.openqa.selenium.Keys.TAB);
        WebElement active = driver.switchTo().activeElement();
        String r = active.getText().trim() + " | " + active.getAttribute("href");
        StepLogger.log("First Tab stop: " + r);
        return r;
    }

    public void activateFocusedElementWithEnter() {
        StepLogger.log("Press Enter on the focused element");
        driver.switchTo().activeElement().sendKeys(org.openqa.selenium.Keys.ENTER);
    }

    public String currentUrl() { return driver.getCurrentUrl(); }

    public void pressEnterOnFaq(int index) {
        StepLogger.log("Keyboard: Enter on FAQ item #" + (index + 1));
        WebElement summary = driver.findElements(FAQ_SUMMARIES).get(index);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center',behavior:'instant'});", summary);
        summary.sendKeys(org.openqa.selenium.Keys.ENTER);
    }

    public void toggleAutoRenew() {
        StepLogger.log("Click 'Enable Auto Renewal' checkbox");
        wait.waitForClickable(AUTO_RENEW).click();
    }

    public void toggleWhatsApp() {
        StepLogger.log("Click 'Get updates via WhatsApp' checkbox");
        wait.waitForClickable(WHATSAPP).click();
    }

    public boolean isFieldDisabled(String which) {
        By by = "email".equals(which) ? EMAIL : "mobile".equals(which) ? MOBILE : FULL_NAME;
        return !driver.findElement(by).isEnabled();
    }

    public int savedAddressCount() { return driver.findElements(ADDRESS_RADIOS).size(); }

    public boolean isSavedAddressSelected(int index) { return driver.findElements(ADDRESS_RADIOS).get(index).isSelected(); }

    public String savedAddressText(int index) {
        return driver.findElements(ADDRESS_RADIOS).get(index).findElement(By.xpath("./ancestor::label")).getText().trim();
    }

    public void selectSavedAddress(int index) {
        StepLogger.log("Select saved address #" + (index + 1));
        wait.waitForClickable(driver.findElements(ADDRESS_RADIOS).get(index).findElement(By.xpath("./ancestor::label"))).click();
    }

    public boolean isSavedAddressListOpen() {
        java.util.List<WebElement> t = driver.findElements(ADDRESS_TRIGGER);
        return !t.isEmpty() && "true".equals(t.get(0).getAttribute("aria-expanded"));
    }

    // =========================================================================
    // Issue preview lightbox
    // =========================================================================

    public int enlargeButtonCount() { return driver.findElements(ENLARGE_BUTTONS).size(); }

    public void openPreview(int index) {
        StepLogger.log("Open issue preview thumbnail #" + (index + 1));
        List<WebElement> btns = driver.findElements(ENLARGE_BUTTONS);
        clickWhenReady(() -> driver.findElements(ENLARGE_BUTTONS).get(index));
        wait.waitForVisible(DIALOG);
    }

    public String previewDialogImageAlt() { return wait.waitForVisible(DIALOG_IMG).getAttribute("alt"); }

    public void closePreview() {
        StepLogger.log("Close the issue preview lightbox");
        wait.waitForClickable(DIALOG_CLOSE).click();
        wait.waitForInvisible(DIALOG);
    }

    public boolean isPreviewClosed() { return wait.waitForInvisible(DIALOG); }

    // =========================================================================
    // FAQ (native <details>/<summary>; multiple may be open at once)
    // =========================================================================

    public int faqCount() { return driver.findElements(FAQ_ITEMS).size(); }

    public String faqQuestion(int index) {
        reveal(FAQ_SUMMARIES);
        WebElement summary = driver.findElements(FAQ_SUMMARIES).get(index);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center',behavior:'instant'});", summary);
        wait.waitForVisible(summary);
        return summary.getText().trim();
    }

    public boolean isFaqOpen(int index) {
        return driver.findElements(FAQ_ITEMS).get(index).getAttribute("open") != null;
    }

    public void toggleFaq(int index) {
        StepLogger.log("Toggle FAQ item #" + (index + 1));
        clickWhenReady(() -> driver.findElements(FAQ_SUMMARIES).get(index));
    }

    public String faqText(int index) {
        return driver.findElements(FAQ_ITEMS).get(index).getText().replaceAll("\\s+", " ").trim();
    }

    // =========================================================================
    // Footer
    // =========================================================================

    public String privacyHref() { reveal(FOOTER_PRIVACY); return driver.findElement(FOOTER_PRIVACY).getAttribute("href"); }
    public String termsHref() { return driver.findElement(FOOTER_TERMS).getAttribute("href"); }
    public String contactHref() { return driver.findElement(FOOTER_CONTACT).getAttribute("href"); }

    public void openRefundPolicy() {
        StepLogger.log("Click footer 'Refunds and cancellation'");
        clickWhenReady(() -> driver.findElement(FOOTER_REFUND_BTN));
        wait.waitForVisible(REFUND_DIALOG);
    }

    public String refundPolicyText() {
        return wait.waitForVisible(REFUND_DIALOG).getText().replaceAll("\\s+", " ").trim();
    }

    public void closeRefundPolicy() {
        StepLogger.log("Close the refund policy dialog");
        wait.waitForClickable(REFUND_DIALOG_CLOSE).click();
        wait.waitForInvisible(REFUND_DIALOG);
    }
}
