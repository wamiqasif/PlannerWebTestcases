package com.vro.rfc.pages;

import com.vro.rfc.utils.WaitUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Login / Sign-up modal ("Revision 5" UX) on https://qa.valueresearch.in/ - opened from the header "Sign Up" link.
 *
 * Locators audited 2026-12-09 on the LIVE QA DOM with Playwright (every id matches exactly 1 element; the header
 * "Sign Up" link matches exactly 1 at 1366px and at 375px). The modal exposes stable ids (lsm-*), so there are no
 * class or index locators. The only text locators are the two buttons inside #lsm-more-box, which have no id.
 *
 * Ask dev to add data-testid: the "Change" link in #login-update-txt and the items of #lsm-more-box.
 *
 * This page object never creates a driver: the test passes the (isolated, logged-out) driver in.
 */
public class LoginSignupPage extends BasePage {

    public static final String HOME_URL = "https://qa.valueresearch.in/";

    // ---- Entry point ----
    private static final By SIGN_UP_LINK = By.cssSelector("a[href='#login-signup-modal']");
    private static final By MODAL = By.id("login-signup-modal");

    // ---- Door ----
    private static final By HEADING = By.id("lsm-login-heading");
    private static final By SUBLINE = By.id("login-update-txt");
    private static final By GOOGLE_BUTTON = By.id("google-signin-btn");
    private static final By APPLE_BUTTON = By.id("lsm-apple-signin");
    private static final By IDENTIFIER = By.id("lsm-mail-check");
    private static final By PREFIX_91 = By.id("lsm-prefix");
    private static final By INPUT_MSG = By.id("lsm-input-msg");
    private static final By CONTINUE = By.id("lsm-stories-signup");
    private static final By HELP_TOGGLE = By.id("lsm-help-toggle");
    private static final By HELP_BOX = By.id("lsm-help-box");
    private static final By DATA_DRAWER_OPEN = By.id("lsm-drawer-open");
    private static final By TERMS_LINE = By.xpath("//div[@id='login-form-wrapper']//p[contains(normalize-space(),'By continuing, you agree to our')]");

    // ---- OTP screen ----
    private static final By OTP_BOX_1 = By.id("lsm-otp-box-1");
    private static final By OTP_MESSAGE = By.id("custom-msg");
    private static final By RESEND = By.id("lsm-resend-otp");
    private static final By MORE_BUTTON = By.id("lsm-more-btn");
    private static final By MORE_BOX = By.id("lsm-more-box");
    private static final By MORE_BOX_BUTTONS = By.cssSelector("#lsm-more-box button");
    private static final By CHANGE_LINK = By.xpath("//p[@id='login-update-txt']//*[normalize-space()='Change']");
    private static final By SUBMIT_OTP = By.id("lsm-submit-otp");

    // ---- "Try another way" field (v11) ----
    private static final By SWAP_FORM = By.id("lsm-swap-form");
    private static final By SWAP_MOBILE = By.id("lsm-swap-mobile");
    private static final By SWAP_EMAIL = By.id("lsm-swap-email");
    private static final By SWAP_SEND = By.id("lsm-swap-send");
    private static final By SWAP_MSG = By.id("lsm-swap-msg");

    // ---- Signed-in marker (header avatar; seen on the live QA header once a session exists) ----
    private static final By ACCOUNT_MENU = By.cssSelector("button[aria-label='Account Menu']");

    // ---- After a correct OTP for a NEW account: Welcome ----
    private static final By PICKS_LABEL = By.id("lsm-picks-label");
    private static final By PICKS_HINT = By.id("lsm-picks-hint");
    private static final By FIRST_NAME = By.id("lsm-first-name");
    private static final By WELCOME_CONTINUE = By.id("lsm-welcome-continue");
    private static final By WELCOME_SKIP = By.id("lsm-welcome-skip");

    public LoginSignupPage(WebDriver driver) {
        super(driver);
    }

    // ------------------------------------------------------------------ door

    /** Opens the home page and the sign-up modal (door). */
    public void openDoor() {
        step("Open " + HOME_URL + " and click the header 'Sign Up' link");
        driver.get(HOME_URL);
        resetRecorder();
        // A previous test may have left this browser signed in: the door needs a signed-out visitor.
        if (!driver.findElements(By.cssSelector("button[aria-label='Account Menu']")).isEmpty()) {
            step("A session is open - signing out first");
            driver.get("https://qa.valueresearch.in/logout/?site-code=VROL&target=%2F&ln=en");
            driver.get(HOME_URL);
        }
        // The header link can be clicked before the page script has bound the modal (seen on the 2nd open in a run):
        // retry the click a couple of times instead of failing on the first silent no-op.
        for (int attempt = 1; ; attempt++) {
            // QA can take 20+ s to finish loading; clicking earlier is a silent no-op.
            wait.waitUntil(d -> "complete".equals(((org.openqa.selenium.JavascriptExecutor) d)
                    .executeScript("return document.readyState")), 45, "the page to finish loading");
            if (wait.isPresentWithin(SIGN_UP_LINK, 20)) {
                clickRobustly(driver.findElement(SIGN_UP_LINK));
            }
            if (wait.isPresentWithin(IDENTIFIER, 8) && driver.findElement(IDENTIFIER).isDisplayed()) {
                return;
            }
            if (attempt >= 4) {
                wait.waitForVisible(IDENTIFIER); // throws a clear TimeoutException
            }
            step("Modal did not open after click " + attempt + " - retrying");
            if (attempt == 2) {
                driver.get(HOME_URL);
            }
        }
    }

    public boolean isDoorShown() {
        return wait.isPresentWithin(IDENTIFIER, 5) && driver.findElement(IDENTIFIER).isDisplayed();
    }

    public String heading() {
        return read("heading", text(HEADING));
    }

    public String subline() {
        return read("sub-line", text(SUBLINE));
    }

    public boolean isAppleButtonShown() {
        return check("'Continue with Apple' shown", isShown(APPLE_BUTTON));
    }

    public String appleButtonText() {
        return text(APPLE_BUTTON);
    }

    public boolean isGoogleBlockShown() {
        return check("Google sign-in block shown", isShown(GOOGLE_BUTTON));
    }

    public String identifierPlaceholder() {
        return driver.findElement(IDENTIFIER).getAttribute("placeholder");
    }

    public void typeIdentifier(String value) {
        step("Type '" + value + "' in the email-or-mobile field");
        WebElement field = wait.waitForVisible(IDENTIFIER);
        field.clear();
        field.sendKeys(value);
    }

    public boolean isContinueEnabled() {
        return check("Continue enabled", driver.findElement(CONTINUE).isEnabled());
    }

    public void clickContinue() {
        step("Click Continue");
        clickRobustly(wait.waitForClickable(CONTINUE));
    }

    public String inputMessage() {
        return read("helper/error under the field", text(INPUT_MSG));
    }

    public boolean isPrefix91Shown() {
        return check("+91 prefix shown", isShown(PREFIX_91));
    }

    public String termsLine() {
        return read("terms line", text(TERMS_LINE));
    }

    public boolean termsLinkPresent() {
        return !driver.findElements(By.xpath("//div[@id='login-form-wrapper']//a[normalize-space()='Terms and Conditions']")).isEmpty();
    }

    public boolean isFacebookPresent() {
        return !driver.findElements(By.xpath("//div[@id='login-form-wrapper']//*[self::button or self::a][contains(translate(normalize-space(),'FACEBOOK','facebook'),'facebook')]")).isEmpty();
    }

    public void toggleHelp() {
        step("Click 'Trouble signing in?'");
        clickRobustly(wait.waitForClickable(HELP_TOGGLE));
    }

    public String helpText() {
        wait.waitForVisible(HELP_BOX);
        return read("help text", driver.findElement(HELP_BOX).getText());
    }

    public boolean isDataDrawerLinkShown() {
        return isShown(DATA_DRAWER_OPEN);
    }

    // ------------------------------------------------------------------ OTP screen

    /** Types the identifier at the door, clicks Continue and waits for the "Enter the OTP" screen. */
    public void requestOtpFor(String identifier) {
        typeIdentifier(identifier);
        clickContinue();
        waitForOtpScreen();
    }

    public void waitForOtpScreen() {
        wait.waitUntil(d -> text(HEADING).equals("Enter the OTP") ? Boolean.TRUE : null, 45, "the OTP screen headline");
        wait.waitForVisible(OTP_BOX_1);
    }

    public boolean isOtpScreenShown() {
        return isShown(OTP_BOX_1) && text(HEADING).equals("Enter the OTP");
    }

    public int otpBoxCount() {
        return driver.findElements(By.cssSelector("input[id^='lsm-otp-box-']")).size();
    }

    public String resendLineText() {
        // The block fades in after the boxes: wait until it has text (a hidden element reads as "").
        return read("resend control", wait.waitUntil(d -> {
            String t = text(RESEND).replace('\u00a0', ' ');
            return t.isEmpty() ? null : t;
        }, 8, "the resend control to show text"));
    }

    public boolean isResendEnabled() {
        return driver.findElement(RESEND).isEnabled();
    }

    /** The "Back" button that replaces "Try another way" while the swap field is open. */
    public void clickSwapBack() {
        step("Click 'Back' on the swap field");
        clickRobustly(wait.waitForClickable(By.id("lsm-swap-back")));
        wait.waitForInvisible(By.id("lsm-swap-send"));
    }

    public boolean isTryAnotherWayShown() {
        return isShown(MORE_BUTTON);
    }

    public void openTryAnotherWay() {
        step("Open 'Try another way'");
        clickRobustly(wait.waitForClickable(MORE_BUTTON));
        wait.waitForVisible(MORE_BOX);
    }

    public void closeTryAnotherWay() {
        step("Close 'Try another way'");
        clickRobustly(wait.waitForClickable(MORE_BUTTON));
        wait.waitForInvisible(MORE_BOX);
    }

    public boolean isTryAnotherWayListOpen() {
        return isShown(MORE_BOX);
    }

    /** Visible button labels inside the opened "Try another way" list. */
    public List<String> tryAnotherWayOptions() {
        return read("'Try another way' options", driver.findElements(MORE_BOX_BUTTONS).stream()
                .filter(WebElement::isDisplayed).map(e -> e.getText().trim()).collect(Collectors.toList()));
    }

    public void chooseTryAnotherWay(String label) {
        step("Choose '" + label + "'");
        By option = By.xpath("//div[@id='lsm-more-box']//button[normalize-space()='" + label + "']");
        clickRobustly(wait.waitForClickable(option));
    }

    public boolean isSwapFormShown() {
        return isShown(SWAP_FORM);
    }

    public boolean isSwapMobileFieldShown() {
        return isShown(SWAP_MOBILE);
    }

    public boolean isSwapEmailFieldShown() {
        return isShown(SWAP_EMAIL);
    }

    public void typeSwapMobile(String value) {
        step("Type '" + value + "' in the swap 'Mobile number' field");
        WebElement f = wait.waitForVisible(SWAP_MOBILE);
        f.clear();
        f.sendKeys(value);
    }

    // ------------------------------------------------------------------ triggers (the door opened from different places)

    /** Text of the small block above the headline (newsletter name, "Free fund report", event name...); "" when hidden. */
    public String eyebrow() {
        return read("door eyebrow", text(By.id("lsm-eyebrow")).replace('\u00a0', ' '));
    }

    public String continueLabel() {
        return read("Continue label", text(CONTINUE));
    }

    /** "email" when the door only takes an e-mail address, "text" for e-mail-or-mobile. */
    public String identifierFieldType() {
        return driver.findElement(IDENTIFIER).getAttribute("type");
    }

    /** Opens the door by clicking an element of the page (a newsletter card, a report button, a header link...). */
    public void openDoorFrom(By trigger) {
        step("Open the door from " + trigger);
        WebElement el = wait.waitForClickable(trigger);
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", el);
        try {
            clickRobustly(el);
        } catch (RuntimeException e) {
            step("Normal click failed (" + e.getClass().getSimpleName() + "), using a script click");
        }
        // The centre of a card can be a child link (e.g. "Preview"), so fall back to the page's own click handler on the trigger
        if (!wait.isPresentWithin(By.cssSelector("#login-signup-modal.show"), 4)) {
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("arguments[0].click();", el);
        }
        wait.waitUntil(d -> isShown(HEADING) ? Boolean.TRUE : null, 20, "the door to open from the trigger");
    }

    public void typeSwapEmail(String value) {
        step("Type '" + value + "' in the swap 'Email address' field");
        WebElement f = wait.waitForVisible(SWAP_EMAIL);
        f.clear();
        f.sendKeys(value);
    }

    /** Taps "Continue with Apple" (a normal button in the door). */
    public void clickApple() {
        step("Click 'Continue with Apple'");
        clickRobustly(wait.waitForClickable(APPLE_BUTTON));
    }

    /** Taps "Continue with Google": Google renders its own button inside an iframe, so switch in, click, switch back. */
    public void clickGoogle() {
        step("Click 'Continue with Google' (Google button iframe)");
        for (WebElement frame : driver.findElements(By.cssSelector("iframe[src*='accounts.google.com/gsi/button']"))) {
            if (!frame.isDisplayed()) {
                continue;
            }
            driver.switchTo().frame(frame);
            try {
                driver.findElement(By.cssSelector("div[role='button']")).click();
            } finally {
                driver.switchTo().defaultContent();
            }
            return;
        }
        throw new AssertionError("No visible Google button iframe in the door");
    }

    public void clickSwapSend() {
        step("Click swap 'Send OTP'");
        clickRobustly(wait.waitForClickable(SWAP_SEND));
    }

    public String swapMessage() {
        return read("swap field message", text(SWAP_MSG));
    }

    public void clickChange() {
        step("Click 'Change'");
        clickRobustly(wait.waitForClickable(CHANGE_LINK));
    }

    public void enterOtp(String otp) {
        step("Enter the 6-digit OTP");
        for (int i = 0; i < otp.length(); i++) {
            WebElement box = wait.waitForVisible(By.id("lsm-otp-box-" + (i + 1)));
            box.sendKeys(String.valueOf(otp.charAt(i)));
        }
    }

    public String otpMessage() {
        return read("OTP message", text(OTP_MESSAGE));
    }

    /** Waits until the OTP screen shows any message under the boxes and returns it. */
    public String waitForOtpMessage() {
        return read("OTP message", wait.waitUntil(d -> {
            String t = text(OTP_MESSAGE);
            if (t.isEmpty()) t = toastText();
            return t.isEmpty() ? null : t;
        }, 20, "a message under the OTP boxes or an alert toast"));
    }

    public boolean isSubmitOtpShown() {
        return isShown(SUBMIT_OTP);
    }

    /** True once the header shows the signed-in "Account Menu" avatar. */
    public boolean waitUntilSignedIn(int timeoutSeconds) {
        return wait.isPresentWithin(ACCOUNT_MENU, timeoutSeconds);
    }

    // ------------------------------------------------------------------ Welcome (new account)

    public boolean waitForWelcome() {
        // Creating the account takes 10+ s on QA.
        return wait.isPresentWithin(PICKS_LABEL, 45) && isShown(PICKS_LABEL);
    }

    public String welcomeHeading() {
        return text(HEADING);
    }

    public String picksLabel() {
        return text(PICKS_LABEL);
    }

    public String picksHint() {
        return text(PICKS_HINT);
    }

    public boolean isFirstNameFieldShown() {
        return isShown(FIRST_NAME);
    }

    public void skipWelcome() {
        step("Click 'Skip for now' on Welcome");
        clickRobustly(wait.waitForClickable(WELCOME_SKIP));
    }

    public boolean isWelcomeContinueShown() {
        return isShown(WELCOME_CONTINUE);
    }

    // ------------------------------------------------------------------ modal chrome, OTP boxes, dataLayer

    private static final By CLOSE_BUTTON = By.cssSelector("#login-signup-modal button[data-dismiss='modal'][aria-label='Close']");
    private static final By NL_SWITCHES = By.cssSelector("#login-form-wrapper button[role='switch'][data-code]");
    private static final By NL_OFFERS = By.id("lsm-nl-offers");
    private static final By NL_WHATSAPP = By.id("lsm-nl-wa");
    private static final By NL_SUBSCRIBE = By.id("lsm-nl-continue");
    private static final By NL_NOT_NOW = By.id("lsm-nl-skip");
    private static final By NL_MESSAGE = By.id("lsm-nl-msg");
    private static final By NL_EMAIL = By.id("lsm-nl-email");
    private static final By PICK_CARDS = By.cssSelector("#login-form-wrapper button[role='checkbox'][data-pick]");

    public boolean isCloseButtonShown() {
        return isShown(CLOSE_BUTTON);
    }

    public void closeModal() {
        step("Click the modal close button");
        clickRobustly(wait.waitForClickable(CLOSE_BUTTON));
        wait.waitForInvisible(IDENTIFIER);
    }

    /** True while the sign-in modal is on screen. */
    public boolean isModalOpen() {
        return isShown(HEADING);
    }

    /** Everything the reader can read in the modal right now (for copy checks). */
    public String modalText() {
        List<WebElement> w = driver.findElements(By.id("login-form-wrapper"));
        return w.isEmpty() ? "" : w.get(0).getText().replace('\u00a0', ' ');
    }

    public String focusedElementId() {
        Object id = ((org.openqa.selenium.JavascriptExecutor) driver)
                .executeScript("return document.activeElement ? (document.activeElement.id || document.activeElement.tagName) : ''");
        return String.valueOf(id);
    }

    public void pressBackspaceInFocusedBox() {
        driver.switchTo().activeElement().sendKeys(org.openqa.selenium.Keys.BACK_SPACE);
    }

    public void pressEnterInFocusedBox() {
        driver.switchTo().activeElement().sendKeys(org.openqa.selenium.Keys.ENTER);
    }

    public void typeInFirstOtpBox(String digits) {
        step("Type '" + digits + "' into the first OTP box (auto-advance)");
        WebElement first = wait.waitForVisible(OTP_BOX_1);
        first.click();
        first.sendKeys(digits);
    }

    /** Pastes text into the first box with a real ClipboardEvent, the way a reader pastes a code. */
    public void pasteIntoFirstOtpBox(String text) {
        step("Paste '" + text + "' into the first OTP box");
        WebElement first = wait.waitForVisible(OTP_BOX_1);
        first.click();
        ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "var el=arguments[0]; var dt=new DataTransfer(); dt.setData('text/plain', arguments[1]);"
                + "el.dispatchEvent(new ClipboardEvent('paste',{clipboardData:dt,bubbles:true,cancelable:true}));", first, text);
    }

    public String otpBoxValues() {
        StringBuilder sb = new StringBuilder();
        for (WebElement e : driver.findElements(By.cssSelector("input[id^='lsm-otp-box-']"))) {
            sb.append(e.getAttribute("value"));
        }
        return sb.toString();
    }

    public boolean areOtpBoxesDisabled() {
        List<WebElement> boxes = driver.findElements(By.cssSelector("input[id^='lsm-otp-box-']"));
        return !boxes.isEmpty() && boxes.stream().allMatch(b -> !b.isEnabled());
    }

    public void clickResend() {
        step("Click 'Resend OTP'");
        clickRobustly(wait.waitForClickable(RESEND));
    }

    /**
     * Names of everything the page reported to window.dataLayer: the "event" of each entry plus, for the page's
     * generic "eventTracking" entries, the eventAction (e.g. "try-another-way-click"). QA reports through
     * eventTracking, not through the PRD's event names, so both forms are collected.
     */
    @SuppressWarnings("unchecked")
    public List<String> dataLayerEvents() {
        Object r = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "var out=[]; try{out=JSON.parse(sessionStorage.getItem('__lsDl')||'[]');}catch(x){out=[];}"
                        + " (window.dataLayer||[]).forEach(function(e){ if(!e) return; [e.event,e.eventAction,e.event_name].forEach(function(v){"
                        + " if(v && out.indexOf(String(v))<0) out.push(String(v)); }); }); return out;");
        return (List<String>) r;
    }

    // ------------------------------------------------------------------ persistent recorder (survives page reloads)

    /** Runs on every new document: copies new dataLayer entries and every text added to the page into sessionStorage,
     *  so events and short-lived toasts survive the reload QA does after sign-in. */
    private static final String RECORDER_JS =
            "(function(){try{var K1='__lsDl',K2='__lsTxt';"
          + "function g(k){try{return JSON.parse(sessionStorage.getItem(k)||'[]');}catch(e){return [];}}"
          + "function p(k,v){try{var a=g(k);a.push(v);if(a.length>400)a=a.slice(-400);sessionStorage.setItem(k,JSON.stringify(a));}catch(e){}}"
          + "var seen=0;setInterval(function(){var dl=window.dataLayer;if(!dl)return;for(;seen<dl.length;seen++){var e=dl[seen];if(!e)continue;"
          + "if(e.event)p(K1,String(e.event));if(e.eventAction)p(K1,String(e.eventAction));if(e.event_name)p(K1,String(e.event_name));}},50);"
          + "new MutationObserver(function(ms){ms.forEach(function(m){m.addedNodes.forEach(function(n){var t=(n.innerText||n.textContent||'').trim();"
          + "if(t&&t.length<300)p(K2,t.replace(/\\u00a0/g,' '));});});}).observe(document,{childList:true,subtree:true});}catch(e){}})();";

    /** Installs the recorder for every document this browser opens (Chrome only; silently skipped elsewhere). */
    public void installRecorder() {
        try {
            ((org.openqa.selenium.chromium.HasCdp) driver).executeCdpCommand("Page.addScriptToEvaluateOnNewDocument",
                    java.util.Map.of("source", RECORDER_JS));
        } catch (RuntimeException e) {
            step("Recorder not installed (" + e.getClass().getSimpleName() + "): events/toasts are read from the live page only");
        }
    }

    /** Forget what was recorded so far (call when a new reader starts). */
    public void resetRecorder() {
        try {
            ((org.openqa.selenium.JavascriptExecutor) driver).executeScript("sessionStorage.removeItem('__lsDl');sessionStorage.removeItem('__lsTxt');");
        } catch (RuntimeException ignored) { }
    }

    /** Every text that appeared on the page since the last reset (toasts included), joined with " | ". */
    public String recordedText() {
        try {
            Object r = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                    "try{return JSON.parse(sessionStorage.getItem('__lsTxt')||'[]').join(' | ');}catch(e){return '';}");
            return String.valueOf(r).replace('\u00a0', ' ');
        } catch (RuntimeException e) {
            return "";
        }
    }

    /** The old-style alert toast QA shows for some OTP messages (e.g. after Resend); "" when none. */
    public String toastText() {
        Object r = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "return [].slice.call(document.querySelectorAll('.vr-alert-container')).map(function(e){return e.innerText.trim();}).filter(Boolean).join(' | ');");
        return String.valueOf(r).replace('\u00a0', ' ');
    }

    /** The whole dataLayer as JSON text (to check it never carries an email address or number). */
    public String dataLayerJson() {
        Object r = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "try { return JSON.stringify(window.dataLayer||[]); } catch (e) { return ''; }");
        return String.valueOf(r);
    }

    /**
     * True when the dataLayer carries the PRD event name OR one of the QA equivalents. QA reports analytics as
     * {event:'eventTracking', eventAction:'welcome-skip'} rather than the PRD's snake_case names, so a check passes on
     * the PRD name, an exact QA action, or (for the alias given as "~word") any QA action containing that word.
     */
    public boolean eventSeen(String prdName, String... qaAliases) {
        List<String> events = dataLayerEvents();
        if (events.contains(prdName)) return true;
        for (String a : qaAliases) {
            if (a.startsWith("~")) {
                String w = a.substring(1).toLowerCase();
                if (events.stream().anyMatch(e -> e.toLowerCase().contains(w))) return true;
            } else if (events.contains(a)) return true;
        }
        return false;
    }

    /** JSON of the newest dataLayer entry whose event OR eventAction equals the name ("" when none). */
    public String dataLayerEntryAny(String name) {
        Object r = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "var dl=window.dataLayer||[]; for (var i=dl.length-1;i>=0;i--){ var e=dl[i]; if (e && (e.event===arguments[0]||e.eventAction===arguments[0])) { try { return JSON.stringify(e); } catch(x) { return '{}'; } } } return '';", name);
        return String.valueOf(r);
    }

    /** JSON of the newest dataLayer entry whose "event" equals the given name, or "" when none was pushed. */
    public String dataLayerEntry(String event) {
        Object r = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "var dl=window.dataLayer||[]; for (var i=dl.length-1;i>=0;i--){ if (dl[i] && dl[i].event===arguments[0]) { try { return JSON.stringify(dl[i]); } catch(e) { return '{}'; } } } return '';", event);
        return String.valueOf(r);
    }

    // ------------------------------------------------------------------ Welcome cards

    public List<String> welcomeCardTitles() {
        return driver.findElements(PICK_CARDS).stream().map(e -> e.getText().trim().split("\\R")[0]).collect(Collectors.toList());
    }

    public void togglePick(String key) {
        step("Toggle Welcome card '" + key + "'");
        clickRobustly(wait.waitForClickable(By.cssSelector("#login-form-wrapper button[role='checkbox'][data-pick='" + key + "']")));
    }

    public boolean isPickChecked(String key) {
        return "true".equals(driver.findElement(By.cssSelector("#login-form-wrapper button[role='checkbox'][data-pick='" + key + "']"))
                .getAttribute("aria-checked"));
    }

    public void typeFirstName(String name) {
        WebElement f = wait.waitForVisible(FIRST_NAME);
        f.clear();
        f.sendKeys(name);
    }

    public void clickWelcomeContinue() {
        step("Click 'Continue' on Welcome");
        clickRobustly(wait.waitForClickable(WELCOME_CONTINUE));
    }

    // ------------------------------------------------------------------ Newsletters page

    public boolean waitForNewslettersPage() {
        return wait.isPresentWithin(NL_SUBSCRIBE, 20) && isShown(NL_SUBSCRIBE);
    }

    public List<String> newsletterCodes() {
        return driver.findElements(NL_SWITCHES).stream().map(e -> e.getAttribute("data-code")).collect(Collectors.toList());
    }

    public boolean isNewsletterOn(String code) {
        return "true".equals(driver.findElement(By.cssSelector("#login-form-wrapper button[role='switch'][data-code='" + code + "']"))
                .getAttribute("aria-checked"));
    }

    public void toggleNewsletter(String code) {
        step("Toggle newsletter '" + code + "'");
        clickRobustly(wait.waitForClickable(By.cssSelector("#login-form-wrapper button[role='switch'][data-code='" + code + "']")));
    }

    public boolean isOffersChecked() {
        return driver.findElement(NL_OFFERS).isSelected();
    }

    public boolean isWhatsappBoxShown() {
        return isShown(NL_WHATSAPP);
    }

    public boolean isNewsletterEmailFieldShown() {
        return isShown(NL_EMAIL);
    }

    public void clickSubscribe() {
        step("Click 'Subscribe'");
        clickRobustly(wait.waitForClickable(NL_SUBSCRIBE));
    }

    public void clickNotNow() {
        step("Click 'Not now'");
        clickRobustly(wait.waitForClickable(NL_NOT_NOW));
    }

    public String newsletterMessage() {
        return read("newsletter message", text(NL_MESSAGE));
    }

    // ------------------------------------------------------------------ small door extras

    private static final By DRAWER_CLOSE = By.id("lsm-drawer-close");

    public void openDataNotice() {
        step("Click 'How we handle your data'");
        clickRobustly(wait.waitForClickable(DATA_DRAWER_OPEN));
        wait.waitForVisible(DRAWER_CLOSE);
    }

    public boolean isDataNoticeShown() {
        return isShown(DRAWER_CLOSE);
    }

    /** Text of the opened data notice (the drawer that holds the Back control). */
    public String dataNoticeText() {
        List<WebElement> found = driver.findElements(DRAWER_CLOSE);
        if (found.isEmpty()) return "";
        Object t = ((org.openqa.selenium.JavascriptExecutor) driver).executeScript(
                "var e=arguments[0]; while(e && e.parentElement && e.parentElement.id!=='login-form-wrapper' && e.innerText.length<200) e=e.parentElement; return e.innerText;", found.get(0));
        return String.valueOf(t);
    }

    public void clickDataNoticeBack() {
        clickRobustly(wait.waitForClickable(DRAWER_CLOSE));
    }

    public void pressEscape() {
        driver.switchTo().activeElement().sendKeys(org.openqa.selenium.Keys.ESCAPE);
    }

    public boolean isHelpExpanded() {
        return "true".equals(driver.findElement(HELP_TOGGLE).getAttribute("aria-expanded"));
    }

    public int helpLineCount() {
        return driver.findElements(By.cssSelector("#lsm-help-box > li")).size();
    }

    public boolean isTermsLinkOpeningNewTab() {
        WebElement a = driver.findElement(By.xpath("//div[@id='login-form-wrapper']//a[normalize-space()='Terms and Conditions']"));
        return "_blank".equals(a.getAttribute("target"));
    }

    public String termsHref() {
        return driver.findElement(By.xpath("//div[@id='login-form-wrapper']//a[normalize-space()='Terms and Conditions']")).getAttribute("href");
    }

    // ------------------------------------------------------------------ helpers

    private String text(By locator) {
        List<WebElement> found = driver.findElements(locator);
        return found.isEmpty() ? "" : found.get(0).getText().trim();
    }

    private boolean isShown(By locator) {
        List<WebElement> found = driver.findElements(locator);
        return !found.isEmpty() && found.get(0).isDisplayed();
    }

    /** Needed by the test for explicit waits that are not page-specific. */
    public WaitUtils waits() {
        return wait;
    }
}
