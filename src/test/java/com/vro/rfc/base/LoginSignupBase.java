package com.vro.rfc.base;

import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.pages.LoginSignupPage;
import com.vro.rfc.utils.ImapOtpReader;
import com.vro.rfc.utils.TestDataUtils;
import org.openqa.selenium.WebDriver;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

import java.util.Properties;

/**
 * Shared plumbing for the Login / Sign-up RFC test class (LoginSignupTest): isolated browser, throwaway identities, OTP mail reading, limits switches.
 *
 * Isolation from the other RFCs (CLAUDE.md lifecycle): every subclass drives its OWN logged-out browser
 * ({@link DriverManager#createIsolatedDriver()}), uses only throwaway identities (plus-addresses of the
 * login-signup mailbox) and never touches the shared authenticated session.
 *
 * QA rations OTPs (5 an hour per identifier, 20 an hour per IP), so tests that send many OTPs are "heavy" and
 * are SKIPPED (never faked) unless the run passes -Dheavy.tests=true; the 10-minute expiry test needs
 * -Dlong.tests=true.
 */
public abstract class LoginSignupBase extends BaseTest {

    protected static final String OTP_SENDER = "websitehelp@valueresearchonline.com";
    protected static final String MAILBOX_KEY = "LOGIN_SIGNUP_MAILBOX";
    protected static final String PASSWORD_KEY = "LOGIN_SIGNUP_APP_PASSWORD";
    /** QA mail delivery was seen taking up to ~3 minutes on 2026-12-09 (the sheet wants 95% within 10 s: PF-03). */
    protected static final int OTP_WAIT_SEC = 240;
    protected static final String LOGOUT_URL = "https://qa.valueresearch.in/logout/?site-code=VROL&target=%2F&ln=en";

    protected WebDriver isolated;
    protected LoginSignupPage page;
    protected Properties data;
    protected ImapOtpReader mail;
    /** Millis noted right BEFORE the last OTP request. */
    protected long otpRequestedAt;

    @BeforeClass(alwaysRun = true)
    public void initLoginSheet() throws Exception {
        data = TestDataUtils.loadProperties("login-signup.properties");
        isolated = DriverManager.createIsolatedDriver();
        page = new LoginSignupPage(isolated);
        page.installRecorder();
        String mailbox = data.getProperty("throwaway.email");
        if (ImapOtpReader.isConfigured(MAILBOX_KEY, PASSWORD_KEY, mailbox)) {
            mail = new ImapOtpReader(MAILBOX_KEY, PASSWORD_KEY, mailbox);
        }
    }

    @AfterClass(alwaysRun = true)
    public void closeLoginSheet() {
        if (isolated != null) {
            isolated.quit();
        }
    }

    /** Public/logged-out pages only: BaseTest must not navigate the shared browser for these classes. */
    @Override
    protected boolean requiresAuthenticatedSession() {
        return false;
    }

    protected String throwaway() {
        return data.getProperty("throwaway.email");
    }

    /** A new, never-used identifier in the throwaway mailbox (Test data A: "use a fresh one each run"). */
    protected String freshEmail(String tag) {
        String base = throwaway();
        int at = base.indexOf('@');
        String local = base.substring(0, at).replaceAll("\\+.*", "");
        return local + "+ls" + (System.currentTimeMillis() % 1_000_000_000L) + tag + base.substring(at);
    }

    protected void requireMailbox() {
        if (mail == null) {
            throw new SkipException("Blocked: LOGIN_SIGNUP_APP_PASSWORD not configured, cannot read the OTP mail");
        }
    }

    protected void requireHeavy(String why) {
        if (!Boolean.getBoolean("heavy.tests")) {
            throw new SkipException("Heavy test (" + why + "): run with -Dheavy.tests=true, at least an hour after the last OTP-heavy run");
        }
    }

    protected void requireLong() {
        if (!Boolean.getBoolean("long.tests")) {
            throw new SkipException("Long test (waits 10+ minutes): run with -Dlong.tests=true");
        }
    }

    /** Opens the door, notes the time and asks for an OTP for the identifier. */
    protected void requestOtp(String identifier) {
        page.openDoor();
        otpRequestedAt = System.currentTimeMillis();
        page.requestOtpFor(identifier);
    }

    protected String readOtp(String identifier) throws Exception {
        requireMailbox();
        return mail.waitForOtp(OTP_SENDER, identifier, otpRequestedAt, OTP_WAIT_SEC);
    }

    /** Full sign-in for an identifier that already has an account; leaves the browser signed in. */
    protected void signIn(String identifier) throws Exception {
        requestOtp(identifier);
        page.enterOtp(readOtp(identifier));
        if (page.waitForWelcome()) {
            page.skipWelcome();
        }
    }

    /** Sign-up for a brand-new identifier; stops ON the Welcome screen. */
    protected void signUpToWelcome(String identifier) throws Exception {
        requestOtp(identifier);
        page.enterOtp(readOtp(identifier));
        if (!page.waitForWelcome()) {
            throw new AssertionError("Welcome did not appear after the correct OTP for a new identifier " + identifier);
        }
    }

    protected void logout() {
        isolated.get(LOGOUT_URL);
    }

    /** Types a wrong OTP, waits until the boxes clear (the server has answered) and returns the message shown. */
    protected String submitWrongOtp() {
        page.typeInFirstOtpBox(data.getProperty("wrong.otp"));
        page.waits().waitUntil(d -> page.otpBoxValues().isEmpty() ? Boolean.TRUE : null, 20, "the boxes to clear after a wrong OTP");
        // the message can arrive a moment after the boxes clear (or as an alert toast)
        try {
            return page.waits().waitUntil(d -> {
                String t = page.otpMessage();
                if (t.isEmpty()) t = page.toastText();
                return t.isEmpty() ? null : t;
            }, 10, "a message after the wrong OTP");
        } catch (RuntimeException none) {
            return "";
        }
    }

    /** Waits for Resend to be available and taps it. */
    protected void resendWhenAvailable() {
        page.waits().waitUntil(d -> page.isResendEnabled(), 60, "'Resend OTP' to become available");
        page.clickResend();
    }

    /** What is on the page now plus every text that flashed past since the door was opened (toasts, reload-safe). */
    protected String seenText() {
        return bodyText() + " | " + page.recordedText();
    }

    protected String bodyText() {
        return String.valueOf(((org.openqa.selenium.JavascriptExecutor) isolated).executeScript("return document.body.innerText"));
    }
}
