package com.vro.rfc.base;

import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.listeners.TestListener;
import com.vro.rfc.pages.DashboardPage;
import com.vro.rfc.pages.LoginPage;
import com.vro.rfc.utils.WaitUtils;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.testng.annotations.AfterSuite;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.BeforeSuite;

/**
 * Login Once -> Same Browser Session -> Execute All RFC Tests -> Cleanup Once.
 *
 * All RFC test classes extend this. @BeforeSuite/@AfterSuite here run exactly once
 * for the entire testng.xml suite (not per class) - see the comment in testng.xml
 * for why that only holds true when RFC test classes are listed inside ONE suite.
 *
 * Rules enforced by this class, do not violate them in RFC test classes:
 *  - No test class creates a WebDriver.
 *  - No test class calls login().
 *  - No test class calls driver.quit().
 */
public class BaseTest {

    private static final Logger logger = LoggerFactory.getLogger(BaseTest.class);

    protected static WebDriver driver;
    protected DashboardPage dashboardPage;

    @BeforeSuite(alwaysRun = true)
    public void suiteSetup() {
        DriverManager.initializeDriver();
        driver = DriverManager.getDriver();

        driver.get(ConfigReader.getBaseUrl());

        new LoginPage(driver).login();

        dashboardPage = new DashboardPage(driver);
        dashboardPage.waitUntilLoaded();
        logger.info("LOGIN STATUS: SUCCESS");

        logger.info("Suite setup complete: browser launched once, logged in once, dashboard ready");
    }

    /**
     * Test isolation without re-login: before every test, make sure the app is back on the dashboard.
     *
     * The authenticated nav bar ("Portfolio" link) is only a hint. The page a previous test left behind (a public
     * page, an error page, a slow page) may simply not show it although the user IS still logged in. Treating that
     * as an expired session sent the browser to the login URL, which redirects a logged-in user straight to the
     * dashboard, so the "Log in with password" button never existed and this @BeforeMethod failed - TestNG then
     * SKIPPED every remaining test of the class (19 Hangout tests on 2026-12-01).
     *
     * So when the marker is missing we first open the base URL and see which page really appears. We log in only
     * if the login form is actually shown (a genuine expiry); if neither page appears we fail with a clear message.
     */
    @BeforeMethod(alwaysRun = true)
    public void recoverToDashboard() {
        dashboardPage = new DashboardPage(driver);

        if (!dashboardPage.isLoaded()) {
            logger.info("Authenticated nav bar not seen on {} - opening the base URL to find out whether the session is valid",
                    driver.getCurrentUrl());
            openBaseUrlAndEnsureDashboard();
            return;
        }

        if (!driver.getCurrentUrl().equals(ConfigReader.getBaseUrl())) {
            openBaseUrlAndEnsureDashboard();
        }
    }

    /**
     * Opens the base URL and waits (up to 30 s) for whichever page really appears: the dashboard (session valid, the
     * login URL redirects a logged-in user) or the login form (genuine expiry -> log in). The redirect can take well
     * over 15 s on QA, so a strict short wait after driver.get() made this @BeforeMethod fail (and TestNG then skipped
     * the whole class). After a login the dashboard may take 20-30 s, hence the 60 s final wait.
     */
    private void openBaseUrlAndEnsureDashboard() {
        driver.get(ConfigReader.getBaseUrl());
        LoginPage loginPage = new LoginPage(driver);
        String state = new WaitUtils(driver).waitUntil(d ->
                        dashboardPage.isShellDisplayedNow() ? "DASHBOARD"
                                : loginPage.isPasswordLoginButtonDisplayedNow() ? "LOGIN" : null,
                30, 1, "Neither the dashboard nor the login form appeared after opening " + ConfigReader.getBaseUrl()
                        + " (current URL: " + driver.getCurrentUrl() + ")");
        if ("LOGIN".equals(state)) {
            logger.warn("Login form is shown - the session has really expired, re-authenticating");
            loginPage.login();
        } else {
            logger.info("Session is still valid (dashboard shown) - no login needed");
        }
        dashboardPage = new DashboardPage(driver);
        dashboardPage.waitUntilLoaded(60);
    }

    @AfterSuite(alwaysRun = true)
    public void suiteTearDown() {
        logger.info("Suite cleanup started");
        DriverManager.quitDriver();
    }

    /** Used by TestListener for screenshot-on-failure and current-URL reporting. */
    public static WebDriver getDriver() {
        return driver;
    }

    /**
     * Logs one execution step to BOTH the console (via SLF4J/Logback, under the
     * calling test class's own logger name) and the current test's entry in the
     * ExtentReports HTML report. Call this for every meaningful step in a test or
     * its helper methods, not just start/completed - that's what makes the report
     * a step-by-step trace instead of a bare pass/fail.
     */
    protected void logStep(String message) {
        LoggerFactory.getLogger(getClass()).info(message);
        TestListener.logStep(message);
    }
}
