package com.vro.rfc.driver;

import com.vro.rfc.config.ConfigReader;
import org.openqa.selenium.HasAuthentication;
import org.openqa.selenium.UnexpectedAlertBehaviour;
import org.openqa.selenium.UsernameAndPassword;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.openqa.selenium.edge.EdgeDriver;
import org.openqa.selenium.edge.EdgeOptions;
import org.openqa.selenium.firefox.FirefoxDriver;
import org.openqa.selenium.firefox.FirefoxOptions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

/**
 * Centralized, single-instance WebDriver lifecycle for the whole suite.
 * initializeDriver() is called exactly once (from BaseTest's @BeforeSuite) and
 * quitDriver() exactly once (from @AfterSuite). No page object or test should
 * ever construct a WebDriver directly.
 */
public final class DriverManager {

    private static final Logger logger = LoggerFactory.getLogger(DriverManager.class);
    private static WebDriver driver;

    private DriverManager() {
    }

    public static synchronized void initializeDriver() {
        if (driver != null) {
            logger.warn("initializeDriver() called but a driver already exists - reusing it");
            return;
        }

        String browser = ConfigReader.getBrowser();
        boolean headless = ConfigReader.isHeadless();

        driver = createDriver(browser, headless);
        registerBasicAuth(driver);
        driver.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(ConfigReader.getPageLoadTimeout()));
        driver.manage().window().maximize();

        logger.info("Browser initialized: {} (headless={})", browser, headless);
    }

    public static WebDriver getDriver() {
        if (driver == null) {
            throw new IllegalStateException("WebDriver not initialized - call initializeDriver() first");
        }
        return driver;
    }

    /**
     * Creates a SEPARATE, throw-away browser with its own empty cookie jar (it never touches the
     * shared suite session). For the few tests that need a logged-out visitor or a different
     * account (e.g. premium) while the suite browser stays logged in. The CALLER must quit it
     * in a finally block. The shared driver is not modified.
     */
    public static WebDriver createIsolatedDriver() {
        WebDriver isolated = createDriver(ConfigReader.getBrowser(), ConfigReader.isHeadless());
        registerBasicAuth(isolated);
        isolated.manage().timeouts().pageLoadTimeout(Duration.ofSeconds(ConfigReader.getPageLoadTimeout()));
        isolated.manage().window().maximize();
        logger.info("Isolated browser initialized (separate session)");
        return isolated;
    }

    /**
     * Crash recovery only: discards the shared driver (even a dead one - quit() errors are swallowed) and starts a
     * fresh browser. The new browser has NO session; the caller must log in again.
     */
    public static synchronized void restartDriver() {
        if (driver != null) {
            try {
                driver.quit();
            } catch (RuntimeException e) {
                logger.warn("Old browser could not be closed cleanly (it is probably dead): {}", e.getClass().getSimpleName());
            }
            driver = null;
        }
        initializeDriver();
    }

    public static synchronized void quitDriver() {
        if (driver != null) {
            driver.quit();
            driver = null;
            logger.info("Browser closed");
        }
    }

    /**
     * Registers HTTP Basic Auth credentials (Chromium-based browsers only) when
     * BASIC_AUTH_USER and BASIC_AUTH_PASS are set. No-op otherwise (e.g. office
     * network where no popup appears). Credentials are never logged.
     */
    private static void registerBasicAuth(WebDriver webDriver) {
        String user = com.vro.rfc.config.ConfigReader.getEnvOrDotenv("BASIC_AUTH_USER");
        String pass = com.vro.rfc.config.ConfigReader.getEnvOrDotenv("BASIC_AUTH_PASS");
        if (user == null || user.isEmpty() || pass == null || pass.isEmpty()) {
            return;
        }
        if (webDriver instanceof HasAuthentication) {
            try {
                ((HasAuthentication) webDriver).register(() -> new UsernameAndPassword(user, pass));
                logger.info("Basic Auth credentials registered from environment");
            } catch (RuntimeException e) {
                // Basic Auth needs a Selenium DevTools implementation that matches the installed Chrome; when none
                // exists (newer Chrome than the Selenium version) registration throws. Do not abort browser start-up:
                // pages that do not show a Basic Auth popup work without it. Credentials are never logged.
                logger.warn("Basic Auth registration failed ({}) - continuing without it; update selenium-devtools "
                        + "for this Chrome version if the environment really asks for Basic Auth", e.getClass().getSimpleName());
            }
        } else {
            logger.warn("Basic Auth env vars set but this browser does not support HasAuthentication");
        }
    }

    private static WebDriver createDriver(String browser, boolean headless) {
        switch (browser.toLowerCase()) {
            case "firefox": {
                FirefoxOptions options = new FirefoxOptions();
                if (headless) {
                    options.addArguments("-headless");
                }
                return new FirefoxDriver(options);
            }
            case "edge":
            case "msedge": {
                EdgeOptions options = new EdgeOptions();
                if (headless) {
                    options.addArguments("--headless=new", "--disable-gpu");
                }
                options.addArguments("--window-size=1920,1080");
                return new EdgeDriver(options);
            }
            case "chrome":
            default: {
                ChromeOptions options = new ChromeOptions();
                if (headless) {
                    options.addArguments("--headless=new", "--disable-gpu");
                }
                options.addArguments("--window-size=1920,1080", "--no-sandbox", "--disable-dev-shm-usage");
                options.setUnhandledPromptBehaviour(UnexpectedAlertBehaviour.DISMISS);
                return new ChromeDriver(options);
            }
        }
    }
}
