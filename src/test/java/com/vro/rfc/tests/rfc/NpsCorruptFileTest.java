package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.NpsImportTestBase;
import com.vro.rfc.base.Verify;
import org.testng.Assert;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;

/** Empty and truncated NSDL .csv files must be rejected gracefully: inline error or a FAILED import, nothing imported. */
public class NpsCorruptFileTest extends NpsImportTestBase {

    @AfterMethod(alwaysRun = true)
    public void cleanAfterEachScenario() {
        cleanupScenario();
    }

    private Path tempCsv(String name, String content) {
        try {
            Path f = Files.createTempFile(name, ".csv");
            Files.writeString(f, content);
            f.toFile().deleteOnExit();
            return f;
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
    }

    private void assertRejectedGracefully(Path file, String what) {
        acquireLockForTest();
        captureBaseline();
        upload.open();
        Assert.assertFalse(upload.isRedirectedToSubscribe(), "Not authenticated: " + driver.getCurrentUrl());
        Assert.assertTrue(upload.isCraSelectVisible(), "CRA dropdown not visible");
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

    @Test(groups = "import", description = "TC-36944-008a | REQ-13 | An EMPTY .csv file is rejected gracefully and imports nothing")
    public void tc008a_emptyCsvRejected() {
        assertRejectedGracefully(tempCsv("nps-empty-", ""), "empty");
    }

    @Test(groups = "import", description = "TC-36944-008b | REQ-13 | A TRUNCATED .csv file (cut in the middle of the subscriber block) is rejected gracefully and imports nothing")
    public void tc008b_truncatedCsvRejected() {
        assertRejectedGracefully(tempCsv("nps-truncated-",
                "NPS Transaction Statement for Tier I Account\n\nSubscriber Details\n\nPRAN,'11014563"), "truncated");
    }
}
