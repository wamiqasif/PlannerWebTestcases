package com.vro.rfc.pages;

import com.vro.rfc.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Verification side of the NPS import: Portfolio > Overview (NPS holdings table) and the
 * View/Edit Transactions page of one holding, plus holding removal for test cleanup.
 *
 * Locators verified live with Playwright on advisorqa2 (2026-11-30). The table and the row
 * action links have ids / data-* attributes; the cells inside rows do not.
 * TODO: data-testid requested for holding rows (name / units / cost cells) and transaction rows.
 *
 * IMPORTANT (seen live): when an import hits a scheme the account already holds, the Overview
 * MERGES the old and new holding into ONE row whose data-holding-ids is "oldId,newId". The row's
 * own Remove action therefore must never be used for cleanup (it could delete pre-existing data).
 * Cleanup deletes a single holding id through that holding's own transactions page instead.
 */
public class NpsPortfolioPage extends BasePage {

    private static final String OVERVIEW_URL = "https://advisorqa2.valueresearch.in/my-investments/overview/";

    private static final By NPS_TABLE = By.id("overview-nps-table");
    private static final By NPS_ROWS = By.cssSelector("#overview-nps-table tbody tr");
    // Hidden action links sit inside each row; the attribute may hold several ids "a,b" for merged rows.
    private static final By NPS_DELETE_LINKS =
            By.cssSelector("#overview-nps-table a.action[data-action-type='del-hold'][data-holding-type='nps']");
    private static final By TXN_ROWS = By.cssSelector("#DataTables_Table_0 tbody tr");
    // "Delete investment" button on a holding's own transactions page (acts on that single holding id).
    // TODO: data-testid requested (located by its data-href target today)
    private static final By DELETE_INVESTMENT_BUTTON = By.cssSelector("button[data-href*='/my-investments/delete-in']");
    private static final By DELETE_INVESTMENT_CONFIRM = By.id("btn-delete-investment");
    // Header "All-Time Returns" (value is the h3 next to the label; verified live 2026-12-01). The visible text is
    // upper-cased by CSS, the DOM text is "All-Time Returns".
    private static final By HEADER_ALL_TIME_RETURNS = By.xpath(
            "//main//div[contains(concat(' ',normalize-space(@class),' '),' detail ')][p[normalize-space()='All-Time Returns']]/h3");
    // NPS table total row: tfoot, 7th cell = "Total Return" (value, then "--" for % p.a.)
    private static final By NPS_TOTAL_RETURN_CELL = By.cssSelector("#overview-nps-table tfoot tr td:nth-child(7)");
    // Portfolio settings modal (always in the DOM, never opened visibly by this page object).
    // Radio "Display investments" / "Hide investments" = whether fully sold investments are listed.
    private static final By SETTINGS_MODAL = By.id("setting_modal__section");
    private static final By DISPLAY_SOLD_RADIO = By.id("display-investments-show");

    private final String label;

    public NpsPortfolioPage(WebDriver driver) {
        this(driver, labelId());
    }

    /** Page object bound to one investor (label). */
    public NpsPortfolioPage(WebDriver driver, String labelId) {
        super(driver);
        this.label = labelId;
    }

    public static String overviewUrl() {
        // Explicit label: the account remembers the last selected investor, so a bare Overview URL may
        // show a different investor's holdings and break the before/after holding diff used for cleanup.
        return System.getProperty("nps.overview.url", ConfigReader.getProperty("nps.overview.url",
                OVERVIEW_URL + "?label-ids=" + labelId()));
    }

    /**
     * Label (investor) the imports go to. The label id in notes.md (89660240) belongs to another
     * account; the suite account's own investor "Wamiq Azeem Asif" is 89660276.
     * Override with -Dnps.label.id=... or nps.label.id in config.properties.
     */
    public static String labelId() {
        return System.getProperty("nps.label.id", ConfigReader.getProperty("nps.label.id", "89660276"));
    }

    public void openOverview() {
        step("Open Portfolio > Overview (label " + label + ")");
        driver.get(label.equals(labelId()) ? overviewUrl() : OVERVIEW_URL + "?label-ids=" + label);
    }

    /**
     * The NPS table is lazy-loaded and absent when the portfolio has no NPS at all, so "not there"
     * is a valid outcome here (returns false) rather than an error.
     */
    public boolean waitForNpsTable() {
        return check("NPS holdings table present", wait.isPresentWithin(NPS_TABLE, 20));
    }

    /** Visible text of every NPS row on Overview (name, PRAN, price, cost, value, units). */
    public List<String> overviewRowTexts() {
        if (!waitForNpsTable()) {
            return new ArrayList<>();
        }
        // The table is a DataTable that redraws; re-read when a row goes stale.
        return wait.waitUntil(d -> {
            try {
                List<String> rows = new ArrayList<>();
                for (WebElement row : d.findElements(NPS_ROWS)) {
                    rows.add(row.getText().replaceAll("\\s+", " ").trim());
                }
                return rows;
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 15, "NPS overview rows kept going stale");
    }

    /** Individual holding ids on Overview (merged rows "a,b" are split into a and b). */
    public List<String> currentHoldingIds() {
        if (!waitForNpsTable()) {
            return new ArrayList<>();
        }
        return wait.waitUntil(d -> {
            try {
                Set<String> ids = new LinkedHashSet<>();
                for (WebElement link : d.findElements(NPS_DELETE_LINKS)) {
                    for (String id : link.getAttribute("data-holding-ids").split(",")) {
                        ids.add(id.trim());
                    }
                }
                return new ArrayList<>(ids);
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 15, "NPS holding links kept going stale");
    }

    /**
     * Holding ids (individual) of all Overview rows whose text contains {@code text}, for example "POP".
     */
    public List<String> holdingIdsOfRowsContaining(String text) {
        if (!waitForNpsTable()) {
            return new ArrayList<>();
        }
        return wait.waitUntil(d -> {
            try {
                Set<String> ids = new LinkedHashSet<>();
                for (WebElement row : d.findElements(NPS_ROWS)) {
                    if (row.getText().contains(text)) {
                        for (WebElement link : row.findElements(NPS_DELETE_LINKS_IN_ROW)) {
                            for (String id : link.getAttribute("data-holding-ids").split(",")) {
                                ids.add(id.trim());
                            }
                        }
                    }
                }
                return new ArrayList<>(ids);
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 15, "NPS rows kept going stale");
    }

    private static final By NPS_DELETE_LINKS_IN_ROW =
            By.cssSelector("a.action[data-action-type='del-hold'][data-holding-type='nps']");

    /** True when the account setting "Display investments" (fully sold investments listed) is ON. */
    public boolean isFullySoldDisplayed() {
        openOverview();
        wait.waitUntil(d -> d.findElements(SETTINGS_MODAL).isEmpty() ? null : Boolean.TRUE, 20, "settings modal not in DOM");
        return read("Display investments (fully sold) setting", driver.findElement(DISPLAY_SOLD_RADIO).isSelected());
    }

    /**
     * Switches the account setting "Display investments" (list fully sold investments) and verifies it
     * persisted. The settings modal is not opened visibly; the radio and the submit button are driven
     * through JS (their form does a normal POST followed by a full page reload, which is awaited via
     * staleness of the old page). Callers must restore the original value in a finally block.
     */
    public void setFullySoldDisplayed(boolean display) {
        if (isFullySoldDisplayed() == display) {
            return;
        }
        step("Set 'Display investments' (fully sold) to " + (display ? "Display" : "Hide"));
        WebElement oldPage = driver.findElement(By.tagName("html"));
        ((JavascriptExecutor) driver).executeScript(
                "var r = document.getElementById(arguments[0]); r.checked = true; r.click();"
                        + "document.getElementById('port-setting-submit').click();",
                display ? "display-investments-show" : "display-investments-hide");
        wait.waitUntil(d -> {
            try {
                oldPage.isEnabled();
                return null;
            } catch (StaleElementReferenceException e) {
                return Boolean.TRUE;
            }
        }, 20, 1, "page did not reload after saving the settings");
        if (isFullySoldDisplayed() != display) {
            throw new IllegalStateException("Setting 'Display investments' did not persist as " + display);
        }
    }

    private void openTransactions(String holdingId) {
        driver.get("https://advisorqa2.valueresearch.in/my-investments/view-edit-transactions?label-ids="
                + label + "&nps-holding-id=" + holdingId);
        wait.waitForVisible(TXN_ROWS);
    }

    /** Opens the transactions page of a holding and returns its rows as flattened text lines. */
    public List<String> transactionsOf(String holdingId) {
        step("Open transactions of NPS holding " + holdingId);
        openTransactions(holdingId);
        // DataTables redraws after the first paint; re-read when a row goes stale.
        return wait.waitUntil(d -> {
            try {
                List<String> rows = new ArrayList<>();
                for (WebElement row : d.findElements(TXN_ROWS)) {
                    rows.add(row.getText().replaceAll("\\s+", " ").trim());
                }
                return rows.isEmpty() ? null : rows;
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 15, "transactions of holding " + holdingId + " not readable");
    }

    /** Scheme name shown as heading of the transactions page currently open. */
    public String transactionsPageHeading() {
        return read("transactions page heading", driver.findElement(By.cssSelector("main")).getText().split("\n")[1].trim());
    }

    /** Max. extra attempts after the first failed delete (alert shown / no redirect). Never an unbounded loop. */
    private static final int DELETE_MAX_RETRIES = 2;
    private static final By DELETE_ALERT = By.cssSelector(".alert.alert-danger");

    /**
     * Deletes ONE holding id (never touches other ids of a merged Overview row): opens that
     * holding's transactions page, clicks "Delete investment" and confirms in the modal.
     *
     * If the confirm shows an error alert (".alert-danger") instead of redirecting, the alert text is logged and a
     * screenshot is taken; the delete is retried at most {@value #DELETE_MAX_RETRIES} times, then this method throws
     * an AssertionError carrying the alert text (seen 2026-12-02: the alert appeared on every attempt and a caller
     * loop kept retrying for 14 minutes).
     */
    public void removeHolding(String holdingId) {
        String lastProblem = null;
        for (int attempt = 0; attempt <= DELETE_MAX_RETRIES; attempt++) {
            step("Delete NPS holding " + holdingId + " via its transactions page (attempt " + (attempt + 1) + " of "
                    + (DELETE_MAX_RETRIES + 1) + ")");
            driver.get("https://advisorqa2.valueresearch.in/my-investments/view-edit-transactions?label-ids="
                    + label + "&nps-holding-id=" + holdingId);
            // The delete button is what matters; the DataTable may be slow to draw or the holding may already be
            // gone (deleting one id of a merged pair can remove its sibling), so no strict wait on the rows here.
            if (!wait.isPresentWithin(DELETE_INVESTMENT_BUTTON, 20)) {
                step("Holding " + holdingId + " has no delete button (already removed?) - skipping");
                return;
            }
            wait.waitForClickable(DELETE_INVESTMENT_BUTTON).click();
            wait.waitForClickable(DELETE_INVESTMENT_CONFIRM).click();
            String outcome;
            try {
                outcome = wait.waitUntil(d -> {
                    // The server redirects to Manage Portfolios EVEN WHEN the delete failed and shows the error there
                    // ("Unable to delete <scheme> NPS investments.", seen live 2026-12-02), so the alert decides, not the URL.
                    boolean redirected = d.getCurrentUrl().contains("/my-investments/organise-investments/")
                            && "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState"));
                    for (WebElement alert : d.findElements(DELETE_ALERT)) {
                        String text = String.valueOf(alert.getAttribute("textContent")).replaceAll("\\s+", " ").trim();
                        if (alert.isDisplayed() && !text.isEmpty()) {
                            return "ALERT: " + text;
                        }
                    }
                    return redirected ? "OK" : null;
                }, 20, 1, "neither redirect nor alert after confirming delete of holding " + holdingId);
            } catch (org.openqa.selenium.TimeoutException e) {
                outcome = "NO REDIRECT and no alert within 20s (url " + driver.getCurrentUrl() + ")";
            }
            if ("OK".equals(outcome)) {
                // The error toast is rendered AFTER the redirect: the check above can win the race (seen 2026-12-04:
                // "Unable to delete ... PoP" toast on screen while the delete was reported OK). Give the toast time.
                if (wait.isPresentWithin(DELETE_ALERT, 4)) {
                    outcome = "ALERT: " + driver.findElements(DELETE_ALERT).stream()
                            .map(a -> String.valueOf(a.getAttribute("textContent")).replaceAll("\\s+", " ").trim())
                            .filter(t -> !t.isEmpty()).findFirst().orElse("(empty alert)");
                } else {
                    return;
                }
            }
            lastProblem = outcome;
            step("Delete of holding " + holdingId + " failed: " + outcome);
            try {
                String shot = com.vro.rfc.utils.ScreenshotUtils.capture(driver, "NPS", "deleteHolding_" + holdingId);
                step("Screenshot of the failed delete: " + shot);
            } catch (Exception e) {
                step("Screenshot of the failed delete could not be taken: " + e);
            }
        }
        throw new AssertionError("Deleting NPS holding " + holdingId + " failed after " + (DELETE_MAX_RETRIES + 1)
                + " attempts. Last result: " + lastProblem);
    }

    /**
     * Whether the account can still add a portfolio (investor). Reads the disabled state of "Add Portfolio" on
     * Manage Portfolios and logs the popover text. On 2026-12-02 it was disabled: "Portfolio creation maximum limit
     * has been reached" (8 portfolios). The creation form itself is not automated: it cannot be opened while the
     * button is disabled, so its locators are unverified.
     */
    public boolean isPortfolioCreationAllowed() {
        driver.get("https://advisorqa2.valueresearch.in/my-investments/organise-investments/");
        By addButton = By.cssSelector("button.add-portfolio");
        wait.waitForVisible(addButton);
        WebElement b = driver.findElement(addButton);
        boolean disabled = String.valueOf(b.getAttribute("class")).contains("disabled");
        String why = String.valueOf(b.getAttribute("data-content")).replaceAll("<[^>]+>", "").trim();
        step("Add Portfolio is " + (disabled ? "DISABLED: " + why : "enabled"));
        return !disabled;
    }

    /** Raw text of the header "All-Time Returns" value, for example "₹+8,763" or "₹+1.95 Lakh". Waits until it has digits. */
    public String headerAllTimeReturnsText() {
        String text = wait.waitUntil(d -> {
            try {
                String t = d.findElement(HEADER_ALL_TIME_RETURNS).getText().trim();
                return t.matches(".*\\d.*") ? t : null;
            } catch (StaleElementReferenceException | org.openqa.selenium.NoSuchElementException e) {
                return null;
            }
        }, 30, "header All-Time Returns value did not load");
        return read("header All-Time Returns", text);
    }

    /**
     * Total Return of the NPS table's total row (first number of the 7th cell, for example "8,763"). Read from the
     * cell's textContent, not its visible text: at a small window width the table can switch to a responsive layout
     * where the cell is not "displayed" although it is in the DOM (TC-043 failed on a visibility wait).
     */
    public String npsTableTotalReturnText() {
        String text = wait.waitUntil(d -> {
            try {
                List<WebElement> cells = d.findElements(NPS_TOTAL_RETURN_CELL);
                if (cells.isEmpty()) {
                    return null;
                }
                String raw = String.valueOf(cells.get(0).getAttribute("textContent")).replace("₹", "");
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("[-+]?[0-9][0-9,]*\\.?[0-9]*").matcher(raw);
                return m.find() ? m.group() : null;
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 30, "NPS table total return did not render");
        return read("NPS table Total Return", text);
    }

    /** Rupees from "₹+8,763", "-2,100", "₹+1.95 Lakh" or "₹-0.4 Crore" (sign, Lakh = 1e5, Crore = 1e7). */
    public static double parseRupees(String text) {
        String t = text.replace("₹", "").replace(",", "").trim();
        double factor = 1;
        if (t.toLowerCase().contains("lakh")) {
            factor = 1e5;
        } else if (t.toLowerCase().contains("crore")) {
            factor = 1e7;
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("([+-]?)\\s*([0-9]*\\.?[0-9]+)").matcher(t);
        if (!m.find()) {
            throw new IllegalArgumentException("No amount in: " + text);
        }
        double v = Double.parseDouble(m.group(2)) * factor;
        return "-".equals(m.group(1)) ? -v : v;
    }

    /** Rounding granularity of a header amount: 1 rupee, or 0.005 Lakh / 0.005 Crore when abbreviated. */
    public static double headerResolutionRupees(String text) {
        String t = text.toLowerCase();
        return t.contains("crore") ? 0.005 * 1e7 : t.contains("lakh") ? 0.005 * 1e5 : 1.0;
    }
}
