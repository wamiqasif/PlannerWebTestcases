package com.vro.rfc.base;

import com.vro.rfc.pages.NpsPortfolioPage;
import com.vro.rfc.pages.NpsUploadPage;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.AfterClass;
import org.testng.annotations.BeforeClass;

import java.io.IOException;
import java.nio.channels.FileChannel;
import java.nio.channels.FileLock;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Base for RFC #36944 test classes that need imported NSDL file(s).
 *
 * Default lifecycle: the file(s) of the class are uploaded exactly once (in the first test), the result
 * (status, new holdings, overview text, transactions) is read once, and the tests only verify that
 * cached result; holdings are removed in @AfterClass. Every subclass uses its OWN file(s), so classes
 * never depend on each other.
 *
 * The scenario runs lazily inside the first test that needs it ({@link #ensureScenario()}); a class whose tests
 * need different scenarios calls {@link #runScenario(List)} / {@link #cleanupScenario()} itself per test.
 *
 * Cleanup removes only holdings created by the scenario (ids not in the baseline taken before the first
 * upload; merged Overview rows are split into individual ids, pre-existing data is never touched) and
 * fails loudly if anything is left behind.
 */
public abstract class NpsImportTestBase extends BaseTest {

    private static final Path REAL_DIR = Paths.get("src", "test", "resources", "testdata", "NPS");
    private static final Path SYNTHETIC_DIR = Paths.get("src", "test", "resources", "testdata", "nps-synthetic");

    protected NpsUploadPage upload;
    protected NpsPortfolioPage portfolio;

    /** Status of the last import of the scenario (SUCCESS / PARTIAL / FAILED). */
    protected String importStatus;
    protected List<String> importStatuses = new ArrayList<>();
    protected long importSeconds;
    /** Holdings created by the scenario (individual ids). */
    protected List<String> newHoldingIds = new ArrayList<>();
    /** holdingId -> transaction rows (flattened text), newest first. */
    protected Map<String, List<String>> transactions = new LinkedHashMap<>();
    /** holdingId -> scheme name heading of its transactions page. */
    protected Map<String, String> headings = new LinkedHashMap<>();
    /** Visible text of all Overview NPS rows after the import. */
    protected List<String> overviewRows = new ArrayList<>();

    private List<String> baselineHoldingIds;
    /** Highest holding id that existed before the scenario; ids are monotonic, so only larger ids can be ours. */
    private long baselineMaxId;

    /** Investor (label) the files are imported into. Override for the clean investor. */
    protected String labelId() {
        return NpsPortfolioPage.labelId();
    }

    /** Single-file classes implement this (file name in testdata/NPS, or SYNTHETIC_* in testdata/nps-synthetic). */
    protected String realFileName() {
        return null;
    }

    /** Files uploaded in order. Default: the single {@link #realFileName()}. */
    protected List<String> fileNames() {
        return List.of(realFileName());
    }

    /**
     * True for classes whose expected results are only valid on an investor with NO NPS data (POP -> GS switch
     * scenarios: an import into an investor that already holds the scheme MERGES into it). Default false.
     */
    protected boolean requiresEmptyInvestor() {
        return false;
    }

    /**
     * Clean data per class. A NEW investor per class would be the goal, but the account's "Add Portfolio" is disabled
     * ("Portfolio creation maximum limit has been reached", 2026-12-02), so the fallback applies: verify that the
     * investor has 0 NPS holdings and SKIP the class with the reason otherwise. Nothing pre-existing is deleted.
     */
    protected void requireEmptyInvestor() {
        boolean canCreate = portfolio.isPortfolioCreationAllowed();
        logStep("New investor per class: Add Portfolio " + (canCreate
                ? "is enabled, but the creation form is not automated (locators unverified)"
                : "is blocked by the account's portfolio limit")
                + " -> verifying that investor " + labelId() + " has 0 NPS holdings");
        // The NPS table is lazy-loaded and simply absent when empty, so one empty read can be a slow page (seen
        // 2026-12-02: a "clean" read right before holdings showed up). Two empty reads (each waits up to 20 s for the table) are required.
        portfolio.openOverview();
        List<String> existing = portfolio.currentHoldingIds();
        if (existing.isEmpty()) {
            portfolio.openOverview();
            existing = portfolio.currentHoldingIds();
        }
        if (!existing.isEmpty()) {
            throw new SkipException("Investor " + labelId() + " is not clean: it already has " + existing.size()
                    + " NPS holding(s) " + existing + " and no new investor can be created (portfolio limit). "
                    + "Remove them by hand (Manage Portfolios) and re-run.");
        }
        logStep("Investor " + labelId() + " has 0 NPS holdings - clean");
    }

    private boolean scenarioAttempted;
    private Throwable setupFailure;

    @BeforeClass(alwaysRun = true)
    public void initPages() {
        upload = new NpsUploadPage(driver, labelId());
        portfolio = new NpsPortfolioPage(driver, labelId());
    }

    /**
     * Scenario hook of the class (default: upload {@link #fileNames()}). Subclasses with extra set-up (for example
     * switching an account setting) override this.
     */
    protected void doScenario() {
        runScenario(fileNames());
    }

    /**
     * Runs the class scenario once, lazily, INSIDE the first test that needs it. If it fails, that test fails
     * with the real reason and every later test of the class fails with the same reason (they are not silently
     * SKIPPED, and the set-up steps are logged under the test that triggered them).
     */
    protected void ensureScenario() {
        if (!scenarioAttempted) {
            scenarioAttempted = true;
            try {
                doScenario();
            } catch (Throwable t) {
                setupFailure = t;
            }
        }
        if (setupFailure instanceof SkipException) {
            throw (SkipException) setupFailure; // e.g. investor not empty / sample file missing: SKIPPED with its reason
        }
        if (setupFailure != null) {
            throw new AssertionError("Class scenario set-up failed: " + String.valueOf(setupFailure.getMessage()).split("\n")[0],
                    setupFailure);
        }
    }

    // ---- one NPS run at a time ------------------------------------------------------------------------------
    // Two suites running at once on the same account delete each other's imports (seen 2026-12-01: reports
    // created 6 s apart, "no delete button", wrong baselines, missing dropdown). A file lock held for the life of
    // the JVM makes the second run fail fast instead.
    private static FileLock runLock;

    private static synchronized void acquireRunLock() {
        if (runLock != null && runLock.isValid()) {
            return;
        }
        try {
            Path lockFile = Paths.get(System.getProperty("java.io.tmpdir"), "rfc-36944-nps-account.lock");
            FileChannel channel = FileChannel.open(lockFile, StandardOpenOption.CREATE, StandardOpenOption.WRITE);
            runLock = channel.tryLock();
        } catch (IOException | RuntimeException e) {
            throw new IllegalStateException("Cannot take the NPS run lock: " + e, e);
        }
        if (runLock == null) {
            throw new IllegalStateException("Another RFC 36944 NPS suite run is active on this machine; refusing to run "
                    + "(concurrent runs delete each other's imports). Wait for it to finish.");
        }
    }

    private static Path resolve(String name) {
        if (Paths.get(name).isAbsolute()) {
            return Paths.get(name);
        }
        Path dir = name.startsWith("SYNTH") ? SYNTHETIC_DIR : REAL_DIR;
        Path file = dir.resolve(name);
        if (!Files.exists(file)) {
            throw new SkipException("Sample file not present (real files are git-ignored, contain PII): " + file);
        }
        return file;
    }

    /** Baseline -> upload each file in order -> read overview + transactions. */
    protected void runScenario(List<String> names) {
        scenarioAttempted = true;
        acquireRunLock();
        List<Path> files = new ArrayList<>();
        for (String n : names) {
            files.add(resolve(n));
        }
        newHoldingIds = new ArrayList<>();
        transactions = new LinkedHashMap<>();
        headings = new LinkedHashMap<>();
        importStatuses = new ArrayList<>();

        if (requiresEmptyInvestor()) {
            requireEmptyInvestor();
        }
        captureBaseline();

        for (Path file : files) {
            upload.open();
            Assert.assertFalse(upload.isRedirectedToSubscribe(),
                    "Shared suite session is not authenticated on the NPS upload host: " + driver.getCurrentUrl());
            Assert.assertTrue(upload.isCraSelectVisible(), "CRA dropdown not visible on " + driver.getCurrentUrl());
            upload.selectNsdl();
            Set<String> knownCards = upload.existingStatusCardIds();
            upload.chooseFile(file);
            long start = System.currentTimeMillis();
            upload.clickUpload();
            importStatus = upload.waitForImportResult(knownCards);
            importSeconds = (System.currentTimeMillis() - start) / 1000;
            importStatuses.add(importStatus);
            logStep("Import of " + file.getFileName() + " finished: " + importStatus + " in " + importSeconds + "s");
        }

        // Read the verification data once; tests only assert on it.
        portfolio.openOverview();
        overviewRows = portfolio.overviewRowTexts();
        // Holdings are found by SCHEME NAME (heading), not by "new ids since baseline": an import into an investor that
        // already holds the scheme (same PRAN) merges into the existing holding and creates no new id. So every holding
        // of the investor is read; cleanup still deletes only ids newer than the baseline (see cleanupScenario).
        List<String> allIds = portfolio.currentHoldingIds();
        newHoldingIds = new ArrayList<>(allIds);
        newHoldingIds.removeAll(baselineHoldingIds);
        newHoldingIds.removeIf(id -> Long.parseLong(id) <= baselineMaxId);
        // New ids first: when a scheme name exists both as an old holding and as a new one, only the new one is used.
        // A scheme name that has NO new holding is looked up among the old ones (the import merged in place).
        for (String id : newHoldingIds) {
            transactions.put(id, portfolio.transactionsOf(id));
            headings.put(id, portfolio.transactionsPageHeading());
        }
        for (String id : allIds) {
            if (newHoldingIds.contains(id)) {
                continue;
            }
            try {
                List<String> rows = portfolio.transactionsOf(id);
                String heading = portfolio.transactionsPageHeading();
                if (!headings.containsValue(heading)) {
                    transactions.put(id, rows);
                    headings.put(id, heading);
                }
            } catch (RuntimeException e) {
                logStep("Pre-existing holding " + id + " not readable (" + e.getClass().getSimpleName() + ") - ignored");
            }
        }
        logStep("Holdings read: " + allIds.size() + " (new since baseline: " + newHoldingIds.size() + "), schemes: " + headings.values());
    }

    /** Records the holdings that exist BEFORE the scenario (never touched by cleanup). */
    protected void captureBaseline() {
        portfolio.openOverview();
        baselineHoldingIds = portfolio.currentHoldingIds();
        baselineMaxId = baselineHoldingIds.stream().mapToLong(Long::parseLong).max().orElse(0L);
        logStep("Baseline NPS holdings (label " + labelId() + "): " + baselineHoldingIds.size() + ", max id " + baselineMaxId);
    }

    /** Holdings that appeared since {@link #captureBaseline()} and are newer than every baseline holding. */
    protected List<String> newHoldingIdsSinceBaseline() {
        portfolio.openOverview();
        List<String> ids = portfolio.currentHoldingIds();
        ids.removeAll(baselineHoldingIds);
        ids.removeIf(id -> Long.parseLong(id) <= baselineMaxId);
        return ids;
    }

    /** For tests that upload without {@link #runScenario}: takes the one-NPS-run-at-a-time lock. */
    protected void acquireLockForTest() {
        acquireRunLock();
    }

    /** Id of the first imported holding whose scheme heading contains {@code part} (case-insensitive), or null. */
    protected String holdingIdByHeading(String part) {
        return headings.entrySet().stream().filter(e -> e.getValue().toLowerCase().contains(part.toLowerCase()))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** A Government-sector (GS) scheme heading, e.g. "HDFC Pension Fund - Scheme E - TIER I - Government (GS)". */
    protected static boolean isGsHeading(String heading) {
        return heading.contains("(GS)") || heading.contains("Government");
    }

    /**
     * Id of the first holding whose heading contains {@code part} and that is NOT a GS scheme, i.e. the POP (pre
     * Multi-NAV) holding of that scheme. A POP holding is identified by "it is not the GS one", never by the "POP"
     * suffix: whether the suffix must be shown is a PM decision that is still pending.
     */
    protected String popHoldingIdByHeading(String part) {
        return headings.entrySet().stream()
                .filter(e -> e.getValue().toLowerCase().contains(part.toLowerCase()) && !isGsHeading(e.getValue()))
                .map(Map.Entry::getKey).findFirst().orElse(null);
    }

    /** Transaction rows (flattened text) of the imported holding whose heading contains {@code part}; empty if none. */
    protected List<String> rowsByHeading(String part) {
        String id = holdingIdByHeading(part);
        return id == null ? new ArrayList<>() : transactions.get(id);
    }

    /**
     * Removes only what the scenario imported (ids not in the baseline). Each removal is attempted even if an
     * earlier one failed; afterwards the Overview is re-read and any leftover id fails the cleanup loudly.
     */
    protected void cleanupScenario() {
        if (baselineHoldingIds == null) {
            return;
        }
        List<String> errors = new ArrayList<>();
        portfolio.openOverview();
        for (String id : portfolio.currentHoldingIds()) {
            // Safety: never touch an id that existed before the scenario OR is not newer than the newest of them.
            // (The Overview hides fully sold holdings unless "Display investments" is ON, so a baseline taken with
            // the setting OFF can miss pre-existing closed holdings such as the account's SBI schemes.)
            if (!baselineHoldingIds.contains(id) && Long.parseLong(id) > baselineMaxId) {
                try {
                    portfolio.removeHolding(id);
                } catch (RuntimeException e) {
                    errors.add(id + ": " + e.getClass().getSimpleName());
                }
            }
        }
        portfolio.openOverview();
        List<String> leftover = portfolio.currentHoldingIds();
        leftover.removeAll(baselineHoldingIds);
        leftover.removeIf(id -> Long.parseLong(id) <= baselineMaxId);
        baselineHoldingIds = null;
        if (!leftover.isEmpty()) {
            logStep("LEFTOVER imported NPS holding ids after cleanup: " + leftover + " (errors: " + errors + ")");
            Assert.fail("Cleanup left imported NPS holdings on the account: " + leftover + " (errors: " + errors + ")");
        }
    }

    @AfterClass(alwaysRun = true)
    public void removeImportedHoldings() {
        cleanupScenario();
    }

    protected void requireImported() {
        ensureScenario();
        Assert.assertNotEquals(importStatus, "FAILED", "Import failed, nothing to verify (statuses: " + importStatuses + ")");
    }

    /** Balance-units column of the newest transaction row = closing balance imported for that holding. */
    protected static String closingBalanceOf(List<String> txnRows) {
        String top = txnRows.get(0);
        String balance = top.substring(top.lastIndexOf(' ') + 1);
        // The UI shows "--" for a zero balance (sold holding): normalised to the 4-decimal zero.
        return "--".equals(balance) ? "0.0000" : balance;
    }

    protected static double units(String s) {
        return "--".equals(s.trim()) ? 0.0 : Double.parseDouble(s.replace(",", ""));
    }

    /** One row of a holding's transaction table: date, type text, price (NAV), units, amount, balance units. */
    protected record Txn(String date, String type, double nav, double units, double amount, double balance, String raw) {
        public boolean isSchemePrefChange() {
            return type.startsWith("Scheme Pref Change");
        }
    }

    private static final Pattern TXN_ROW =
            Pattern.compile("^(\\d{2}-[A-Za-z]{3}-\\d{4}) (.+?) (-?[\\d,]+\\.\\d+) (-?[\\d,]+\\.\\d+) (-?[\\d,]+\\.\\d+) (-?[\\d,]+\\.\\d+|--)$");

    protected static Txn parseTxn(String row) {
        Matcher m = TXN_ROW.matcher(row);
        Assert.assertTrue(m.matches(), "Unparseable transaction row: " + row);
        return new Txn(m.group(1), m.group(2), units(m.group(3)), units(m.group(4)), units(m.group(5)), units(m.group(6)), row);
    }

    /** All transactions of the scenario, optionally restricted to holdings whose heading contains {@code headingPart}. */
    protected List<Txn> txns(String headingPart) {
        List<Txn> all = new ArrayList<>();
        for (Map.Entry<String, List<String>> e : transactions.entrySet()) {
            if (headingPart == null || headings.get(e.getKey()).contains(headingPart)) {
                for (String row : e.getValue()) {
                    all.add(parseTxn(row));
                }
            }
        }
        return all;
    }
}
