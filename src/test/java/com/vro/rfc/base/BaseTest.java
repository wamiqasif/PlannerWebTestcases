package com.vro.rfc.base;

import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.listeners.TestListener;
import com.vro.rfc.pages.DashboardPage;
import com.vro.rfc.pages.LoginPage;
import com.vro.rfc.utils.WaitUtils;
import org.openqa.selenium.NoSuchSessionException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.remote.UnreachableBrowserException;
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

    /** A dead browser is replaced at most this many times per suite run, so a systemic problem cannot loop forever. */
    private static final int MAX_BROWSER_RESTARTS = 3;
    private static final int BASE_URL_ATTEMPTS = 3;
    private static int browserRestarts;

    @BeforeSuite(alwaysRun = true)
    public void suiteSetup() {
        DriverManager.initializeDriver();
        driver = DriverManager.getDriver();

        dashboardPage = new DashboardPage(driver);
        try {
            driver.get(ConfigReader.getBaseUrl());
            new LoginPage(driver).login();
            dashboardPage.waitUntilLoaded();
            logger.info("LOGIN STATUS: SUCCESS");
        } catch (org.openqa.selenium.WebDriverException e) {
            // QA sometimes hangs or shows no authenticated nav after login. Do not fail the whole suite (that SKIPs
            // every test): recoverToDashboard() re-checks the session before each test and re-logs in if needed.
            logger.warn("Login/dashboard not confirmed in suite setup ({}) - ignoring, per-test recovery will handle the session",
                    e.getClass().getSimpleName());
        }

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
        if (!requiresAuthenticatedSession()) {
            // Public-page RFCs (e.g. MFI landing page) do not need the dashboard; only keep the browser alive.
            if (!isBrowserAlive()) {
                restartBrowserAndLogin();
            }
            return;
        }
        if (!isBrowserAlive()) {
            restartBrowserAndLogin();
            return;
        }
        try {
            recoverOnCurrentBrowser();
        } catch (org.openqa.selenium.WebDriverException e) {
            if (!isHungRenderer(e)) {
                throw e;
            }
            logger.error("The browser renderer is hung ({}), a fresh browser will be started", e.getClass().getSimpleName());
            restartBrowserAndLogin();
        }
    }

    private void recoverOnCurrentBrowser() {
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

    /** Override with false in a test class that only visits public pages: skips the per-test dashboard recovery. */
    protected boolean requiresAuthenticatedSession() {
        return true;
    }

    /** ChromeDriver reports a stuck renderer as "Timed out receiving message from renderer"; the page can never recover. */
    private static boolean isHungRenderer(Throwable e) {
        String message = e.getMessage();
        return message != null && message.contains("Timed out receiving message from renderer");
    }

    /** True while chromedriver can still talk to the browser. A crashed Chrome throws UnreachableBrowserException. */
    private static boolean isBrowserAlive() {
        try {
            driver.getWindowHandle();
            return true;
        } catch (UnreachableBrowserException | NoSuchSessionException e) {
            logger.error("Browser is dead ({}), a fresh one will be started", e.getClass().getSimpleName());
            return false;
        } catch (RuntimeException e) {
            // e.g. a slow renderer: the browser still answers, so it is not a crash
            return true;
        }
    }

    /**
     * Crash recovery (the only place besides suiteSetup that starts a browser): when Chrome died, TestNG would
     * otherwise fail this @BeforeMethod for every remaining test and SKIP them all (114 skips on 2026-12-08).
     * Starts a new browser, logs in once and rebuilds the page objects of the running test class through
     * {@link #onBrowserRestarted()}. At most {@link #MAX_BROWSER_RESTARTS} restarts per suite run.
     */
    private void restartBrowserAndLogin() {
        if (browserRestarts >= MAX_BROWSER_RESTARTS) {
            throw new IllegalStateException("The browser died again after " + MAX_BROWSER_RESTARTS
                    + " restarts - giving up so the run does not loop (check Chrome / memory / QA connectivity)");
        }
        browserRestarts++;
        logger.warn("Restarting the browser (restart {} of {})", browserRestarts, MAX_BROWSER_RESTARTS);
        DriverManager.restartDriver();
        driver = DriverManager.getDriver();
        driver.get(ConfigReader.getBaseUrl());
        new LoginPage(driver).login();
        dashboardPage = new DashboardPage(driver);
        dashboardPage.waitUntilLoaded(60);
        onBrowserRestarted();
        logger.info("Browser restarted and logged in again");
    }

    /**
     * Hook for test classes that built page objects in @BeforeClass: they still hold the dead driver, so override this
     * and re-create them from the inherited {@code driver}. Default: nothing to do.
     */
    protected void onBrowserRestarted() {
    }

    /**
     * Opens the base URL and waits (up to 30 s) for whichever page really appears: the dashboard (session valid, the
     * login URL redirects a logged-in user) or the login form (genuine expiry -> log in). The redirect can take well
     * over 15 s on QA, so a strict short wait after driver.get() made this @BeforeMethod fail (and TestNG then skipped
     * the whole class). After a login the dashboard may take 20-30 s, hence the 60 s final wait.
     */
    private void openBaseUrlAndEnsureDashboard() {
        // QA SSO (advisorqa2) sometimes answers with conn-error.html / authentication-failed for a minute or so
        // (seen 2026-12-08 17:00, which skipped 34 tests). It is transient, so re-open the URL a few times.
        LoginPage loginPage = new LoginPage(driver);
        String state = null;
        for (int attempt = 1; state == null; attempt++) {
            driver.get(ConfigReader.getBaseUrl());
            try {
                state = new WaitUtils(driver).waitUntil(d ->
                                dashboardPage.isShellDisplayedNow() ? "DASHBOARD"
                                        : loginPage.isPasswordLoginButtonDisplayedNow() ? "LOGIN" : null,
                        30, 1, "Neither the dashboard nor the login form appeared after opening " + ConfigReader.getBaseUrl()
                                + " (current URL: " + driver.getCurrentUrl() + ")");
            } catch (org.openqa.selenium.TimeoutException e) {
                if (attempt >= BASE_URL_ATTEMPTS) {
                    throw e;
                }
                logger.warn("Attempt {}/{}: no dashboard/login form (URL: {}) - QA auth looks unavailable, retrying",
                        attempt, BASE_URL_ATTEMPTS, driver.getCurrentUrl());
            }
        }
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
