package com.vro.rfc.utils;

import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import com.google.api.client.json.JsonFactory;
import com.google.api.services.gmail.model.Message;

import com.google.api.client.auth.oauth2.Credential;
import com.google.api.client.extensions.java6.auth.oauth2.AuthorizationCodeInstalledApp;
import com.google.api.client.extensions.jetty.auth.oauth2.LocalServerReceiver;
import com.google.api.client.googleapis.auth.oauth2.GoogleAuthorizationCodeFlow;
import com.google.api.client.googleapis.auth.oauth2.GoogleClientSecrets;
import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import com.google.api.client.http.javanet.NetHttpTransport;
import com.google.api.client.json.gson.GsonFactory;
import com.google.api.client.util.store.FileDataStoreFactory;
import com.google.api.services.gmail.Gmail;
import com.google.api.services.gmail.GmailScopes;
import com.google.api.services.gmail.model.ListMessagesResponse;
import com.google.api.services.gmail.model.MessagePart;

/**
 * Reads OTP from Gmail using Gmail API (read-only).
 * Needs src/main/resources/credentials.json (OAuth Desktop client).
 * First run opens browser for login; token is saved in ./tokens (add to .gitignore).
 */
public class GmailOtpReader {

    private static final String APP_NAME = "otp-reader";
    private static final JsonFactory JSON = GsonFactory.getDefaultInstance();
    private static final String TOKENS_DIR = "tokens";
    private static final String CREDENTIALS = "/credentials.json";
    private static final String USER = "me";

    // 6-digit OTP. 4-digit ho to \\d{4} kar do.
    private static final Pattern OTP_PATTERN = Pattern.compile("\\b(\\d{6})\\b");

    private static final int FALLBACK_GRACE_SEC = 25;
    private static final long OTP_VALIDITY_MS = 9 * 60 * 1000L;

    private final Gmail service;

    public GmailOtpReader() throws Exception {
        NetHttpTransport transport = GoogleNetHttpTransport.newTrustedTransport();
        service = new Gmail.Builder(transport, JSON, getCredentials(transport))
                .setApplicationName(APP_NAME)
                .build();
    }

    private static Credential getCredentials(NetHttpTransport transport) throws IOException {
        InputStream in = GmailOtpReader.class.getResourceAsStream(CREDENTIALS);
        if (in == null) {
            throw new FileNotFoundException("credentials.json not found in src/main/resources");
        }
        GoogleClientSecrets secrets =
                GoogleClientSecrets.load(JSON, new InputStreamReader(in, StandardCharsets.UTF_8));

        GoogleAuthorizationCodeFlow flow = new GoogleAuthorizationCodeFlow.Builder(
                transport, JSON, secrets, List.of(GmailScopes.GMAIL_READONLY))
                .setDataStoreFactory(new FileDataStoreFactory(new File(TOKENS_DIR)))
                .setAccessType("offline")
                .build();

        LocalServerReceiver receiver = new LocalServerReceiver.Builder().setPort(8888).build();
        return new AuthorizationCodeInstalledApp(flow, receiver).authorize("user");
    }

    /**
     * Polls inbox until an OTP mail arrives.
     *
     * @param fromEmail   sender address of OTP mail
     * @param afterMillis System.currentTimeMillis() noted BEFORE clicking "Send OTP"
     * @param timeoutSec  max wait in seconds
     */
    public String waitForOtp(String fromEmail, long afterMillis, int timeoutSec) throws Exception {
        
        long queryFrom = Math.min(afterMillis, System.currentTimeMillis() - OTP_VALIDITY_MS);
        String query = "from:" + fromEmail + " subject:\"One Time Password\" after:" + (queryFrom / 1000 - 60);
        long begin = System.currentTimeMillis();
        long end = begin + timeoutSec * 1000L;

        while (System.currentTimeMillis() < end) {
            // The app re-issues the SAME OTP (and sends no new mail) when asked again within its 10 min validity.
            // If no mail newer than afterMillis shows up within the grace period, fall back to the newest OTP mail
            // that is still inside the validity window (9 min, a safety margin).
            boolean fallback = System.currentTimeMillis() - begin >= FALLBACK_GRACE_SEC * 1000L;
            long minAccepted = fallback
                    ? Math.min(afterMillis - 5000, System.currentTimeMillis() - OTP_VALIDITY_MS)
                    : afterMillis - 5000;
            ListMessagesResponse res = service.users().messages().list(USER)
                    .setQ(query).setMaxResults(5L).execute();

            if (res.getMessages() != null) {
                for (Message m : res.getMessages()) { // newest first
                    Message full = service.users().messages().get(USER, m.getId())
                            .setFormat("full").execute();

                    // purane OTP mails skip (5 sec buffer for clock difference)
                    if (full.getInternalDate() < minAccepted) continue;

                    String otp = extractOtp(full.getSnippet());
                    if (otp == null) otp = extractOtp(getBody(full.getPayload()));
                    if (otp != null) return otp;
                }
            }
            Thread.sleep(3000);
        }
        throw new RuntimeException("OTP mail not received from " + fromEmail + " within " + timeoutSec + "s");
    }

    private String getBody(MessagePart part) {
        if (part == null) return "";
        StringBuilder sb = new StringBuilder();
        if (part.getBody() != null && part.getBody().getData() != null) {
            sb.append(new String(part.getBody().decodeData(), StandardCharsets.UTF_8));
        }
        if (part.getParts() != null) {
            for (MessagePart p : part.getParts()) sb.append(' ').append(getBody(p));
        }
        return sb.toString();
    }

    private String extractOtp(String text) {
        if (text == null) return null;
        String clean = text
                .replaceAll("(?is)<(style|script)[^>]*>.*?</\\1>", " ") // CSS colour codes hatao
                .replaceAll("<[^>]+>", " ");                           // HTML tags hatao
        Matcher m = OTP_PATTERN.matcher(clean);
        return m.find() ? m.group(1) : null;
    }
}