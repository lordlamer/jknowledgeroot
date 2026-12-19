package org.knowledgeroot.app.config;

import org.junit.jupiter.api.Test;
import com.microsoft.playwright.*;
import com.microsoft.playwright.options.AriaRole;
import com.microsoft.playwright.options.RequestOptions;
import com.microsoft.playwright.options.FormData;
import com.microsoft.playwright.options.FilePayload;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.Files;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.*;
import static com.microsoft.playwright.assertions.PlaywrightAssertions.assertThat;

/** Real HTTP, JPA, migrations, JDBC sessions and storage initialization, without local configuration. */
@Testcontainers
class ApplicationSmokeIT {
    @Container static final MariaDBContainer<?> database = new MariaDBContainer<>(org.knowledgeroot.test.DatabaseImage.MARIADB);
    // Pinned compatibility fixture (RustFS); the production storage choice remains with the operator.
    @Container static final GenericContainer<?> storage = org.knowledgeroot.test.StorageImage.container("smoke-test-user", "smoke-test-password");
    @TempDir Path files;
    private javax.net.ssl.SSLContext tls;
    private org.knowledgeroot.test.SmtpInbox inbox;
    /** The OpenID Connect provider (R64) the application is pointed at; it answers from this JVM. */
    private org.knowledgeroot.test.FakeOidcProvider identityProvider;
    @org.junit.jupiter.api.BeforeEach void startInbox() throws Exception {
        inbox = new org.knowledgeroot.test.SmtpInbox();
        identityProvider = new org.knowledgeroot.test.FakeOidcProvider("smoke-client");
    }
    @org.junit.jupiter.api.AfterEach void stopInbox() throws Exception {
        if (inbox != null) inbox.close();
        if (identityProvider != null) identityProvider.close();
    }

    @Test
    void applicationStartsAndKeepsAuthenticatedJdbcSessionAfterRestart() throws Exception {
        prepareProductionDatabaseAndTls();
        var cookies = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        try (var client = HttpClient.newBuilder().cookieHandler(cookies)
                .sslContext(tls)
                .connectTimeout(Duration.ofSeconds(10)).build()) {
            try (var context = start(true)) {
                var login = get(client, context, "/login");
                assertEquals(200, login.statusCode());
                assertTrue(login.body().contains("Sign in"));
                assertTrue(login.headers().firstValue("strict-transport-security").isPresent());
                assertEquals(200, get(client, context, "/webjars/htmx.org/dist/htmx.min.js").statusCode());
                assertEquals(200, get(client, context, "/webjars/bootstrap/css/bootstrap.min.css").statusCode());
                String form = "username=smoke.admin&password=smoke-test-password-2026&_csrf="
                        + URLEncoder.encode(csrf(login.body()), StandardCharsets.UTF_8);
                var authenticated = client.send(HttpRequest.newBuilder(uri(context, "/logmein"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(form)).build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(302, authenticated.statusCode());
                assertTrue(authenticated.headers().allValues("set-cookie").stream().anyMatch(value ->
                        value.startsWith("SESSION=") && value.contains("Secure") && value.contains("HttpOnly") && value.contains("SameSite=Lax")));
                assertTrue(authenticated.headers().firstValue("location").orElseThrow().endsWith("/login/success"));
                assertAdministrator(client, context);
                browserEditingAndUploads(context);
                singleSignOn(context);
                monitoringAndDependencyRecovery(client, context);
                var jdbc = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(),
                        database.getUsername(), database.getPassword()));
                assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM SPRING_SESSION_ATTRIBUTES", Integer.class) > 0);
                assertThrows(org.springframework.dao.DataAccessException.class,
                        () -> jdbc.execute("CREATE TABLE forbidden_runtime_ddl (id INT)"));
            }
            try (var restarted = start(false)) {
                assertAdministrator(client, restarted);
                String token = csrf(get(client, restarted, "/admin/users").body());
                var logout = client.send(HttpRequest.newBuilder(uri(restarted, "/logout"))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString("_csrf=" + URLEncoder.encode(token, StandardCharsets.UTF_8)))
                        .build(), HttpResponse.BodyHandlers.ofString());
                assertEquals(302, logout.statusCode());
                assertEquals(302, get(client, restarted, "/user").statusCode());
                assertForwardedAddress(client, restarted, false);
            }
            try (var local = start(false, "file")) {
                assertForwardedAddress(client, local, true);
                localStorageAndUploadLimits(local);
                Path objects = files.resolve("objects");
                Path offline = files.resolve("objects-offline");
                Files.move(objects, offline);
                try {
                    assertProbe(client, local, "readiness", 503, "DOWN");
                    assertProbe(client, local, "liveness", 200, "UP");
                } finally { Files.move(offline, objects); }
                assertProbe(client, local, "readiness", 200, "UP");
            }
        }
    }

    private void monitoringAndDependencyRecovery(HttpClient authenticated, TestServer server) throws Exception {
        assertEquals(200, get(authenticated, server, "/actuator/metrics/jvm.memory.used").statusCode());
        assertEquals(200, get(authenticated, server, "/actuator/metrics/http.server.requests").statusCode());
        assertEquals(404, get(authenticated, server, "/actuator/env").statusCode());
        try (var anonymous = HttpClient.newBuilder().sslContext(tls).connectTimeout(Duration.ofSeconds(5)).build()) {
            assertProbe(anonymous, server, "readiness", 200, "UP");
            assertEquals(302, get(anonymous, server, "/actuator/metrics").statusCode());
            for (var dependency : List.of(storage, database)) {
                dependency.getDockerClient().pauseContainerCmd(dependency.getContainerId()).exec();
                try {
                    assertProbe(anonymous, server, "readiness", 503, "DOWN");
                    assertProbe(authenticated, server, "liveness", 200, "UP");
                } finally { dependency.getDockerClient().unpauseContainerCmd(dependency.getContainerId()).exec(); }
                assertProbe(anonymous, server, "readiness", 200, "UP");
                assertEquals(200, get(authenticated, server, "/actuator/metrics/jvm.memory.used").statusCode());
            }
        }
    }

    private void assertProbe(HttpClient client, TestServer server, String group, int status, String state) throws Exception {
        long deadline = System.nanoTime() + Duration.ofSeconds(30).toNanos();
        HttpResponse<String> response;
        do {
            response = get(client, server, "/actuator/health/" + group);
            assertTrue(response.headers().allValues("set-cookie").isEmpty(), "Probes must leave login cookies untouched");
            if (response.statusCode() == status && response.body().equals("{\"status\":\"" + state + "\"}")) return;
            Thread.sleep(300);
        } while (System.nanoTime() < deadline);
        assertEquals(status,response.statusCode(),response.body());
        assertEquals("{\"status\":\"" + state + "\"}",response.body());
    }

    private void assertForwardedAddress(HttpClient client, TestServer server, boolean trusted) throws Exception {
        String source = trusted ? "198.51.100.11" : "198.51.100.10";
        String token = csrf(get(client, server, "/login").body());
        var response = client.send(HttpRequest.newBuilder(uri(server, "/logmein"))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .header("X-Forwarded-For", "203.0.113.7, " + source).header("X-Forwarded-Proto", "https")
                .POST(HttpRequest.BodyPublishers.ofString("username=proxy.probe&password=incorrect&_csrf="
                        + URLEncoder.encode(token, StandardCharsets.UTF_8))).build(), HttpResponse.BodyHandlers.ofString());
        assertEquals(302, response.statusCode());
        var jdbc = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword()));
        assertEquals(trusted ? 1 : 0, jdbc.queryForObject("SELECT COUNT(*) FROM login_attempt WHERE bucket_key = ?", Integer.class,
                org.knowledgeroot.app.security.auth.PasswordService.credentialTag("source:" + source)));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM login_attempt WHERE bucket_key = ?", Integer.class,
                org.knowledgeroot.app.security.auth.PasswordService.credentialTag("source:203.0.113.7")));
    }

    private void prepareProductionDatabaseAndTls() throws Exception {
        var root = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), "root", database.getPassword()));
        root.execute("CREATE USER 'smoke_migrator'@'%' IDENTIFIED BY 'smoke-migration-password'");
        root.execute("GRANT SELECT, INSERT, UPDATE, DELETE, CREATE, ALTER, DROP, INDEX, REFERENCES ON test.* TO 'smoke_migrator'@'%'");
        root.execute("REVOKE ALL PRIVILEGES ON test.* FROM 'test'@'%'");
        root.execute("GRANT SELECT, INSERT, UPDATE, DELETE ON test.* TO 'test'@'%'");
        Path keyStore = files.resolve("test-tls.p12");
        String keytool = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "keytool.exe" : "keytool").toString();
        var generator = new ProcessBuilder(keytool, "-genkeypair", "-alias", "localhost", "-keyalg", "RSA",
                "-storetype", "PKCS12", "-keystore", keyStore.toString(), "-storepass", "test-certificate-password",
                "-dname", "CN=localhost", "-ext", "SAN=dns:localhost", "-validity", "2", "-noprompt")
                .redirectErrorStream(true).redirectOutput(files.resolve("keytool.log").toFile()).start();
        try { assertTrue(generator.waitFor(30, TimeUnit.SECONDS)); assertEquals(0, generator.exitValue()); }
        finally { if (generator.isAlive()) stop(generator); }
        var keys = java.security.KeyStore.getInstance("PKCS12");
        try (var input = Files.newInputStream(keyStore)) { keys.load(input, "test-certificate-password".toCharArray()); }
        var trust = javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm());
        trust.init(keys);
        tls = javax.net.ssl.SSLContext.getInstance("TLS");
        tls.init(null, trust.getTrustManagers(), null);
    }

    /** Sign-in through the OpenID Connect provider (R64): the login page's button, the provider's redirect back, a new account. */
    private void singleSignOn(TestServer server) {
        identityProvider.nextUser(java.util.Map.of("sub", "smoke-sso-subject", "preferred_username", "sso.user",
                "email", "sso.user@example.org", "email_verified", true, "given_name", "Sam", "family_name", "Single",
                "groups", List.of("smoke-editors")));
        try (var playwright = Playwright.create(); var browser = playwright.chromium().launch();
             var context = browser.newContext(new Browser.NewContextOptions().setIgnoreHTTPSErrors(true).setLocale("en-US"))) {
            var page = context.newPage();
            page.navigate(uri(server, "/login").toString());
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign in with Example ID")).click();
            page.waitForURL(uri(server, "/").toString());
            page.navigate(uri(server, "/profile").toString());
            assertEquals("sso.user", page.locator("#login").inputValue(), "the session belongs to the new account");
            var jdbc = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword()));
            var account = jdbc.queryForMap("SELECT first_name, last_name, email, local_login FROM user WHERE login = 'sso.user'");
            assertEquals("Sam", account.get("first_name"));
            assertEquals("sso.user@example.org", account.get("email"));
            assertEquals(false, account.get("local_login"), "no password sign-in for an account the provider created");
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM user_identity WHERE subject = 'smoke-sso-subject'", Integer.class));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM `group` WHERE name = 'smoke-editors'", Integer.class),
                    "unknown groups are not created unless configured");
            // A fresh browser session signing in through the provider lands in the same account.
            context.clearCookies();
            page.navigate(uri(server, "/login").toString());
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Sign in with Example ID")).click();
            page.waitForURL(uri(server, "/").toString());
            assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM user WHERE login LIKE 'sso.user%'", Integer.class));
        }
    }

    private void localStorageAndUploadLimits(TestServer server) {
        try (var playwright = Playwright.create(); var browser = playwright.chromium().launch();
             var context = browser.newContext(new Browser.NewContextOptions().setIgnoreHTTPSErrors(true).setLocale("en-US"))) {
            var page = context.newPage();
            page.navigate(uri(server, "/login").toString());
            page.locator("#loginUsername").fill("smoke.admin");
            page.locator("#loginPassword").fill("smoke-test-password-2026");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            page.waitForURL(uri(server, "/").toString());
            String token = page.locator("meta[name=_csrf]").getAttribute("content");
            String header = page.locator("meta[name=_csrf_header]").getAttribute("content");
            var jdbc = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword()));
            int pageId = jdbc.queryForObject("SELECT id FROM page WHERE name = 'Browser migration test'", Integer.class);
            int before = jdbc.queryForObject("SELECT COUNT(*) FROM file", Integer.class);
            byte[] content = new byte[1024];
            new java.util.Random(41).nextBytes(content);
            var upload = context.request().post(uri(server, "/file").toString(), RequestOptions.create()
                    .setHeader(header, token).setMultipart(FormData.create().set("parentContent", pageId)
                            .set("file", new FilePayload("local.txt", "text/plain", content))));
            assertEquals(201, upload.status(), upload.text());
            int fileId = jdbc.queryForObject("SELECT id FROM file WHERE name = 'local.txt'", Integer.class);
            var download = context.request().get(uri(server, "/file/" + fileId + "/download/local.txt").toString());
            assertEquals(200, download.status(), download.text());
            assertArrayEquals(content, download.body());
            assertEquals("nosniff", download.headers().get("x-content-type-options"));
            assertTrue(download.headers().get("content-disposition").contains("filename*="));
            var oversized = context.request().post(uri(server, "/file").toString(), RequestOptions.create()
                    .setHeader(header, token).setMultipart(FormData.create().set("parentContent", pageId)
                            .set("file", new FilePayload("oversized.txt", "text/plain", new byte[1025]))));
            assertEquals(413, oversized.status(), oversized.text());
            assertEquals(before + 1, jdbc.queryForObject("SELECT COUNT(*) FROM file", Integer.class));
        }
    }

    private void browserEditingAndUploads(TestServer server) throws Exception {
        // The CLI calls System.exit, so invoke it in its own process, never inside the test JVM.
        Path arguments = files.resolve("playwright.args");
        String classpath = System.getProperty("surefire.test.class.path", System.getProperty("java.class.path"));
        Files.writeString(arguments, "-cp\n\"" + classpath.replace('\\', '/')
                + "\"\ncom.microsoft.playwright.CLI\ninstall\nchromium\n");
        String java = Path.of(System.getProperty("java.home"), "bin",
                System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java").toString();
        Path installLog = files.resolve("playwright-install.log");
        var installer = new ProcessBuilder(java, "@" + arguments).redirectErrorStream(true)
                .redirectOutput(installLog.toFile()).start();
        try {
            assertTrue(installer.waitFor(180, TimeUnit.SECONDS), "Chromium installation timed out");
            assertEquals(0, installer.exitValue(), () -> {
                try { return Files.readString(installLog); }
                catch (Exception e) { return "Chromium installation failed: " + e.getMessage(); }
            });
        } finally { stop(installer); }
        try (var playwright = Playwright.create(); var browser = playwright.chromium().launch();
             var context = browser.newContext(new Browser.NewContextOptions().setIgnoreHTTPSErrors(true).setLocale("en-US"))) {
            var page = context.newPage();
            var errors = new ArrayList<String>();
            page.onPageError(errors::add);
            page.onResponse(response -> {
                if (response.status() >= 400 && List.of("script", "stylesheet").contains(response.request().resourceType()))
                    errors.add(response.url() + ": " + response.status());
            });
            context.route("https://fonts.googleapis.com/**", route -> route.fulfill(new Route.FulfillOptions()
                    .setContentType("text/css").setBody("")));
            page.navigate(uri(server, "/login").toString());
            page.locator("#loginUsername").fill("smoke.admin");
            page.locator("#loginPassword").fill("smoke-test-password-2026");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            page.waitForURL(uri(server, "/").toString());
            page.navigate(uri(server, "/ui/page/new").toString());
            page.waitForSelector(".tiptap");
            page.locator("#page-name").fill("Browser migration test");
            page.locator(".tiptap").fill("New editor content");
            page.locator("#content form button[type=submit]").first().click();
            page.waitForSelector("#content a[hx-get$='/edit']");
            var jdbc = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), database.getUsername(), database.getPassword()));
            int pageId = jdbc.queryForObject("SELECT id FROM page WHERE name = 'Browser migration test'", Integer.class);
            assertTrue(jdbc.queryForObject("SELECT content FROM page WHERE id = ?", String.class, pageId).contains("New editor content"));
            browserPageTemplates(page, server, jdbc, pageId);
            browserMailQueue(page, server, pageId);
            browserPageExport(page, server, pageId);

            // Load persisted, older rich text into the replacement editor without losing its structure.
            jdbc.update("UPDATE page SET content = ? WHERE id = ?",
                    "<h2>Existing heading</h2><p><strong>Bold</strong> <em>italic</em></p>"
                            + "<table><tbody><tr><td>Existing cell</td></tr></tbody></table>"
                            + "<p style='text-align:center;color:red'>Styled paragraph</p>"
                            + "<p><a href='https://example.org'>Existing link</a></p>"
                            + "<figure><img src='/favicon.ico' alt='Existing picture'></figure>", pageId);
            for (int round = 0; round < 3; round++) {
                page.locator("#content a[hx-get$='/edit']").first().click();
                page.waitForSelector(".tiptap");
                assertEquals(1, page.locator(".tiptap").count());
                assertTrue(page.locator(".tiptap").innerText().contains("Existing cell"));
                if (round == 0) {
                    page.locator("input[name=name]").fill("   ");
                    page.locator("#content form button[type=submit]").first().click();
                    page.waitForSelector(".kr-request-error");
                    assertTrue(page.locator(".kr-request-error").innerText().contains("check your input"));
                    assertEquals(1, page.locator(".tiptap").count());
                    assertEquals("Browser migration test", jdbc.queryForObject("SELECT name FROM page WHERE id = ?", String.class, pageId));
                    page.locator("input[name=name]").fill("Browser migration test");
                }
                if (round == 0) page.screenshot(new Page.ScreenshotOptions().setFullPage(true)
                        .setPath(Path.of(System.getProperty("application.jar")).getParent().resolve("editor-smoke.png")));
                page.locator(".tiptap").evaluate("element => { const data = new DataTransfer(); "
                        + "data.setData('text/html', '<p>Safe paste<img src=x onerror=window.editorXss=1></p><script>window.editorXss=1</script>');"
                        + "element.dispatchEvent(new ClipboardEvent('paste', {clipboardData:data, bubbles:true, cancelable:true})); }");
                assertNull(page.evaluate("window.editorXss"));
                page.locator("#content form button[type=submit]").first().click();
                page.waitForSelector("#content a[hx-get$='/edit']");
                assertEquals(0, page.locator(".tiptap").count());
            }
            String persisted = jdbc.queryForObject("SELECT content FROM page WHERE id = ?", String.class, pageId);
            assertTrue(persisted.contains("Existing cell"), persisted);
            assertTrue(persisted.contains("<strong>Bold</strong>"), persisted);
            assertTrue(persisted.contains("text-align:center"), persisted);
            assertTrue(persisted.contains("color:red"), persisted);
            assertTrue(persisted.contains("https://example.org"), persisted);
            assertTrue(persisted.contains("/favicon.ico"), persisted);
            assertFalse(persisted.contains("onerror"), persisted);
            assertFalse(persisted.contains("<script"), persisted);

            // Two real editor tabs edit the same live document (R63): each sees the other's text, caret and name;
            // publishing in one tab keeps the other editing, whose own publish then succeeds against the new revision.
            page.locator("#content a[hx-get$='/edit']").first().click();
            page.waitForSelector(".tiptap");
            page.waitForSelector("[data-live-status][data-live=on]");
            page.locator(".tiptap").fill("Typed in the first tab");
            try (var second = context.newPage()) {
                second.navigate(uri(server, "/ui/page/" + pageId + "/edit").toString());
                second.waitForSelector("[data-live-status][data-live=on]");
                second.waitForFunction("document.querySelector('.tiptap').innerText.includes('Typed in the first tab')");
                second.waitForSelector("[data-live-peers] .kr-live-peer");
                assertTrue(second.locator("[data-live-peers]").innerText().contains("smoke.admin"), second.locator("[data-live-peers]").innerText());
                // Focus through Playwright (works for a background tab), then the caret to the end of the heading text:
                // End only reaches the visual line end when the heading wraps, Control+End the trailing paragraph.
                second.locator(".tiptap").focus();
                second.evaluate("() => { const e = document.querySelector('textarea[data-rich-editor]').knowledgerootEditor; e.commands.setTextSelection(e.state.doc.firstChild.nodeSize - 1); }");
                second.keyboard().type(" and continued in the second tab");
                page.waitForFunction("document.querySelector('.tiptap').innerText.includes('continued in the second tab')");
                page.waitForSelector(".tiptap .collaboration-carets__caret");
                assertTrue(page.locator(".tiptap .collaboration-carets__caret").first().innerText().contains("smoke.admin"));
                assertTrue(page.locator(".tiptap").innerText().contains("Typed in the first tab and continued in the second tab"));
                // Name and labels are shared as well: typed in the second tab, seen in the first.
                second.locator("#page-labels").fill("smoke, live");
                page.waitForFunction("document.querySelector('#page-labels').value === 'smoke, live'");
                second.locator("#content form button[type=submit]").first().click();
                second.waitForSelector("#content a[hx-get$='/edit']");
            }
            page.waitForFunction("document.querySelector('[data-live-status]').innerText.includes('published the page')");
            page.waitForSelector("[data-live-status][data-live=on]");
            page.locator(".tiptap").focus();
            page.evaluate("() => { const e = document.querySelector('textarea[data-rich-editor]').knowledgerootEditor; e.commands.setTextSelection(e.state.doc.firstChild.nodeSize - 1); }");
            page.keyboard().type(" and finished in the first tab");
            page.locator("#content form button[type=submit]").first().click();
            page.waitForSelector("#content a[hx-get$='/edit']");
            assertEquals(0, page.locator(".kr-request-error").count());
            String published = jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, pageId);
            assertTrue(published.contains("Typed in the first tab and continued in the second tab and finished in the first tab"), published);
            assertEquals(List.of("live", "smoke"), jdbc.queryForList("SELECT t.name FROM tag t JOIN tag_content tc ON tc.tag_id = t.id WHERE tc.page_id=? ORDER BY t.name", String.class, pageId));
            assertTrue(jdbc.queryForObject("SELECT COUNT(*) FROM page_collab_update WHERE page_id=?", Integer.class, pageId) > 0,
                    "the live log stays after publishing from the live editor");
            page.navigate(uri(server, "/ui/page/" + pageId + "/history").toString());
            // Two live publishes left two history entries; the oldest one is the original page, which gets restored below.
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("View version")).last().click();
            page.waitForSelector("article.kr-content");
            assertTrue(page.locator("article.kr-content").innerText().contains("Existing cell"));
            page.screenshot(new Page.ScreenshotOptions().setFullPage(true)
                    .setPath(Path.of(System.getProperty("application.jar")).getParent().resolve("history-smoke.png")));
            page.onDialog(Dialog::accept);
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Restore this version")).click();
            page.waitForSelector("#content a[hx-get$='/edit']");
            assertTrue(jdbc.queryForObject("SELECT content FROM page WHERE id=?",String.class,pageId).contains("Existing cell"));

            // Real multipart upload through the application and byte-for-byte download through the new SDK.
            String csrfToken = page.locator("meta[name=_csrf]").getAttribute("content");
            String csrfHeader = page.locator("meta[name=_csrf_header]").getAttribute("content");
            byte[] content = "Storage upgrade roundtrip: äöü\n".getBytes(StandardCharsets.UTF_8);
            var upload = context.request().post(uri(server, "/file").toString(), RequestOptions.create()
                    .setHeader(csrfHeader, csrfToken).setMultipart(FormData.create().set("parentContent", pageId)
                            .set("file", new FilePayload("roundtrip.txt", "text/plain", content))));
            assertEquals(201, upload.status(), upload.text());
            int fileId = jdbc.queryForObject("SELECT id FROM file WHERE page_id = ?", Integer.class, pageId);
            var download = context.request().get(uri(server, "/ui/file/" + fileId + "/download/roundtrip.txt").toString());
            assertEquals(200, download.status());
            assertArrayEquals(content, download.body());
            for (int index = 0; index < 22; index++) {
                jdbc.update("INSERT INTO page (name, content, active, create_date, change_date) VALUES (?, ?, TRUE, NOW(), NOW())",
                        "Pagination fixture " + index, "<p>pagination needle</p><img src='/favicon.ico'>");
            }
            page.navigate(uri(server, "/search?q=pagination").toString());
            page.waitForSelector(".kr-result");
            assertEquals(20, page.locator(".kr-result").count());
            assertEquals(0, page.locator(".kr-r-snip img").count());
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Next").setExact(true)).click();
            page.waitForURL("**/search?*start=20*");
            assertEquals(2, page.locator(".kr-result").count());
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Previous").setExact(true)).click();
            page.waitForURL("**/search?*start=0*");
            assertEquals(20, page.locator(".kr-result").count());
            // Exercise the actual move picker and version comparison as an administrator.
            page.navigate(uri(server, "/ui/page/new").toString());
            page.waitForSelector(".tiptap");
            page.locator("#page-name").fill("Browser move destination");
            page.locator(".tiptap").fill("Destination content");
            page.locator("#content form button[type=submit]").first().click();
            page.waitForSelector("#content a[hx-get$='/edit']");
            int destination = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser move destination'", Integer.class);
            page.navigate(uri(server, "/ui/page/" + pageId).toString());
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("More").setExact(true)).click();
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Move page").setExact(true)).click();
            page.locator("#destination-query").fill("Browser move destination");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Search").setExact(true)).click();
            page.waitForURL("**/ui/page/" + pageId + "/move?*query=*");
            page.locator(".kr-move-list").getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Browser move destination").setExact(true)).click();
            page.waitForURL("**/ui/page/" + pageId + "/move?parent=" + destination);
            page.locator(".kr-move-footer button[type=submit]:not([disabled])").click();
            page.waitForURL("**/ui/page/" + pageId + "?trigger=reload-sidebar");
            assertEquals(destination, jdbc.queryForObject("SELECT parent FROM page WHERE id=?", Integer.class, pageId));
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("History").setExact(true)).click();
            page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Compare with current")).last().click();
            page.waitForSelector("details summary");
            assertEquals(2, page.locator("article.kr-content").count());
            assertTrue(page.locator("#content ins, #content del").count() > 0);
            page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/product-version-compare.png")).setFullPage(true));
            browserSidebarPagination(page, server, jdbc);
            browserHtmxNavigation(page, server, jdbc);
            browserImport(page, server, jdbc);
            browserPageLinks(page, server, jdbc);
            browserDiagram(page, server, jdbc);
            browserMermaid(page, server, jdbc);
            browserMentions(page, server, jdbc);
            browserGroupMembers(page, server, jdbc);
            browserProfilePassword(browser, server, jdbc);
            assertTrue(errors.isEmpty(), errors.toString());
        }
    }

    /** Group memberships on the admin pages: the member field with suggestions, remove marks, the group card and the user's group field. */
    private void browserGroupMembers(Page page, TestServer server, JdbcTemplate jdbc) {
        for (String[] user : new String[][]{{"member.anna", "Anna", "Berg"}, {"member.bert", "Bert", "Stein"}}) {
            jdbc.update("INSERT INTO user (login,first_name,last_name,password,active,created_by,create_date,changed_by,change_date) "
                    + "VALUES (?,?,?,'x',TRUE,1,NOW(),1,NOW())", user[0], user[1], user[2]);
        }
        int anna = jdbc.queryForObject("SELECT id FROM user WHERE login='member.anna'", Integer.class);
        int bert = jdbc.queryForObject("SELECT id FROM user WHERE login='member.bert'", Integer.class);
        jdbc.update("INSERT INTO `group` (name,description,active,created_by,create_date,changed_by,change_date) "
                + "VALUES ('Browser group','',TRUE,1,NOW(),1,NOW())");
        int group = jdbc.queryForObject("SELECT id FROM `group` WHERE name='Browser group'", Integer.class);
        jdbc.update("INSERT INTO group_member (group_id,member_id,member_type) VALUES (?,?,'user')", group, bert);

        page.navigate(uri(server, "/admin/groups").toString());
        // Through htmx, so the field must be set up for swapped content as well.
        page.locator(".kr-group-card", new Page.LocatorOptions().setHasText("Browser group")).getByRole(AriaRole.BUTTON,
                new Locator.GetByRoleOptions().setName("Edit")).click();
        page.waitForSelector("#members + .ts-wrapper");
        // Current members are chips in the field, like the groups on the user page.
        var chips = page.locator(".ts-control .item");
        assertThat(chips).hasCount(1);
        assertThat(chips.first()).containsText("member.bert (Bert Stein)");
        // Opens with users listed before anything is typed; typing narrows the list.
        page.locator("#members + .ts-wrapper .ts-control").click();
        assertThat(page.locator(".ts-dropdown .option", new Page.LocatorOptions().setHasText("member.anna"))).isVisible();
        page.locator("#members-ts-control").pressSequentially("anna");
        page.locator(".ts-dropdown .option", new Page.LocatorOptions().setHasText("member.anna")).click();
        page.keyboard().press("Escape");
        assertThat(chips).hasCount(2);
        page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/admin-group-members.png")).setFullPage(true));
        chips.filter(new Locator.FilterOptions().setHasText("member.bert")).locator(".remove").click();
        assertThat(chips).hasCount(1);
        assertThat(chips.first()).containsText("member.anna (Anna Berg)");
        page.locator("#content button[type=submit].accent").click();
        page.waitForSelector(".kr-group-grid");
        assertEquals(List.of(anna), jdbc.queryForList(
                "SELECT member_id FROM group_member WHERE group_id=? AND member_type='user'", Integer.class, group));
        var card = page.locator(".kr-group-card", new Page.LocatorOptions().setHasText("Browser group"));
        assertThat(card.locator(".kr-gc-members")).containsText("1 member");
        assertThat(card.locator(".kr-gc-members")).containsText("member.anna");
        page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/admin-groups.png")).setFullPage(true));

        page.navigate(uri(server, "/admin/users/" + anna).toString());
        page.waitForSelector("#groups + .ts-wrapper");
        assertThat(page.locator(".ts-control .item")).hasCount(1);
        assertThat(page.locator(".ts-control .item")).containsText("Browser group");
        page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/admin-user-groups.png")).setFullPage(true));
        page.locator(".ts-control .item .remove").click();
        page.locator("#content button[type=submit].accent").click();
        page.waitForFunction("() => !document.querySelector('#groups')");
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM group_member WHERE member_id=? AND member_type='user'", Integer.class, anna));
    }

    /** Page templates (R65): the space administrator creates one, "New page" offers it and the editor takes its content. */
    private void browserPageTemplates(Page page, TestServer server, JdbcTemplate jdbc, int pageId) {
        int space = jdbc.queryForObject("SELECT id FROM space WHERE space_key = 'KR'", Integer.class);
        page.navigate(uri(server, "/spaces/" + space + "/templates/new").toString());
        page.waitForSelector(".tiptap");
        page.locator("#template-name").fill("Smoke template");
        page.locator("#template-labels").fill("smoke, template");
        page.locator(".tiptap").fill("Template body text");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save")).click();
        page.waitForSelector("[data-templates]");
        assertTrue(page.locator("[data-templates]").innerText().contains("Smoke template"), "the settings page lists the template");
        int templateId = jdbc.queryForObject("SELECT id FROM page_template WHERE name = 'Smoke template'", Integer.class);
        assertTrue(jdbc.queryForObject("SELECT content FROM page_template WHERE id = ?", String.class, templateId).contains("Template body text"));

        page.navigate(uri(server, "/ui/page/new?space=" + space).toString());
        page.waitForSelector(".tiptap");
        page.locator("#page-name").fill("From template");
        page.locator("#page-template").selectOption(String.valueOf(templateId));
        page.waitForFunction("() => document.querySelector('.tiptap') && document.querySelector('.tiptap').innerText.includes('Template body text')");
        assertEquals("From template", page.locator("#page-name").inputValue(), "the typed name survives the reload");
        assertEquals("smoke, template", page.locator("#page-labels").inputValue(), "labels come from the template");
        assertEquals(String.valueOf(templateId), page.locator("#page-template").inputValue(), "the picker keeps the choice");
        page.locator("#content form button[type=submit]").first().click();
        page.waitForSelector("#content a[hx-get$='/edit']");
        int created = jdbc.queryForObject("SELECT id FROM page WHERE name = 'From template'", Integer.class);
        assertTrue(jdbc.queryForObject("SELECT content FROM page WHERE id = ?", String.class, created).contains("Template body text"));
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM tag_content WHERE page_id = ?", Integer.class, created));
        // Back to the page the following steps edit.
        page.navigate(uri(server, "/ui/page/" + pageId).toString());
        page.waitForSelector("#content a[hx-get$='/edit']");
    }

    /** Admin → Mail (R66) renders in the production profile; nothing is queued yet because recovery mails go direct. */
    /** Page export (R69): the "More" menu of the page view downloads the page as PDF, Word and Markdown. */
    private void browserPageExport(Page page, TestServer server, int pageId) throws Exception {
        page.navigate(uri(server, "/ui/page/" + pageId).toString());
        page.waitForSelector(".kr-page-actions .dropdown > button");
        page.locator(".kr-page-actions .dropdown > button").click();
        page.waitForSelector(".kr-page-actions .dropdown-menu.show a[href$='format=pdf']");
        page.screenshot(new Page.ScreenshotOptions().setPath(Path.of(System.getProperty("application.jar")).getParent().resolve("export-menu.png")));
        Download download = page.waitForDownload(() -> page.locator(".kr-page-actions .dropdown-menu a[href$='format=pdf']").click());
        assertTrue(download.suggestedFilename().endsWith(".pdf"), download.suggestedFilename());
        byte[] pdf = Files.readAllBytes(download.path());
        assertEquals("%PDF", new String(pdf, 0, 4, StandardCharsets.ISO_8859_1));
        APIResponse word = page.request().get(uri(server, "/ui/page/" + pageId + "/export?format=docx").toString());
        assertEquals(200, word.status());
        assertTrue(word.headers().get("content-type").contains("wordprocessingml"), word.headers().toString());
        assertEquals("PK", new String(word.body(), 0, 2, StandardCharsets.ISO_8859_1));
        APIResponse markdown = page.request().get(uri(server, "/ui/page/" + pageId + "/export?format=markdown").toString());
        assertEquals(200, markdown.status());
        assertTrue(markdown.text().startsWith("# Browser migration test"), markdown.text());
        assertTrue(markdown.text().contains("New editor content"), markdown.text());
        page.navigate(uri(server, "/ui/page/" + pageId).toString());
        page.waitForSelector("#content a[hx-get$='/edit']");
    }

    private void browserMailQueue(Page page, TestServer server, int pageId) {
        page.navigate(uri(server, "/admin/mail").toString());
        page.waitForSelector("[data-mail-counts]");
        assertTrue(page.locator("body").innerText().contains("No mails in the queue."), "the mail queue page lists nothing yet");
        page.navigate(uri(server, "/ui/page/" + pageId).toString());
        page.waitForSelector("#content a[hx-get$='/edit']");
    }

    private void browserSidebarPagination(Page page, TestServer server, JdbcTemplate jdbc) {
        jdbc.update("INSERT INTO page (name,active,create_date,change_date) VALUES ('Browser navigation root',TRUE,NOW(),NOW())");
        int root = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser navigation root'", Integer.class);
        for (int index = 0; index < 55; index++) {
            jdbc.update("INSERT INTO page (name,active,create_date,change_date) VALUES (?,TRUE,NOW(),NOW())", "Browser extra root " + index);
        }
        var children = new ArrayList<Integer>();
        for (int index = 0; index < 55; index++) {
            String name = "Browser navigation child " + index;
            jdbc.update("INSERT INTO page (parent,name,active,create_date,change_date) VALUES (?,?,TRUE,NOW(),NOW())", root, name);
            children.add(jdbc.queryForObject("SELECT id FROM page WHERE name=?", Integer.class, name));
        }
        jdbc.update("INSERT INTO page (parent,name,active,create_date,change_date) VALUES (?,'Browser navigation grandchild',TRUE,NOW(),NOW())", children.getFirst());
        page.navigate(uri(server, "/ui/page/" + root).toString());
        page.locator("#nav-page-" + root + " > .sidebar-node-row > .sidebar-toggle").click();
        String childNodes = "#nav-page-" + root + " > .sidebar-children > .sidebar-node";
        page.waitForFunction("selector => document.querySelectorAll(selector).length === 50", childNodes);
        page.locator("#nav-page-" + children.getFirst() + " > .sidebar-node-row > .sidebar-toggle").click();
        page.waitForSelector("#nav-page-" + children.getFirst() + " > .sidebar-children");
        page.locator("#nav-more-" + root + " button").click();
        page.waitForFunction("selector => document.querySelectorAll(selector).length === 55", childNodes);
        assertEquals(1, page.locator("#nav-page-" + children.getFirst() + " > .sidebar-children").count());
        page.locator("#nav-more-0 button").click();
        page.waitForFunction("() => document.querySelectorAll('#sidebar-tree > .sidebar-tree > .sidebar-node').length > 50");
        var last = page.locator("#nav-page-" + children.getLast());
        last.locator(".sidebar-star").click();
        last.locator(".sidebar-star.on").waitFor();
        last.locator(".sidebar-link").click();
        page.waitForURL("**/ui/page/" + children.getLast());
        try {
            page.waitForSelector("#nav-page-" + children.getLast() + " .sidebar-link[aria-current=page]",
                    new Page.WaitForSelectorOptions().setTimeout(5000));
        } catch (RuntimeException failure) {
            page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/sidebar-failure.png")).setFullPage(true));
            throw new AssertionError((String) page.evaluate("""
                    () => JSON.stringify({url:location.href, restoring:window.restoringSidebar,
                      active:[...document.querySelectorAll('#sidebar [aria-current]')].map(e=>e.outerHTML),
                      loaded:document.querySelectorAll('#sidebar .sidebar-node').length,
                      state:sessionStorage.getItem('kr.sidebar.expanded')})
                    """), failure);
        }
        page.reload();
        page.waitForFunction("selector => document.querySelectorAll(selector).length === 55", childNodes);
        page.waitForFunction("() => document.querySelectorAll('#sidebar-tree > .sidebar-tree > .sidebar-node').length > 50");
        page.waitForSelector("#nav-page-" + children.getFirst() + " > .sidebar-children");
        page.waitForSelector("#nav-page-" + children.getLast() + " .sidebar-link[aria-current=page]");
        assertEquals(1, page.locator("#nav-page-" + children.getLast() + " .sidebar-star.on").count());
        // Collapsing a nested node must not replace its siblings or hide the second segment.
        page.locator("#nav-page-" + children.getFirst() + " > .sidebar-node-row > .sidebar-toggle").click();
        page.waitForSelector("#nav-page-" + children.getFirst() + " > .sidebar-node-row > [aria-expanded=false]");
        assertEquals(55, page.locator(childNodes).count());
        page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/sidebar-pagination.png")).setFullPage(true));
    }

    /** htmx 4: pushed URLs, the back button (htmx reloads the page instead of a cached copy) and HX-Trigger after the swap. */
    private void browserHtmxNavigation(Page page, TestServer server, JdbcTemplate jdbc) {
        jdbc.update("INSERT INTO page (name,content,active,create_date,change_date) VALUES ('Browser history parent','<p>parent page body</p>',TRUE,NOW(),NOW())");
        int parent = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser history parent'", Integer.class);
        jdbc.update("INSERT INTO page (parent,name,content,active,create_date,change_date) VALUES (?,'Browser history child','<p>child page body</p>',TRUE,NOW(),NOW())", parent);
        int child = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser history child'", Integer.class);
        page.navigate(uri(server, "/ui/page/" + parent).toString());
        page.waitForSelector("#sidebar-tree .sidebar-node");
        page.locator(".kr-page-children a").first().click();
        page.waitForURL("**/ui/page/" + child);
        page.waitForFunction("() => document.querySelector('#content').innerText.includes('child page body')");
        page.goBack();
        page.waitForURL("**/ui/page/" + parent);
        page.waitForFunction("() => document.querySelector('#content').innerText.includes('parent page body')");
        // The restored page is the whole layout exactly once, not a fragment and not nested.
        assertEquals(1, page.locator("#content").count());
        assertEquals(1, page.locator("#sidebar").count());
        page.waitForSelector("#sidebar-tree .sidebar-node");
        page.goForward();
        page.waitForURL("**/ui/page/" + child);
        page.waitForFunction("() => document.querySelector('#content').innerText.includes('child page body')");
        assertEquals(1, page.locator("#content").count());
        // HX-Trigger now fires after the star button was swapped out; the starred list must still reload.
        page.waitForResponse(response -> response.url().endsWith("/ui/sidebar/starred"), () ->
                page.locator("#content").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Star").setExact(true)).click());
        page.locator("#content").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Starred").setExact(true)).waitFor();
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM user_page_star WHERE page_id=?", Integer.class, child));
        page.waitForResponse(response -> response.url().endsWith("/ui/sidebar/starred"), () ->
                page.locator("#content").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Starred").setExact(true)).click());
        page.locator("#content").getByRole(AriaRole.BUTTON, new Locator.GetByRoleOptions().setName("Star").setExact(true)).waitFor();
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM user_page_star WHERE page_id=?", Integer.class, child));
    }

    /** R67: the import page sends the chosen file as raw body and shows the result with a link to the new page. */
    private void browserImport(Page page, TestServer server, JdbcTemplate jdbc) {
        int parent = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser history parent'", Integer.class);
        page.navigate(uri(server, "/ui/page/" + parent).toString());
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("More").setExact(true)).click();
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Import below this page").setExact(true)).click();
        page.waitForURL("**/ui/import?parent=" + parent);
        page.locator("#import-file").setInputFiles(new FilePayload("browser-import.md", "text/markdown",
                "# Browser import\n\nImported *text* from a file\n".getBytes(StandardCharsets.UTF_8)));
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Import").setExact(true)).click();
        page.locator(".alert-success").waitFor();
        assertTrue(page.locator(".alert-success").innerText().contains("Imported 1 pages and 0 attachments."));
        int imported = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser import' AND parent=?", Integer.class, parent);
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Open the imported page")).click();
        page.waitForURL("**/ui/page/" + imported);
        page.waitForFunction("() => document.querySelector('#content').innerText.includes('from a file')");
    }

    /** Page linking: "[[" suggestions and the "Link page" button in the editor, then "Linked from" on the target. */
    private void browserPageLinks(Page page, TestServer server, JdbcTemplate jdbc) {
        int source = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser import'", Integer.class);
        int parent = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser history parent'", Integer.class);
        int child = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser history child'", Integer.class);
        page.navigate(uri(server, "/ui/page/" + source + "/edit").toString());
        page.waitForSelector(".tiptap");
        page.locator(".tiptap").click();
        page.keyboard().press("Control+End");
        page.keyboard().type(" see [[Browser history par");
        page.locator(".kr-page-picker-inline li[role=option]", new Page.LocatorOptions().setHasText("Browser history parent")).waitFor();
        page.keyboard().press("Enter");
        page.waitForFunction("id => document.querySelector('.tiptap').innerHTML.includes('href=\"/ui/page/' + id + '\"')", parent);
        assertFalse(page.locator(".tiptap").innerText().contains("[["), "the typed trigger is replaced by the link");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Link page").setExact(true)).click();
        page.locator(".kr-link-dialog-input").fill("Browser history chi");
        page.locator(".kr-link-dialog li[role=option]", new Page.LocatorOptions().setHasText("Browser history child")).click();
        page.waitForFunction("id => document.querySelector('.tiptap').innerHTML.includes('href=\"/ui/page/' + id + '\"')", child);
        page.locator("#content form button[type=submit]").first().click();
        page.waitForSelector("#content a[hx-get$='/edit']");
        page.navigate(uri(server, "/ui/page/" + parent).toString());
        assertThat(page.locator(".kr-backlinks")).containsText("Browser import");
    }

    /**
     * draw.io: the "Diagram" button opens the configured editor in embed mode. A stand-in for embed.diagrams.net speaks
     * the embed protocol (init, load, save, export) and returns a PNG with a model, which becomes an attachment and an image.
     */
    private void browserDiagram(Page page, TestServer server, JdbcTemplate jdbc) throws Exception {
        var image = new java.awt.image.BufferedImage(30, 20, java.awt.image.BufferedImage.TYPE_INT_RGB);
        var png = new java.io.ByteArrayOutputStream();
        javax.imageio.ImageIO.write(image, "png", png);
        byte[] bytes = png.toByteArray();
        byte[] text = "mxfile\0<mxfile/>".getBytes(StandardCharsets.ISO_8859_1);
        var crc = new java.util.zip.CRC32();
        crc.update("tEXt".getBytes(StandardCharsets.ISO_8859_1));
        crc.update(text);
        var withModel = new java.io.ByteArrayOutputStream();
        withModel.write(bytes, 0, bytes.length - 12);
        withModel.write(java.nio.ByteBuffer.allocate(4).putInt(text.length).array());
        withModel.write("tEXt".getBytes(StandardCharsets.ISO_8859_1));
        withModel.write(text);
        withModel.write(java.nio.ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
        withModel.write(bytes, bytes.length - 12, 12);
        String dataUrl = "data:image/png;base64," + java.util.Base64.getEncoder().encodeToString(withModel.toByteArray());
        String standIn = "<!DOCTYPE html><html><body><script>"
                + "addEventListener('message', e => { const m = JSON.parse(e.data);"
                + " if (m.action === 'load') parent.postMessage(JSON.stringify({event: 'save', xml: '<mxfile/>', exit: true}), '*');"
                + " if (m.action === 'export' && m.format === 'xmlpng' && m.scale === 2)"
                + "   parent.postMessage(JSON.stringify({event: 'export', format: 'xmlpng', data: '" + dataUrl + "'}), '*'); });"
                + "parent.postMessage(JSON.stringify({event: 'init'}), '*');</script></body></html>";
        page.context().route("https://embed.diagrams.net/**", route -> route.fulfill(new Route.FulfillOptions()
                .setContentType("text/html").setBody(standIn)));
        int source = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser import'", Integer.class);
        page.navigate(uri(server, "/ui/page/" + source + "/edit").toString());
        page.waitForSelector(".tiptap");
        page.locator(".tiptap").click();
        page.keyboard().press("Control+End");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Diagram").setExact(true)).click();
        page.waitForFunction("() => document.querySelector('.tiptap img[src$=\".drawio.png\"]') && !document.querySelector('.kr-drawio-overlay')");
        int diagram = jdbc.queryForObject("SELECT id FROM file WHERE page_id=? AND name LIKE 'diagram-%.drawio.png'", Integer.class, source);
        // Selecting a diagram marks it and turns the toolbar button into a highlighted "Edit diagram".
        page.locator(".tiptap img[src$='.drawio.png']").click();
        assertThat(page.locator(".tiptap img.ProseMirror-selectednode")).hasCount(1);
        assertThat(page.locator(".kr-rich-toolbar button.kr-tool-highlight")).hasText("Edit diagram");
        // Editing: a double-click opens the diagram again, and saving replaces the same attachment.
        var replaced = page.waitForResponse(response -> "PUT".equals(response.request().method())
                && response.url().endsWith("/api/v1/files/" + diagram + "/diagram"),
                () -> page.locator(".tiptap img[src$='.drawio.png']").dblclick());
        assertEquals(200, replaced.status(), "saving an edited diagram replaces it");
        page.waitForFunction("() => !document.querySelector('.kr-drawio-overlay')");
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM file WHERE page_id=? AND name LIKE 'diagram-%.drawio.png'", Integer.class, source),
                "editing keeps one attachment");
        page.locator("#content form button[type=submit]").first().click();
        page.waitForSelector("#content article.kr-content img[src^='/ui/file/" + diagram + "/download/']");
        assertTrue(page.locator("#content article.kr-content img[src^='/ui/file/" + diagram + "/download/']")
                .evaluate("img => img.complete && img.naturalWidth === 30").equals(Boolean.TRUE), "the diagram shows as an image");
        // From the page view: "Edit diagram" opens the editor with draw.io already started for that diagram.
        var editLink = page.locator("#content article.kr-content .kr-diagram-edit");
        assertEquals("/ui/page/" + source + "/edit?diagram=" + diagram, editLink.getAttribute("href"));
        page.locator("#content article.kr-content .kr-diagram").hover();
        var fromView = page.waitForResponse(response -> "PUT".equals(response.request().method())
                && response.url().endsWith("/api/v1/files/" + diagram + "/diagram"), editLink::click);
        assertEquals(200, fromView.status(), "the diagram opened from the page view is saved in place");
        page.waitForFunction("() => !document.querySelector('.kr-drawio-overlay') && !location.search.includes('diagram=')");
    }

    /** Typing "@" in the comment field offers readers of the page; Enter inserts the login and the comment keeps it. */
    private void browserMentions(Page page, TestServer server, JdbcTemplate jdbc) {
        int source = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser import'", Integer.class);
        jdbc.update("INSERT INTO user (login,first_name,last_name,password,active,created_by,create_date,changed_by,change_date)"
                + " SELECT 'smoke.mention','Grace','Hopper',password,TRUE,id,NOW(),id,NOW() FROM user WHERE login='smoke.admin'");
        // Only readers of the page are offered: grant this user the view right where the page takes its rights from.
        int grantee = source;
        while (Boolean.TRUE.equals(jdbc.queryForObject("SELECT inherit_permissions FROM page WHERE id=?", Boolean.class, grantee))
                && jdbc.queryForObject("SELECT parent FROM page WHERE id=?", Integer.class, grantee) > 0) {
            grantee = jdbc.queryForObject("SELECT parent FROM page WHERE id=?", Integer.class, grantee);
        }
        jdbc.update("INSERT INTO page_permission(page_id,role_type,role_id,permission_level,create_date,change_date)"
                + " SELECT ?,'user',id,'view',NOW(),NOW() FROM user WHERE login='smoke.mention'", grantee);
        page.navigate(uri(server, "/ui/page/" + source).toString());
        Locator field = page.locator(".kr-comment-composer textarea");
        field.click();
        field.pressSequentially("Please look, @smoke.men");
        Locator option = page.locator(".kr-mention-list li[role=option]", new Page.LocatorOptions().setHasText("@smoke.mention"));
        option.waitFor();
        assertThat(option).containsText("Grace Hopper");
        assertEquals("true", option.getAttribute("aria-selected"));
        page.keyboard().press("Enter");
        assertEquals("Please look, @smoke.mention ", field.inputValue(), "Enter takes the suggestion instead of a new line");
        assertThat(page.locator(".kr-mention-list")).hasCount(0);
        field.pressSequentially("thanks");
        page.locator(".kr-comment-composer button[type=submit]").click();
        assertThat(page.locator(".kr-comment .kr-c-txt").last()).hasText("Please look, @smoke.mention thanks");
        assertThat(page.locator(".kr-comment .kr-c-txt").last().locator(".kr-mention")).hasText("@smoke.mention");
        // Escape closes the list without inserting anything.
        page.locator(".kr-comment-composer textarea").pressSequentially("@smoke");
        page.locator(".kr-mention-list li[role=option]").first().waitFor();
        page.keyboard().press("Escape");
        assertThat(page.locator(".kr-mention-list")).hasCount(0);
        assertEquals("@smoke", page.locator(".kr-comment-composer textarea").inputValue());

        // In the page editor "@" offers the same users; the mention is one marked unit and stays marked in the view.
        page.navigate(uri(server, "/ui/page/" + source + "/edit").toString());
        page.waitForSelector(".tiptap");
        page.locator(".tiptap").click();
        page.keyboard().press("Control+End");
        page.keyboard().type(" ask @smoke.men");
        page.locator(".kr-mention-picker li[role=option]", new Page.LocatorOptions().setHasText("@smoke.mention")).waitFor();
        page.keyboard().press("Enter");
        page.waitForSelector(".tiptap span.kr-mention[data-mention='smoke.mention']");
        assertFalse(page.locator(".tiptap").innerText().contains("@smoke.men "), "the typed text is replaced by the mention");
        page.locator("#content form button[type=submit]").first().click();
        page.waitForSelector("#content a[hx-get$='/edit']");
        assertThat(page.locator("#content article.kr-content span.kr-mention")).hasText("@smoke.mention");
        String stored = jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, source);
        assertTrue(stored.contains("data-mention=\"smoke.mention\""), stored);
    }

    private void browserMermaid(Page page, TestServer server, JdbcTemplate jdbc) {
        int source = jdbc.queryForObject("SELECT id FROM page WHERE name='Browser import'", Integer.class);
        page.navigate(uri(server, "/ui/page/" + source + "/edit").toString());
        page.waitForSelector(".tiptap");
        page.locator(".tiptap").click();
        page.keyboard().press("Control+End");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Mermaid").setExact(true)).click();
        page.waitForSelector(".tiptap pre > code.language-mermaid");
        page.locator("#content form button[type=submit]").first().click();
        // The page view draws the block as an image and hides its source until asked for.
        page.waitForSelector("#content article.kr-content .kr-mermaid img");
        assertTrue(Boolean.TRUE.equals(page.waitForFunction("() => { const img = document.querySelector('#content .kr-mermaid img');"
                + " return img && img.complete && img.naturalWidth > 50; }").jsonValue()), "the Mermaid diagram is drawn");
        assertThat(page.locator("#content article.kr-content pre:has(> code.language-mermaid)")).isHidden();
        page.locator("#content .kr-mermaid-toggle").click();
        assertThat(page.locator("#content article.kr-content pre:has(> code.language-mermaid)")).isVisible();
        String stored = jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, source);
        assertTrue(stored.contains("<code class=\"language-mermaid\">"), stored);
    }

    private void browserProfilePassword(Browser browser, TestServer server, JdbcTemplate jdbc) throws Exception {
        jdbc.update("INSERT INTO user (login,password,active,created_by,create_date,changed_by,change_date) SELECT 'browser.profile',password,TRUE,id,NOW(),id,NOW() FROM user WHERE login='smoke.admin'");
        try (var context = browser.newContext(new Browser.NewContextOptions().setIgnoreHTTPSErrors(true).setLocale("en-US"))) {
            context.route("https://fonts.googleapis.com/**", route -> route.fulfill(new Route.FulfillOptions().setContentType("text/css").setBody("")));
            var page = context.newPage();
            page.navigate(uri(server, "/login").toString());
            page.locator("#loginUsername").fill("browser.profile");
            page.locator("#loginPassword").fill("smoke-test-password-2026");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            page.waitForURL(uri(server, "/").toString());
            page.navigate(uri(server, "/profile").toString());
            page.locator("#current-password").fill("wrong-current-password");
            page.locator("#new-password").fill("browser-profile-password-2026");
            page.locator("#confirm-password").fill("browser-profile-password-2026");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Change password")).click();
            page.waitForSelector(".alert-danger");
            assertEquals("", page.locator("#current-password").inputValue());
            assertEquals("", page.locator("#new-password").inputValue());
            page.setViewportSize(390, 844);
            page.waitForFunction("document.querySelector('.app-main-content').clientWidth >= 380");
            // Layout can update before the asynchronous matchMedia change handler runs.
            var sidebarToggle = page.locator("#krSidebarToggle");
            assertThat(sidebarToggle).hasAttribute("aria-expanded", "false");
            sidebarToggle.click();
            assertThat(sidebarToggle).hasAttribute("aria-expanded", "true");
            page.keyboard().press("Escape");
            assertThat(sidebarToggle).hasAttribute("aria-expanded", "false");
            assertTrue((Boolean) page.evaluate("document.querySelector('.app-main-content').scrollWidth <= document.querySelector('.app-main-content').clientWidth + 1"));
            page.locator("form[action='/profile/password']").scrollIntoViewIfNeeded();
            page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/product-profile-mobile.png")).setFullPage(true));
            page.locator("#current-password").fill("smoke-test-password-2026");
            page.locator("#new-password").fill("browser-profile-password-2026");
            page.locator("#confirm-password").fill("browser-profile-password-2026");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Change password")).click();
            page.waitForURL("**/login?passwordChanged=true");
            page.locator("#loginUsername").fill("browser.profile");
            page.locator("#loginPassword").fill("browser-profile-password-2026");
            page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
            page.waitForURL(uri(server, "/").toString());
            page.navigate(uri(server, "/profile").toString());
            page.waitForSelector("#current-password");
            browserEditorMoves(page, server, jdbc);
            browserRecovery(page, server);
        }
    }

    private void browserEditorMoves(Page page, TestServer server, JdbcTemplate jdbc) {
        int user = jdbc.queryForObject("SELECT id FROM user WHERE login='browser.profile'", Integer.class);
        for (String name : List.of("Editor move source", "Editor move target"))
            jdbc.update("INSERT INTO page(name,active,create_date,change_date) VALUES (?,TRUE,NOW(),NOW())", name);
        int source = jdbc.queryForObject("SELECT id FROM page WHERE name='Editor move source'", Integer.class);
        int target = jdbc.queryForObject("SELECT id FROM page WHERE name='Editor move target'", Integer.class);
        for (int id : List.of(source, target)) jdbc.update("""
                INSERT INTO page_permission(page_id,role_type,role_id,permission_level,create_date,change_date)
                VALUES (?,'user',?,?,NOW(),NOW())
                """, id, user, id == source ? "edit" : "view");
        page.navigate(uri(server, "/ui/page/" + source).toString());
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("More").setExact(true)).click();
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Move page").setExact(true)).click();
        page.waitForURL("**/ui/page/" + source + "/move");
        page.locator(".kr-move-list").getByRole(AriaRole.LINK, new Locator.GetByRoleOptions().setName("Editor move target").setExact(true)).click();
        page.waitForURL("**/ui/page/" + source + "/move?parent=" + target);
        assertThat(page.locator(".kr-move-footer button[type=submit]")).isDisabled();
        jdbc.update("UPDATE page_permission SET permission_level='edit' WHERE page_id=? AND role_id=?", target, user);
        page.reload();
        page.locator(".kr-move-footer button[type=submit]:not([disabled])").click();
        page.waitForURL("**/ui/page/" + source + "?trigger=reload-sidebar");
        assertEquals(target, jdbc.queryForObject("SELECT parent FROM page WHERE id=?", Integer.class, source));
    }

    private void browserRecovery(Page page, TestServer server) throws Exception {
        page.navigate(uri(server, "/profile").toString());
        page.locator("#email").fill("browser.profile@example.org");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Save changes")).click();
        page.waitForSelector(".kr-alert-info");
        page.getByRole(AriaRole.LINK, new Page.GetByRoleOptions().setName("Confirm email for password recovery")).click();
        page.locator("#verify-password").fill("browser-profile-password-2026");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Send confirmation link")).click();
        page.waitForSelector(".alert-info");
        openRecoveryMail(page, server);
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Confirm my email")).click();
        assertThat(page.locator(".kr-login-info")).containsText("Your email is confirmed");
        page.navigate(uri(server, "/account/forgot-password").toString());
        page.locator("#recovery-email").fill("browser.profile@example.org");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Send reset link")).click();
        page.waitForSelector(".kr-login-info");
        openRecoveryMail(page, server);
        page.screenshot(new Page.ScreenshotOptions().setPath(Path.of("target/product-password-recovery.png")).setFullPage(true));
        page.locator("#reset-password").fill("browser-recovered-password-2026");
        page.locator("#reset-confirmation").fill("browser-recovered-password-2026");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Set new password")).click();
        page.waitForURL("**/login?passwordChanged=true");
        assertFalse(inbox.take().getContent().toString().contains("browser-recovered-password-2026"));
        page.locator("#loginUsername").fill("browser.profile");
        page.locator("#loginPassword").fill("browser-recovered-password-2026");
        page.getByRole(AriaRole.BUTTON, new Page.GetByRoleOptions().setName("Sign in")).click();
        page.waitForURL(uri(server, "/").toString());
    }

    private void openRecoveryMail(Page page, TestServer server) throws Exception {
        var mail = inbox.take();
        assertEquals("browser.profile@example.org", mail.getAllRecipients()[0].toString());
        var matcher = Pattern.compile("https://knowledge\\.example(/account/[a-z-]+\\?token=[a-f0-9]{64})").matcher(mail.getContent().toString());
        assertTrue(matcher.find());
        // The configured canonical origin is intentional; only this local test maps it to its ephemeral HTTPS port.
        page.navigate(uri(server, matcher.group(1)).toString());
        page.waitForURL(url -> url.contains("/account/") && !url.contains("token="));
    }

    private TestServer start(boolean bootstrap) throws Exception {
        return start(bootstrap, "minio");
    }

    private TestServer start(boolean bootstrap, String driver) throws Exception {
        String executable = System.getProperty("os.name").startsWith("Windows") ? "java.exe" : "java";
        var command = new ArrayList<>(List.of(Path.of(System.getProperty("java.home"), "bin", executable).toString(),
                "-jar", Path.of(System.getProperty("application.jar")).toAbsolutePath().toString(),
                "--spring.config.location=classpath:/application.properties", "--spring.config.import=",
                "--spring.profiles.active=production", "--knowledgeroot.demo-data.enabled=false", "--server.port=0",
                "--spring.datasource.url=" + database.getJdbcUrl(),
                "--spring.datasource.username=" + database.getUsername(),
                "--spring.datasource.password=" + database.getPassword(),
                "--knowledgeroot.migration.username=smoke_migrator", "--knowledgeroot.migration.password=smoke-migration-password",
                "--knowledgeroot.security.master-key=smoke-test-master-key-0123456789abcdef",
                "--server.ssl.enabled=true", "--server.ssl.key-store=" + files.resolve("test-tls.p12").toUri(),
                "--server.ssl.key-store-password=test-certificate-password", "--server.ssl.key-store-type=PKCS12",
                "--knowledgeroot.bootstrap.login=" + (bootstrap ? "smoke.admin" : ""),
                "--knowledgeroot.bootstrap.password=" + (bootstrap ? "smoke-test-password-2026" : ""),
                "--knowledgeroot.storage.driver=" + driver, "--file.storage-dir=" + files.resolve("objects"),
                "--minio.url=" + (driver.equals("file") ? "invalid" : "http://" + storage.getHost() + ":" + storage.getMappedPort(org.knowledgeroot.test.StorageImage.PORT)),
                "--minio.access-key=smoke-test-user", "--minio.secret-key=smoke-test-password",
                "--minio.bucket=smoke-test", "--spring.main.banner-mode=off"));
        command.addAll(List.of("--knowledgeroot.oidc.issuer=" + identityProvider.issuer(), "--knowledgeroot.oidc.client-id=smoke-client",
                "--knowledgeroot.oidc.client-secret=smoke-client-secret", "--knowledgeroot.oidc.name=Example ID",
                "--knowledgeroot.oidc.groups-claim=groups"));
        command.addAll(List.of("--knowledgeroot.recovery.enabled=true",
                "--knowledgeroot.recovery.public-url=https://knowledge.example", "--knowledgeroot.recovery.from=noreply@example.org",
                "--spring.mail.host=" + inbox.host(), "--spring.mail.port=" + inbox.port(),
                "--spring.mail.properties.mail.smtp.auth=false",
                "--spring.mail.properties.mail.smtp.starttls.enable=false", "--spring.mail.properties.mail.smtp.starttls.required=false"));
        if (driver.equals("file")) command.addAll(List.of("--spring.servlet.multipart.max-file-size=1KB",
                "--spring.servlet.multipart.max-request-size=4KB", "--server.forward-headers-strategy=native",
                "--server.tomcat.remoteip.internal-proxies=127[.]0[.]0[.]1|0:0:0:0:0:0:0:1|::1"));
        Path log = files.resolve(driver + (bootstrap ? "-first-start.log" : "-restart.log"));
        Process process = new ProcessBuilder(command).directory(files.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        var portPattern = Pattern.compile("Tomcat started on port ([0-9]+)");
        long deadline = System.nanoTime() + Duration.ofSeconds(90).toNanos();
        try {
            while (process.isAlive() && System.nanoTime() < deadline) {
                var matcher = portPattern.matcher(Files.readString(log));
                if (matcher.find()) {
                    assertFalse(Files.readString(log).contains("password="), "Startup log must not expose a JDBC password");
                    return new TestServer(process, Integer.parseInt(matcher.group(1)), log);
                }
                Thread.sleep(100);
            }
            fail("Packaged application did not start:\n" + Files.readString(log));
            throw new IllegalStateException("Unreachable");
        } catch (Throwable failure) {
            stop(process);
            throw failure;
        }
    }

    private void assertAdministrator(HttpClient client, TestServer context) throws Exception {
        var users = get(client, context, "/user");
        assertEquals(200, users.statusCode(), users.body());
        assertTrue(users.body().contains("smoke.admin"));
        assertFalse(users.body().contains("password"));
        assertEquals(200, get(client, context, "/admin/users").statusCode());
    }

    private URI uri(TestServer context, String path) {
        return URI.create("https://localhost:" + context.port() + path);
    }

    private HttpResponse<String> get(HttpClient client, TestServer context, String path) throws Exception {
        return client.send(HttpRequest.newBuilder(uri(context, path)).timeout(Duration.ofSeconds(20)).GET().build(),
                HttpResponse.BodyHandlers.ofString());
    }

    private String csrf(String html) {
        var matcher = Pattern.compile("name=\"_csrf\"[^>]*(?:value|content)=\"([^\"]+)\"").matcher(html);
        assertTrue(matcher.find(), "Rendered form must contain a CSRF token");
        return matcher.group(1);
    }

    private static void stop(Process process) throws InterruptedException {
        process.destroy();
        if (!process.waitFor(10, TimeUnit.SECONDS)) {
            process.destroyForcibly();
            assertTrue(process.waitFor(10, TimeUnit.SECONDS), "Application process did not stop");
        }
    }

    private record TestServer(Process process, int port, Path log) implements AutoCloseable {
        @Override public void close() throws Exception {
            stop(process);
            Files.copy(log, Path.of(System.getProperty("application.jar")).getParent().resolve("smoke-" + log.getFileName()),
                    java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        }
    }
}
