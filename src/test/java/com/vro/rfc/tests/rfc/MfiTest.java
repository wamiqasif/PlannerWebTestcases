package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.BaseTest;
import com.vro.rfc.pages.MfiPage;
import org.testng.Assert;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.Test;

/**
 * RFC — MFI (Mutual Fund Insight) magazine landing page
 * Target: https://shopdev8.valueresearch.in/magazines-books/mfi/mutual-fund-insight/
 *
 * All executable tests use locators verified against the live DOM (see MfiPage).
 * Anything that would start a purchase (Subscribe -> checkout/cart) is a disabled
 * placeholder: its destination was not verified and it is out of scope for real
 * execution per CLAUDE.md. Session lifecycle is owned by BaseTest.
 */
public class MfiTest extends BaseTest {

    private MfiPage mfi;

    @BeforeClass(alwaysRun = true)
    public void initPage() {
        mfi = new MfiPage(driver);
    }

    // ---- Page load ---------------------------------------------------------

    @Test(description = "TC-MFI-001 | Page loads at the correct URL, not a 404, correct title")
    public void tc001_pageLoads() {
        logStep("Opening " + MfiPage.URL);
        mfi.open();
        Assert.assertTrue(driver.getCurrentUrl().contains("/magazines-books/mfi/mutual-fund-insight/"),
                "Unexpected URL: " + driver.getCurrentUrl());
        String title = driver.getTitle();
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
        Assert.assertTrue(mfi.plansText().contains("Billed ₹1,980 for three years"),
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
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,920 a year"), "Print+Digital 1-year billing not shown: " + mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹160 a month"));
        Assert.assertTrue(mfi.isPrintDigitalSelected());
        Assert.assertEquals(mfi.termSwitchLabel(), "Switch to 3 years");

        logStep("Switching to 3 years");
        mfi.clickTermSwitch();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹4,680 for three years"), "3-year billing not shown: " + mfi.plansText());
        Assert.assertTrue(mfi.plansText().contains("₹130 a month"));

        logStep("Back to Digital");
        mfi.selectDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,980 for three years"), "Digital billing not restored: " + mfi.plansText());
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
        String desc = driver.findElement(org.openqa.selenium.By.xpath("//meta[@name='description']")).getAttribute("content");
        Assert.assertTrue(desc != null && desc.contains("Mutual Fund Magazine"), "Meta description: " + desc);
        String canonical = driver.findElement(org.openqa.selenium.By.xpath("//link[@rel='canonical']")).getAttribute("href");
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
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,980", "Pay amount wrong for Digital 3y");
        Assert.assertTrue(text.contains("₹55 a month, billed ₹1,980 for three years"), "Order summary wrong: " + text);

        logStep("Filling checkout form");
        mfi.fillEmail(d("email"));
        mfi.fillMobile(d("mobile"));
        mfi.fillName(d("name"));
        mfi.selectState(d("state"));

        Assert.assertEquals(mfi.emailValue(), d("email"));
        Assert.assertEquals(mfi.mobileValue(), d("mobile"));
        Assert.assertEquals(mfi.nameValue(), d("name"));
        Assert.assertEquals(mfi.stateText(), d("state"));
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,980", "Pay amount changed after filling the form");

        logStep("Closing checkout without paying");
        mfi.closeCheckout();
        Assert.assertTrue(mfi.isCheckoutClosed(), "Checkout did not close");
    }

    @Test(description = "TC-MFI-017 | Print + Digital: Subscribe opens checkout with address fields; form accepts email + mobile",
          dependsOnMethods = "tc005_planToggle")
    public void tc017_printDigitalSubscribeCheckoutForm() {
        mfi.open();
        mfi.selectPrintDigital();
        Assert.assertTrue(mfi.waitForPlansText("Billed ₹1,920 a year"), "Print+Digital price not shown");

        logStep("Clicking Subscribe (Print + Digital)");
        mfi.clickPlansSubscribe();
        Assert.assertTrue(mfi.isCheckoutOpen(), "Checkout dialog did not open");
        String text = mfi.checkoutText();
        Assert.assertTrue(text.contains("Complete your subscription"), "Checkout heading missing: " + text);
        Assert.assertTrue(mfi.hasShippingFields(), "Print + Digital must ask for street / city / PIN");
        Assert.assertEquals(mfi.countryText(), "India", "Country should default to India");
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,920", "Pay amount wrong for Print + Digital 1y");
        Assert.assertTrue(text.contains("₹160 a month, billed ₹1,920 a year"), "Order summary wrong: " + text);

        logStep("Filling checkout form");
        mfi.fillEmail(d("email"));
        mfi.fillMobile(d("mobile"));
        mfi.fillName(d("name"));
        mfi.selectState(d("state"));
        mfi.fillStreet(d("street"));
        mfi.fillCity(d("city"));
        mfi.fillPin(d("pin"));

        Assert.assertEquals(mfi.emailValue(), d("email"));
        Assert.assertEquals(mfi.mobileValue(), d("mobile"));
        Assert.assertEquals(mfi.nameValue(), d("name"));
        Assert.assertEquals(mfi.stateText(), d("state"));
        Assert.assertEquals(mfi.streetValue(), d("street"));
        Assert.assertEquals(mfi.cityValue(), d("city"));
        Assert.assertEquals(mfi.pinValue(), d("pin"));
        Assert.assertEquals(mfi.payButtonText(), "Pay ₹1,920", "Pay amount changed after filling the form");

        logStep("Closing checkout without paying");
        mfi.closeCheckout();
        Assert.assertTrue(mfi.isCheckoutClosed(), "Checkout did not close");
    }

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
