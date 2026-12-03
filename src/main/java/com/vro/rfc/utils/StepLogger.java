package com.vro.rfc.utils;

import java.util.function.Consumer;

/**
 * Bridge that lets page objects (src/main) put steps into the ExtentReports HTML trace, which
 * lives in src/test. TestListener installs the sink when the suite starts; without a sink
 * (e.g. OtpCli, plain main) steps are simply dropped, the SLF4J log is unaffected.
 */
public final class StepLogger {

    private static volatile Consumer<String> sink;

    private StepLogger() { }

    public static void setSink(Consumer<String> reportSink) { sink = reportSink; }

    public static void log(String message) {
        Consumer<String> s = sink;
        if (s != null) s.accept(message);
    }
}
