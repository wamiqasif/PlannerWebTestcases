# VRO sign-in prototype v11 - analysis

Source: `/home/wamik/Downloads/VRO_Sign-in_Prototype-v11.html` (140 KB, single file, an iframe-based clickable demo; no server).
Header says "specification Revision 4 + shop checkout page, new account screen, username path, Apple email, code lockout, no Facebook, copy deck v1.1 wording, audited". The PRD notes use "Revision 5 / prototype v11", so treat Rev4 in the title as a label that was not updated.
Analysed 2026-12-10 by reading the HTML and its JS (69 functions). Nothing was run against QA for this document.

## 1. What the prototype is

- A side panel selects a **trigger**, social-login outcome and edge conditions; the stage shows the page and the sign-in sheet.
- Everything is simulated: fixed demo accounts, a fixed OTP, fake payment. It is the visual and copy reference, not the behaviour of QA.
- The prototype is also the **only place the paid flow is specified**: "Subscribe" goes to a Checkout page first, sign-in comes after payment.

## 2. Triggers (13) and what they open

| Trigger | Sign-in headline | Pending action finished after sign-in |
|---|---|---|
| Header "Sign in" | Sign in or create your free account | toast "You're signed in." |
| Registration wall | Create a free account to keep reading | story unlocked (3 premium stories a month, 2 left) |
| Save to watchlist | Sign in to save this fund to your watchlist | fund in the watchlist |
| Portfolio tool / calculator | Sign in to track your portfolio | calculation saved |
| Newsletter box | Get VR Daily in your inbox | subscribed to VR Daily, first issue tomorrow |
| Comment | Sign in to join the conversation | comment posted |
| Free report | Sign in to download Best Funds 2026 | download starts |
| Event registration | Sign in to reserve your seat | seat reserved (Investors Hangout, Saturday 21 November, 11:00 am) |
| **Subscribe (plan page)** | Sign in for your member price | opens **Checkout** page, not the sign-in sheet |
| **Hard paywall** | Sign in for your member price | Checkout; the sign-in sheet has **no close button** |
| Month-two portfolio pricing | - | pricing trigger |
| Value Research Advisor sign-in | - | VRA entry |
| Magic link from a newsletter | - | already signed in, toast, no sheet |

Important for test planning: **a subscription is never started from the Welcome cards.** The Welcome screen only records interests. The paid flow starts from "Subscribe (plan page)" or the hard paywall, which is why Sign Up, OTP and Welcome on QA never led to a subscription page.

## 3. Screen flow (state machine)

1. **Door** (`start`): Google, Apple, one field "Email or mobile number", Continue, consent line, "Trouble signing in?".
2. **OTP** (`code`): headline "Enter the OTP"; six boxes; paste fills all; auto-submit on the 6th digit; "Resend OTP in 0:NN"; "Try another way" link after 15 s (list closed), Resend at 30 s.
3. **Try another way**: typed mobile -> "Get OTP on WhatsApp" (unless not on WhatsApp; after WhatsApp "Get OTP by SMS") and "Use email instead"; typed email -> "Use mobile number instead". Not offered after payment (`paidClaim`) or on the Apple email step.
4. **Locked** (`locked`): "OTPs are paused", Google and Apple offered, "Use a different email or mobile number".
5. **Username path** (`multi`, `userlogin`): email or mobile on several accounts -> no OTP, sign in with username + password.
6. **Apple email** (`appleid`): optional email for Hide My Email, "Skip for now"; closing equals skip.
7. **Welcome** -> **Newsletters** (`nlToggles`, `nlotp`) -> **merge** ("This email is already on another account").
8. **Account panel** (`account`), **toast**, **notif** (security alerts and OTP mails shown as a simulated inbox card).
9. **Checkout** (`checkoutPage`): h1 "Checkout", one button "Pay securely now". **Razorpay stand-in** (`rzp`): "Pay ₹…", email (if unknown), "Mobile number" (+91), "Pay with" chips (UPI default).
10. **Order confirmation** (`confirmPage`) and **reader** (`readerPage`): plan card with "Read now", account section by state, app section, order details.

## 4. Rules the prototype encodes (testable)

| Rule | Prototype behaviour |
|---|---|
| OTP wrong | "That OTP is not right. N attempts left." (1 -> "attempt"); 5th wrong: boxes disabled, "Too many wrong attempts, so this OTP no longer works. Send a new OTP." + owner alert ("Wrong OTPs were entered for your Value Research account") |
| Daily limit | `DAY_LIMIT = 15` wrong OTPs, `PAUSE_MS = 24 h`; pause screen, owner alert; the pause belongs to the identifier and survives restart; typing a paused identifier goes straight to the pause screen, no OTP sent; a correct OTP clears the count |
| Send limit | 5th send: "5 OTPs sent in the past hour. Try again later, or continue with Google." (applies to resend and "try another way") |
| Expired | demo OTP `000000`: "This OTP has expired. We have sent a new one." |
| Incomplete | Enter pressed with fewer than six digits: "Enter all six digits." |
| New OTP | "New OTP sent." ; email subject in the notif card "Your Value Research OTP is 123456"; "Valid for 10 minutes." |
| Door errors | "Enter your email or mobile number." / "Enter a 10-digit Indian mobile number starting with 6 to 9." / "Outside India? Use your email address to sign in." / "That does not look like an email address. Check for a missing @ or dot." / typo hint for `gmial.com`, `gamil.com`, `gmai.com`, `gmail.con`, `gmail.co`, `yaho…` |
| Mobile cleaning | `+91`, leading `0`, `91` prefix, spaces are stripped; must match `[6-9]\d{9}` |
| Network failure | "No connection. Check your network and try again." (Continue and Send OTP), button re-enabled |
| Username path | only place with a 30-minute stop: 5 wrong -> "Too many wrong attempts. Try again in 30 minutes, or sign in with Google." |
| Gmail/Outlook shortcut | "Open Gmail" / "Open Outlook" button on the OTP screen for those domains |
| Newsletters | nothing on -> "Switch on at least one newsletter, or tap Not now."; new email -> "Email added to your account. …"; empty mobile-only account + new email -> "Linked. Your accounts are now one. You're subscribed to …"; older account -> merge screen |
| Sign out | toast "You're signed out of VRO and Value Research Advisor." |
| Payment failure | "The payment did not go through and you have not been charged. Try again." |

## 5. Demo data and switches

- OTP `123456` works, `000000` is expired, anything else is wrong.
- `ravi@example.com` / `98765 43210`: returning, one account. `91234 56780`: mobile only. `meera@example.com`: joined with Google. `firm@example.com` / `90000 00001`: several accounts (usernames `firm_client1..3`, password `Demo@1234`). `name@gmial.com`: typo hint.
- Switches: last-used-Google hint, Apple "Share My Email" or Hide, in-app browser, One Tap, number not on WhatsApp, account 2 wrong OTPs from its daily limit, buyer already has an account, "fail the next request once", campaign tags (`utm_*`) on the landing URL.

## 6. Analytics events defined (47)

`auth_view, auth_method_selected, auth_closed, auth_error, otp_sent, otp_verified, otp_failed, otp_blocked, otp_locked, otp_code_exhausted, otp_other_ways_opened, otp_fallback_sent, otp_identifier_switch_opened, otp_identifier_switched, wa_check, signin_success, account_created, account_setup_started, welcome_completed, welcome_skipped, newsletter_page_view / _skipped / _subscribed, newsletter_subscribed, identifier_added, identifier_verified, email_confirmed, accounts_merged, apple_email_hidden / _provided / _skipped, multiple_accounts_shown, username_signin_started / _failed, checkout_view, checkout_identifier_changed, payment_started / _success / _failed / _dismissed / _existing_account, magazine_opened, go_to_subscription, app_install_clicked, app_link_sms_sent, pending_action_completed`.

## 7. Prototype vs QA (what the automation saw on 2026-12-09/10)

| Area | Prototype | QA |
|---|---|---|
| Wrong OTP | "That OTP is not right. N attempts left." | "Invalid OTP. Please check your OTP." (B-04) |
| 5th wrong OTP | OTP stops, owner alert, resend allowed | "locked out for the next 30 minutes…" (legacy username rule applied to OTP) (B-21) |
| 15 wrong / 24 h | "OTPs are paused" screen | never reached (B-21) |
| Expired OTP | "This OTP has expired. We have sent a new one." | generic 6-digit message (B-22) |
| Incomplete OTP | "Enter all six digits." | "Invalid OTP…" (B-05) |
| Resend | "New OTP sent." | old alert toast with different wording (B-06) |
| Door errors, Continue state | inline errors, Continue enabled | Continue disabled, no inline error; `5…` mobile accepted (B-01..B-03) |
| Mobile formats | spaces / +91 / 0 / 91 cleaned | Continue stays disabled (B-20) |
| OTP mail subject | "Your Value Research OTP is NNNNNN" | "[DEV] One Time Password for Login / Signup" (B-07, B-08) |
| Network failure | "No connection. Check your network and try again." | different or no message (B-09) |
| Analytics | 47 snake_case events | generic `eventTracking` with `eventAction` (`welcome-show`, `welcome-skip`, `swap-open`, `after-signup-close`…) (B-15) |
| Newsletter toasts, "You're signed in." | shown | not seen in the DOM (B-18, B-19) |

## 8. Gaps and risks in the prototype itself

- **Checkout is a stub.** The prototype assumes the details were entered, "Pay securely now" goes straight to confirmation, and the Razorpay pop-up is only a stand-in (UPI chip default). The real QA checkout pages (shop drawer with Email, Mobile, Full name, State; Advisor landing form with Pin code, GST box, terms, residency radio) do not match it, so the sheet's CK cases cannot be traced to a real screen yet.
- Advice plans (Fund Advisor / Stock Advisor) are described in the PRD notes but **not in the prototype since v7**.
- Behaviour lives in demo state (`GUARD`, `ACC`, `MULTI`): server-side rules (token checks, relay-address storage, owner alerts, DB lock) cannot be confirmed from the HTML.
- 15 wrong / 24 h and the 5-per-hour send limit are constants in the prototype; the PRD notes list them as "to be confirmed".
- Two different "too many wrong" messages exist: OTP boxes ("…Send a new OTP.") and Newsletters-page OTP ("…Tap Resend OTP for a new one."; message after a wrong try there is "That OTP is not right. Check it and try again." with no count). The second one is a prototype inconsistency to raise with product.
- No Hindi or copy-deck v1.2 strings; copy is deck v1.1.

## 9. What this means for the automation

- The prototype's fixed OTP and accounts cannot be used on QA, which sends real random OTPs: tests keep using plus-addresses and the IMAP reader.
- The exact strings in section 4 are the oracle for the existing assertions; they match what `LoginDoorSheetTest` / `LoginLimitsSheetTest` already expect.
- Untested because the prototype defines it but QA exposes no route: username path (`firm@example.com`-style identity), Apple Hide-My-Email, magic link, Month-two pricing, hard paywall without a close button, order confirmation and reader pages.
- Payment cases need the **real** QA entry point (not the prototype's "Subscribe (plan page)" stub). The user skipped this on 2026-12-10, so CK-* stay "Not automated".
