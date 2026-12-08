package com.vro.rfc.listeners;

import com.aventstack.extentreports.ExtentReports;
import com.aventstack.extentreports.ExtentTest;
import com.aventstack.extentreports.MediaEntityBuilder;
import com.aventstack.extentreports.Status;
import com.aventstack.extentreports.reporter.ExtentSparkReporter;
import com.vro.rfc.base.BaseTest;
import com.vro.rfc.constants.FrameworkConstants;
import com.vro.rfc.utils.ScreenshotUtils;
import com.vro.rfc.utils.StepLogger;
import org.openqa.selenium.WebDriver;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.vro.rfc.base.Verify;
import org.testng.IInvokedMethod;
import org.testng.IInvokedMethodListener;
import org.testng.ITestContext;
import org.testng.ITestListener;
import org.testng.ITestResult;

import java.io.File;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * Drives the ExtentReports HTML report and screenshot-on-failure. Registered once
 * via testng.xml's &lt;listeners&gt; - not via @Listeners on test classes.
 */
public class TestListener implements ITestListener, IInvokedMethodListener {

    private static final Logger logger = LoggerFactory.getLogger(TestListener.class);

    private static ExtentReports extent;
    private static ExtentTest currentTest;
    private static ExtentTest lastTest;
    /** The result whose onTestStart created {@link #currentTest} (to tell "skipped while running" from "never started"). */
    private static ITestResult startedResult;
    /** Steps logged while a @Before* configuration method runs: replayed into the NEXT test that starts. */
    private static final List<String> pendingSetupSteps = new ArrayList<>();
    private static volatile boolean inBeforeConfig;
    private static volatile boolean inAfterConfig;

    @Override
    public void onStart(ITestContext context) {
        File dir = new File(FrameworkConstants.REPORT_DIR);
        if (!dir.exists()) {
            dir.mkdirs();
        }
        String timestamp = new SimpleDateFormat("yyyyMMdd_HHmmss").format(new Date());
        String reportPath = dir.getPath() + File.separator + "RFC_Execution_Report_" + timestamp + ".html";

        ExtentSparkReporter spark = new ExtentSparkReporter(reportPath);
        // Bundle CSS/JS next to the report instead of loading them from cdn.jsdelivr.net / stackpath: when the CDN is
        // blocked or unreachable (VPN, office proxy, offline) the page renders without its script and test logs never show.
        spark.config().setOfflineMode(true);
        extent = new ExtentReports();
        extent.attachReporter(spark);
        StepLogger.setSink(TestListener::logStep);
    }

    @Override
    public void onTestStart(ITestResult result) {
        String rfcId = extractRfcId(result);
        startedResult = result;
        currentTest = extent.createTest(result.getMethod().getMethodName(), result.getMethod().getDescription());
        synchronized (pendingSetupSteps) {
            for (String step : pendingSetupSteps) {
                currentTest.log(Status.INFO, "[setup] " + step);
            }
            pendingSetupSteps.clear();
        }
        logger.info("{} started", rfcId);
    }

    @Override
    public void onTestSuccess(ITestResult result) {
        String rfcId = extractRfcId(result);
        currentTest.log(Status.PASS, "Test passed");
        lastTest = currentTest;
        logger.info("{} completed", rfcId);
    }

    /**
     * Skipped tests (SkipException inside the test, or skipped because a @Before* configuration method failed)
     * must be reported as SKIPPED. Without this handler the report showed them as PASS with 0 ms.
     */
    @Override
    public void onTestSkipped(ITestResult result) {
        String reason = result.getThrowable() != null ? String.valueOf(result.getThrowable().getMessage()) : "skipped";
        if (reason.length() > 300) {
            reason = reason.substring(0, 300) + "...";
        }
        // A test that STARTED (SkipException thrown inside the method) already has its node: reuse it, otherwise the
        // report shows two entries (an empty one counted as PASS + the SKIP one, seen for TC-004). Only skips of
        // tests that never started (failed @Before config) need a new node.
        ExtentTest node = (startedResult == result && currentTest != null)
                ? currentTest
                : extent.createTest(result.getMethod().getMethodName(), result.getMethod().getDescription());
        node.log(Status.SKIP, "SKIPPED: " + reason);
        lastTest = node;
        currentTest = null;
        logger.warn("{} SKIPPED: {}", extractRfcId(result), reason);
    }

    @Override
    public void onTestFailure(ITestResult result) {
        String rfcId = extractRfcId(result);
        logger.error("{} failed: {}", rfcId, result.getThrowable() != null ? result.getThrowable().getMessage() : "unknown error");

        WebDriver driver = BaseTest.getDriver();
        currentTest.log(Status.FAIL, result.getThrowable());
        lastTest = currentTest;

        if (driver != null) {
            try {
                String screenshotPath = ScreenshotUtils.capture(driver, rfcId, result.getMethod().getMethodName());
                if (screenshotPath != null) {
                    currentTest.addScreenCaptureFromPath(screenshotPath);
                }
            } catch (Exception e) {
                logger.error("Screenshot capture failed", e);
            }
            currentTest.info("Current URL: " + driver.getCurrentUrl());
        }
    }

    @Override
    public void onFinish(ITestContext context) {
        if (extent != null) {
            extent.flush();
        }
    }

    /**
     * Adds a step to the currently running test's report entry. Called from
     * BaseTest.logStep() so every test/page-object step shows up in the HTML
     * report, not just the final pass/fail status. Console logging is a separate
     * concern, handled by the SLF4J logger the caller passes through BaseTest.
     */
    public static void logStep(String message) {
        if (inBeforeConfig || (currentTest == null && !inAfterConfig)) {
            // class/suite setup: keep it and replay it into the next test, instead of writing it into the
            // previous test (setup steps of TC-005 used to appear under TC-039)
            synchronized (pendingSetupSteps) {
                pendingSetupSteps.add(message);
            }
        } else if (inAfterConfig && lastTest != null) {
            lastTest.log(Status.INFO, "[cleanup] " + message);
        } else if (currentTest != null) {
            currentTest.log(Status.INFO, message);
        }
    }

    /** Embeds a screenshot (base64 PNG) into the running test's report entry; the image lives inside the HTML file. */
    public static void attachScreenshot(String title, String base64) {
        if (currentTest != null && base64 != null) {
            currentTest.info(title, MediaEntityBuilder.createScreenCaptureFromBase64String(base64).build());
        }
    }

    // ---- invoked-method hooks: configuration scoping + "no real assertion" guard --------------------------

    @Override
    public void beforeInvocation(IInvokedMethod method, ITestResult testResult) {
        if (method.isConfigurationMethod()) {
            boolean after = method.getTestMethod().isAfterClassConfiguration()
                    || method.getTestMethod().isAfterMethodConfiguration()
                    || method.getTestMethod().isAfterTestConfiguration()
                    || method.getTestMethod().isAfterSuiteConfiguration();
            inAfterConfig = after;
            inBeforeConfig = !after;
        } else {
            Verify.reset();
        }
    }

    @Override
    public void afterInvocation(IInvokedMethod method, ITestResult testResult) {
        if (method.isConfigurationMethod()) {
            inBeforeConfig = false;
            inAfterConfig = false;
            return;
        }
        String name = testResult.getMethod().getMethodName();
        int assertions = Verify.count();
        // A test of the NPS RFC must execute at least one real (Verify) assertion to be allowed to PASS.
        if (testResult.getStatus() == ITestResult.SUCCESS
                && testResult.getTestClass().getRealClass().getSimpleName().startsWith("Nps")
                && assertions == 0) {
            testResult.setStatus(ITestResult.FAILURE);
            testResult.setThrowable(new AssertionError("Test finished without executing any real assertion (Verify.*)"));
            if (currentTest != null) {
                currentTest.log(Status.FAIL, "Test finished without executing any real assertion (Verify.*)");
            }
            logger.error("{} had no real assertion - marked as FAILED", name);
        }
        logger.info("RESULT {} status={} verifyAssertions={}", name, statusName(testResult.getStatus()), assertions);
    }

    private static String statusName(int status) {
        switch (status) {
            case ITestResult.SUCCESS: return "PASS";
            case ITestResult.FAILURE: return "FAIL";
            case ITestResult.SKIP: return "SKIP";
            default: return String.valueOf(status);
        }
    }

    private String extractRfcId(ITestResult result) {
        String className = result.getTestClass().getRealClass().getSimpleName();
        int underscore = className.indexOf('_');
        return underscore > 0 ? className.substring(0, underscore) : className;
    }
}
