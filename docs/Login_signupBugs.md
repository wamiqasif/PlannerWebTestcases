# Login / Sign-up (Revision 5) - bugs found by the test-sheet automation

- **Environment:** https://qa.valueresearch.in/ (QA, desktop Chrome 1366px unless stated)
- **Found on:** 2026-12-09 (last updated 2026-12-10)
- **Source of expected results:** Google Sheet "VRO sign-in pre-deployment test cases" (case IDs below) and the Revision 5 PRD
- **Found by:** `LoginDoorSheetTest`, `LoginAccountSheetTest`, `LoginPlatformSheetTest`, `LoginLimitsSheetTest`, `LoginPrototypeScreensTest` (screens compared with `VRO_Sign-in_Prototype-v11.html`) (suite `src/test/resources/rfc-login-signup-sheet.xml`)
- **Mailbox used for OTP:** throwaway `wamiqasif+throwaway@valueresearch.in` and fresh `wamiqasif+ls<timestamp><tag>@valueresearch.in` plus-addresses

**Common precondition (all bugs):** fresh, signed-out browser session (no cookies). Open https://qa.valueresearch.in/ and click the header **Sign Up** link; the "Sign in or create your free account" modal opens. Field ids: `lsm-mail-check` (email/mobile), Continue = `lsm-stories-signup`. Never submit a real 10-digit mobile number on QA (a real SMS goes out).

**Status key:** *Confirmed* = reproduced by automation and checked by hand/probe. *Observed* = seen in the automated run, exact reproduction should be re-confirmed by a human.

## Current situation (2026-12-09 evening)

- **Updated 2026-12-10: 36 bugs listed (B-01 to B-36).** Needing a human re-check (Observed): B-05, B-10, B-15, B-25, B-31 and the mouse-focus part of B-17. All others are Confirmed. Heavy and long cases have now been run (FB-16, FB-18, SE-04..08, CD-03): see B-21, B-22, B-30, B-31.
- Original note (2026-12-09): 19 bugs listed, 12 Confirmed.
- Full sheet suite first run: 68 tests, 23 pass, 33 fail, 12 skipped. After the test-side fixes below, DR-13, AX-02 and PF-02 pass; the Account class was re-run (6 of its 17 tests pass, 3 are skipped behind AC-03, the rest are the bugs above or cascades of AC-03).
- **Not yet re-run after the fixes** (OTP rate limit: 20 per hour per IP, so wait about an hour): NL-03, AP-01, AP-07, AN-04 login event (skipped behind AC-03), SE-01 to SE-03 (Limits class), SP-02, AX-03 recheck, NL-05 (now on its own reader).
- **Not run at all:** heavy cases (`-Dheavy.tests=true`: CD-03 expiry needs `-Dlong.tests=true`, FB-16, FB-18, SE-04 to SE-08) - they send many OTPs and trigger 24 h locks.
- **Not automatable here** (placeholders in `LoginSheetNotAutomatedTest`): see `docs/LOGIN-SIGNUP-SHEET-COVERAGE.md`.
- B-17 (Tab escape) and B-16 (help text) were also confirmed by a live Playwright probe, not only by the automated run.

Test-side problems found and fixed in the automation on 2026-12-09 (not bugs): door open flake, AX-02 / PF-02 timing, FB-15 (QA shows a "Back" button, not a second "Try another way"), SP-02 (Cloudflare `cf_` cookie is not ours), wrong-OTP message timing, NL-03 depending on NL-05 closing the page. SE-01 (message after the 5th wrong OTP) has not been re-run; if it still fails it will be added as a bug with steps.

---

## Summary

| # | Sheet ID | Severity | Bug | Status |
|---|---|---|---|---|
| B-01 | DR-08 | P2 | Continue is disabled for an empty field / bad email; no inline error | Confirmed |
| B-02 | DR-06 | P1 | Mobile starting with 5 is accepted; no "6 to 9" error | Confirmed |
| B-03 | DR-07 | P2 | No "Outside India?" error for a +44 number | Confirmed |
| B-04 | CD-07 | P1 | Wrong-OTP message differs and has no attempts-left count | Confirmed |
| B-05 | CD-08 | P3 | Incomplete OTP shows "Invalid OTP" instead of "Enter all six digits." | Observed |
| B-06 | CD-06 | P1 | Resend confirmation is an old alert toast with different text, not "New OTP sent." | Confirmed |
| B-07 | CD-10 | P1 | OTP e-mail subject is not "Your Value Research OTP is NNNNNN" | Confirmed |
| B-08 | DR-18 | P1 | OTP e-mail subject reveals whether an account exists (Signup vs Login) | Confirmed |
| B-09 | DR-19 / CD-12 | P2 | Network-failure messages differ from the sheet ("No connection...") | Confirmed (DR-19) / Observed (CD-12) |
| B-10 | CD-09 | P3 | No "Open Gmail" shortcut button on the OTP screen for gmail.com | Observed |
| B-11 | AX-06 | P1 | Page scrolls horizontally at 320 px | Confirmed |
| B-12 | AX-01 | P1 | axe scan: 1 serious colour-contrast violation on the door | Confirmed |
| B-13 | SP-04 | P1 | CSP allows `unsafe-inline` for scripts | Confirmed |
| B-14 | SR-01 | P2 | `<html lang>` is not `en-IN` | Confirmed |
| B-15 | DR-11 / AC-07 / FB-19 | P2 | `auth_closed` and the `otp_*` events are not sent; QA pushes generic `eventTracking` entries instead | Observed |
| B-16 | DR-14 | P2 | Trouble-signing-in help has 5 lines, wording differs from the sheet | Confirmed |
| B-17 | AX-02 / AX-03 | P1 | Tab key leaves the door; focus is not in the door after a mouse open | Confirmed (Tab) / Observed (focus) |
| B-18 | NL-05 | P2 | Subscribe with nothing switched on shows no "Switch on at least one newsletter" message | Observed |
| B-20 | DR-05 | P1 | Spaced/prefixed mobile formats keep Continue disabled | Confirmed |
| B-21 | SE-01 / SE-04..06 / SE-08 | P1 | 5 wrong OTPs give the legacy "locked out for 30 minutes" message; no "Too many wrong attempts", no 24 h "OTPs are paused" screen | Confirmed |
| B-22 | CD-03 | P1 | Expired OTP (after 10 min) shows the generic 6-digit message, not "This OTP has expired. We have sent a new one." | Confirmed (message), new-OTP-sent not checked |
| B-23 | PS-20 / CD-01 | P1 | OTP screen for a mobile number says "Sent to 7289003758. Not there in a minute? Check spam." - e-mail wording and the number is NOT masked | Confirmed (2026-12-10) |
| B-24 | PS-21 / FB-08 | P1 | For a mobile number "Try another way" offers "Get OTP by email" instead of "Use email instead" (PRD: "Get OTP by email" removed) | Confirmed |
| B-25 | PS-24 / FB-06 | P2 | "Get OTP on WhatsApp" does not change the OTP screen ("Sent on WhatsApp to +91 72••• ••758." never shows); toast only says "Please enter the 6-digit OTP sent to your registered phone number" | Observed |
| B-26 | PS-10 / PS-20 | P3 | Resend timer reads "Resend OTP in 29s", PRD/prototype "Resend OTP in 0:29" | Confirmed |
| B-27 | PS-11 | P3 | Swap field label is "Enter your mobile number", prototype label is "Mobile number" | Confirmed |
| B-28 | PS-15 / AP-07 | P2 | No "You're signed out of VRO and Value Research Advisor." toast after logout | Confirmed |
| B-29 | AP-01 / PS-14 | P1 | Account panel is still the old "Account Settings" page; Revision 5 panel (heading, Sign-in details, Messages from us, Sign out of all other devices, Delete my account) is missing | Confirmed |
| B-30 | FB-16 | P3 | "Continue with Google" is not added to "Try another way" after the 3rd OTP send | Confirmed (2026-12-10 heavy run) |
| B-31 | FB-18 | P1 | The 6th OTP send in an hour is not refused with "5 OTPs sent in the past hour. Try again later, or continue with Google." | Observed (2026-12-10 heavy run) |
| B-32 | CD-12 | P2 | Offline while verifying the OTP: QA shows no new message at all (not even a generic one) | Confirmed (2026-12-10; part of B-09) |
| B-33 | CB-05 / CB-06 | P2 | No in-app-browser banner: with an Instagram or Facebook-app user agent the door looks the same (prototype: "Google and Apple sign-in do not work inside this app's browser...", field first) | Confirmed (user-agent override) |
| B-34 | CB-07 / CB-08 (extends B-11) | P1 | The page scrolls sideways at 375 px and 768 px (document 787 px wide); the desktop 1366 px view is fine | Confirmed |
| B-35 | CB-20 | P3 | No typo hint for e-mails such as name@gmial.com (prototype: "Did you mean name@gmail.com?...") | Observed (no typo list found in QA's script-v2.js; not tried live, because Continue would send an OTP to a real gmial.com mailbox) |
| B-36 | PS-36 | P3 | Email OTP screen lacks the line "The email also has a link that signs you in with one tap." (prototype v11 shows it under "The OTP is valid for 10 minutes.") | Confirmed (2026-12-10) |
| B-19 | AC-03 | P2 | No "You're signed in." toast for a returning reader | Confirmed (reload-safe recorder saw no toast text, 2026-12-10) |

---

## B-01 - Continue is disabled for an empty field or a bad e-mail (DR-08)

**Preconditions:** common precondition; door open on the first screen.

**Test steps**
1. Leave the "Email or mobile number" field empty.
2. Look at the Continue button, then try to click it.
3. Type `ravi@gmail` (no dot) and look at Continue again.

**Expected:** Continue is never disabled. Empty field -> "Enter your email or mobile number." Bad e-mail -> "That does not look like an email address. Check for a missing @ or dot."

**Actual:** Continue is disabled in both cases, so the user cannot trigger any validation message. Only the helper line "We'll send an OTP by SMS." / default hint is shown.

---

## B-02 - Mobile number starting with 5 is accepted (DR-06)

**Preconditions:** common precondition.

**Test steps**
1. Type `5876543210` into the field (type it only; **do not** press Continue on QA with a real number).
2. Look at Continue and the helper line.

**Expected:** Error "Enter a 10-digit Indian mobile number starting with 6 to 9."; field marked invalid; no OTP can be sent.

**Actual:** The field switches to mobile mode, Continue is enabled and the helper line says "We'll send an OTP by SMS." No error. A number that cannot exist in India would be sent to the SMS provider.

---

## B-03 - No "Outside India" message for a foreign number (DR-07)

**Preconditions:** common precondition.

**Test steps**
1. Type `+44 7911 123456` into the field.
2. Look at the helper/error line and Continue.

**Expected:** "Outside India? Use your email address to sign in." and no OTP sent.

**Actual:** Helper line shows "We'll send an OTP by SMS." and Continue stays available.

---

## B-04 - Wrong-OTP message has no attempts-left count (CD-07)

**Preconditions:** common precondition; a fresh plus-address e-mail; OTP requested (Continue) and the six OTP boxes are showing.

**Test steps**
1. Type `000000` in the OTP boxes (real key presses; the boxes auto-submit).
2. Read the message under the boxes.
3. Repeat three more times.

**Expected:** "That OTP is not right. 4 attempts left.", then 3, 2 and "1 attempt left."; boxes clear and shake; focus returns to the first box.

**Actual:** Message is "Invalid OTP. Please check your OTP." every time; no attempts-left counter, so the user does not know the 5-attempt limit exists. (Earlier manual exploration on the same environment showed the PRD wording once, so the behaviour may be inconsistent - please check both.)

---

## B-05 - Incomplete OTP message (CD-08)

**Preconditions:** as B-04.

**Test steps**
1. Type 4 digits into the OTP boxes.
2. Press Enter.

**Expected:** "Enter all six digits." and nothing is sent to the server.

**Actual:** "Invalid OTP. Please check your OTP." Re-confirm whether a request is sent to the server.

---

## B-06 - Resend confirmation text/format (CD-06, FB-02)

**Preconditions:** as B-04, wait until "Resend OTP" becomes enabled (about 30 s).

**Test steps**
1. Click **Resend OTP**.
2. Read the message under the boxes and the line "Resend OTP in ..s".

**Expected:** "New OTP sent." under the boxes; boxes clear; countdown restarts at 0:30.

**Actual:** The countdown restarts ("Resend OTP in 29s") but no "New OTP sent." message appears under the boxes. An old-style alert toast (`.vr-alert-container`) shows "Please enter the 6-digit OTP sent to your registered email ...". The same toast is also shown when the OTP screen first opens.

---

## B-07 - OTP e-mail subject/format differs from the sheet (CD-10)

**Preconditions:** common precondition; a new plus-address e-mail; access to its inbox.

**Test steps**
1. Enter the e-mail, click Continue.
2. Open the OTP e-mail from `websitehelp@valueresearchonline.com`.

**Expected:** Subject "Your Value Research OTP is NNNNNN"; body states validity (10 minutes), do-not-share, ignore-if-not-you; one-tap sign-in link.

**Actual:** Subject is "[DEV] One Time Password for Signup" (the OTP is not in the subject). Body/link content was not asserted - check manually. (The `[DEV]` prefix may be intended on QA; the rest is not as per the sheet.)

---

## B-08 - OTP mail subject reveals whether an account exists (DR-18)

**Preconditions:** common precondition; one e-mail that already has an account (`wamiqasif+throwaway@valueresearch.in`) and one that does not (new plus-address); access to the inbox.

**Test steps**
1. Submit the known e-mail; note the OTP screen and the mail subject.
2. Submit the unknown e-mail; note the same.

**Expected:** Identical screens and e-mails; nothing says whether an account exists (anti-enumeration).

**Actual:** The screens look the same, but the mail subject is "[DEV] One Time Password for **Login**" for the known e-mail and "[DEV] One Time Password for **Signup**" for the unknown one. The sheet requires identical mails, so the subject difference is a deviation (low practical risk, since only the mailbox owner sees it). Also: an unused OTP for the known e-mail is re-sent without a new mail within the validity window (not an enumeration signal by itself).

---

## B-09 - Network-failure messages differ (DR-19, CD-12)

**Preconditions:** common precondition; Chrome DevTools -> Network -> Offline (or CDP network conditions) ready.

**Test steps (DR-19)**
1. Type a valid e-mail.
2. Go offline, click Continue.

**Test steps (CD-12)**
1. Get to the OTP screen with a valid OTP in hand.
2. Go offline, type the correct OTP.

**Expected:** "No connection. Check your network and try again." with a working retry; the OTP is not used up.

**Actual:** DR-19: "Unable to process your request. Please try again." (also shown for server errors, so offline cannot be told apart). CD-12: the message shown was the earlier "OTP has been sent to your mail."; no connection message or retry link. (Observed - re-check by hand.)

---

## B-10 - No "Open Gmail" shortcut (CD-09)

**Preconditions:** common precondition; a `@gmail.com` address (a real Gmail address will receive mail - use one you own).

**Test steps**
1. Enter the gmail.com address, Continue.
2. Look for an "Open Gmail" button on the OTP screen.

**Expected:** "Open Gmail" button (opens in a new tab); none for other domains.

**Actual:** No such button was found by the test. (Observed - confirm manually; this was checked with a Gmail address that did not need to receive mail.)

---

## B-11 - Horizontal scroll at 320 px (AX-06)

**Preconditions:** common precondition; browser window / device emulation 320 px wide.

**Test steps**
1. Open https://qa.valueresearch.in/ at 320 px width.
2. Open the sign-in door; scroll horizontally.

**Expected:** No horizontal scroll or scrollbar on any screen.

**Actual:** The document is 467 px wide at a 320 px viewport (horizontal scroll). The modal itself fits (0 overflow), so the overflow comes from the page behind it.

---

## B-12 - Accessibility: colour contrast (AX-01)

**Preconditions:** common precondition; axe-core (WCAG 2.2 AA) injected or the axe DevTools extension.

**Test steps**
1. Open the door (first screen).
2. Run an axe scan.

**Expected:** No violations.

**Actual:** 1 violation: `color-contrast` (serious), 1 node. (Run the scan again and note the node - the test only reports the rule.)

---

## B-13 - CSP allows unsafe-inline scripts (SP-04)

**Preconditions:** none (no login needed).

**Test steps**
1. `curl -sI https://qa.valueresearch.in/` and read `Content-Security-Policy`.

**Expected:** CSP with nonces and no `unsafe-inline` in script-src; `frame-ancestors 'self'`; HSTS; `Referrer-Policy: strict-origin-when-cross-origin`.

**Actual:** CSP is `default-src 'self' https: ...` and script-src allows `'unsafe-inline'`. The other headers were not individually checked after this assertion failed - verify them too.

---

## B-14 - `html lang` is not en-IN (SR-01)

**Preconditions:** none.

**Test steps**
1. View source of https://qa.valueresearch.in/ and read `<html lang="...">`.

**Expected:** `lang="en-IN"`.

**Actual:** Not `en-IN`. (Exact current value was not logged; re-check.)

---

## B-15 - Analytics events do not follow the PRD names (DR-11, AC-07, FB-19, AN-04)

**Preconditions:** common precondition; DevTools console (`dataLayer`) or Tag Assistant.

**Test steps**
1. Open the door, close it with the Close button.
2. Open the door, continue with an e-mail to the OTP screen, open "Try another way", switch to mobile.
3. Inspect `window.dataLayer`.

**Expected:** `auth_closed {step}`, `otp_other_ways_opened`, `otp_identifier_switch_opened`, `otp_identifier_switched {from,to}`, `sign_up`/`login {method}`, `welcome_completed`, `welcome_skipped`, `newsletter_page_skipped` etc.

**Actual:** Closing the door pushes only `gtm.click`/`gtm.linkClick`; no `auth_closed`. The OTP screen pushes generic entries `{event: "eventTracking", eventAction: "try-another-way-show" | "try-another-way-click" | "welcome-show" | "click", eventCategory: "login-signup-modal" | "registration-modal", eventLabel: "get-otp-button-home" | "resend-otp-button-home" | "mobile"}` instead. Either the PRD names are not implemented or the PRD should be updated - dev/analytics to confirm which is intended.

---

## B-16 - "Trouble signing in?" help text (DR-14)

**Preconditions:** common precondition; door open on the first screen.

**Test steps**
1. Click **Trouble signing in?** (`lsm-help-toggle`).
2. Count and read the lines.

**Expected:** six lines, starting "You do not need a password...", plus a several-accounts line and "Used Facebook before? We no longer offer Facebook sign-in. Enter the email on that account and we'll send an OTP." (straight apostrophe).

**Actual:** five lines: "There is no password. We send a 6-digit OTP each time, by email or SMS." / "One Value Research account works on VRO and Value Research Advisor." / "Used Google or Apple before? An OTP to the same email opens the same account." / "Used Facebook before? ... we’ll send an OTP." (curly apostrophe) / "No OTP? Resend it or try another way on the next screen." No several-accounts line.

---

## B-17 - Keyboard focus is not kept inside the door (AX-02, AX-03)

**Preconditions:** common precondition; keyboard only.

**Test steps**
1. Open the door by clicking the header link, then press Tab repeatedly (12 times), noting where focus lands.
2. Open it again with Enter on the header link.

**Expected:** focus moves into the door; Tab cycles inside it; Escape closes it and focus returns to the trigger.

**Actual:** after a mouse open the focus stays on the header link behind the door; the first Tabs go to an ad iframe and `BODY` (outside the modal), then re-enter. Tab does leave the door (sequence: ad iframe -> modal -> ... -> `lsm-drawer-open` -> BODY). Opening with Enter does move focus inside (AX-02 passes), so the issue is the Tab trap and the mouse-open focus.

---

## B-18 - Subscribe with nothing on (NL-05)

**Preconditions:** common precondition; new plus-address e-mail signed up; Welcome skipped so the Newsletters screen shows with all five newsletters off.

**Test steps**
1. Without switching anything on, click **Subscribe**.
2. Read the message.

**Expected:** "Switch on at least one newsletter, or tap Not now."

**Actual:** no message is shown and the page closes with nothing subscribed. Confirmed 2026-12-10: the reload-safe recorder saw no message text anywhere on the page.

---

## B-19 - No "You're signed in." toast (AC-03)

**Preconditions:** common precondition; existing account (`wamiqasif+throwaway@valueresearch.in`).

**Test steps**
1. Enter the e-mail, Continue, enter the OTP.
2. Watch the page for the toast.

**Expected:** the door closes and the toast "You're signed in." appears; no Welcome or Newsletters screen.

**Actual:** signed in and no Welcome (correct), but the toast text was not found on the page either while waiting for the signed-in state or after it. Observed by automation only; confirm by eye.

---

## B-20 - Mobile formats with spaces / +91 / 0 / 91 are not accepted (DR-05)

**Preconditions:** common precondition. Never submit (a real SMS goes out); only type.

**Test steps**
1. Type `98765 43210`, then `09876543210`, then `+91 98765 43210`, then `919876543210` in the email-or-mobile field.
2. Look at **Continue** (waited 4 s each time).

**Expected:** each format is accepted and cleaned to 9876543210; Continue is enabled.

**Actual:** the helper switches to "We'll send an OTP by SMS." and the field keeps the text as typed, but Continue stays disabled for all four. (Plain 10 digits enables it, even 5876543210 - see B-02.)

---

## B-21 - 5 wrong OTPs show the legacy "locked out for 30 minutes" message; no "Too many wrong attempts" and no 24 h pause (SE-01, SE-04..06)

**Preconditions:** common precondition; a fresh plus-address e-mail with an OTP sent.

**Test steps**
1. Enter a wrong OTP five times.
2. Read the messages after the 5th entry.
3. (SE-04) Try to carry on towards 15 wrong entries / the "OTPs are paused" screen; (SE-06) open the door in a new browser with the same e-mail.

**Expected:** "Too many wrong attempts, so this OTP no longer works. Send a new OTP." and the OTP stops working; after 15 wrong in 24 h the "OTPs are paused" screen (Google / Apple offered), the same in a new browser, no OTP sent.

**Actual:** the old message "You have been locked out for the next 30 minutes because of multiple invalid attempts. You may unlock your username by clicking on the Forgot Password or through social login." (together with the generic "Please enter the 6-digit OTP sent to your registered email address, ..."). The identifier is locked for 30 minutes after 5 wrong entries, so the 15-in-24 h pause is never reached: the "OTPs are paused" screen never appears (SE-04, SE-05 for an unknown e-mail, SE-06 in a new browser). Confirmed 2026-12-10 (SE-04 now stops with an explicit message; SE-05/SE-06 time out waiting for the pause screen). Resend is not offered while locked (SE-08 times out on Resend).

---

## B-22 - Expired OTP gives no expiry message and no new OTP (CD-03)

**Preconditions:** common precondition; a fresh e-mail with an OTP sent.

**Test steps**
1. Request an OTP and wait 10 minutes (run with `-Dlong.tests=true`).
2. Enter the (now expired) OTP.

**Expected:** "This OTP has expired. We have sent a new one." and a new OTP arrives.

**Actual:** "Please enter the 6-digit OTP sent to your registered email address, ..." (the generic message). Found 2026-12-10. Not checked: whether QA also sent a new OTP.

---

## B-23 to B-28 - found by the prototype screen checks (LoginPrototypeScreensTest, 2026-12-10)

Source of expected text: `VRO_Sign-in_Prototype-v11.html` (see `docs/VRO-Signin-Prototype-v11-analysis.md`). All steps start from the common precondition.

- **B-23 (P1)** Type a mobile number at the door, Continue. OTP screen sub-line shows "Sent to 7289003758. Not there in a minute? Check spam." Expected "Sent by SMS to +91 72••• ••758." (no spam hint, number masked). The full number on screen is also a privacy gap.
- **B-24 (P1)** On that OTP screen open "Try another way" after 15 s. QA lists "Get OTP on WhatsApp" and "Get OTP by email"; prototype lists "Get OTP on WhatsApp" and "Use email instead". As a result the "Use email instead" field (FB-08) and switching to a different email (FB-09/10) cannot be reached.
- **B-25 (P2)** Choose "Get OTP on WhatsApp". The screen stays on the SMS/e-mail wording and the list still shows "Get OTP on WhatsApp"; a toast says the OTP went to the registered phone number. Expected "Sent on WhatsApp to +91 72••• ••758." and "Get OTP by SMS" in the list. Whether the WhatsApp message was actually delivered was not checked (observed by automation only).
- **B-26 (P3)** Resend line reads "Resend OTP in 29s"; expected "Resend OTP in 0:29".
- **B-27 (P3)** After "Use mobile number instead" the label reads "Enter your mobile number"; prototype: "Mobile number".
- **B-28 (P2)** Log out: no toast. Expected "You're signed out of VRO and Value Research Advisor." (the recorder saw no such text).

Also confirmed by the same run (already listed): "There is no password" help line and only 5 help lines (B-16), door messages missing (B-01..B-03), Account panel is still the old Account Settings page.

---

## B-29 to B-32 - found 2026-12-10 (prototype screen checks and heavy run)

**B-29 (P1) Account panel not Revision 5 (AP-01, PS-14).** Steps: sign in, open https://qa.valueresearch.in/myaccount/. Expected (prototype): "Your Value Research account", "One account for VRO and Value Research Advisor", "Sign-in details" (Email, Mobile number, Google, Apple), "Messages from us" with "Messages about your account, such as OTPs, receipts and security alerts, are always sent.", "Sign out", "Sign out of all other devices", "Delete my account". Actual: the old page "User name: <email> / Account Settings / Subscription History / Newsletter Settings / My Addresses / Edit / Set Password / Delete Account / Register AMCs...".

**B-30 (P3) No Google after the 3rd send (FB-16).** Steps: request an OTP for a fresh e-mail, tap Resend twice (waiting 30 s each), open "Try another way". Expected: "Continue with Google" is in the list after the third send. Actual: it is not in the list.

**B-31 (P1, Observed) Send limit not shown (FB-18).** Steps: request an OTP for a fresh e-mail, then Resend four more times, 30 s apart, then a sixth time. Expected: "5 OTPs sent in the past hour. Try again later, or continue with Google." Actual: that message was not found in the OTP message line (the run now also records toast/page text on failure; re-check by hand whether QA sends a 6th OTP or shows the limit somewhere else).

**B-32 (P2) Offline while verifying shows nothing (CD-12).** Steps: reach the OTP screen with a valid OTP, switch the browser offline, type the OTP. Expected: "No connection. Check your network and try again." and the same OTP still works afterwards. Actual: no new message appears within 20 s (the previous "OTP has been sent to your mail." stays). This replaces the "Observed" CD-12 part of B-09.

---

## B-33 to B-35 - combinations of the prototype side panel recreated on QA (2026-12-10)

- **B-33 (P2)** Prototype switch "In-app browser". Recreated with a user-agent override (Instagram app, Facebook app). Expected: a banner "Google and Apple sign-in do not work inside this app's browser. Use your email or mobile number, or open this page in Chrome or Safari." and the e-mail-or-mobile field above Google/Apple. Actual: the normal door (Google, Apple, then the field), no banner. Also no in-app detection exists in QA's `script-v2.js`.
- **B-34 (P1)** Prototype buttons Mobile / iPad. Recreated with window sizes 375x812 and 768x1024. Open the home page and the door: the document is 787 px wide in a 375 px (and a 768 px) window, so the page scrolls sideways. This is the same fault as B-11 (320 px) but it also shows at 375 px and 768 px.
- **B-35 (P3, Observed)** Prototype typo list (`gmial.com`, `gamil.com`, `gmai.com`, `gmail.con`, `gmail.co`, `yaho.com`, `yahoo.con`, `rediffmail.con`, `hotmial.com`, `outlok.com`) is not present in QA's script. Not tried live.

**Matches found (no bug):** "Last time you used Google / Apple" appears above the Google button when cookie `llm` is `google` / `apple`, and "Last time you used email" next to the field for `llm=email` (QA-only extra); no hint without the cookie. Triggers: header ("Sign in or create your free account"), knowledge-center / portfolio ("Sign in to track your portfolio", sub-line matches the prototype), newsletter cards (Weekly, Editor's Note, Fundline, Stock Insight: own headline, badge, name, e-mail-only field), fund report button ("Should you own <fund>?", "Free fund report", "Read the report").

**Design differences to confirm with product (not logged as bugs):** the prototype's trigger headlines "Get VR Daily in your inbox" (newsletter) and "Sign in to download Best Funds 2026" (report) differ from QA's per-newsletter and per-fund headlines; the prototype's registration wall, save-to-watchlist, comment, month-two pricing and Value Research Advisor triggers have no door on QA.

---

## Other deviations seen earlier (manual exploration, no automated test yet)

- Account panel (AP-01) still opens the old "Account Settings" page; the Revision 5 panel ("Your Value Research account", Sign-in details, Messages from us) is not on QA yet. AP-01 will fail until it is deployed.
- OTP mail delivery to the QA inbox was slow on 2026-12-09 (up to ~3 min; sheet PF-03 expects 95% under 10 s) - may be QA mail infrastructure.

- 2026-12-10 (NL-03): after Subscribe for an account that already has an e-mail the page closes, but no toast mentioning "VR Weekly" / the subscription appears (recorder saw no toast text). Expected per sheet: a confirmation toast. Same root cause pattern as B-19.

## B-36 - email OTP screen has no sign-in-link line (PS-36)

**Steps:** door, a new throwaway e-mail, Continue. **Expected (prototype v11):** under "The OTP is valid for 10 minutes." the line "The email also has a link that signs you in with one tap." **Actual:** QA shows "...valid for 10 minutes." and a "Sign in to my account" text only; the line is missing. Check with product whether the line should ship (the PRD lists the magic link only as a message type).

## Prototype re-check against the PRD (2026-12-10, data wamiq@gamil.com, 7838197643, OTP 123456)
Prototype matches PRD Rev5 on: door errors (empty, bad e-mail, bad mobile, outside India), typo hint "Did you mean wamiq@gmail.com?", masked mobile "+91 78••• ••643", wrong OTP "That OTP is not right. 4 attempts left." down to "Too many wrong attempts...", try another way (WhatsApp, "Get OTP by SMS", "Use email instead"), Welcome, Newsletters, "OTPs are paused" after 15 wrong. QA differences from it are B-01..B-36.
