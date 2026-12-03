package com.vro.rfc.pages;

import com.vro.rfc.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.Select;

import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * My Investments > Uploads > NPS tab, "Import from NSDL" (Protean) widget.
 * RFC #36944 - NPS Import correction. KFintech widget is out of scope.
 *
 * All locators were verified live with Playwright on advisorqa2 (2026-11-30, match count = 1,
 * desktop 1366 and mobile 375) - see docs/RFCs/NPSFile Uploads/locators.md. The NSDL widget has
 * stable ids, so no class-based selectors are used here.
 */
public class NpsUploadPage extends BasePage {

    /** Overridable with -Dnps.upload.url=... (label defaults to this account's investor, see NpsPortfolioPage.labelId()). */
    public static String url() {
        return System.getProperty("nps.upload.url", ConfigReader.getProperty("nps.upload.url",
                "https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&label-ids="
                        + NpsPortfolioPage.labelId()));
    }

    /** Terminal values of data-upload-status seen live: SUCCESS, PARTIAL, FAILED. */
    public static final Set<String> TERMINAL_STATUSES = Set.of("SUCCESS", "PARTIAL", "FAILED");

    /** Imports are asynchronous (seen: 1 to 2.5 minutes for a 3 KB file, once above 4 minutes). Limit: 8 minutes. */
    public static final int IMPORT_TIMEOUT_SECONDS = 480;

    /** Status is polled every 5 seconds (no fixed sleeps). */
    public static final int IMPORT_POLL_SECONDS = 5;

    private static final By CRA_SELECT = By.id("nps-cra-select");
    private static final By NSDL_WIDGET = By.id("nps-cra-protean");
    private static final By DROPZONE = By.id("nps-pro-dz");
    private static final By FILE_INPUT = By.id("nps-pro-input");
    private static final By UPLOAD_BUTTON = By.id("nps-pro-btn");
    private static final By FILE_NAME = By.id("nps-pro-name");
    private static final By FAIL_MESSAGE = By.id("nps-pro-fail-msg");
    private static final By SUCCESS_BLOCK = By.id("nps-success-block");
    // data-upload-status cards live inside the slot; id = progress_file_id-<fileId>
    // TODO: data-testid requested (status card has only an id + data-upload-status today)
    private static final By STATUS_CARDS = By.cssSelector("#upload-slot-nps [data-upload-status]");

    private final String label;

    public NpsUploadPage(WebDriver driver) {
        this(driver, NpsPortfolioPage.labelId());
    }

    /** Page object bound to one investor (label); used for the clean investor of the POP-to-GS tests. */
    public NpsUploadPage(WebDriver driver, String labelId) {
        super(driver);
        this.label = labelId;
    }

    public void open() {
        String target = label.equals(NpsPortfolioPage.labelId()) ? url()
                : "https://advisorqa2.valueresearch.in/my-investments/uploads/?tab=nps&label-ids=" + label;
        step("Open NPS upload page: " + target);
        driver.get(target);
    }

    /** True when the page redirected away (logged out / not authenticated on this host). */
    public boolean isRedirectedToSubscribe() {
        return driver.getCurrentUrl().contains("/fund-advisor/subscribe/");
    }

    /**
     * The NPS tab content is loaded by AJAX. Waits up to 30 s, reloads once and waits again. When the dropdown
     * is still missing, saves a screenshot and the page source to the screenshots folder and logs a diagnosis
     * (visibility / opacity chain, readyState, document visibility, open modals, investor shown) so the real
     * cause - slow load, faded panel, popup, error page, other page - can be read from the report.
     */
    public boolean isCraSelectVisible() {
        boolean visible = wait.isPresentWithin(CRA_SELECT, 30);
        if (!visible) {
            step("CRA dropdown not visible after 30 s - reloading the page once");
            driver.navigate().refresh();
            visible = wait.isPresentWithin(CRA_SELECT, 30);
        }
        if (!visible) {
            diagnoseMissingDropdown();
        }
        return check("CRA dropdown visible", visible);
    }

    private void diagnoseMissingDropdown() {
        String stamp = new java.text.SimpleDateFormat("yyyyMMdd_HHmmss").format(new java.util.Date());
        try {
            String png = com.vro.rfc.utils.ScreenshotUtils.capture(driver, "NpsUploadPage", "craDropdownMissing");
            step("Screenshot saved: " + png);
            java.nio.file.Path html = java.nio.file.Paths.get(com.vro.rfc.constants.FrameworkConstants.SCREENSHOT_DIR,
                    "NpsUploadPage_craDropdownMissing_" + stamp + ".html");
            java.nio.file.Files.createDirectories(html.getParent());
            java.nio.file.Files.writeString(html, driver.getPageSource());
            step("Page source saved: " + html);
        } catch (Exception e) {
            step("Could not save screenshot/page source: " + e);
        }
        Object diag = ((JavascriptExecutor) driver).executeScript(
                "var s = document.getElementById('nps-cra-select');"
                        + "var info = {url: location.pathname + location.search, title: document.title, readyState: document.readyState,"
                        + " documentHidden: document.hidden, visibility: document.visibilityState,"
                        + " selectPresent: !!s, investor: ((document.querySelector('.person-trigger') || {}).innerText || '').replace(/\\s+/g, ' ').trim(),"
                        + " openModals: document.querySelectorAll('.modal.show').length, bodyStart: document.body.innerText.replace(/\\s+/g, ' ').substring(0, 160)};"
                        + "if (s) { var op = 1, e = s, chain = []; while (e && e.nodeType === 1) { var cs = getComputedStyle(e);"
                        + " op = op * parseFloat(cs.opacity); if (cs.display === 'none' || cs.visibility === 'hidden' || parseFloat(cs.opacity) < 1)"
                        + " chain.push(e.tagName + '#' + e.id + '.' + String(e.className).substring(0, 30) + ' display=' + cs.display + ' visibility=' + cs.visibility + ' opacity=' + cs.opacity);"
                        + " e = e.parentElement; } info.effectiveOpacity = op; info.hiddenAncestors = chain.slice(0, 5);"
                        + " var r = s.getBoundingClientRect(); info.rect = [Math.round(r.x), Math.round(r.y), Math.round(r.width), Math.round(r.height)]; }"
                        + "return JSON.stringify(info);");
        step("CRA dropdown missing - diagnosis: " + diag);
    }

    public void selectNsdl() {
        step("Select 'Import from NSDL'");
        // The dropdown can be re-rendered right after page load: re-find it on every attempt.
        wait.waitUntil(d -> {
            try {
                new Select(d.findElement(CRA_SELECT)).selectByVisibleText("Import from NSDL");
                return Boolean.TRUE;
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 20, 1, "could not select 'Import from NSDL'");
        wait.waitForVisible(NSDL_WIDGET);
    }

    public boolean isNsdlWidgetVisible() {
        return check("NSDL widget visible", wait.isPresentWithin(NSDL_WIDGET, 5));
    }

    public boolean isDropzoneVisible() {
        return check("NSDL dropzone visible", wait.isPresentWithin(DROPZONE, 5));
    }

    public boolean isUploadButtonEnabled() {
        return read("upload button enabled", driver.findElement(UPLOAD_BUTTON).isEnabled());
    }

    public String fileInputAccept() {
        return read("file input accept", driver.findElement(FILE_INPUT).getAttribute("accept"));
    }

    /** The input is hidden, sendKeys with an absolute path works without opening a native chooser. */
    public void chooseFile(Path file) {
        step("Choose file: " + file.getFileName());
        driver.findElement(FILE_INPUT).sendKeys(file.toAbsolutePath().toString());
        wait.waitForVisible(FILE_NAME);
    }

    public String chosenFileName() {
        return read("chosen file name", driver.findElement(FILE_NAME).getText().trim());
    }

    public void clickUpload() {
        step("Click 'Upload NSDL XLS'");
        WebElement button = wait.waitForClickable(UPLOAD_BUTTON);
        // Root cause of the earlier ElementClickIntercepted: the page is still re-laying out after a file is
        // chosen (the file row appears above the button), so the click point moves. Wait for a stable position.
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", button);
        waitUntilPositionStable(button);
        try {
            button.click();
        } catch (ElementClickInterceptedException e) {
            // Identify the culprit (ChromeDriver does not name it) so it can be fixed at the source.
            Object covering = ((JavascriptExecutor) driver).executeScript(
                    "var r = arguments[0].getBoundingClientRect();"
                            + "var t = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2);"
                            + "if (!t || t === arguments[0] || arguments[0].contains(t)) return 'none (button itself)';"
                            + "return t.tagName + '#' + t.id + '.' + t.className + ' text=[' + (t.innerText || '').trim().substring(0, 60)"
                            + " + '] position=' + getComputedStyle(t).position + ' viewport=' + innerWidth + 'x' + innerHeight;",
                    button);
            step("Upload click intercepted by: " + covering);
            // The JS click is only a fallback and only for a button that is really usable.
            if (button.isDisplayed() && button.isEnabled()) {
                step("Button is displayed and enabled - falling back to JS click");
                ((JavascriptExecutor) driver).executeScript("arguments[0].click();", button);
            } else {
                throw e;
            }
        }
    }

    /** Returns once the element's rectangle is identical on two consecutive 1 s polls (layout has settled). */
    private void waitUntilPositionStable(WebElement element) {
        String[] previous = {null};
        wait.waitUntil(d -> {
            org.openqa.selenium.Rectangle r;
            try {
                r = element.getRect();
            } catch (StaleElementReferenceException e) {
                previous[0] = null;
                return null;
            }
            String now = r.getX() + "," + r.getY() + "," + r.getWidth() + "," + r.getHeight();
            boolean stable = now.equals(previous[0]);
            previous[0] = now;
            return stable ? now : null;
        }, 10, 1, "upload button position never settled");
    }

    /**
     * Ids of status cards currently on the page, taken BEFORE an upload so old history cards are ignored.
     * The card history is rendered asynchronously after page load, so this waits until at least one card is
     * present AND the set of ids is unchanged across two consecutive polls (an empty set can be "stable" simply
     * because the history has not loaded yet, which made an old card look like the new import: imports reported
     * finished after 1 s and 6 s). If no card ever appears within 30 s the account has no history and the empty
     * set is returned.
     */
    public Set<String> existingStatusCardIds() {
        Set<String>[] previous = new Set[]{null};
        try {
            return wait.waitUntil(d -> {
                try {
                    Set<String> current = new HashSet<>();
                    for (WebElement card : d.findElements(STATUS_CARDS)) {
                        current.add(card.getAttribute("id"));
                    }
                    boolean stable = !current.isEmpty() && current.equals(previous[0]);
                    previous[0] = current;
                    return stable ? current : null;
                } catch (StaleElementReferenceException e) {
                    previous[0] = null; // cards are re-rendered while the history loads
                    return null;
                }
            }, 30, "status card history did not settle");
        } catch (org.openqa.selenium.TimeoutException e) {
            Set<String> current = new HashSet<>();
            for (WebElement card : driver.findElements(STATUS_CARDS)) {
                current.add(card.getAttribute("id"));
            }
            step("No status card history found after 30 s (" + current.size() + " cards) - continuing with that set");
            return current;
        }
    }

    private static long cardNumber(String id) {
        try {
            return Long.parseLong(id.replace("progress_file_id-", ""));
        } catch (NumberFormatException e) {
            return -1L;
        }
    }

    /**
     * Polls (no Thread.sleep) until a NEW status card (id not in {@code knownCardIds}) reaches a
     * terminal status, up to 8 minutes. Returns SUCCESS / PARTIAL / FAILED.
     */
    public String waitForImportResult(Set<String> knownCardIds) {
        step("Waiting up to " + IMPORT_TIMEOUT_SECONDS + "s for the import to finish (polling every " + IMPORT_POLL_SECONDS + "s)");
        long start = System.currentTimeMillis();
        // Import ids only grow: a card that is not newer than the newest known card is old history that loaded late.
        long newestKnown = knownCardIds.stream().mapToLong(NpsUploadPage::cardNumber).max().orElse(-1L);
        String status;
        try {
            status = wait.waitUntil(d -> {
                try {
                    List<WebElement> cards = d.findElements(STATUS_CARDS);
                    for (WebElement card : cards) {
                        if (knownCardIds.contains(card.getAttribute("id")) || cardNumber(card.getAttribute("id")) <= newestKnown) {
                            continue;
                        }
                        String s = card.getAttribute("data-upload-status");
                        if (s != null && TERMINAL_STATUSES.contains(s)) {
                            return s;
                        }
                    }
                    return null;
                } catch (StaleElementReferenceException e) {
                    return null; // card re-rendered while polling; read again on the next poll
                }
            }, IMPORT_TIMEOUT_SECONDS, IMPORT_POLL_SECONDS,
                    "import did not reach SUCCESS/PARTIAL/FAILED in " + IMPORT_TIMEOUT_SECONDS + "s");
        } catch (org.openqa.selenium.TimeoutException e) {
            // Observation to be logged in bugs.md ("slow import"): import id and elapsed time.
            step("SLOW IMPORT: import id " + newestImportId(knownCardIds) + " still not finished after "
                    + (System.currentTimeMillis() - start) / 1000 + "s (limit " + IMPORT_TIMEOUT_SECONDS + "s)");
            throw e;
        }
        long seconds = (System.currentTimeMillis() - start) / 1000;
        if (seconds > 240) {
            step("SLOW IMPORT: import id " + newestImportId(knownCardIds) + " took " + seconds + "s");
        }
        return read("import status", status);
    }

    /** Import id of the newest card that is not in knownCardIds (progress_file_id-NNNN -> NNNN). */
    public String newestImportId(Set<String> knownCardIds) {
        try {
            for (WebElement card : driver.findElements(STATUS_CARDS)) {
                String id = card.getAttribute("id");
                if (!knownCardIds.contains(id)) {
                    return read("import id", id.replace("progress_file_id-", ""));
                }
            }
        } catch (StaleElementReferenceException e) {
            return "unknown (page re-rendering)";
        }
        return null;
    }

    public boolean isFailBlockVisible() {
        return check("inline upload-failed block visible", wait.isPresentWithin(FAIL_MESSAGE, 30));
    }

    public String failMessage() {
        return read("inline failure message", driver.findElement(FAIL_MESSAGE).getText().trim());
    }

    /** Short check (3 s) - used for "must NOT be shown" assertions so a negative check does not burn 30 s. */
    public boolean isSuccessBlockVisible() {
        return check("inline success block visible", wait.isPresentWithin(SUCCESS_BLOCK, 3));
    }

    /** Raw geometry used by the mobile check: {x, right} of an element in CSS px. */
    public int[] horizontalExtent(By locator) {
        WebElement e = driver.findElement(locator);
        int x = e.getLocation().getX();
        return new int[]{x, x + e.getSize().getWidth()};
    }

    public static By dropzoneLocator() {
        return DROPZONE;
    }

    public static By uploadButtonLocator() {
        return UPLOAD_BUTTON;
    }

    public static By craSelectLocator() {
        return CRA_SELECT;
    }

    public static By nsdlWidgetLocator() {
        return NSDL_WIDGET;
    }

    /**
     * For files the server should refuse (empty, corrupt): returns as soon as EITHER the inline error text appears
     * ("INLINE:<message>") OR a new status card reaches a terminal status ("CARD:<status>"). Polls every 3 s.
     */
    public String waitForRejectionOrFailedImport(Set<String> knownCardIds, int timeoutSeconds) {
        long newestKnown = knownCardIds.stream().mapToLong(NpsUploadPage::cardNumber).max().orElse(-1L);
        String outcome = wait.waitUntil(d -> {
            try {
                List<WebElement> msg = d.findElements(FAIL_MESSAGE);
                if (!msg.isEmpty() && msg.get(0).isDisplayed() && !msg.get(0).getText().trim().isEmpty()) {
                    return "INLINE:" + msg.get(0).getText().trim();
                }
                for (WebElement card : d.findElements(STATUS_CARDS)) {
                    String id = card.getAttribute("id");
                    String s = card.getAttribute("data-upload-status");
                    if (!knownCardIds.contains(id) && cardNumber(id) > newestKnown && s != null && TERMINAL_STATUSES.contains(s)) {
                        return "CARD:" + s;
                    }
                }
                return null;
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, timeoutSeconds, 3, "neither an inline error nor a finished import card appeared in " + timeoutSeconds + "s");
        return read("upload outcome", outcome);
    }
}
