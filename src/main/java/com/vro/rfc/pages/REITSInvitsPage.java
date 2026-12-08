package com.vro.rfc.pages;

import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.utils.ScreenshotUtils;
import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * PRD "REITs inclusion in top holdings listing on fund/SIF pages and rectification of Equity Concentration data".
 * Everything here is READ-ONLY: the page object never adds, edits or deletes an investment.
 *
 * Two surfaces are covered:
 *  1. Fund details page > "Portfolio" tab (#fund-portfolio): Asset Allocation, Top holdings tables, Concentration.
 *  2. Portfolio tracker (my-investments): Dashboard, Overview, Performance, Transactions and Analysis tabs.
 *
 * Locators were verified live with Playwright MCP on advisorqa2 (2026-12-03) on a 1366 px desktop viewport and a
 * 375 px mobile viewport; every locator below matched exactly one element (or, for the *_ITEMS / *_ROWS locators,
 * the expected list). The fund portfolio markup has ids on the holdings tables and on the section; headings and
 * the asset-allocation items only have classes, so those are anchored on their stable visible text.
 *
 * Ask dev to add data-testid: Asset Allocation items (li.portfolio-tabs-item), Concentration blocks (h3 + table),
 * the Analysis "See Debt Investments" link (it only has data-target) and the dashboard asset-class legend (li).
 */
public class REITSInvitsPage extends BasePage {

    private static final String BASE_URL =
            System.getProperty("reit.base.url", ConfigReader.getProperty("reit.base.url", "https://advisorqa2.valueresearch.in"));

    // ---- fund page: portfolio tab -------------------------------------------------------------------------------
    private static final By PORTFOLIO_TAB_LINK = By.cssSelector("a.fund_details_tab[href='#fund-portfolio']");
    private static final By PORTFOLIO_SECTION = By.id("fund-portfolio");
    private static final By ASSET_ALLOCATION_ITEMS =
            By.cssSelector("#fund-portfolio ul.portfolio-tab-list li.portfolio-tabs-item");
    private static final By ASSET_ALLOCATION_VALUE = By.cssSelector("span.portfolio-head");
    private static final By ASSET_ALLOCATION_NAME = By.cssSelector("span.portfolio-subhead");
    /** All "Top ... Holdings" tables (equity, debt, REITs & InvITs) in DOM order. */
    private static final By HOLDING_TABLES = By.cssSelector("#fund-portfolio table[id^='company-holding_table']");
    private static final By CONCENTRATION_HEADINGS =
            By.xpath("//div[@id='fund-portfolio']//h3[contains(normalize-space(),'Concentration')]");
    private static final By REIT_TREND_MONTHS_DROPDOWN = By.id("asset_trend_mnths_dropDown_reit");
    private static final By TOP_HOLDING_AS_ON_DATE = By.id("top-holding-as-on-date");

    public static final String TABLE_EQUITY = "company-holding_table";
    public static final String TABLE_DEBT = "company-holding_table_debt";
    public static final String TABLE_REIT = "company-holding_table_reit";

    // ---- tracker ---------------------------------------------------------------------------------------------------
    private static final By TRACKER_TABS = By.cssSelector(".portfolio-fund-tabs a");
    private static final By DASHBOARD_ASSET_CLASS_ITEMS = By.cssSelector("ul#asset_allocation_items li");
    private static final By OVERVIEW_REIT_SECTION_HEADING =
            By.xpath("//main//*[contains(normalize-space(.),'REITs & InvITs (') and not(*[contains(normalize-space(.),'REITs & InvITs (')])]");
    private static final By ANALYSIS_ROOT = By.id("all-analysis");
    private static final By ANALYSIS_CARD_HEADINGS = By.xpath("//div[@id='all-analysis']//*[self::h2 or self::h3]");
    private static final By ANALYSIS_ASSET_ALLOCATION_CARD = By.id("asset-allocation");
    private static final By ANALYSIS_DEBT_CREDIT_RATING_CARD = By.id("debt-credit-rating");
    private static final By ANALYSIS_DEBT_CREDIT_RATING_ROWS = By.cssSelector("#debt-credit-rating-details table tbody tr");
    /** "See Debt Investments" / "See Fixed Income Investments" both open this modal. */
    private static final By SEE_DEBT_INVESTMENTS_LINK = By.cssSelector("a[data-target='#investment-modal-debt-investments']");
    private static final By DEBT_INVESTMENTS_MODAL_ROWS = By.cssSelector("#investment-modal-debt-investments table tbody tr");

    public enum TrackerTab {
        DASHBOARD("/my-investments/"),
        OVERVIEW("/my-investments/overview/"),
        PERFORMANCE("/my-investments/performance/"),
        TRANSACTIONS("/my-investments/transactions/"),
        ANALYSIS("/my-investments/analysis/");

        final String path;

        TrackerTab(String path) {
            this.path = path;
        }
    }

    public REITSInvitsPage(WebDriver driver) {
        super(driver);
    }

    // =============================================================================================================
    // Data holders
    // =============================================================================================================

    public static final class HoldingRow {
        public final String name;
        /** "% Assets" column; NaN when the cell is "--". */
        public final double percent;

        HoldingRow(String name, double percent) {
            this.name = name;
            this.percent = percent;
        }
    }

    public static final class ConcentrationBlock {
        public final String heading;
        public final List<String> headers;
        /** One entry per metric: [label, fund value, category value]. */
        public final List<String[]> rows;

        ConcentrationBlock(String heading, List<String> headers, List<String[]> rows) {
            this.heading = heading;
            this.headers = headers;
            this.rows = rows;
        }

        public List<String> labels() {
            List<String> l = new ArrayList<>();
            for (String[] r : rows) {
                l.add(r[0]);
            }
            return l;
        }

        /** Fund-column value of the metric whose label starts with the given text, NaN if absent / "--". */
        public double fundValue(String labelStart) {
            for (String[] r : rows) {
                if (r[0].startsWith(labelStart)) {
                    return parseNumber(r[1]);
                }
            }
            return Double.NaN;
        }

        public double categoryValue(String labelStart) {
            for (String[] r : rows) {
                if (r[0].startsWith(labelStart)) {
                    return parseNumber(r[2]);
                }
            }
            return Double.NaN;
        }
    }

    /** Snapshot of one fund's Portfolio tab. Read once, asserted many times. */
    public static final class FundPortfolio {
        public final int fundId;
        /** Asset-class label -> percent, in the order shown on the page. */
        public final Map<String, Double> assetAllocation;
        /** Table ids of the holdings tables in the order they appear on the page. */
        public final List<String> holdingTableIds;
        /** Table id -> heading text shown above it. */
        public final Map<String, String> holdingHeadings;
        public final Map<String, List<String>> holdingHeaders;
        public final Map<String, List<HoldingRow>> holdings;
        public final List<ConcentrationBlock> concentration;
        public final boolean reitTrendDropdownPresent;
        public final String asOfDate;

        FundPortfolio(int fundId, Map<String, Double> assetAllocation, List<String> holdingTableIds,
                      Map<String, String> holdingHeadings, Map<String, List<String>> holdingHeaders,
                      Map<String, List<HoldingRow>> holdings, List<ConcentrationBlock> concentration,
                      boolean reitTrendDropdownPresent, String asOfDate) {
            this.fundId = fundId;
            this.assetAllocation = assetAllocation;
            this.holdingTableIds = holdingTableIds;
            this.holdingHeadings = holdingHeadings;
            this.holdingHeaders = holdingHeaders;
            this.holdings = holdings;
            this.concentration = concentration;
            this.reitTrendDropdownPresent = reitTrendDropdownPresent;
            this.asOfDate = asOfDate;
        }

        /** Percent allocated to REITs & InvITs (0 when the fund has none). */
        public double reitExposure() {
            double v = 0;
            for (Map.Entry<String, Double> e : assetAllocation.entrySet()) {
                if (e.getKey().toLowerCase().contains("reit")) {
                    v += e.getValue();
                }
            }
            return v;
        }

        public boolean hasReitTable() {
            return holdingTableIds.contains(TABLE_REIT);
        }

        public List<String> holdingNames(String tableId) {
            List<String> names = new ArrayList<>();
            for (HoldingRow r : holdings.getOrDefault(tableId, Collections.emptyList())) {
                names.add(r.name);
            }
            return names;
        }

        /** The equity concentration block: "Concentration" (equity pages) or "Equity Concentration" (hybrid pages). */
        public ConcentrationBlock equityConcentration() {
            for (ConcentrationBlock b : concentration) {
                if (!b.heading.startsWith("Debt")) {
                    return b;
                }
            }
            return null;
        }

        public ConcentrationBlock debtConcentration() {
            for (ConcentrationBlock b : concentration) {
                if (b.heading.startsWith("Debt")) {
                    return b;
                }
            }
            return null;
        }

        /** Sum of the first n "% Assets" values of the Top Equity Holdings table. */
        public double sumTopEquityHoldings(int n) {
            double sum = 0;
            List<HoldingRow> rows = holdings.getOrDefault(TABLE_EQUITY, Collections.emptyList());
            for (int i = 0; i < Math.min(n, rows.size()); i++) {
                sum += rows.get(i).percent;
            }
            return sum;
        }
    }

    // =============================================================================================================
    // Fund page
    // =============================================================================================================

    public void openFund(int fundId) {
        step("Open fund page " + fundId);
        driver.get(BASE_URL + "/funds/" + fundId + "/x/");
    }

    /** Opens the fund's Portfolio tab and waits until its lazily loaded content has replaced "loading...". */
    public void openPortfolioTab() {
        WebElement tab = wait.waitForClickable(PORTFOLIO_TAB_LINK);
        clickRobustly(tab);
        wait.waitUntil(d -> {
            List<WebElement> s = d.findElements(PORTFOLIO_SECTION);
            if (s.isEmpty()) {
                return null;
            }
            String t = s.get(0).getAttribute("textContent");
            return t != null && t.contains("Asset Allocation") ? Boolean.TRUE : null;
        }, 45, 1, "Fund portfolio tab content did not load (still 'loading...') on " + driver.getCurrentUrl());
    }

    /** Opens the fund page, its Portfolio tab and reads everything the PRD talks about. */
    public FundPortfolio readFundPortfolio(int fundId) {
        openFund(fundId);
        openPortfolioTab();
        return wait.waitUntil(d -> {
            try {
                return readPortfolioNow(fundId);
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 20, 1, "Portfolio tab kept re-rendering for fund " + fundId);
    }

    private FundPortfolio readPortfolioNow(int fundId) {
        Map<String, Double> allocation = new LinkedHashMap<>();
        for (WebElement li : driver.findElements(ASSET_ALLOCATION_ITEMS)) {
            List<WebElement> name = li.findElements(ASSET_ALLOCATION_NAME);
            List<WebElement> value = li.findElements(ASSET_ALLOCATION_VALUE);
            if (!name.isEmpty() && !value.isEmpty()) {
                allocation.put(text(name.get(0)), parseNumber(text(value.get(0))));
            }
        }

        List<String> tableIds = new ArrayList<>();
        Map<String, String> headings = new LinkedHashMap<>();
        Map<String, List<String>> headers = new LinkedHashMap<>();
        Map<String, List<HoldingRow>> holdings = new LinkedHashMap<>();
        for (WebElement table : driver.findElements(HOLDING_TABLES)) {
            String id = table.getAttribute("id");
            tableIds.add(id);
            List<WebElement> heading = table.findElements(By.xpath("preceding::h2[1]"));
            headings.put(id, heading.isEmpty() ? "" : text(heading.get(0)));
            List<String> ths = new ArrayList<>();
            int pctCol = -1;
            for (WebElement th : table.findElements(By.cssSelector("thead th"))) {
                String h = text(th);
                if (h.startsWith("% Assets")) {
                    pctCol = ths.size();
                }
                ths.add(h);
            }
            headers.put(id, ths);
            List<HoldingRow> rows = new ArrayList<>();
            for (WebElement tr : table.findElements(By.cssSelector("tbody tr"))) {
                List<WebElement> tds = tr.findElements(By.tagName("td"));
                if (tds.isEmpty()) {
                    continue;
                }
                double pct = pctCol >= 0 && pctCol < tds.size() ? parseNumber(text(tds.get(pctCol))) : Double.NaN;
                rows.add(new HoldingRow(text(tds.get(0)), pct));
            }
            holdings.put(id, rows);
        }

        List<ConcentrationBlock> blocks = new ArrayList<>();
        for (WebElement h3 : driver.findElements(CONCENTRATION_HEADINGS)) {
            // Some pages (for example a fund of funds) show the heading without any table under it.
            List<WebElement> tables = h3.findElements(By.xpath("./parent::div//table[1]"));
            List<String> ths = new ArrayList<>();
            List<String[]> rows = new ArrayList<>();
            if (!tables.isEmpty()) {
                for (WebElement th : tables.get(0).findElements(By.cssSelector("thead th"))) {
                    ths.add(text(th));
                }
                for (WebElement tr : tables.get(0).findElements(By.cssSelector("tbody tr"))) {
                    List<WebElement> tds = tr.findElements(By.tagName("td"));
                    if (tds.size() >= 3) {
                        rows.add(new String[]{text(tds.get(0)), text(tds.get(1)), text(tds.get(2))});
                    }
                }
            }
            blocks.add(new ConcentrationBlock(text(h3), ths, rows));
        }

        boolean dropdown = !driver.findElements(REIT_TREND_MONTHS_DROPDOWN).isEmpty();
        List<WebElement> asOf = driver.findElements(TOP_HOLDING_AS_ON_DATE);
        return new FundPortfolio(fundId, allocation, tableIds, headings, headers, holdings, blocks, dropdown,
                asOf.isEmpty() ? "" : text(asOf.get(0)));
    }

    // =============================================================================================================
    // Portfolio tracker
    // =============================================================================================================

    /** Opens a tracker tab for one explicit investor (the account remembers the last label, so never rely on it). */
    public void openTracker(TrackerTab tab, String labelId) {
        step("Open tracker " + tab + " for label " + labelId);
        driver.get(BASE_URL + tab.path + "?label-ids=" + labelId);
        By ready;
        switch (tab) {
            case DASHBOARD:
                ready = DASHBOARD_ASSET_CLASS_ITEMS;
                break;
            case ANALYSIS:
                ready = ANALYSIS_ROOT;
                break;
            default:
                ready = TRACKER_TABS;
                break;
        }
        wait.waitUntil(d -> d.findElements(ready).isEmpty() ? null : Boolean.TRUE, 40, 1,
                "Tracker " + tab + " did not load for label " + labelId + " (" + driver.getCurrentUrl() + ")");
    }

    /** Visible text of the whole page (innerText), used for "label X must not appear anywhere" checks. */
    public String pageText() {
        Object t = ((JavascriptExecutor) driver).executeScript("return document.body.innerText;");
        return t == null ? "" : t.toString();
    }

    /** Waits (without failing) until the page text contains the given text; returns whether it did. */
    public boolean waitForPageText(String text, int seconds) {
        try {
            wait.waitUntil(d -> pageText().contains(text) ? Boolean.TRUE : null, seconds, 1, "text '" + text + "' not shown");
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }

    public List<String> trackerTabNames() {
        List<String> names = new ArrayList<>();
        for (WebElement a : driver.findElements(TRACKER_TABS)) {
            String t = text(a);
            if (!t.isEmpty()) {
                names.add(t);
            }
        }
        return names;
    }

    /** Dashboard "asset allocation by category" legend, one entry per asset class without its percentage. */
    public List<String> dashboardAssetClassNames() {
        List<String> names = new ArrayList<>();
        for (WebElement li : driver.findElements(DASHBOARD_ASSET_CLASS_ITEMS)) {
            names.add(text(li).replaceAll("\\s*[-\\d.,]+%\\s*$", "").trim());
        }
        return names;
    }

    /** Overview heading of the REITs & InvITs holdings section, for example "REITs & InvITs (3)"; "" if absent. */
    public String overviewReitSectionHeading() {
        List<WebElement> h = driver.findElements(OVERVIEW_REIT_SECTION_HEADING);
        return h.isEmpty() ? "" : text(h.get(0));
    }

    /** Titles (h2/h3) of every card/section on the Analysis tab. */
    public List<String> analysisCardHeadings() {
        List<String> h = new ArrayList<>();
        for (WebElement e : driver.findElements(ANALYSIS_CARD_HEADINGS)) {
            String t = text(e);
            if (!t.isEmpty()) {
                h.add(t);
            }
        }
        return h;
    }

    public boolean isAnalysisAssetAllocationCardPresent() {
        return !driver.findElements(ANALYSIS_ASSET_ALLOCATION_CARD).isEmpty();
    }

    public String analysisAssetAllocationText() {
        return textContentOf(ANALYSIS_ASSET_ALLOCATION_CARD);
    }

    public boolean isDebtCreditRatingCardPresent() {
        return !driver.findElements(ANALYSIS_DEBT_CREDIT_RATING_CARD).isEmpty();
    }

    /** Rating bucket names of the "Debt Credit Rating" table (High / Medium / Low / Not Applicable). */
    public List<String> debtCreditRatingBuckets() {
        List<String> buckets = new ArrayList<>();
        for (WebElement tr : driver.findElements(ANALYSIS_DEBT_CREDIT_RATING_ROWS)) {
            List<WebElement> tds = tr.findElements(By.tagName("td"));
            if (!tds.isEmpty()) {
                String t = tds.get(0).getAttribute("textContent").replaceAll("\\s+", " ").trim();
                if (!t.isEmpty()) {
                    buckets.add(t);
                }
            }
        }
        return buckets;
    }

    public boolean isSeeDebtInvestmentsLinkPresent() {
        return !driver.findElements(SEE_DEBT_INVESTMENTS_LINK).isEmpty();
    }

    /** Rows of the "Fixed Income / Debt Investments" modal as [name, instrument type, rating, value, %]. */
    public List<List<String>> debtInvestmentRows() {
        // The modal body is filled asynchronously ("Processing..." first); wait for the rows without failing.
        try {
            wait.waitUntil(d -> d.findElements(DEBT_INVESTMENTS_MODAL_ROWS).size() > 1 ? Boolean.TRUE : null, 30, 1,
                    "debt investments rows did not load");
        } catch (TimeoutException e) {
            logger.info("Debt investments modal stayed empty after 30 s");
        }
        List<List<String>> rows = new ArrayList<>();
        for (WebElement tr : driver.findElements(DEBT_INVESTMENTS_MODAL_ROWS)) {
            List<String> cells = new ArrayList<>();
            for (WebElement td : tr.findElements(By.tagName("td"))) {
                cells.add(td.getAttribute("textContent").replaceAll("\\s+", " ").trim());
            }
            if (cells.size() >= 2) {
                rows.add(cells);
            }
        }
        return rows;
    }

    // =============================================================================================================
    // failure evidence (embedded in the ExtentReports HTML, base64 - no external files)
    // =============================================================================================================

    /**
     * Whole-page screenshot of whatever page the browser is on, with the Asset Allocation list, the holdings tables
     * and the Concentration headings outlined in red so the failing area is easy to find. Best effort: never throws.
     */
    public String fullPageEvidence() {
        try {
            ((JavascriptExecutor) driver).executeScript(
                    "document.querySelectorAll('#fund-portfolio ul.portfolio-tab-list, #fund-portfolio table[id^=\"company-holding_table\"], #fund-portfolio h3')"
                            + ".forEach(function(e){e.style.outline='3px solid #e11d48';e.style.outlineOffset='2px';});");
            return ScreenshotUtils.fullPageBase64(driver);
        } catch (RuntimeException e) {
            logger.info("Could not capture failure evidence: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Opens the "See Debt Investments" modal, scrolls to the row whose text contains {@code rowText}, outlines it in
     * red and returns a screenshot of the modal (base64); then closes the modal. Best effort: never throws.
     */
    public String debtRowEvidence(String rowText) {
        try {
            List<WebElement> link = driver.findElements(SEE_DEBT_INVESTMENTS_LINK);
            if (link.isEmpty()) {
                return null;
            }
            // the anchor can be hidden/off-screen ("element not interactable"): open the Bootstrap modal via a JS click
            ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});arguments[0].click();", link.get(0));
            wait.waitUntil(d -> d.findElements(DEBT_INVESTMENTS_MODAL_ROWS).size() > 1 ? Boolean.TRUE : null, 30, 1,
                    "debt investments rows did not load");
            ((JavascriptExecutor) driver).executeScript(
                    "var t=arguments[0];var rows=document.querySelectorAll('#investment-modal-debt-investments table tbody tr');"
                            + "for(var i=0;i<rows.length;i++){if(rows[i].textContent.replace(/\\s+/g,' ').indexOf(t)>=0){"
                            + "rows[i].scrollIntoView({block:'center'});rows[i].style.outline='3px solid #e11d48';"
                            + "rows[i].style.backgroundColor='#fee2e2';return true;}}return false;", rowText);
            String shot = ScreenshotUtils.fullPageBase64Viewport(driver);
            ((JavascriptExecutor) driver).executeScript(
                    "var m=document.querySelector('#investment-modal-debt-investments');"
                            + "if(m){var b=m.querySelector('[data-dismiss=\"modal\"],button.close');if(b){b.click();}}");
            return shot;
        } catch (RuntimeException e) {
            logger.info("Could not capture debt-row evidence: {}", e.getMessage());
            return null;
        }
    }

    // =============================================================================================================
    // helpers
    // =============================================================================================================

    /** textContent also works for rows hidden by "See more" and for closed modals (getText() would return ""). */
    private static String text(WebElement e) {
        String t = e.getAttribute("textContent");
        return t == null ? "" : t.replaceAll("\\s+", " ").trim();
    }

    private String textContentOf(By locator) {
        List<WebElement> e = driver.findElements(locator);
        return e.isEmpty() ? "" : text(e.get(0));
    }

    /** "64.65%" -> 64.65, "Rs 3,27,291 Cr" -> 327291, "--" -> NaN. */
    public static double parseNumber(String s) {
        if (s == null) {
            return Double.NaN;
        }
        String cleaned = s.replaceAll("[^0-9.\\-]", "");
        if (cleaned.isEmpty() || cleaned.equals("-") || cleaned.equals("--") || cleaned.equals(".")) {
            return Double.NaN;
        }
        try {
            return Double.parseDouble(cleaned);
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }
}
