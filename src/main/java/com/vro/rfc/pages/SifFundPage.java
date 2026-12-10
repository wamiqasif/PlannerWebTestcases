package com.vro.rfc.pages;

import com.vro.rfc.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * SIF (Specialised Investment Fund) details page on VRO web, e.g. {@code /sif/<name>-<plan id>/}.
 * PRD "REITs inclusion in top holdings listing on fund/SIF pages". READ-ONLY, text based: the page has no ids or
 * data-testid, so every locator hangs off the visible h2 heading text (each verified to match exactly once on
 * desktop 1366 and mobile 375). Ask dev to add data-testid for: Asset Allocation items, "Top ... Holdings" tables.
 */
public class SifFundPage extends BasePage {

    private static final String BASE_URL =
            System.getProperty("sif.base.url", ConfigReader.getProperty("sif.base.url", "https://qa.valueresearch.in"));

    private static final By ALLOCATION_HEADING = By.xpath("//h2[normalize-space()='Asset Allocation']");
    /** One child div per asset class: [value span, name span]. */
    private static final By ALLOCATION_ITEMS =
            By.xpath("//h2[normalize-space()='Asset Allocation']/following-sibling::div[1]/div");
    private static final By TOP_HOLDING_HEADINGS =
            By.xpath("//h2[starts-with(normalize-space(),'Top ') and contains(normalize-space(),' Holdings')]");
    private static final By CONCENTRATION_HEADINGS =
            By.xpath("//*[self::h2 or self::h3][contains(normalize-space(),'Concentration')]");

    public static final String HEADING_EQUITY = "Top Equity Holdings";
    public static final String HEADING_DEBT = "Top Debt Holdings";
    public static final String HEADING_REIT = "Top REITs & InvITs Holdings";

    public SifFundPage(WebDriver driver) {
        super(driver);
    }

    /** Everything the PRD talks about, read from one page load. */
    public static final class SifPortfolio {
        public final String slug;
        /** Asset-class label -> percent, in page order. */
        public final Map<String, Double> assetAllocation;
        /** "Top ... Holdings" headings in page order. */
        public final List<String> holdingHeadings;
        /** Heading -> first-column text of each table row. */
        public final Map<String, List<String>> holdingNames;
        /** Heading -> header cells of its table. */
        public final Map<String, List<String>> holdingHeaders;
        /** Heading -> concatenated text of each row (to look for REIT/InvIT instruments). */
        public final Map<String, List<String>> holdingRowText;
        /** Concentration headings with their table header cells. */
        public final Map<String, List<String>> concentration;

        SifPortfolio(String slug, Map<String, Double> a, List<String> h, Map<String, List<String>> names,
                     Map<String, List<String>> headers, Map<String, List<String>> rowText, Map<String, List<String>> conc) {
            this.slug = slug;
            this.assetAllocation = a;
            this.holdingHeadings = h;
            this.holdingNames = names;
            this.holdingHeaders = headers;
            this.holdingRowText = rowText;
            this.concentration = conc;
        }

        public boolean hasReitTable() {
            return holdingHeadings.contains(HEADING_REIT);
        }

        /** REIT/InvIT share of net assets under either the new or the old label (0 when absent). */
        public double reitExposure() {
            double v = 0;
            for (Map.Entry<String, Double> e : assetAllocation.entrySet()) {
                String k = e.getKey();
                if (k.equals("REITs & InvITs") || k.equalsIgnoreCase("Real Estate") || k.equalsIgnoreCase("Alternatives")) {
                    v += e.getValue();
                }
            }
            return v;
        }
    }

    public static String url(String slug) {
        return BASE_URL + "/sif/" + slug + "/";
    }

    public SifPortfolio read(String slug) {
        step("Open SIF page " + url(slug));
        driver.get(url(slug));
        wait.waitForVisible(ALLOCATION_HEADING);
        // The holdings tables render after Asset Allocation; wait (non-throwing) for the first heading before reading
        wait.isPresentWithin(TOP_HOLDING_HEADINGS, 20);
        return wait.waitUntil(d -> {
            try {
                return readNow(slug);
            } catch (StaleElementReferenceException e) {
                return null;
            }
        }, 20, 1, "SIF page kept re-rendering: " + slug);
    }

    private SifPortfolio readNow(String slug) {
        Map<String, Double> allocation = new LinkedHashMap<>();
        for (WebElement item : driver.findElements(ALLOCATION_ITEMS)) {
            List<WebElement> spans = item.findElements(By.tagName("span"));
            if (spans.size() >= 2) {
                allocation.put(spans.get(1).getText().trim(), REITSInvitsPage.parseNumber(spans.get(0).getText()));
            }
        }
        List<String> headings = new ArrayList<>();
        Map<String, List<String>> names = new LinkedHashMap<>();
        Map<String, List<String>> headers = new LinkedHashMap<>();
        Map<String, List<String>> rowText = new LinkedHashMap<>();
        for (WebElement h : driver.findElements(TOP_HOLDING_HEADINGS)) {
            String title = h.getText().trim();
            headings.add(title);
            List<String> n = new ArrayList<>();
            List<String> r = new ArrayList<>();
            List<String> th = new ArrayList<>();
            List<WebElement> tables = h.findElements(By.xpath("following::table[1]"));
            if (!tables.isEmpty()) {
                for (WebElement c : tables.get(0).findElements(By.cssSelector("thead th"))) {
                    th.add(c.getText().trim());
                }
                for (WebElement tr : tables.get(0).findElements(By.cssSelector("tbody tr"))) {
                    List<WebElement> tds = tr.findElements(By.tagName("td"));
                    if (!tds.isEmpty()) {
                        n.add(tds.get(0).getAttribute("textContent").trim());
                        r.add(tr.getAttribute("textContent").replaceAll("\\s+", " ").trim());
                    }
                }
            }
            names.put(title, n);
            rowText.put(title, r);
            headers.put(title, th);
        }
        Map<String, List<String>> conc = new LinkedHashMap<>();
        for (WebElement h : driver.findElements(CONCENTRATION_HEADINGS)) {
            List<String> th = new ArrayList<>();
            for (WebElement c : h.findElements(By.xpath("following::table[1]//thead//th"))) {
                th.add(c.getText().trim());
            }
            conc.put(h.getText().trim(), th);
        }
        return new SifPortfolio(slug, allocation, headings, names, headers, rowText, conc);
    }
}
