package com.vro.rfc.utils;

import com.vro.rfc.config.ConfigReader;
import jakarta.mail.Address;
import jakarta.mail.Folder;
import jakarta.mail.Message;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.Session;
import jakarta.mail.Store;
import jakarta.mail.search.FromStringTerm;

import java.util.Date;
import java.util.function.Predicate;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reads the OTP mail over IMAP with a Gmail APP PASSWORD (no OAuth browser consent, no expiring token).
 * Same idea as {@link GmailOtpReader}, but the credentials come from config:
 *   GMAIL_APP_PASSWORD  - 16-character Google app password (env var, -D property or project-root .env; never committed)
 *   HANGOUT_QA_EMAIL    - the mailbox that receives the OTP mails (wmqasif@gmail.com)
 * The mailbox is opened read-only: nothing is marked read or deleted.
 *
 * Only dev/QA environments (CLAUDE.md "OTP handling"). The password is never logged.
 */
public class ImapOtpReader {

    public static final String PASSWORD_KEY = "GMAIL_APP_PASSWORD";
    public static final String MAILBOX_KEY = "HANGOUT_QA_EMAIL";

    private static final Pattern OTP_PATTERN = Pattern.compile("\\b(\\d{6})\\b");
    /** The app re-issues the same OTP (no new mail) when asked again inside its 10 minute validity. */
    private static final int FALLBACK_GRACE_SEC = 25;
    private static final long OTP_VALIDITY_MS = 9 * 60 * 1000L;

    private final String mailbox;
    private final String appPassword;

    /** True when both the mailbox and the app password are configured (default Hangout keys); use it to SkipException. */
    public static boolean isConfigured() {
        return isConfigured(MAILBOX_KEY, PASSWORD_KEY, null);
    }

    /**
     * Same check for a reader with its OWN keys, so two mailboxes never share credentials.
     * @param defaultMailbox used when mailboxKey is not set (e.g. the throwaway address without its +tag); may be null
     */
    public static boolean isConfigured(String mailboxKey, String passwordKey, String defaultMailbox) {
        String mb = ConfigReader.getEnvOrDotenv(mailboxKey);
        return (mb != null || defaultMailbox != null) && ConfigReader.getEnvOrDotenv(passwordKey) != null;
    }

    /** Reader for the Hangout mailbox (HANGOUT_QA_EMAIL + GMAIL_APP_PASSWORD). */
    public ImapOtpReader() {
        this(MAILBOX_KEY, PASSWORD_KEY, null);
    }

    public ImapOtpReader(String mailboxKey, String passwordKey, String defaultMailbox) {
        String mb = ConfigReader.getEnvOrDotenv(mailboxKey);
        this.mailbox = mb != null ? mb : defaultMailbox;
        String rawPassword = ConfigReader.getEnvOrDotenv(passwordKey);
        // Google shows app passwords as "abcd efgh ijkl mnop"; IMAP wants them without the spaces.
        this.appPassword = rawPassword == null ? null : rawPassword.replaceAll("\\s+", "");
        if (mailbox == null || appPassword == null) {
            throw new IllegalStateException(passwordKey + " (and " + mailboxKey + ") must be configured");
        }
    }

    /**
     * Polls the inbox until an OTP mail arrives.
     *
     * @param fromEmail   sender of the OTP mail
     * @param toContains  only mails whose To/Delivered-To header contains this text (e.g. the throwaway address), so one
     *                    test never reads the OTP meant for another. Null/empty = no recipient filter.
     * @param afterMillis System.currentTimeMillis() noted BEFORE the OTP was requested
     * @param timeoutSec  maximum wait
     */
    public String waitForOtp(String fromEmail, String toContains, long afterMillis, int timeoutSec) throws Exception {
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.host", "imap.gmail.com");
        props.put("mail.imaps.port", "993");
        props.put("mail.imaps.ssl.enable", "true");
        props.put("mail.imaps.connectiontimeout", "15000");
        props.put("mail.imaps.timeout", "30000");

        long begin = System.currentTimeMillis();
        long end = begin + timeoutSec * 1000L;
        try (Store store = Session.getInstance(props).getStore("imaps")) {
            store.connect("imap.gmail.com", mailbox, appPassword);
            Folder inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);
            try {
                boolean firstPass = true;
                while (System.currentTimeMillis() < end) {
                    if (!firstPass) { inbox.close(false); inbox.open(Folder.READ_ONLY); } // fresh snapshot: new mail only shows after a reopen
                    firstPass = false;
                    boolean fallback = System.currentTimeMillis() - begin >= FALLBACK_GRACE_SEC * 1000L;
                    long minAccepted = fallback
                            ? Math.min(afterMillis - 5000, System.currentTimeMillis() - OTP_VALIDITY_MS)
                            : afterMillis - 5000;
                    // Re-run the search each pass: IMAP folders only show new mail after a fresh search/NOOP.
                    Message[] found = inbox.search(new FromStringTerm(fromEmail));
                    for (int i = found.length - 1; i >= 0 && i >= found.length - 15; i--) { // newest first
                        Message m = found[i];
                        Date received = m.getReceivedDate() != null ? m.getReceivedDate() : m.getSentDate();
                        if (received == null || received.getTime() < minAccepted) continue;
                        if (toContains != null && !toContains.isEmpty() && !recipients(m).contains(toContains.toLowerCase())) continue;
                        String subject = m.getSubject() == null ? "" : m.getSubject();
                        String lower = subject.toLowerCase();
                        if (!lower.contains("otp") && !lower.contains("one time password")) continue;
                        String otp = extractOtp(subject);
                        if (otp == null) otp = extractOtp(bodyOf(m));
                        if (otp != null) return otp;
                    }
                    Thread.sleep(3000);
                }
            } finally {
                inbox.close(false);
            }
        }
        throw new RuntimeException("OTP mail not received from " + fromEmail
                + (toContains == null || toContains.isEmpty() ? "" : " for " + toContains) + " within " + timeoutSec + "s");
    }

    /** One mail as the tests need it (subject, recipients, readable body text, arrival time). */
    public static final class Mail {
        public final String subject;
        public final String to;
        public final String body;
        public final long receivedAt;

        Mail(String subject, String to, String body, long receivedAt) {
            this.subject = subject;
            this.to = to;
            this.body = body;
            this.receivedAt = receivedAt;
        }
    }

    /**
     * Polls for any mail (not only OTP mails), e.g. to check an OTP mail's subject/body or an owner alert.
     *
     * @param fromEmail  sender filter; null = any sender (the newest 40 mails are scanned)
     * @param toContains recipient filter (case-insensitive); null/empty = any
     * @param accept     extra filter on the mail (e.g. subject contains "alert"); null = accept the first match
     */
    public Mail waitForMail(String fromEmail, String toContains, long afterMillis, int timeoutSec,
                            Predicate<Mail> accept) throws Exception {
        Properties props = new Properties();
        props.put("mail.store.protocol", "imaps");
        props.put("mail.imaps.connectiontimeout", "15000");
        props.put("mail.imaps.timeout", "30000");
        long end = System.currentTimeMillis() + timeoutSec * 1000L;
        try (Store store = Session.getInstance(props).getStore("imaps")) {
            store.connect("imap.gmail.com", mailbox, appPassword);
            Folder inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_ONLY);
            try {
                boolean firstPass = true;
                while (System.currentTimeMillis() < end) {
                    if (!firstPass) { inbox.close(false); inbox.open(Folder.READ_ONLY); }
                    firstPass = false;
                    Message[] candidates;
                    if (fromEmail != null) {
                        candidates = inbox.search(new FromStringTerm(fromEmail));
                    } else {
                        int n = inbox.getMessageCount();
                        candidates = inbox.getMessages(Math.max(1, n - 39), n);
                    }
                    for (int i = candidates.length - 1; i >= 0 && i >= candidates.length - 40; i--) {
                        Message m = candidates[i];
                        Date received = m.getReceivedDate() != null ? m.getReceivedDate() : m.getSentDate();
                        if (received == null || received.getTime() < afterMillis - 5000) continue;
                        String to = recipients(m);
                        if (toContains != null && !toContains.isEmpty() && !to.contains(toContains.toLowerCase())) continue;
                        String body = bodyOf(m).replaceAll("(?is)<(style|script)[^>]*>.*?</\\1>", " ")
                                .replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
                        Mail mail = new Mail(m.getSubject() == null ? "" : m.getSubject(), to, body, received.getTime());
                        if (accept == null || accept.test(mail)) return mail;
                    }
                    Thread.sleep(3000);
                }
            } finally {
                inbox.close(false);
            }
        }
        throw new RuntimeException("No matching mail" + (toContains == null ? "" : " for " + toContains) + " within " + timeoutSec + "s");
    }

    private static String recipients(Message m) throws Exception {
        StringBuilder sb = new StringBuilder();
        Address[] to = m.getAllRecipients();
        if (to != null) for (Address a : to) sb.append(a).append(' ');
        String[] delivered = m.getHeader("Delivered-To");
        if (delivered != null) for (String d : delivered) sb.append(d).append(' ');
        return sb.toString().toLowerCase();
    }

    private static String bodyOf(Part part) throws Exception {
        if (part.isMimeType("text/*")) {
            Object content = part.getContent();
            return content == null ? "" : content.toString();
        }
        if (part.isMimeType("multipart/*")) {
            Multipart mp = (Multipart) part.getContent();
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < mp.getCount(); i++) sb.append(' ').append(bodyOf(mp.getBodyPart(i)));
            return sb.toString();
        }
        return "";
    }

    private static String extractOtp(String text) {
        if (text == null) return null;
        String clean = text
                .replaceAll("(?is)<(style|script)[^>]*>.*?</\\1>", " ") // CSS colour codes
                .replaceAll("<[^>]+>", " ");
        Matcher m = OTP_PATTERN.matcher(clean);
        return m.find() ? m.group(1) : null;
    }
}
