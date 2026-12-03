package com.vro.rfc.pages;

import com.vro.rfc.utils.StepLogger;
import com.vro.rfc.utils.WaitUtils;
import org.openqa.selenium.ElementClickInterceptedException;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Rectangle;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.PageFactory;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Duration;

public abstract class BasePage {

    protected final WebDriver driver;
    protected final WaitUtils wait;
    protected final Logger logger = LoggerFactory.getLogger(getClass());

    protected BasePage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WaitUtils(driver);
        PageFactory.initElements(driver, this);
    }

    /** Logs a step to both the console log and the ExtentReports trace. */
    protected void step(String message) {
        logger.info(message);
        StepLogger.log(message);
    }

    /** Logs a verification-style lookup ("Check: x -> YES/NO") and returns the result unchanged. */
    protected boolean check(String what, boolean result) {
        step("Check: " + what + " -> " + (result ? "YES" : "NO"));
        return result;
    }

    /** Logs a value read from the page ("Read: x = value") and returns it unchanged. */
    protected <T> T read(String what, T value) {
        step("Read: " + what + " = " + value);
        return value;
    }

    /**
     * Click that survives smooth scrolling and moving layouts. Pages with {@code html { scroll-behavior: smooth }}
     * animate scrollIntoView for ~600 ms; ChromeDriver clicks while the element is still sliding, so the click
     * lands elsewhere ("element click intercepted ... not clickable at point"). This scrolls with an explicit
     * instant behavior, waits until the element's position is identical on two consecutive 100 ms polls, then
     * clicks. If the click is still intercepted, the element at the click point is logged and, only when the target
     * is displayed and enabled, a logged JS click is used as the last resort.
     */
    protected void clickRobustly(WebElement element) {
        scrollToCenterAndSettle(element);
        try {
            element.click();
        } catch (ElementClickInterceptedException first) {
            step("Click intercepted by: " + elementAtCenter(element) + " - re-centering and retrying once");
            scrollToCenterAndSettle(element);
            try {
                element.click();
            } catch (ElementClickInterceptedException second) {
                step("Click intercepted again by: " + elementAtCenter(element));
                if (element.isDisplayed() && element.isEnabled()) {
                    step("Target is displayed and enabled - falling back to a JS click");
                    ((JavascriptExecutor) driver).executeScript("arguments[0].click();", element);
                } else {
                    throw second;
                }
            }
        }
    }

    private void scrollToCenterAndSettle(WebElement element) {
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].scrollIntoView({block: 'center', inline: 'nearest', behavior: 'instant'});", element);
        String[] previous = {null};
        wait.waitUntil(d -> {
            Rectangle r = element.getRect();
            String now = r.getX() + "," + r.getY() + "," + r.getWidth() + "," + r.getHeight();
            boolean stable = now.equals(previous[0]);
            previous[0] = now;
            return stable ? now : null;
        }, 10, Duration.ofMillis(100), "element never stopped moving after scrolling it into view");
    }

    private Object elementAtCenter(WebElement element) {
        return ((JavascriptExecutor) driver).executeScript(
                "var r = arguments[0].getBoundingClientRect();"
                        + "var t = document.elementFromPoint(r.x + r.width / 2, r.y + r.height / 2);"
                        + "if (!t || t === arguments[0] || arguments[0].contains(t)) return 'nothing (target itself)';"
                        + "return t.tagName + '#' + t.id + '.' + String(t.className).substring(0, 40) + ' text=[' + (t.innerText || '').trim().substring(0, 40) + ']';",
                element);
    }
}
