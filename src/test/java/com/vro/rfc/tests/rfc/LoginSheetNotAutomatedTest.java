package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import org.testng.annotations.Test;

/**
 * GENERATED from the sheet "VRO sign-in pre-deployment test cases": every case that cannot be run by this framework.
 * Each placeholder is disabled on purpose (CLAUDE.md "Writing tests for a PRD") and carries the reason. Cases that CAN run
 * are in LoginDoorSheetTest, LoginLimitsSheetTest, LoginAccountSheetTest and LoginPlatformSheetTest.
 * See docs/LOGIN-SIGNUP-SHEET-COVERAGE.md.
 */
public class LoginSheetNotAutomatedTest extends BaseTest {

    @Test(enabled = false, description = "DR-02 Subscribe and the hard paywall open checkout, not the door - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void dr_02() { }

    @Test(enabled = false, description = "DR-09 Email domain typo is caught - NOT AUTOMATED: a miss would send mail to a stranger at gmial.com / gamil.com / yaho.com...; needs mail domains we own")
    public void dr_09() { }

    @Test(enabled = false, description = "DR-12 In-app browser layout - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void dr_12() { }

    @Test(enabled = false, description = "DR-16 \"Last time you used Google\" hint - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void dr_16() { }

    @Test(enabled = false, description = "DR-17 Google One Tap on the page - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void dr_17() { }

    @Test(enabled = false, description = "DR-20 Magic link from a newsletter - NOT AUTOMATED: needs a real newsletter e-mail (magic link / unsubscribe / SPF-DKIM headers)")
    public void dr_20() { }

    @Test(enabled = false, description = "CD-05 SMS OTP autofill - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void cd_05() { }

    @Test(enabled = false, description = "CD-11 OTP SMS content and sender - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void cd_11() { }

    @Test(enabled = false, description = "CD-13 Sign-in link opened in another browser - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void cd_13() { }

    @Test(enabled = false, description = "FB-03 Mobile number on WhatsApp: list - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_03() { }

    @Test(enabled = false, description = "FB-04 Mobile number not on WhatsApp: list - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_04() { }

    @Test(enabled = false, description = "FB-06 OTP on WhatsApp - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_06() { }

    @Test(enabled = false, description = "FB-07 WhatsApp message format - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_07() { }

    @Test(enabled = false, description = "FB-08 \"Use email instead\" field - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_08() { }

    @Test(enabled = false, description = "FB-09 Switch to a new email creates the account on it - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_09() { }

    @Test(enabled = false, description = "FB-10 Switch to an email that has an account - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void fb_10() { }

    @Test(enabled = false, description = "FB-12 Switch to an identifier on several accounts - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void fb_12() { }

    @Test(enabled = false, description = "FB-13 Switch to a paused identifier - NOT AUTOMATED: needs a paused identifier plus a server clock moved 24 hours (test data I)")
    public void fb_13() { }

    @Test(enabled = false, description = "FB-14 No OTP to a detail the reader did not type - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void fb_14() { }

    @Test(enabled = false, description = "FB-17 No switch after payment or on the Apple email step - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void fb_17() { }

    @Test(enabled = false, description = "SE-07 Google and Apple still work in a pause - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void se_07() { }

    @Test(enabled = false, description = "SE-09 Pause ends after 24 hours - NOT AUTOMATED: needs a paused identifier plus a server clock moved 24 hours (test data I)")
    public void se_09() { }

    @Test(enabled = false, description = "SE-10 Pause after payment - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void se_10() { }

    @Test(enabled = false, description = "SE-11 Send limits per IP address and device - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void se_11() { }

    @Test(enabled = false, description = "SE-12 Invisible CAPTCHA and SMS cost cap - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void se_12() { }

    @Test(enabled = false, description = "AC-01 New reader: account, pending action, Welcome - NOT AUTOMATED: needs the watchlist/story/calculator/comment/report/event triggers on their own pages")
    public void ac_01() { }

    @Test(enabled = false, description = "AC-02 Pending action completes for every trigger - NOT AUTOMATED: needs the watchlist/story/calculator/comment/report/event triggers on their own pages")
    public void ac_02() { }

    @Test(enabled = false, description = "AC-04 Newsletter box: new reader with email - NOT AUTOMATED: needs the VR Daily box flow (a mobile or email reader from the newsletter box); not verified live")
    public void ac_04() { }

    @Test(enabled = false, description = "AC-05 Newsletter box: new reader with mobile number - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void ac_05() { }

    @Test(enabled = false, description = "WL-03 Name prefilled from Google or Apple - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void wl_03() { }

    @Test(enabled = false, description = "NL-04 Email field appears for a mobile reader - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_04() { }

    @Test(enabled = false, description = "NL-06 Email OTP screen - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_06() { }

    @Test(enabled = false, description = "NL-07 Change keeps the choices - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_07() { }

    @Test(enabled = false, description = "NL-08 New email: added and subscribed - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_08() { }

    @Test(enabled = false, description = "NL-09 Existing email, new empty mobile account: linked without asking - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_09() { }

    @Test(enabled = false, description = "NL-10 Existing email, older mobile account: asked first - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_10() { }

    @Test(enabled = false, description = "NL-11 Closing the email OTP screen - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_11() { }

    @Test(enabled = false, description = "NL-13 Wrong OTPs on the email OTP screen - NOT AUTOMATED: needs a mobile number we own (a real SMS/WhatsApp goes out); test data E is not available")
    public void nl_13() { }

    @Test(enabled = false, description = "NL-14 Separate consent records - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void nl_14() { }

    @Test(enabled = false, description = "NL-15 Newsletter emails: unsubscribe and senders - NOT AUTOMATED: needs a real newsletter e-mail (magic link / unsubscribe / SPF-DKIM headers)")
    public void nl_15() { }

    @Test(enabled = false, description = "SO-01 Google: new reader - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_01() { }

    @Test(enabled = false, description = "SO-02 Google: email matches an account - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_02() { }

    @Test(enabled = false, description = "SO-03 Google: already linked - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_03() { }

    @Test(enabled = false, description = "SO-04 Apple sharing email: same three cases - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_04() { }

    @Test(enabled = false, description = "SO-05 Token checks on the server - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void so_05() { }

    @Test(enabled = false, description = "SO-06 Pop-up blocked - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_06() { }

    @Test(enabled = false, description = "SO-07 Provider fails - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_07() { }

    @Test(enabled = false, description = "SO-08 Apple keeps the name from the first sign-in - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void so_08() { }

    @Test(enabled = false, description = "SO-09 Old Facebook records cannot sign in - NOT AUTOMATED: not automatable from the web UI of QA")
    public void so_09() { }

    @Test(enabled = false, description = "SO-10 iPhone apps offer Sign in with Apple - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void so_10() { }

    @Test(enabled = false, description = "AH-01 Hide My Email: optional email screen - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_01() { }

    @Test(enabled = false, description = "AH-02 Field refuses relay addresses and numbers - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_02() { }

    @Test(enabled = false, description = "AH-03 Email given: OTP then account - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_03() { }

    @Test(enabled = false, description = "AH-04 Email of an existing account - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_04() { }

    @Test(enabled = false, description = "AH-05 Skip for now - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_05() { }

    @Test(enabled = false, description = "AH-06 Closing the email or OTP step = skip - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_06() { }

    @Test(enabled = false, description = "AH-07 Apple-only account in the panel - NOT AUTOMATED: needs an Apple ID that uses Hide My Email (test data G)")
    public void ah_07() { }

    @Test(enabled = false, description = "AH-08 Relay address not stored as an identifier - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void ah_08() { }

    @Test(enabled = false, description = "MU-01 Identifier on several accounts - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_01() { }

    @Test(enabled = false, description = "MU-02 Username and password sign-in - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_02() { }

    @Test(enabled = false, description = "MU-03 Username not tied to this identifier - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_03() { }

    @Test(enabled = false, description = "MU-04 Username lockout - NOT AUTOMATED: needs an identifier that sits on several accounts with usernames and passwords (test data D) - not available")
    public void mu_04() { }

    @Test(enabled = false, description = "MG-01 Merge moves everything to the older account - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void mg_01() { }

    @Test(enabled = false, description = "MG-02 Merge notice and summary - NOT AUTOMATED: needs an older account and a mobile-only account holding data (test data B/C) - not available")
    public void mg_02() { }

    @Test(enabled = false, description = "MG-03 Refused merge attaches nothing - NOT AUTOMATED: needs an older account and a mobile-only account holding data (test data B/C) - not available")
    public void mg_03() { }

    @Test(enabled = false, description = "MG-04 Merge screen cannot be dismissed by accident - NOT AUTOMATED: needs an older account and a mobile-only account holding data (test data B/C) - not available")
    public void mg_04() { }

    @Test(enabled = false, description = "CK-01 Checkout page content - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_01() { }

    @Test(enabled = false, description = "CK-02 Typo check before payment - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_02() { }

    @Test(enabled = false, description = "CK-03 Email with an account at checkout - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_03() { }

    @Test(enabled = false, description = "CK-04 Sign in from checkout and come back - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_04() { }

    @Test(enabled = false, description = "CK-05 Failed payment - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_05() { }

    @Test(enabled = false, description = "CK-06 Plan granted by the server callback - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_06() { }

    @Test(enabled = false, description = "CK-07 Duplicate callbacks - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_07() { }

    @Test(enabled = false, description = "CK-08 Order confirmation page - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_08() { }

    @Test(enabled = false, description = "CK-09 Read now as a guest - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_09() { }

    @Test(enabled = false, description = "CK-10 New buyer: confirm the email - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_10() { }

    @Test(enabled = false, description = "CK-11 Buyer whose email has an account - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_11() { }

    @Test(enabled = false, description = "CK-12 Payment never signs anyone in - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_12() { }

    @Test(enabled = false, description = "CK-13 Wrong email? Change it - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_13() { }

    @Test(enabled = false, description = "CK-14 Receipt and its link - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_14() { }

    @Test(enabled = false, description = "CK-15 Go to my subscription - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_15() { }

    @Test(enabled = false, description = "CK-16 Pay with a mobile number - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_16() { }

    @Test(enabled = false, description = "CK-17 Unconfirmed identifier gets no marketing - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_17() { }

    @Test(enabled = false, description = "CK-18 App card - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_18() { }

    @Test(enabled = false, description = "CK-19 Fund Advisor and Stock Advisor route - NOT AUTOMATED: needs checkout and a payment gateway sandbox with callback replay (test data H); real payments are out of scope (CLAUDE.md)")
    public void ck_19() { }

    @Test(enabled = false, description = "CK-20 Order keeps the identifier and campaign tags - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void ck_20() { }

    @Test(enabled = false, description = "AP-02 Add an email or mobile number - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_02() { }

    @Test(enabled = false, description = "AP-03 Cannot remove the last identifier - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_03() { }

    @Test(enabled = false, description = "AP-04 Change of email - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_04() { }

    @Test(enabled = false, description = "AP-05 Connect and disconnect Google and Apple - NOT AUTOMATED: needs a real Google or Apple account (test data F/G); the identity providers cannot be automated and Google is blocked in the automation browser")
    public void ap_05() { }

    @Test(enabled = false, description = "AP-06 Unsubscribe from all - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_06() { }

    @Test(enabled = false, description = "AP-07 Sign out - NOT AUTOMATED: not automatable from the web UI of QA")
    public void ap_07() { }

    @Test(enabled = false, description = "AP-08 Sign out of all other devices - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_08() { }

    @Test(enabled = false, description = "AP-09 Delete my account - NOT AUTOMATED: the Revision 5 account panel is not on QA yet (AP-01 shows the old Account Settings page); AP-09 would delete an account")
    public void ap_09() { }

    @Test(enabled = false, description = "SA-01 One sign-in for VRO and VRA - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void sa_01() { }

    @Test(enabled = false, description = "SA-02 Advisory onboarding only when advice is first taken - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void sa_02() { }

    @Test(enabled = false, description = "APP-01 App screens follow the same rules - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void app_01() { }

    @Test(enabled = false, description = "APP-02 App links and biometric unlock - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void app_02() { }

    @Test(enabled = false, description = "APP-03 WhatsApp autofill in the Android app - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void app_03() { }

    @Test(enabled = false, description = "AN-01 Campaign tags read and cleaned - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_01() { }

    @Test(enabled = false, description = "AN-02 Tags kept for the visit and on every event - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_02() { }

    @Test(enabled = false, description = "AN-03 Tags stored on account, order and OTP request - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void an_03() { }

    @Test(enabled = false, description = "AN-05 Every event has source, surface and product - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_05() { }

    @Test(enabled = false, description = "AN-07 Tag manager waits for consent - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_07() { }

    @Test(enabled = false, description = "AN-08 Full event list - NOT AUTOMATED: needs GA4 DebugView / server logs / network order; sign_up and login events are asserted in AC-06 and AC-03")
    public void an_08() { }

    @Test(enabled = false, description = "AX-04 Screen readers - NOT AUTOMATED: needs VoiceOver and TalkBack on real devices")
    public void ax_04() { }

    @Test(enabled = false, description = "SP-01 OTPs and tokens stored as hashes - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_01() { }

    @Test(enabled = false, description = "SP-03 New-device notice - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_03() { }

    @Test(enabled = false, description = "SP-05 No review-harness code in production - NOT AUTOMATED: needs the production bundle and postMessage protocol of the review harness")
    public void sp_05() { }

    @Test(enabled = false, description = "SP-06 Unused mobile number rules - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_06() { }

    @Test(enabled = false, description = "SP-07 Sensitive actions - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_07() { }

    @Test(enabled = false, description = "SP-08 Audit log - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_08() { }

    @Test(enabled = false, description = "SP-09 Penetration test - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void sp_09() { }

    @Test(enabled = false, description = "SR-02 Paywall structured data - NOT AUTOMATED: needs Google's Rich Results Test")
    public void sr_02() { }

    @Test(enabled = false, description = "PF-03 OTP delivery time - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void pf_03() { }

    @Test(enabled = false, description = "PF-04 Monitoring and availability - NOT AUTOMATED: server-side check: database, message-provider logs, consent store, audit log, load or penetration test")
    public void pf_04() { }

    @Test(enabled = false, description = "PC-01 DLT and WhatsApp registrations - NOT AUTOMATED: process sign-offs (DLT/WhatsApp registrations, legal approval) - not testable by UI automation")
    public void pc_01() { }

    @Test(enabled = false, description = "PC-02 Legal sign-offs - NOT AUTOMATED: process sign-offs (DLT/WhatsApp registrations, legal approval) - not testable by UI automation")
    public void pc_02() { }

    @Test(enabled = false, description = "XB-01 Sign-in matrix - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void xb_01() { }

    @Test(enabled = false, description = "XB-02 Pay-first matrix - NOT AUTOMATED: needs real phones, SMS/WhatsApp, the iPhone/Android apps or the browser/device matrix - not drivable from this Selenium framework")
    public void xb_02() { }

}
