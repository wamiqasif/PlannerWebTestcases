package com.vro.rfc.utils;

import com.vro.rfc.config.ConfigReader;
import org.openqa.selenium.By;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;

import java.time.Duration;
import java.util.function.Function;

/**
 * Thin wrapper around WebDriverWait (itself a FluentWait) for the UI conditions
 * RFC tests actually need. No Thread.sleep() anywhere in this framework.
 */
public final class WaitUtils {

    private final WebDriver driver;
    private final Duration timeout;

    public WaitUtils(WebDriver driver) {
        this(driver, ConfigReader.getExplicitWait());
    }

    public WaitUtils(WebDriver driver, int timeoutSeconds) {
        this.driver = driver;
        this.timeout = Duration.ofSeconds(timeoutSeconds);
    }

    private WebDriverWait newWait() {
        return new WebDriverWait(driver, timeout);
    }

    public WebElement waitForVisible(By locator) {
        return newWait().until(ExpectedConditions.visibilityOfElementLocated(locator));
    }

    public WebElement waitForVisible(WebElement element) {
        return newWait().until(ExpectedConditions.visibilityOf(element));
    }

    public WebElement waitForClickable(By locator) {
        return newWait().until(ExpectedConditions.elementToBeClickable(locator));
    }

    public WebElement waitForClickable(WebElement element) {
        return newWait().until(ExpectedConditions.elementToBeClickable(element));
    }

    public boolean waitForInvisible(By locator) {
        return newWait().until(ExpectedConditions.invisibilityOfElementLocated(locator));
    }

    public boolean waitForText(By locator, String text) {
        return newWait().until(ExpectedConditions.textToBePresentInElementLocated(locator, text));
    }

    /**
     * Generic polling wait on a custom timeout, for long asynchronous operations (for example a
     * server-side file import that takes minutes) where the default explicit wait is too short.
     * Polls every 2 seconds by default; throws TimeoutException with the given description when it expires.
     */
    public <T> T waitUntil(Function<WebDriver, T> condition, int timeoutSeconds, String description) {
        return waitUntil(condition, timeoutSeconds, 2, description);
    }

    /** Same as above with an explicit polling interval (for example 5 s for long server-side imports). */
    public <T> T waitUntil(Function<WebDriver, T> condition, int timeoutSeconds, int pollSeconds, String description) {
        return waitUntil(condition, timeoutSeconds, Duration.ofSeconds(pollSeconds), description);
    }

    /** Same with a fine-grained polling interval (for example 100 ms to detect that an element stopped moving). */
    public <T> T waitUntil(Function<WebDriver, T> condition, int timeoutSeconds, Duration poll, String description) {
        return new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                .pollingEvery(poll)
                .withMessage(description)
                .until(condition);
    }

    public boolean waitForUrlContains(String fragment) {
        return newWait().until(ExpectedConditions.urlContains(fragment));
    }

    /**
     * Non-throwing presence check on a short custom timeout - used for session/state
     * recovery checks where "not there" is an expected, handled outcome rather than a
     * test failure.
     */
    public boolean isPresentWithin(By locator, int timeoutSeconds) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSeconds))
                    .until(ExpectedConditions.visibilityOfElementLocated(locator));
            return true;
        } catch (TimeoutException e) {
            return false;
        }
    }
}
