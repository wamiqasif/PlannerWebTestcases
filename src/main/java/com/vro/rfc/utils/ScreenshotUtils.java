package com.vro.rfc.utils;

import com.vro.rfc.constants.FrameworkConstants;
import org.apache.commons.io.FileUtils;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.openqa.selenium.WebDriver;

import org.openqa.selenium.chromium.HasCdp;

import java.io.File;
import java.util.HashMap;
import java.util.Map;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;

public final class ScreenshotUtils {

    private ScreenshotUtils() {
    }

    /**
     * Saves a screenshot as RFC001_verifyPortfolioWorkflow_20260928_143000.png
     * and returns its path, or null if the driver can't be screenshotted.
     */
    public static String capture(WebDriver driver, String rfcId, String testName) throws IOException {
        if (!(driver instanceof TakesScreenshot)) {
            return null;
        }

        File dir = new File(FrameworkConstants.SCREENSHOT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }

        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String fileName = String.format("%s_%s_%s.png", rfcId, testName, timestamp);

        File src = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
        File dest = new File(dir, fileName);
        FileUtils.copyFile(src, dest);
        return dest.getPath();
    }

    /**
     * Whole-page screenshot (not just the visible viewport) as base64, for embedding in the HTML report.
     * Chrome/Edge use the DevTools protocol; any other driver (or a protocol error) falls back to the viewport shot.
     * Returns null if the driver cannot take screenshots at all.
     */
    public static String fullPageBase64(WebDriver driver) {
        if (driver instanceof HasCdp) {
            try {
                Map<String, Object> metrics = ((HasCdp) driver).executeCdpCommand("Page.getLayoutMetrics", new HashMap<>());
                @SuppressWarnings("unchecked")
                Map<String, Object> size = (Map<String, Object>) metrics.get("cssContentSize");
                double w = ((Number) size.get("width")).doubleValue();
                double h = Math.min(((Number) size.get("height")).doubleValue(), 16000);
                Map<String, Object> clip = new HashMap<>();
                clip.put("x", 0);
                clip.put("y", 0);
                clip.put("width", w);
                clip.put("height", h);
                clip.put("scale", 1);
                Map<String, Object> args = new HashMap<>();
                args.put("format", "png");
                args.put("captureBeyondViewport", true);
                args.put("clip", clip);
                Object data = ((HasCdp) driver).executeCdpCommand("Page.captureScreenshot", args).get("data");
                if (data != null) {
                    return String.valueOf(data);
                }
            } catch (RuntimeException ignored) {
                // fall through to the viewport screenshot
            }
        }
        if (driver instanceof TakesScreenshot) {
            return ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64);
        }
        return null;
    }

    /** Visible-viewport screenshot as base64 (use for modals: they are fixed overlays, a full-page clip would miss them). */
    public static String fullPageBase64Viewport(WebDriver driver) {
        return driver instanceof TakesScreenshot ? ((TakesScreenshot) driver).getScreenshotAs(OutputType.BASE64) : null;
    }
}
