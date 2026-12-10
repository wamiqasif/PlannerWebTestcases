package com.vro.rfc.tests.rfc;

import com.vro.rfc.base.Verify;
import org.openqa.selenium.By;
import org.openqa.selenium.Cookie;
import org.openqa.selenium.Dimension;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.Keys;
import org.openqa.selenium.WebElement;
import org.testng.annotations.Test;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Sheet areas 14 Analytics, 15 Accessibility, 16 Security and platform, 17 SEO/speed/copy that can be checked from a
 * browser or a plain HTTP request. Server-side items (hashes, audit log, pen test), real screen readers, load tests and
 * legal sign-offs are in LoginSheetNotAutomatedTest.
 */
public class LoginPlatformSheetTest extends LoginSheetBase {

    private static final String AXE_URL = "https://cdnjs.cloudflare.com/ajax/libs/axe-core/4.9.1/axe.min.js";
    private static final By SIGN_UP = By.cssSelector("a[href='#login-signup-modal']");

    // ============================================================================ 15 Accessibility

    @Test(priority = 1, description = "AX-01 (part) Automatic axe-core scan of the door (WCAG 2.2 AA, light theme)")
    public void ax01_axeScanOfDoor() {
        page.openDoor();
        JavascriptExecutor js = (JavascriptExecutor) isolated;
        js.executeAsyncScript("var done=arguments[arguments.length-1]; if (window.axe) { done(true); return; }"
                + "var s=document.createElement('script'); s.src=arguments[0]; s.onload=function(){done(true)}; s.onerror=function(){done(false)}; document.head.appendChild(s);", AXE_URL);
        Object loaded = js.executeScript("return !!window.axe");
        Verify.assertTrue(Boolean.TRUE.equals(loaded), "axe-core could be loaded from " + AXE_URL);
        Object result = js.executeAsyncScript("var done=arguments[arguments.length-1];"
                + "axe.run('#login-signup-modal', {runOnly:{type:'tag',values:['wcag2a','wcag2aa','wcag21a','wcag21aa','wcag22aa']}})"
                + ".then(function(r){ done(r.violations.map(function(v){return v.id+' ('+v.impact+') x'+v.nodes.length;}).join('; ')); })"
                + ".catch(function(e){ done('axe error: '+e); });");
        Verify.assertEquals(String.valueOf(result), "", "no axe violations on the door; found: " + result);
        // The OTP, Welcome, Newsletters, checkout and panel screens and the dark theme are not scanned here.
    }

    @Test(priority = 2, description = "AX-02 Focus moves into the door when opened by keyboard and returns to the trigger on close")
    public void ax02_focusInAndOut() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        WebElement trigger = page.waits().waitForClickable(SIGN_UP);
        for (int i = 0; i < 4 && !page.waits().isPresentWithin(By.id("lsm-mail-check"), 5); i++) {
            trigger.sendKeys(Keys.ENTER); // the first press can be a no-op before the page script is bound
        }
        page.waits().waitForVisible(By.id("lsm-mail-check"));
        boolean inside = (Boolean) ((JavascriptExecutor) isolated).executeScript(
                "var m=document.getElementById('login-signup-modal'); return !!document.activeElement && m.contains(document.activeElement);");
        Verify.assertTrue(inside, "focus moved into the door (active element: " + page.focusedElementId() + ")");
        page.closeModal();
        boolean back = (Boolean) ((JavascriptExecutor) isolated).executeScript(
                "var t=document.querySelector(\"a[href='#login-signup-modal']\"); return document.activeElement===t;");
        Verify.assertTrue(back, "focus returned to the trigger on close (active element: " + page.focusedElementId() + ")");
    }

    @Test(priority = 3, description = "AX-03 (part) Keyboard only: Tab stays inside the door, Escape closes it")
    public void ax03_tabStaysInsideAndEscapeCloses() {
        page.openDoor();
        List<String> outside = new ArrayList<>();
        for (int i = 0; i < 14; i++) {
            isolated.switchTo().activeElement().sendKeys(Keys.TAB);
            boolean inside = (Boolean) ((JavascriptExecutor) isolated).executeScript(
                    "return document.getElementById('login-signup-modal').contains(document.activeElement);");
            if (!inside) outside.add("tab " + (i + 1) + " -> " + page.focusedElementId());
        }
        Verify.assertTrue(outside.isEmpty(), "Tab stays inside the door; escaped at: " + outside);
        isolated.switchTo().activeElement().sendKeys(Keys.ESCAPE);
        Verify.assertTrue(page.waits().waitUntil(d -> !page.isModalOpen() ? Boolean.TRUE : null, 5, "Escape to close"), "Escape closes the door");
    }

    @Test(priority = 4, description = "AX-05 (part) Tap targets are at least 44 px on a phone-width door")
    public void ax05_tapTargets() {
        isolated.manage().window().setSize(new Dimension(375, 800));
        try {
            page.openDoor();
            List<String> small = new ArrayList<>();
            for (String sel : new String[]{"#lsm-stories-signup", "#lsm-apple-signin", "#login-signup-modal button[aria-label='Close']", "#lsm-help-toggle", "#lsm-drawer-open"}) {
                for (WebElement e : isolated.findElements(By.cssSelector(sel))) {
                    if (e.isDisplayed() && (e.getSize().getHeight() < 44 || e.getSize().getWidth() < 44)) {
                        small.add(sel + " = " + e.getSize().getWidth() + "x" + e.getSize().getHeight());
                    }
                }
            }
            Verify.assertTrue(small.isEmpty(), "every control is 44 px or more; too small: " + small);
            // Colour contrast is covered by the axe scan (AX-01) only for the door.
        } finally {
            isolated.manage().window().maximize();
        }
    }

    @Test(priority = 5, description = "AX-06 (part) At 320 px the door has no horizontal scroll")
    public void ax06_smallScreen() {
        isolated.manage().window().setSize(new Dimension(320, 700));
        try {
            page.openDoor();
            Object overflow = ((JavascriptExecutor) isolated).executeScript(
                    "var m=document.querySelector('#login-signup-modal .modal-dialog')||document.getElementById('login-signup-modal');"
                            + "return {doc: document.documentElement.scrollWidth - document.documentElement.clientWidth, modal: m.scrollWidth - m.clientWidth};");
            Verify.assertTrue(String.valueOf(overflow).contains("doc=0") || String.valueOf(overflow).contains("doc=-"), "no horizontal scroll on the page at 320 px: " + overflow);
            Verify.assertTrue(String.valueOf(overflow).contains("modal=0") || String.valueOf(overflow).contains("modal=-"), "no horizontal scroll inside the door at 320 px: " + overflow);
        } finally {
            isolated.manage().window().maximize();
        }
    }

    // ============================================================================ 16 Security and platform

    @Test(priority = 10, description = "SP-02 (part) Session cookie: HttpOnly, Secure, SameSite=Lax, ~90 days, new ID at each sign-in")
    public void sp02_sessionCookie() throws Exception {
        requireMailbox();
        signIn(throwaway());
        Set<Cookie> first = isolated.manage().getCookies();
        List<Cookie> httpOnly = first.stream().filter(Cookie::isHttpOnly).filter(c -> !c.getName().startsWith("cf_") && !c.getName().startsWith("__cf")).toList(); // Cloudflare cookies are not ours
        Verify.assertFalse(httpOnly.isEmpty(), "a session cookie flagged HttpOnly exists. Cookies: " + names(first));
        for (Cookie c : httpOnly) {
            Verify.assertTrue(c.isSecure(), "cookie " + c.getName() + " is Secure");
            Verify.assertEquals(String.valueOf(c.getSameSite()), "Lax", "cookie " + c.getName() + " SameSite");
        }
        long maxDays = httpOnly.stream().filter(c -> c.getExpiry() != null)
                .mapToLong(c -> (c.getExpiry().getTime() - System.currentTimeMillis()) / 86_400_000L).max().orElse(-1);
        Verify.assertTrue(maxDays >= 80 && maxDays <= 100, "the session lasts about 90 days; longest HttpOnly cookie lasts " + maxDays + " days");
        logout();
        signIn(throwaway());
        Set<Cookie> second = isolated.manage().getCookies();
        boolean changed = httpOnly.stream().anyMatch(c -> {
            Cookie n = second.stream().filter(x -> x.getName().equals(c.getName())).findFirst().orElse(null);
            return n != null && !n.getValue().equals(c.getValue());
        });
        Verify.assertTrue(changed, "a new session ID is issued at each sign-in");
        logout();
    }

    @Test(priority = 11, description = "SP-04 Security headers: CSP without unsafe-inline, frame-ancestors self, HSTS, Referrer-Policy")
    public void sp04_securityHeaders() throws Exception {
        HttpResponse<Void> r = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()
                .send(HttpRequest.newBuilder(URI.create("https://qa.valueresearch.in/")).GET().build(), HttpResponse.BodyHandlers.discarding());
        String csp = r.headers().firstValue("content-security-policy").orElse("");
        Verify.assertFalse(csp.isEmpty(), "Content-Security-Policy is present");
        Verify.assertFalse(csp.contains("'unsafe-inline'") && csp.replaceAll(".*script-src([^;]*);?.*", "$1").contains("'unsafe-inline'"),
                "script-src has no 'unsafe-inline'. CSP: " + csp);
        Verify.assertTrue(csp.contains("nonce-"), "CSP uses nonces");
        Verify.assertTrue(csp.contains("frame-ancestors") && csp.replaceAll(".*frame-ancestors([^;]*);?.*", "$1").contains("'self'"), "frame-ancestors 'self'");
        Verify.assertTrue(r.headers().firstValue("strict-transport-security").isPresent(), "HSTS is present");
        Verify.assertEquals(r.headers().firstValue("referrer-policy").orElse("(none)"), "strict-origin-when-cross-origin", "Referrer-Policy");
    }

    // ============================================================================ 17 SEO, speed, copy

    @Test(priority = 20, description = "SR-01 (part) Search basics: title, H1, canonical, lang=en-IN, door data-nosnippet, sign-in URL noindex")
    public void sr01_searchBasics() throws Exception {
        HttpClient client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build();
        String home = client.send(HttpRequest.newBuilder(URI.create("https://qa.valueresearch.in/")).GET().build(), HttpResponse.BodyHandlers.ofString()).body();
        Verify.assertTrue(Pattern.compile("<html[^>]*lang=\"en-IN\"", Pattern.CASE_INSENSITIVE).matcher(home).find(), "html lang=\"en-IN\"");
        Verify.assertTrue(home.toLowerCase().contains("rel=\"canonical\""), "canonical link in the HTML");
        Matcher t = Pattern.compile("<title>([^<]*)</title>", Pattern.CASE_INSENSITIVE).matcher(home);
        Verify.assertTrue(t.find() && !t.group(1).toLowerCase().contains("sign in"), "page title names the page, not the door: " + (t.find(0) ? t.group(1) : "(none)"));
        Verify.assertTrue(home.contains("data-nosnippet"), "door text carries data-nosnippet");
        HttpResponse<String> login = client.send(HttpRequest.newBuilder(URI.create("https://qa.valueresearch.in/login")).GET().build(), HttpResponse.BodyHandlers.ofString());
        boolean noindex = login.body().toLowerCase().matches("(?s).*<meta[^>]*robots[^>]*noindex.*")
                || login.headers().firstValue("x-robots-tag").orElse("").toLowerCase().contains("noindex");
        Verify.assertTrue(noindex, "the sign-in URL is noindex");
    }

    @Test(priority = 21, description = "PF-01 (part) Sign-in provider scripts load only when the door opens; no backdrop blur on phones")
    public void pf01_loadingAndBlur() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        String before = resourceNames();
        Verify.assertFalse(before.contains("accounts.google.com/gsi") || before.contains("appleid.cdn-apple.com"),
                "Google/Apple provider scripts are not loaded before the door opens");
        page.openDoor();
        page.waits().waitUntil(d -> resourceNames().contains("accounts.google.com/gsi") || resourceNames().contains("appleid.cdn-apple.com") ? Boolean.TRUE : null,
                15, "a provider script after the door opens");
        isolated.manage().window().setSize(new Dimension(375, 800));
        try {
            Object blur = ((JavascriptExecutor) isolated).executeScript(
                    "var els=document.querySelectorAll('.modal-backdrop,#login-signup-modal'); var out=[]; els.forEach(function(e){var s=getComputedStyle(e); var b=s.backdropFilter||s.webkitBackdropFilter||'none'; if(b!=='none') out.push(b);}); return out.join(',');");
            Verify.assertEquals(String.valueOf(blur), "", "no background blur on phones");
        } finally {
            isolated.manage().window().maximize();
        }
        // Module size (50 KB compressed) is not measured here.
    }

    @Test(priority = 22, description = "PF-02 (part) The door opens in under 200 ms after the tap")
    public void pf02_doorOpensFast() {
        isolated.get(com.vro.rfc.pages.LoginSignupPage.HOME_URL);
        page.waits().waitUntil(d -> "complete".equals(((JavascriptExecutor) d).executeScript("return document.readyState")), 45, "page load");
        page.waits().waitForClickable(SIGN_UP);
        page.openDoor();      // warm-up: the first open after a page load is slow while scripts bind
        page.closeModal();
        Object ms = ((JavascriptExecutor) isolated).executeAsyncScript(
                "var done=arguments[arguments.length-1]; var link=document.querySelector(\"a[href='#login-signup-modal']\"); var t0=performance.now();"
                        + "link.click(); (function poll(){ var f=document.getElementById('lsm-mail-check'); if (f && f.offsetParent!==null && f.getBoundingClientRect().width>1) { done(performance.now()-t0); }"
                        + " else if (performance.now()-t0>5000) { done(-1); } else { requestAnimationFrame(poll); } })();");
        double took = ((Number) ms).doubleValue();
        Verify.assertTrue(took >= 0 && took < 200, "the door opens in under 200 ms; took " + Math.round(took) + " ms (-1 = it did not open)");
        // The 95% < 500 ms server answers need a load test.
    }

    @Test(priority = 23, description = "CP-01 (part) Copy sweep of the door and its help: no 'please', 'successfully', 'code', 'phone'")
    public void cp01_copySweepOfDoor() {
        page.openDoor();
        page.toggleHelp();
        String text = page.modalText();
        List<String> found = new ArrayList<>();
        for (String bad : new String[]{"please", "successfully", "code", "phone", "profile"}) {
            if (Pattern.compile("\\b" + bad + "\\b", Pattern.CASE_INSENSITIVE).matcher(text).find()) found.add(bad);
        }
        Verify.assertTrue(found.isEmpty(), "door copy avoids " + found + ". Text: " + text.replace('\n', '|'));
        // OTP, Welcome, Newsletters, emails and SMS are swept only through the assertions of the other classes.
    }

    // ============================================================================ 14 Analytics

    @Test(priority = 30, description = "AN-06 (part) No email address or mobile number in analytics events during sign-in")
    public void an06_noPiiInDataLayer() {
        String id = freshEmail("an");
        requestOtp(id);
        page.typeInFirstOtpBox("000000");
        page.waits().waitUntil(d -> page.otpBoxValues().isEmpty() ? Boolean.TRUE : null, 20, "the wrong OTP to be answered");
        String json = page.dataLayerJson();
        Verify.assertFalse(json.contains(id), "the typed email is not in the dataLayer");
        Matcher m = Pattern.compile("[\\w.+-]+@[\\w-]+\\.[\\w.]+").matcher(json);
        List<String> emails = new ArrayList<>();
        while (m.find()) emails.add(m.group().replaceAll("(?<=.).(?=[^@]*@)", "*"));
        Verify.assertTrue(emails.isEmpty(), "no email address anywhere in the dataLayer; found (masked): " + emails);
        // Network calls and the mobile-number flows are not searched.
    }

    private String resourceNames() {
        return String.valueOf(((JavascriptExecutor) isolated).executeScript(
                "return performance.getEntriesByType('resource').map(function(e){return e.name}).join('\\n');"));
    }

    private static String names(Set<Cookie> cookies) {
        StringBuilder sb = new StringBuilder();
        for (Cookie c : cookies) sb.append(c.getName()).append(c.isHttpOnly() ? "(h) " : " ");
        return sb.toString();
    }
}
