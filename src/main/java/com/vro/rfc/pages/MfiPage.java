package com.vro.rfc.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;

/**
 * Mutual Fund Insight (MFI) — magazine landing page
 * https://shopdev8.valueresearch.in/magazines-books/mfi/mutual-fund-insight/
 *
 * Locators audited 2026-11-26 against the LIVE shopdev8 DOM via Playwright
 * (match counts + tag/text/state inspected). The page is public (no login).
 * Anchors: ids (#plans, #main-content), aria-label / aria-pressed, role=dialog,
 * semantic tags (details/summary, figure) and leaf heading/button text.
 * No class-based selectors.
 */
public class MfiPage extends BasePage {

    public static final String URL =
            "https://shopdev8.valueresearch.in/magazines-books/mfi/mutual-fund-insight/";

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

    public void open() {
        driver.get(URL);
        wait.waitForVisible(H1);
    }

    public boolean isH1Visible() { return wait.isPresentWithin(H1, 10); }
    public String h1Text() { return wait.waitForVisible(H1).getText().trim(); }
    public boolean isHeroTaglineVisible() { return wait.isPresentWithin(HERO_TAGLINE, 5); }
    public boolean isLogoPresent() { return wait.isPresentWithin(VR_LOGO, 5); }
    public boolean isSkipLinkPresent() { return !driver.findElements(SKIP_LINK).isEmpty(); }
    public boolean isMainContentLandmarkPresent() { return !driver.findElements(MAIN_CONTENT).isEmpty(); }
    public boolean isValueHeadingVisible() { return wait.isPresentWithin(VALUE_HEADING, 5); }
    public int valuePillarCount() { return driver.findElements(VALUE_PILLARS).size(); }
    public boolean isWhatYouGetVisible() { return wait.isPresentWithin(WHAT_YOU_GET, 5); }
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

    public boolean isPlansSectionVisible() { return wait.isPresentWithin(PLANS_HEADING, 5); }
    public boolean isDigitalSelected() { return "true".equals(wait.waitForVisible(PLAN_DIGITAL).getAttribute("aria-pressed")); }
    public boolean isPrintDigitalSelected() { return "true".equals(wait.waitForVisible(PLAN_PRINT_DIGITAL).getAttribute("aria-pressed")); }
    public void selectDigital() { wait.waitForClickable(PLAN_DIGITAL).click(); }
    public void selectPrintDigital() { wait.waitForClickable(PLAN_PRINT_DIGITAL).click(); }
    public String termSwitchLabel() { return wait.waitForVisible(TERM_SWITCH).getText().trim(); }
    public void clickTermSwitch() { wait.waitForClickable(TERM_SWITCH).click(); }
    public boolean isPlansSubscribeVisible() { return wait.isPresentWithin(PLANS_SUBSCRIBE, 5); }
    public int subscribeButtonCount() { return driver.findElements(ALL_SUBSCRIBE).size(); }

    /** Whole #plans text (price, "a month", billing line) — normalised whitespace. */
    public String plansText() {
        return wait.waitForVisible(PLANS).getText().replaceAll("\\s+", " ").trim();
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
        wait.waitForClickable(PLANS_SUBSCRIBE).click();
        wait.waitForVisible(CHECKOUT);
    }

    public boolean isCheckoutOpen() { return wait.isPresentWithin(CHECKOUT, 5); }
    public String checkoutText() { return wait.waitForVisible(CHECKOUT).getText().replaceAll("\\s+", " ").trim(); }
    public String payButtonText() { return wait.waitForVisible(CHECKOUT_PAY).getText().trim(); }
    public boolean hasShippingFields() { return !driver.findElements(STREET).isEmpty(); }

    public void fillEmail(String v) { type(EMAIL, v); }
    public void fillMobile(String v) { type(MOBILE, v); }
    public void fillName(String v) { type(FULL_NAME, v); }
    public void selectState(String visibleText) {
        new org.openqa.selenium.support.ui.Select(wait.waitForVisible(STATE)).selectByVisibleText(visibleText);
    }
    public void fillStreet(String v) { type(STREET, v); }
    public void fillCity(String v) { type(CITY, v); }
    public void fillPin(String v) { type(PIN, v); }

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
    // Issue preview lightbox
    // =========================================================================

    public int enlargeButtonCount() { return driver.findElements(ENLARGE_BUTTONS).size(); }

    public void openPreview(int index) {
        List<WebElement> btns = driver.findElements(ENLARGE_BUTTONS);
        btns.get(index).click();
        wait.waitForVisible(DIALOG);
    }

    public String previewDialogImageAlt() { return wait.waitForVisible(DIALOG_IMG).getAttribute("alt"); }

    public void closePreview() {
        wait.waitForClickable(DIALOG_CLOSE).click();
        wait.waitForInvisible(DIALOG);
    }

    public boolean isPreviewClosed() { return wait.waitForInvisible(DIALOG); }

    // =========================================================================
    // FAQ (native <details>/<summary>; multiple may be open at once)
    // =========================================================================

    public int faqCount() { return driver.findElements(FAQ_ITEMS).size(); }

    public String faqQuestion(int index) {
        return driver.findElements(FAQ_SUMMARIES).get(index).getText().trim();
    }

    public boolean isFaqOpen(int index) {
        return driver.findElements(FAQ_ITEMS).get(index).getAttribute("open") != null;
    }

    public void toggleFaq(int index) {
        wait.waitForClickable(driver.findElements(FAQ_SUMMARIES).get(index)).click();
    }

    public String faqText(int index) {
        return driver.findElements(FAQ_ITEMS).get(index).getText().replaceAll("\\s+", " ").trim();
    }

    // =========================================================================
    // Footer
    // =========================================================================

    public String privacyHref() { return driver.findElement(FOOTER_PRIVACY).getAttribute("href"); }
    public String termsHref() { return driver.findElement(FOOTER_TERMS).getAttribute("href"); }
    public String contactHref() { return driver.findElement(FOOTER_CONTACT).getAttribute("href"); }

    public void openRefundPolicy() {
        wait.waitForClickable(FOOTER_REFUND_BTN).click();
        wait.waitForVisible(REFUND_DIALOG);
    }

    public String refundPolicyText() {
        return wait.waitForVisible(REFUND_DIALOG).getText().replaceAll("\\s+", " ").trim();
    }

    public void closeRefundPolicy() {
        wait.waitForClickable(REFUND_DIALOG_CLOSE).click();
        wait.waitForInvisible(REFUND_DIALOG);
    }
}
