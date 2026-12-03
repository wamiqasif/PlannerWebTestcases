package com.vro.rfc.pages;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.StaleElementReferenceException;
import org.openqa.selenium.WebElement;

import java.util.List;
import org.openqa.selenium.support.FindBy;

public class DashboardPage extends BasePage {

    /** Only present once the authenticated app shell (nav bar) has loaded. */
    private static final String PORTFOLIO_LINK_XPATH = "//a[normalize-space()='Portfolio']";

    @FindBy(xpath = PORTFOLIO_LINK_XPATH)
    private WebElement portfolioNavLink;

    public DashboardPage(WebDriver driver) {
        super(driver);
    }

    public void waitUntilLoaded() {
        wait.waitForVisible(portfolioNavLink);
        logger.info("Dashboard loaded");
    }

    /** Same, with a longer limit - used right after a login/redirect that can take 20-30 s on QA. */
    public void waitUntilLoaded(int seconds) {
        new com.vro.rfc.utils.WaitUtils(driver, seconds).waitForVisible(By.xpath(PORTFOLIO_LINK_XPATH));
        logger.info("Dashboard loaded");
    }

    /** Short, non-throwing check - used for session/state recovery, not assertions. */
    public boolean isLoaded() {
        return wait.isPresentWithin(By.xpath(PORTFOLIO_LINK_XPATH), 5);
    }

    /** Instant, non-waiting, non-throwing: is the authenticated nav bar visible RIGHT NOW? */
    public boolean isShellDisplayedNow() {
        try {
            List<WebElement> links = driver.findElements(By.xpath(PORTFOLIO_LINK_XPATH));
            return !links.isEmpty() && links.get(0).isDisplayed();
        } catch (StaleElementReferenceException e) {
            return false;
        }
    }

    public void navigateToPortfolio() {
        wait.waitForClickable(portfolioNavLink).click();
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }
}
