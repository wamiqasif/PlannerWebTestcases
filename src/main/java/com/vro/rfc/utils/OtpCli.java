package com.vro.rfc.utils;

/**
 * Command-line OTP fetcher (Claude Code / manual use).
 *
 * Usage:
 *   mvn -q compile exec:java -Dexec.mainClass=utils.OtpCli \
 *       -Dexec.args="<senderEmail> <startEpochMillis> [timeoutSec]"
 *
 * Prints ONLY the OTP on stdout, e.g. OTP=482913
 */
public class OtpCli {
    public static void main(String[] args) throws Exception {
        if (args.length < 2) {
            System.err.println("Usage: OtpCli <senderEmail> <startEpochMillis> [timeoutSec]");
            System.exit(2);
        }
        String sender = args[0];
        long start = Long.parseLong(args[1]);
        int timeout = args.length > 2 ? Integer.parseInt(args[2]) : 60;

        String otp = new GmailOtpReader().waitForOtp(sender, start, timeout);
        System.out.println("OTP=" + otp);
    }
}