package com.vro.rfc.base;

import com.vro.rfc.listeners.TestListener;
import org.testng.Assert;

/**
 * Thin wrapper over TestNG Assert that writes every assertion (pass or fail) into the
 * ExtentReports trace, so the report shows what was verified, not just the final status.
 * The message argument is the same human-readable text the assertion already carried.
 */
public final class Verify {

    private static final ThreadLocal<int[]> COUNT = ThreadLocal.withInitial(() -> new int[1]);

    private Verify() { }

    /** Number of Verify assertions executed (pass or fail) by the current test since {@link #reset()}. */
    public static int count() {
        return COUNT.get()[0];
    }

    public static void reset() {
        COUNT.get()[0] = 0;
    }

    public static void assertTrue(boolean condition, String message) {
        run("assertTrue", message, () -> Assert.assertTrue(condition, message));
    }

    public static void assertFalse(boolean condition, String message) {
        run("assertFalse", message, () -> Assert.assertFalse(condition, message));
    }

    public static void assertEquals(Object actual, Object expected, String message) {
        run("assertEquals(expected=" + expected + ")", message, () -> Assert.assertEquals(actual, expected, message));
    }

    private static void run(String kind, String message, Runnable assertion) {
        COUNT.get()[0]++;
        try {
            assertion.run();
        } catch (AssertionError e) {
            TestListener.logStep("ASSERT FAIL [" + kind + "] " + message);
            throw e;
        }
        TestListener.logStep("ASSERT PASS [" + kind + "] (on failure this reports: \"" + message + "\")");
    }
}
