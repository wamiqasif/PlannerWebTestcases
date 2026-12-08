package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import com.vro.rfc.config.ConfigReader;
import com.vro.rfc.driver.DriverManager;
import com.vro.rfc.pages.DashboardPage;
import com.vro.rfc.pages.LoginPage;
import com.vro.rfc.pages.NpsUploadPage;
import com.vro.rfc.utils.WaitUtils;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.chromium.ChromiumDriver;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * RFC #36944 - NPS Import correction (NSDL / Protean only; KFintech out of scope).
 * NPS UPLOAD side: upload page, file validation, rejection of bad files and import outcome.
 * What the imported holdings / transactions look like is verified in {@link NPSPortfolioTest}.
 *
 * Group "fast" = no NSDL import. Group "import" = imports a file; holdings are removed after every test
 * (only ids newer than the baseline, see NpsImportTestBase.cleanupScenario).
 * Test IDs: TC-36944-NNN (docs/RFCs/NPSFile Uploads/test-cases.md).
 */
public class NPSUploadsTest extends NpsImportTestBase {

    @AfterMethod(alwaysRun = true)
    public void cleanAfterEachScenario() {
        cleanupScenario(); // no-op for tests that imported nothing
    }

    // ---- helpers -----------------------------------------------------------

    private void requireAuthenticatedUploadPage() {
        upload.open();
        Assert.assertFalse(upload.isRedirectedToSubscribe(),
                "Shared suite session is not authenticated on the NPS upload host (redirected to subscribe page): "
                        + driver.getCurrentUrl());
        Assert.assertTrue(upload.isCraSelectVisible(), "CRA dropdown not visible on " + driver.getCurrentUrl());
    }

    private Path tempFile(String prefix, String suffix, String content) {
        try {
            Path f = Files.createTempFile(prefix, suffix);
            Files.writeString(f, content);
            f.toFile().deleteOnExit();
            return f;
        } catch (IOException e) {
            throw new IllegalStateException("Cannot create temp file", e);
        }
    }

    private Path tempInvalidFile() {
        return tempFile("nps-invalid-", ".txt", "this is not an NPS statement");
    }

    private void assertRejectedGracefully(Path file, String what) {
        acquireLockForTest();
        captureBaseline();
        requireAuthenticatedUploadPage();
        upload.selectNsdl();
        Set<String> known = upload.existingStatusCardIds();
        upload.chooseFile(file);
        upload.clickUpload();
        String outcome = upload.waitForRejectionOrFailedImport(known, 180);
        Verify.assertTrue(outcome.startsWith("INLINE:") || outcome.equals("CARD:FAILED"),
                "A " + what + " file must be rejected or end FAILED, but the outcome was " + outcome);
        if (outcome.startsWith("INLINE:")) {
            Verify.assertFalse(outcome.toLowerCase().matches("(?s).*(exception|traceback|stack ?trace|\\bnull\\b|undefined).*"),
                    "Rejection message must be user friendly: " + outcome);
        }
        Verify.assertTrue(newHoldingIdsSinceBaseline().isEmpty(),
                "Nothing may be imported from a " + what + " file, but new holdings appeared: " + newHoldingIdsSinceBaseline());
    }

    // ---- REQ-14: user types / page ---------------------------------------------------------

    @Test(groups = "fast", description = "TC-36944-001 | REQ-14 | NPS upload tab loads for a logged-in user, NSDL widget usable")
    public void tc001_npsUploadPageLoads() {
        requireAuthenticatedUploadPage();
        Verify.assertTrue(driver.getCurrentUrl().contains("tab=nps"), "URL should keep tab=nps: " + driver.getCurrentUrl());
        Verify.assertTrue(driver.getTitle().contains("Uploads"), "Unexpected title: " + driver.getTitle());
        upload.selectNsdl();
        Verify.assertTrue(upload.isNsdlWidgetVisible(), "NSDL widget should be visible after selecting NSDL");
        Verify.assertTrue(upload.isDropzoneVisible(), "NSDL dropzone should be visible");
        Verify.assertFalse(upload.isUploadButtonEnabled(), "Upload button must be disabled until a file is chosen");
        Verify.assertTrue(upload.fileInputAccept().contains(".csv"), "NSDL input should accept .csv");
    }

    @Test(groups = "fast", description = "TC-36944-002 | REQ-14 | Logged-out visitor is redirected to the login/subscribe page "
            + "(interim expectation until PM confirms, see bugs/open question B-7)")
    public void tc002_loggedOutUserRedirected() {
        WebDriver isolated = DriverManager.createIsolatedDriver();
        try {
            NpsUploadPage loggedOut = new NpsUploadPage(isolated);
            loggedOut.open();
            new WaitUtils(isolated).waitForUrlContains("/fund-advisor/subscribe/");
            Verify.assertTrue(loggedOut.isRedirectedToSubscribe(),
                    "Logged-out visitor should land on the subscribe/login page: " + isolated.getCurrentUrl());
            Verify.assertTrue(isolated.findElements(NpsUploadPage.craSelectLocator()).isEmpty(),
                    "NPS upload controls must not be shown to a logged-out visitor");
        } finally {
            isolated.quit();
        }
    }

    @Test(groups = "fast", description = "TC-36944-003 | REQ-14 | A free-plan user (the suite account) can choose an NSDL file and the Upload button becomes enabled")
    public void tc003_freeUserCanUpload() {
        Path file = Paths.get("src", "test", "resources", "testdata", "NPS", "2026-27.csv");
        if (!Files.exists(file)) {
            throw new SkipException("Sample file not present (git-ignored, contains PII): " + file);
        }
        requireAuthenticatedUploadPage();
        upload.selectNsdl();
        Verify.assertFalse(upload.isUploadButtonEnabled(), "Upload must be disabled before a file is chosen");
        upload.chooseFile(file);
        Verify.assertEquals(upload.chosenFileName(), "2026-27.csv", "Chosen file name shown by the widget");
        Verify.assertTrue(upload.isUploadButtonEnabled(), "A free-plan user must be able to start the upload (no paywall, button enabled)");
    }

    @Test(groups = "fast", description = "TC-36944-004 | REQ-14 | Premium user can open NPS upload (skipped without PREMIUM_USERNAME/PREMIUM_PASSWORD)")
    public void tc004_premiumUserCanOpenUpload() {
        String user = ConfigReader.getEnvOrDotenv("PREMIUM_USERNAME");
        String pass = ConfigReader.getEnvOrDotenv("PREMIUM_PASSWORD");
        if (user == null || user.isEmpty() || pass == null || pass.isEmpty()) {
            throw new SkipException("PREMIUM_USERNAME / PREMIUM_PASSWORD not set");
        }
        WebDriver isolated = DriverManager.createIsolatedDriver();
        try {
            isolated.get(ConfigReader.getBaseUrl());
            new LoginPage(isolated).login(user, pass);
            new DashboardPage(isolated).waitUntilLoaded();
            NpsUploadPage premium = new NpsUploadPage(isolated);
            premium.open();
            Verify.assertFalse(premium.isRedirectedToSubscribe(), "Premium user must not be redirected: " + isolated.getCurrentUrl());
            Verify.assertTrue(premium.isCraSelectVisible(), "CRA dropdown should be visible for premium user");
            premium.selectNsdl();
            Verify.assertTrue(premium.isDropzoneVisible(), "NSDL dropzone should be visible for premium user");
        } finally {
            isolated.quit();
        }
    }

    // ---- REQ-13: file validation / rejection ------------------------------------------------

    @Test(groups = "fast", description = "TC-36944-007 | REQ-13 | Unsupported file type is rejected with a clear message")
    public void tc007_invalidFileTypeRejected() {
        requireAuthenticatedUploadPage();
        upload.selectNsdl();
        upload.chooseFile(tempInvalidFile());
        upload.clickUpload();
        Verify.assertTrue(upload.isFailBlockVisible(), "Inline failure block should be shown");
        Verify.assertTrue(upload.failMessage().toLowerCase().contains("not an excel or csv file"),
                "Unexpected failure message: " + upload.failMessage());
        Verify.assertFalse(upload.isSuccessBlockVisible(), "Success block must not be shown for an invalid file");
    }

    @Test(groups = "import", description = "TC-36944-008a | REQ-13 | An EMPTY .csv file is rejected gracefully and imports nothing")
    public void tc008a_emptyCsvRejected() {
        assertRejectedGracefully(tempFile("nps-empty-", ".csv", ""), "empty");
    }

    @Test(groups = "import", description = "TC-36944-008b | REQ-13 | A TRUNCATED .csv file (cut in the middle of the subscriber block) is rejected gracefully and imports nothing")
    public void tc008b_truncatedCsvRejected() {
        assertRejectedGracefully(tempFile("nps-truncated-", ".csv",
                "NPS Transaction Statement for Tier I Account\n\nSubscriber Details\n\nPRAN,'11014563"), "truncated");
    }

    @Test(groups = "fast", description = "TC-36944-039 | REQ-13 | Upload failure message is user friendly (no stack trace / technical text)")
    public void tc039_failureMessageIsFriendly() {
        requireAuthenticatedUploadPage();
        upload.selectNsdl();
        upload.chooseFile(tempInvalidFile());
        upload.clickUpload();
        Assert.assertTrue(upload.isFailBlockVisible(), "Inline failure block should be shown");
        String msg = upload.failMessage();
        Verify.assertFalse(msg.matches("(?is).*(exception|traceback|stack ?trace|\\bnull\\b|undefined|\\bat [a-z]+\\.[a-z]+).*"),
                "Failure message looks technical: " + msg);
        Verify.assertTrue(msg.length() > 10 && msg.length() < 200, "Failure message length unexpected: " + msg.length());
    }

    // ---- Mobile ------------------------------------------------------------------------------

    @Test(groups = "fast", description = "TC-36944-038 | REQ-13 | NPS upload widget fits and is usable at 375px width")
    public void tc038_uploadWidgetFitsOnMobile() {
        if (!(driver instanceof ChromiumDriver)) {
            throw new SkipException("Mobile viewport emulation needs a Chromium-based browser");
        }
        ChromiumDriver chromium = (ChromiumDriver) driver;
        try {
            chromium.executeCdpCommand("Emulation.setDeviceMetricsOverride",
                    Map.of("width", 375, "height", 800, "deviceScaleFactor", 1, "mobile", true));
            requireAuthenticatedUploadPage();
            upload.selectNsdl();
            for (org.openqa.selenium.By by : List.of(NpsUploadPage.craSelectLocator(),
                    NpsUploadPage.dropzoneLocator(), NpsUploadPage.uploadButtonLocator())) {
                int[] extent = upload.horizontalExtent(by);
                Verify.assertTrue(extent[0] >= 0 && extent[1] <= 375,
                        by + " must fit inside the 375px viewport, extent=" + extent[0] + ".." + extent[1]);
            }
        } finally {
            chromium.executeCdpCommand("Emulation.clearDeviceMetricsOverride", Map.of());
        }
    }

    // ---- REQ-05/06/13: import outcome ----------------------------------------------------------

    @Test(groups = "import", description = "TC-36944-040 | REQ-05/06/13 | Multi-NAV file WITHOUT contributions imports (bug B-1 repro; expected not FAILED)")
    public void tc040_mnfFileWithoutContributionsImports() {
        String file = "20260506_093019_89290_110163222021_4.csv";
        runScenario(List.of(file));
        Verify.assertTrue(!"FAILED".equals(importStatus),
                "Import of " + file + " ended as " + importStatus + " (RFC: reduce upload failures)");
    }

    // ---- Disabled placeholder -------------------------------------------------------------------

    @Test(enabled = false, description = "TC-36944-021 | REQ-12 | Keyword case-insensitivity | OUT OF SCOPE: KFintech-only rule")
    public void tc021_keywordCaseInsensitive() { }
}
