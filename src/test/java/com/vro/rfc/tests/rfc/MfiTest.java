package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import com.vro.rfc.pages.MfiPage;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * RFC — MFI (Mutual Fund Insight) magazine landing page
 * Target: https://shopqa.valueresearch.in/magazines-books/mfi/mutual-fund-insight/
 *
 * All executable tests use locators verified against the live DOM (see MfiPage).
 * Anything that would start a purchase (Subscribe -> checkout/cart) is a disabled
 * placeholder: its destination was not verified and it is out of scope for real
 * execution per CLAUDE.md. Session lifecycle is owned by BaseTest.
 */
public class MfiTest extends BaseTest {

    private MfiPage mfi;
    /** Own anonymous browser: the page is public and its variant depends on login state (PRD s5). */
    private org.openqa.selenium.WebDriver web;

    /** Public page: no per-test dashboard recovery on the shared (logged-in) browser. */
    @Override
    protected boolean requiresAuthenticatedSession() {
        return false;
    }

    @BeforeClass(alwaysRun = true)
    public void initPage() {
        web = com.vro.rfc.driver.DriverManager.createIsolatedDriver();
        mfi = new MfiPage(web);
    }

    /** Puts what the test verifies at the top of its step trace in the report. */
    @org.testng.annotations.BeforeMethod(alwaysRun = true)
    public void logTestIntro(java.lang.reflect.Method method) {
        Test t = method.getAnnotation(Test.class);
        if (t != null) {
            logStep("Verifying: " + t.description());
        }
    }

    @org.testng.annotations.AfterClass(alwaysRun = true)
    public void quitOwnBrowser() {
        if (web != null) {
            web.quit();
            web = null;
        }
    }

    // ---- Page load ---------------------------------------------------------

    @Test(description = "TC-MFI-001 | Page loads at the correct URL, not a 404, correct title")
    public void tc001_pageLoads() {
        logStep("Opening " + MfiPage.URL);
        mfi.open();
        Assert.assertTrue(web.getCurrentUrl().contains("/magazines-books/mfi/mutual-fund-insight/"),
                "Unexpected URL: " + web.getCurrentUrl());
        String title = web.getTitle();
        Assert.assertTrue(title.contains("Mutual Fund Insight"), "Unexpected title: " + title);
        Assert.assertFalse(title.toLowerCase().contains("404") || title.toLowerCase().contains("not found"),
                "Error page title: " + title);
        Assert.assertEquals(mfi.h1Text(), "Mutual Fund Insight");
    }

    @Test(description = "TC-MFI-002 | Hero: logo, tagline and skip link present",
          dependsOnMethods = "tc001_pageLoads")
    public void tc002_hero() {
        mfi.open();
        Assert.assertTrue(mfi.isLogoPresent(), "Value Research logo missing");
        Assert.assertTrue(mfi.isHeroTaglineVisible(), "Hero tagline missing");
        Assert.assertTrue(mfi.isSkipLinkPresent(), "Skip-to-main link missing");
        Assert.assertTrue(mfi.isMainContentLandmarkPresent(), "#main-content landmark missing");
    }

    @Test(description = "TC-MFI-003 | Value proposition shows three pillars",
          dependsOnMethods = "tc001_pageLoads")
    public void tc003_valuePillars() {
        mfi.open();
        Assert.assertTrue(mfi.isValueHeadingVisible(), "Value heading missing");
        Assert.assertEquals(mfi.valuePillarCount(), 3, "Expected 3 value pillars (Take charge / Know more / Keep more)");
    }

    // ---- Plans -------------------------------------------------------------

    @Test(description = "TC-MFI-004 | Plans default to Digital, 3 years, with Subscribe CTA",
          dependsOnMethods = "tc001_pageLoads")
    public void tc004_plansDefaults() {
        mfi.open();
        Assert.assertTrue(mfi.isPlansSectionVisible(), "Plans section missing");
        Assert.assertTrue(mfi.isDigitalSelected(), "Digital should be selected by default");
        Assert.assertFalse(mfi.isPrintDigitalSelected(), "Print + Digital should not be selected by default");
        Assert.assertTrue(mfi.plansText().contains("Billed ₹2,160 for three years"),
                "Default Digital billing line wrong: " + mfi.plansText());
        Assert.assertEquals(mfi.termSwitchLabel(), "Switch to 1 year");
        Assert.assertTrue(mfi.isPlansSubscribeVisible(), "Subscribe button missing in plans");
    }

    @Test(description = "TC-MFI-005 | Print + Digital plan updates price; term switch toggles 1y/3y",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc005_planToggle() {
        mfi.open();
        logStep("Selecting Print + Digital");
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"), "Print+Digital 1-year billing not shown: " + mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹135 a month"));
        Assert.assertTrue(mfi.isPrintDigitalSelected());
        Assert.assertEquals(mfi.termSwitchLabel(), "Switch to 3 years");

        logStep("Switching to 3 years");
        mfi.clickTermSwitch();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹4,140 for three years"), "3-year billing not shown: " + mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹115 a month"));

        logStep("Back to Digital");
        mfi.selectDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹2,160 for three years"), "Digital billing not restored: " + mfi.plansText());
        Assert.assertTrue(mfi.isDigitalSelected());
    }

    @Test(description = "TC-MFI-006 | Page exposes three Subscribe CTAs",
          dependsOnMethods = "tc001_pageLoads")
    public void tc006_subscribeCtaCount() {
        mfi.open();
        Assert.assertEquals(mfi.subscribeButtonCount(), 3, "Expected 3 Subscribe buttons (plans, closing CTA, and one not visible at page top)");
    }

    // ---- What you get ------------------------------------------------------

    @Test(description = "TC-MFI-007 | Issue preview thumbnails open and close a lightbox",
          dependsOnMethods = "tc001_pageLoads")
    public void tc007_issuePreviewLightbox() {
        mfi.open();
        Assert.assertTrue(mfi.isWhatYouGetVisible(), "'What you get.' heading missing");
        Assert.assertEquals(mfi.enlargeButtonCount(), 4, "Expected 4 issue preview thumbnails");
        mfi.openPreview(0);
        Assert.assertTrue(mfi.previewDialogImageAlt().contains("cover"),
                "Lightbox image is not the cover: " + mfi.previewDialogImageAlt());
        mfi.closePreview();
        Assert.assertTrue(mfi.isPreviewClosed(), "Lightbox did not close");
    }

    @Test(description = "TC-MFI-008 | Free gift 'The Right SIP' lists nine fund lists",
          dependsOnMethods = "tc001_pageLoads")
    public void tc008_giftSection() {
        mfi.open();
        Assert.assertTrue(mfi.isGiftSectionPresent(), "Gift section missing");
        Assert.assertEquals(mfi.giftListCount(), 9, "Expected nine Right SIP lists");
    }

    // ---- Archive -----------------------------------------------------------

    @Test(description = "TC-MFI-009 | Archive section shows anniversary issue covers",
          dependsOnMethods = "tc001_pageLoads")
    public void tc009_archive() {
        mfi.open();
        Assert.assertTrue(mfi.isArchiveHeadingPresent(), "Archive heading missing");
        Assert.assertEquals(mfi.archiveImageCount(), 24,
                "Expected first issue + 23 anniversary covers (2003-2025)");
    }

    // ---- FAQ ---------------------------------------------------------------

    @Test(description = "TC-MFI-010 | FAQ lists four questions, collapsed by default",
          dependsOnMethods = "tc001_pageLoads")
    public void tc010_faqList() {
        mfi.open();
        Assert.assertTrue(mfi.isFaqHeadingPresent(), "FAQ heading missing");
        Assert.assertEquals(mfi.faqCount(), 4, "Expected 4 FAQ items");
        for (int i = 0; i < 4; i++) {
            Assert.assertFalse(mfi.isFaqOpen(i), "FAQ " + i + " should start collapsed");
        }
        Assert.assertEquals(mfi.faqQuestion(3), "What is the refund policy?");
    }

    @Test(description = "TC-MFI-011 | FAQ items expand and collapse on click",
          dependsOnMethods = "tc010_faqList")
    public void tc011_faqExpandCollapse() {
        mfi.open();
        mfi.toggleFaq(2);
        Assert.assertTrue(mfi.isFaqOpen(2), "FAQ 'Is this advice?' did not expand");
        Assert.assertTrue(mfi.faqText(2).contains("research and education"), "Answer text missing: " + mfi.faqText(2));
        mfi.toggleFaq(2);
        Assert.assertFalse(mfi.isFaqOpen(2), "FAQ did not collapse");
    }

    @Test(description = "TC-MFI-012 | FAQ refund answer states the 6-month window",
          dependsOnMethods = "tc010_faqList")
    public void tc012_faqRefundAnswer() {
        mfi.open();
        mfi.toggleFaq(3);
        Assert.assertTrue(mfi.faqText(3).contains("within 6 months"), "Refund answer wrong: " + mfi.faqText(3));
    }

    // ---- Footer ------------------------------------------------------------

    @Test(description = "TC-MFI-013 | Footer legal links point to valueresearchonline.com",
          dependsOnMethods = "tc001_pageLoads")
    public void tc013_footerLinks() {
        mfi.open();
        Assert.assertEquals(mfi.privacyHref(), "https://www.valueresearchonline.com/privacy-policy/");
        Assert.assertEquals(mfi.termsHref(), "https://www.valueresearchonline.com/disclaimer/");
        Assert.assertTrue(mfi.contactHref().startsWith("https://www.valueresearchonline.com/contact-us/"),
                "Contact href: " + mfi.contactHref());
    }

    @Test(description = "TC-MFI-014 | Footer 'Refunds and cancellation' opens the refund policy dialog",
          dependsOnMethods = "tc001_pageLoads")
    public void tc014_refundDialog() {
        mfi.open();
        mfi.openRefundPolicy();
        Assert.assertTrue(mfi.refundPolicyText().contains("Refund Policy"), "Refund dialog content wrong");
        mfi.closeRefundPolicy();
    }

    // ---- SEO ---------------------------------------------------------------

    @Test(description = "TC-MFI-015 | SEO: meta description present and canonical is the page URL",
          dependsOnMethods = "tc001_pageLoads")
    public void tc015_seoMeta() {
        mfi.open();
        String desc = web.findElement(org.openqa.selenium.By.xpath("//meta[@name='description']")).getAttribute("content");
        Assert.assertTrue(desc != null && desc.contains("Mutual Fund Magazine"), "Meta description: " + desc);
        String canonical = web.findElement(org.openqa.selenium.By.xpath("//link[@rel='canonical']")).getAttribute("href");
        Assert.assertEquals(canonical, MfiPage.URL, "Canonical mismatch");
    }

    // ---- Subscribe -> checkout form (filled, never submitted) --------------

    private static java.util.Properties data;

    private static String d(String key) {
        try {
            if (data == null) data = com.vro.rfc.utils.TestDataUtils.loadProperties("mfi.properties");
            return data.getProperty(key);
        } catch (java.io.IOException e) {
            throw new IllegalStateException("Cannot load testdata/mfi.properties", e);
        }
    }

    @Test(description = "TC-MFI-016 | Digital: Subscribe opens checkout; form accepts email + mobile; Pay amount matches plan",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc016_digitalSubscribeCheckoutForm() {
        mfi.open();
        Assert.assertTrue(mfi.isDigitalSelected(), "Digital should be selected");

        logStep("Clicking Subscribe (Digital)");
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.isCheckoutOpen(), "Checkout dialog did not open");
        String text = mfi.checkoutText();
        Assert.assertTrue(text.contains("Complete your subscription"), "Checkout heading missing: " + text);
        Assert.assertFalse(mfi.hasShippingFields(), "Digital plan must not ask for a street address");
        Assert.assertEquals(mfi.countryText(), "India", "Country should default to India");
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹2,160", "Pay amount wrong for Digital 3y");
        Assert.assertTrue(text.contains("₹60 a month, billed ₹2,160 for three years"), "Order summary wrong: " + text);

        logStep("Filling checkout form");
        mfi.fillEmail(d("email"));
        mfi.fillMobile(d("mobile"));
        mfi.fillName(d("name"));
        mfi.selectState(d("state"));

        Assert.assertEquals(mfi.emailValue(), d("email"));
        Assert.assertEquals(mfi.mobileValue(), d("mobile"));
        Assert.assertEquals(mfi.nameValue(), d("name"));
        Assert.assertEquals(mfi.stateText(), d("state"));
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹2,160", "Pay amount changed after filling the form");

        logStep("Closing checkout without paying");
        mfi.closeCheckout();
        Assert.assertTrue(mfi.isCheckoutClosed(), "Checkout did not close");
    }

    @Test(description = "TC-MFI-017 | Print + Digital: Subscribe opens checkout with address fields; form accepts email + mobile",
          dependsOnMethods = "tc005_planToggle")
    public void tc017_printDigitalSubscribeCheckoutForm() {
        mfi.open();
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"), "Print+Digital price not shown");

        logStep("Clicking Subscribe (Print + Digital)");
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.isCheckoutOpen(), "Checkout dialog did not open");
        String text = mfi.checkoutText();
        Assert.assertTrue(text.contains("Complete your subscription"), "Checkout heading missing: " + text);
        Assert.assertTrue(mfi.hasShippingFields(), "Print + Digital must ask for street / city / PIN");
        Assert.assertFalse(mfi.hasCountryField(), "Country/State/City are only shown for an unrecognised PIN (PRD s6)");
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,620", "Pay amount wrong for Print + Digital 1y");
        Assert.assertTrue(text.contains("₹135 a month, billed ₹1,620 a year"), "Order summary wrong: " + text);

        logStep("Filling checkout form");
        mfi.fillEmail(d("email"));
        mfi.fillMobile(d("mobile"));
        mfi.fillName(d("name"));
        mfi.fillStreet(d("street"));
        mfi.fillPin(d("pin"));

        Assert.assertEquals(mfi.emailValue(), d("email"));
        Assert.assertEquals(mfi.mobileValue(), d("mobile"));
        Assert.assertEquals(mfi.nameValue(), d("name"));
        Assert.assertEquals(mfi.streetValue(), d("street"));
        Assert.assertEquals(mfi.pinValue(), d("pin"));
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,620", "Pay amount changed after filling the form");

        logStep("Closing checkout without paying");
        mfi.closeCheckout();
        Assert.assertTrue(mfi.isCheckoutClosed(), "Checkout did not close");
    }

    // ---- PRD s5 / s8: segment resolution via ?seg= and SEO -----------------
    // Locators verified live (Playwright MCP, 2026-12-08). Login-state resolution is not
    // automatable here (needs MFI-expired / no-history accounts); see disabled TC-MFI-1xx.

    @Test(description = "TC-MFI-018 | LP1 (no param) is indexable with the cold headline",
          dependsOnMethods = "tc001_pageLoads")
    public void tc018_lp1Default() {
        mfi.open();
        Assert.assertTrue(mfi.robotsContent().contains("index") && !mfi.robotsContent().contains("noindex"),
                "LP1 must be indexable: " + mfi.robotsContent());
        Assert.assertEquals(mfi.plansHeadline(), "Be a better investor.");
    }

    @Test(description = "TC-MFI-019 | ?seg=lp2 serves the lapsed variant and is noindex",
          dependsOnMethods = "tc001_pageLoads")
    public void tc019_lp2Variant() {
        mfi.openWithSegment("lp2");
        Assert.assertTrue(mfi.robotsContent().contains("noindex"), "LP2 must be noindex: " + mfi.robotsContent());
        Assert.assertEquals(mfi.plansHeadline(), "Pick up where you left off.");
    }

    @Test(description = "TC-MFI-020 | ?seg=lp3 serves the registered-VRO variant and is noindex",
          dependsOnMethods = "tc001_pageLoads")
    public void tc020_lp3Variant() {
        mfi.openWithSegment("lp3");
        Assert.assertTrue(mfi.robotsContent().contains("noindex"), "LP3 must be noindex: " + mfi.robotsContent());
        Assert.assertEquals(mfi.plansHeadline(), "Go beyond the ratings.");
    }

    @Test(description = "TC-MFI-021 | Unknown ?seg value falls through to LP1 (indexable)",
          dependsOnMethods = "tc001_pageLoads")
    public void tc021_unknownSegFallsThrough() {
        mfi.openWithSegment("bogus");
        Assert.assertFalse(mfi.robotsContent().contains("noindex"), "Unknown seg must not be noindex: " + mfi.robotsContent());
        Assert.assertEquals(mfi.plansHeadline(), "Be a better investor.");
    }

    // ---- PRD s6: checkout drawer behaviour (never pays) ---------------------

    @Test(description = "TC-MFI-022 | Checkout title/subhead; auto-renew and WhatsApp are ticked by default",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc022_checkoutPreferences() {
        mfi.open();
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.hasCheckoutTitle(), "Title 'Complete your subscription' missing");
        Assert.assertTrue(mfi.hasCheckoutSubhead(), "Subhead missing");
        Assert.assertTrue(mfi.isAutoRenewChecked(), "Auto renewal must be ticked by default");
        String ar = mfi.autoRenewText();
        Assert.assertTrue(ar.contains("₹2,160") && ar.contains("mandate will be created"), "Auto-renew text: " + ar);
        Assert.assertTrue(mfi.isWhatsAppChecked(), "WhatsApp updates must be ticked by default");
        Assert.assertTrue(mfi.whatsAppText().contains("Issue alerts and subscriber-only content."), mfi.whatsAppText());
        mfi.closeCheckout();
    }

    @Test(description = "TC-MFI-023 | Checkout order summary: SSL line, Refund policy, Terms and Privacy links",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc023_checkoutSummaryAndLinks() {
        mfi.open();
        mfi.clickPlansSubscribe();
        String text = mfi.checkoutText();
        Assert.assertTrue(text.contains("Total ₹2,160") || (text.contains("Total") && text.contains("₹2,160")), "Total missing: " + text);
        Assert.assertTrue(text.contains("256-bit SSL"), "SSL line missing");
        Assert.assertTrue(mfi.hasCheckoutRefundLink(), "Refund policy link missing");
        Assert.assertTrue(text.contains("By continuing, you agree to our Terms of Service and Privacy Policy"), text);
        Assert.assertEquals(mfi.checkoutTermsHref(), "https://www.valueresearchonline.com/disclaimer/");
        Assert.assertEquals(mfi.checkoutPrivacyHref(), "https://www.valueresearchonline.com/privacy-policy/");
        mfi.closeCheckout();
    }

    @Test(description = "TC-MFI-024 | Empty submit shows inline errors beside every field and keeps the drawer open",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc024_emptySubmitInlineErrors() {
        mfi.open();
        mfi.clickPlansSubscribe();
        mfi.clickPayWithInvalidForm(); // invalid form: blocked client-side, no payment
        Assert.assertEquals(mfi.emailError(), "Enter a valid email address.");
        Assert.assertEquals(mfi.mobileError(), "Enter a valid mobile number.");
        Assert.assertEquals(mfi.nameError(), "Enter your full name.");
        Assert.assertTrue(mfi.isEmailMarkedInvalid(), "Email must carry aria-invalid=true");
        Assert.assertTrue(mfi.isCheckoutOpen(), "Drawer must stay open on validation failure");
        mfi.closeCheckout();
    }

    @Test(description = "TC-MFI-025 | Malformed email / mobile are rejected inline",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc025_invalidEmailMobile() {
        mfi.open();
        mfi.clickPlansSubscribe();
        mfi.fillEmail("bad@");
        mfi.fillMobile("123");
        mfi.fillName(d("name"));
        mfi.clickPayWithInvalidForm();
        Assert.assertEquals(mfi.emailError(), "Enter a valid email address.");
        Assert.assertEquals(mfi.mobileError(), "Enter a valid mobile number.");
        Assert.assertEquals(mfi.nameError(), "", "A valid name must not raise an error");
        Assert.assertTrue(mfi.isCheckoutOpen(), "Drawer must stay open");
        mfi.closeCheckout();
    }

    @Test(description = "TC-MFI-026 | Print + Digital: empty street / PIN raise inline errors",
          dependsOnMethods = "tc005_planToggle")
    public void tc026_printDigitalAddressErrors() {
        mfi.open();
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"));
        mfi.clickPlansSubscribe();
        mfi.clickPayWithInvalidForm();
        Assert.assertEquals(mfi.streetError(), "Enter the street address.");
        Assert.assertEquals(mfi.pinError(), "Enter a valid 6-digit PIN code.");
        mfi.closeCheckout();
    }

    @Test(description = "TC-MFI-028 | Escape closes the checkout drawer",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc028_escapeClosesDrawer() {
        mfi.open();
        mfi.clickPlansSubscribe();
        mfi.pressEscape();
        Assert.assertTrue(mfi.isCheckoutClosed(), "Escape did not close the drawer");
    }

    @Test(description = "TC-MFI-029 | Mobile 375px: checkout drawer renders and the page has no horizontal scroll",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc029_mobileCheckout() {
        org.openqa.selenium.Dimension original = web.manage().window().getSize();
        try {
            web.manage().window().setSize(new org.openqa.selenium.Dimension(375, 812));
            mfi.open();
            mfi.clickPlansSubscribe();
            Assert.assertTrue(mfi.isCheckoutOpen(), "Drawer must render on mobile");
            Assert.assertEquals(mfi.payButtonText(), "Pay ₹2,160");
            mfi.closeCheckout();
            Object overflow = ((org.openqa.selenium.JavascriptExecutor) web)
                    .executeScript("return document.documentElement.scrollWidth > window.innerWidth;");
            Assert.assertEquals(overflow, Boolean.FALSE, "Horizontal overflow at 375px");
        } finally {
            web.manage().window().setSize(original);
        }
    }

    // ---- PRD s1 / s8: frame, copy rules, compliance -------------------------

    @Test(description = "TC-MFI-030 | Footer carries VRIPL entity, advice disclosure and legal links",
          dependsOnMethods = "tc001_pageLoads")
    public void tc030_footerContent() {
        mfi.open();
        String f = mfi.footerText();
        Assert.assertTrue(f.contains("Value Research India Pvt. Ltd."), "VRIPL entity missing: " + f);
        Assert.assertTrue(f.contains("not personal advice"), "Advice disclosure missing: " + f);
        Assert.assertTrue(f.contains("Privacy") && f.contains("Terms") && f.contains("Refunds and cancellation") && f.contains("Contact"), f);
    }

    @Test(description = "TC-MFI-031 | Copy rules: no em dash, no 'find your fund', credential line present, no 'introductory'",
          dependsOnMethods = "tc001_pageLoads")
    public void tc031_copyRules() {
        mfi.open();
        String body = mfi.bodyText();
        Assert.assertFalse(body.contains("\u2014"), "Em dash found on page");
        Assert.assertFalse(body.toLowerCase().contains("find your fund"), "'find your fund' must never appear");
        Assert.assertFalse(body.toLowerCase().contains("introductory"), "'introductory' wording must not appear");
        Assert.assertTrue(body.contains("India's first risk-adjusted fund ratings"), "Credential line missing");
    }

    // ---- PRD s2 / s8: more UI checks ------------------------------------------

    @Test(description = "TC-MFI-032 | PRD s2: prices are identical on LP1, LP2 and LP3",
          dependsOnMethods = "tc001_pageLoads")
    public void tc032_pricesSameOnAllVariants() {
        for (String seg : new String[]{"lp1", "lp2", "lp3"}) {
            mfi.openWithSegment(seg);
            String plans = mfi.plansText();
            Assert.assertTrue(plans.contains("₹60 a month") && plans.contains("Billed ₹2,160 for three years"),
                    seg + " shows different default price: " + plans);
        }
    }

    @Test(description = "TC-MFI-033 | PRD s2: the closing CTA repeats the selected plan's price and billing",
          dependsOnMethods = "tc005_planToggle")
    public void tc033_closingCtaRepeatsPlan() {
        mfi.open();
        Assert.assertEquals(mfi.closingPriceLine(), "₹60 a month, billed ₹2,160 for three years.");
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"));
        Assert.assertEquals(mfi.closingPriceLine(), "₹135 a month, billed ₹1,620 a year.");
    }

    @Test(description = "TC-MFI-034 | PRD s8: rupee amounts use Indian digit grouping",
          dependsOnMethods = "tc001_pageLoads")
    public void tc034_indianDigitGrouping() {
        mfi.open();
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"));
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("₹[\\d,]+").matcher(mfi.bodyText());
        int checked = 0;
        while (m.find()) {
            String amount = m.group();
            checked++;
            Assert.assertTrue(amount.matches("₹(\\d{1,2}(,\\d{2})*,\\d{3}|\\d{1,3})"), "Not Indian grouping: " + amount);
        }
        logStep("Checked " + checked + " rupee amounts");
        Assert.assertTrue(checked > 0, "No rupee amounts found");
    }

    @Test(description = "TC-MFI-035 | PRD s8: first Tab stop is 'Skip to main content' and Enter jumps to #main-content",
          dependsOnMethods = "tc001_pageLoads")
    public void tc035_keyboardSkipLink() {
        mfi.open();
        Assert.assertTrue(mfi.firstTabStop().startsWith("Skip to main content"), "First Tab stop is not the skip link");
        mfi.activateFocusedElementWithEnter();
        Assert.assertTrue(mfi.currentUrl().endsWith("#main-content"), "Skip link did not target #main-content: " + mfi.currentUrl());
    }

    @Test(description = "TC-MFI-036 | PRD s1/s8: FAQ accordion works from the keyboard",
          dependsOnMethods = "tc010_faqList")
    public void tc036_faqKeyboard() {
        mfi.open();
        mfi.pressEnterOnFaq(0);
        Assert.assertTrue(mfi.isFaqOpen(0), "Enter did not expand the FAQ item");
        mfi.pressEnterOnFaq(0);
        Assert.assertFalse(mfi.isFaqOpen(0), "Enter did not collapse the FAQ item");
    }

    @Test(description = "TC-MFI-037 | PRD s6: Auto Renewal and WhatsApp checkboxes can be un-ticked and re-ticked",
          dependsOnMethods = "tc004_plansDefaults")
    public void tc037_preferenceToggles() {
        mfi.open();
        mfi.clickPlansSubscribe();
        mfi.toggleAutoRenew();
        Assert.assertFalse(mfi.isAutoRenewChecked(), "Auto renewal should be un-ticked");
        Assert.assertTrue(mfi.isWhatsAppChecked(), "WhatsApp must be unaffected");
        mfi.toggleAutoRenew();
        Assert.assertTrue(mfi.isAutoRenewChecked(), "Auto renewal should be ticked again");
        mfi.toggleWhatsApp();
        Assert.assertFalse(mfi.isWhatsAppChecked(), "WhatsApp should be un-ticked");
        mfi.closeCheckout();
    }

    // ---- PRD s6: purchase in the QA sandbox (Razorpay TEST mode, no real money) --

    /** Unique QA address per run (plus-addressing on the configured test mailbox) so each run creates a fresh account. */
    private static String uniqueEmail() {
        String base = d("email");
        int at = base.indexOf('@');
        return base.substring(0, at) + "+mfi" + (System.currentTimeMillis() / 1000) + base.substring(at);
    }

    @Test(description = "TC-MFI-038 | PRD s6: new user buys Digital 3y in the sandbox (UPI QR) and lands on the confirmation page",
          dependsOnMethods = "tc016_digitalSubscribeCheckoutForm")
    public void tc038_newUserDigitalPurchase() {
        String email = uniqueEmail();
        mfi.open();
        mfi.clickPlansSubscribe();
        mfi.fillEmail(email);
        mfi.fillMobile(d("mobile"));
        mfi.fillName(d("name"));
        mfi.selectState(d("state"));
        mfi.paySandboxWithUpiQr();

        String page = mfi.confirmationText();
        Assert.assertTrue(page.contains("Order placed successfully!"), page);
        Assert.assertTrue(page.contains("Mutual Fund Insight Subscription"), "Product missing: " + page);
        Assert.assertTrue(page.contains("Digital Only 3 Years"), "Plan missing: " + page);
        Assert.assertTrue(page.contains("₹2,160.00"), "Amount missing: " + page);
        Assert.assertTrue(page.contains(email), "Buyer email missing: " + page);
        Assert.assertTrue(page.contains(d("name")) && page.contains(d("state")), "Billing details missing: " + page);
        Assert.assertTrue(mfi.hasReadNowLink(), "'Read Now' link to the current issue missing");
    }

    // ---- Disabled: PRD requirements that DIFFER from the live dev build ------
    // Observed live 2026-12-08; enable once dev matches the PRD. Detail: docs/MFI-PRD-traceability.md

    // ---- PRD s2: pricing table (QA matches the PRD) -------------------------

    @Test(description = "TC-MFI-103 | PRD s2: all four plans show the PRD per-month and billed prices",
          dependsOnMethods = "tc005_planToggle")
    public void tc103_prdPricingTable() {
        mfi.open();
        Assert.assertTrue(mfi.plansText().contains("₹60 a month") && mfi.plansText().contains("Billed ₹2,160 for three years"), mfi.plansText());
        mfi.clickTermSwitch();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹960 a year"), "Digital 1y billing: " + mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹80 a month"), mfi.plansText());
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,620 a year"), "Print+Digital must preselect 1 year: " + mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹135 a month"), mfi.plansText());
        mfi.clickTermSwitch();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹4,140 for three years"), mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹115 a month"), mfi.plansText());
    }

    @Test(enabled = false, description = "TC-MFI-126 | PRD s6: PIN lookup shows 'City, State' (e.g. 110001 -> New Delhi, Delhi); unknown PIN reveals Country/State/City. Works on shopqa; on shopqa no lookup request fires for an anonymous user")
    public void tc126_pinLookup() { }

    @Test(enabled = false, description = "TC-MFI-127 | PRD s6: auto-renew text renews at the same amount (QA says renew at Rs 1,500 for Digital 3y, Rs 3,800 for Print+Digital 3y): confirm with product")
    public void tc127_autoRenewAmount() { }

    @Test(enabled = false, description = "TC-MFI-105 | PRD s2: no strikethrough price / discount badge (live hero shows an extra Rs 200 figure beside the price; styling not yet verified)")
    public void tc105_noStrikethrough() { }

    @Test(enabled = false, description = "TC-MFI-106 | PRD s2: hero micro-line 'from Rs 60 a month' (not present live)")
    public void tc106_heroMicroLine() { }

    @Test(enabled = false, description = "TC-MFI-107 | PRD s2: per-month and billed figures carry equal visual weight")
    public void tc107_equalWeightPricing() { }

    @Test(enabled = false, description = "TC-MFI-108 | PRD s3: Anniversary state A shows two gifts (Right SIP + The Big 50); live shows The Index Investor 'till 20 December'")
    public void tc108_giftStateA() { }

    @Test(enabled = false, description = "TC-MFI-109 | PRD s3: LP2 copy must not say 'with your first subscription' (CONFIRMED on QA: LP2 and LP3 still show 'first subscription')")
    public void tc109_lp2GiftCopy() { }

    @Test(enabled = false, description = "TC-MFI-110 | PRD s4: Right SIP picker (two tap questions, list result, CTA to pricing); live has a static list of nine only")
    public void tc110_rightSipPicker() { }

    @Test(enabled = false, description = "TC-MFI-111 | PRD s1: tagline \"On the investor's side. Since 1990.\" appears exactly twice (live: once, 'Since 1992')")
    public void tc111_identityTagline() { }

    @Test(enabled = false, description = "TC-MFI-112 | PRD s1: archive strip auto-scrolls with a visible pause control; stops under prefers-reduced-motion")
    public void tc112_archivePauseControl() { }

    @Test(enabled = false, description = "TC-MFI-113 | PRD s1: per-variant FAQ sets (LP1 six, LP2 six, LP3 five); live has the same four on all variants")
    public void tc113_faqSets() { }

    @Test(enabled = false, description = "TC-MFI-114 | PRD s6: Pay disabled until every required field validates (live Pay is enabled and validates on click)")
    public void tc114_payDisabledUntilValid() { }

    @Test(enabled = false, description = "TC-MFI-115 | PRD s6: Full name accepts letters/spaces, 2-80 chars (live accepts a single character)")
    public void tc115_nameLength() { }

    @Test(enabled = false, description = "TC-MFI-116 | PRD s6/s9: error copy 'Please enter your {field}.' / 'Please enter a 10-digit mobile number.' (live copy differs)")
    public void tc116_errorCopy() { }

    @Test(enabled = false, description = "TC-MFI-117 | PRD s6: mobile field shows a +91 prefix (live shows only a placeholder)")
    public void tc117_mobilePrefix() { }

    @Test(enabled = false, description = "TC-MFI-118 | PRD s8: every cover image has alt text (CONFIRMED on QA: the 24 archive covers have alt=\"\")")
    public void tc118_imageAlt() { }

    @Test(enabled = false, description = "TC-MFI-119 | PRD s8: focus trapped inside open drawer and returned on close; dialog exposes aria-modal (live: aria-modal absent)")
    public void tc119_focusTrap() { }

    @Test(enabled = false, description = "TC-MFI-120 | PRD s5: logged-in state resolution (expired -> LP2, no history -> LP3, active -> 'already subscribed' message). Needs seeded accounts")
    public void tc120_loginStateResolution() { }

    @Test(enabled = false, description = "TC-MFI-121 | PRD s6: logged-out existing user OTP login in checkout, fields and saved addresses pre-filled. Needs seeded account + OTP (dev only)")
    public void tc121_otpLoginPrefill() { }

    @Test(enabled = false, description = "TC-MFI-122 | PRD s3: date state B (from 21 Nov) shows only The Right SIP; server-time driven, needs server clock control")
    public void tc122_giftStateB() { }

    @Test(enabled = false, description = "TC-MFI-123 | PRD s7: app webview / in-app purchase. Not automatable with Selenium web")
    public void tc123_app() { }

    @Test(enabled = false, description = "TC-MFI-124 | PRD s10/s11: analytics events and Grafana dashboards. Verify via GTM / Grafana, not UI")
    public void tc124_analytics() { }

    @Test(enabled = false, description = "TC-MFI-128 | PRD s6: signed-in prefilled Email/Mobile/Name are editable (QA renders them disabled); saved-address list closed by default on mobile; 'Add a new address' option (not present on QA)")
    public void tc128_loggedInEditableAndAddNew() { }

    @Test(enabled = false, description = "TC-MFI-129 | PRD s6/s9: confirmation shows gift(s) and copy \"You're subscribed. Your gift(s) will be in your account shortly.\" (QA shows 'Order placed successfully!' without gifts)")
    public void tc129_confirmationGiftCopy() { }

    @Test(enabled = false, description = "TC-MFI-125 | PRD s6: payment FAILURE keeps drawer data and offers retry (sandbox only simulates success via the QR; failure needs a failing instrument)")
    public void tc125_paymentOutcomes() { }

    // ---- Disabled placeholders (real payment) ------------------------------

    @Test(enabled = false, description = "TC-MFI-101 | Pay (Digital) redirects to the payment gateway")
    public void tc101_payDigital() {
        // Would create a real order / mandate. Out of scope for real execution.
    }

    @Test(enabled = false, description = "TC-MFI-102 | Pay (Print + Digital) redirects to the payment gateway")
    public void tc102_payPrintDigital() {
        // Would create a real order / mandate. Out of scope for real execution.
    }
}
