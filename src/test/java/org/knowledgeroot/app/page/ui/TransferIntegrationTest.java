package org.knowledgeroot.app.page.ui;

import tools.jackson.databind.JsonNode;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Export of page trees and spaces as ZIP archives and their import (R67). */
class TransferIntegrationTest extends IsolatedApplicationTest {
    private static final tools.jackson.databind.ObjectMapper JSON = new tools.jackson.databind.ObjectMapper();

    private int child(int parent, String name, String content, boolean inherit) {
        jdbc.update("INSERT INTO page (parent,space_id,name,content,active,inherit_permissions,created_by,create_date,changed_by,change_date) "
                + "SELECT id,space_id,?,?,TRUE,?,?,NOW(),?,NOW() FROM page WHERE id=?", name, content, inherit, adminId, adminId, parent);
        return jdbc.queryForObject("SELECT id FROM page WHERE name=?", Integer.class, name);
    }

    private void label(int page, String name) {
        jdbc.update("INSERT INTO tag(name) VALUES (?)", name);
        jdbc.update("INSERT INTO tag_content(tag_id,page_id) SELECT id,? FROM tag WHERE name=?", page, name);
    }

    private int upload(Client client, int page, String name, byte[] bytes) throws Exception {
        client.perform(multipart("/ui/file").file(new MockMultipartFile("file", name, "text/plain", bytes)).param("pageId", String.valueOf(page)))
                .andExpect(status().is3xxRedirection());
        return jdbc.queryForObject("SELECT id FROM file WHERE page_id = ? AND name = ?", Integer.class, page, name);
    }

    private static Map<String, byte[]> unzip(byte[] zip) throws Exception {
        var entries = new LinkedHashMap<String, byte[]>();
        try (var in = new ZipInputStream(new ByteArrayInputStream(zip))) {
            for (ZipEntry entry = in.getNextEntry(); entry != null; entry = in.getNextEntry()) entries.put(entry.getName(), in.readAllBytes());
        }
        return entries;
    }

    private static byte[] zip(Map<String, String> entries) throws Exception {
        var out = new ByteArrayOutputStream();
        try (var zip = new ZipOutputStream(out)) {
            for (var entry : entries.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }

    private static List<Integer> ids(JsonNode pages) {
        var ids = new java.util.ArrayList<Integer>();
        for (int index = 0; index < pages.size(); index++) ids.add(pages.get(index).get("id").asInt());
        return ids;
    }

    private static List<String> grants(JsonNode grants) {
        var list = new java.util.ArrayList<String>();
        for (int index = 0; index < grants.size(); index++) {
            JsonNode grant = grants.get(index);
            list.add(grant.get("type").asString() + ":" + grant.get("name").asString() + ":" + grant.get("level").asString());
        }
        return list;
    }

    private static String text(Map<String, byte[]> entries, String name) {
        assertTrue(entries.containsKey(name), name + " missing in " + entries.keySet());
        return new String(entries.get(name), StandardCharsets.UTF_8);
    }

    private org.springframework.test.web.servlet.ResultActions importFile(Client client, String url, byte[] body) throws Exception {
        return client.perform(post(url).contentType(MediaType.APPLICATION_OCTET_STREAM).content(body));
    }

    @Test void administratorsExportATreeAndImportItElsewhereWithLabelsAttachmentsLinksAndPermissions() throws Exception {
        var admin = login("integration.admin");
        String suffix = "-" + pageId;
        int second = child(pageId, "Second" + suffix, "<p>second body</p>", false);
        grant(second, "user", readerId, "view");
        jdbc.update("INSERT INTO `group` (name,active,created_by,create_date,changed_by,change_date) VALUES (?,TRUE,?,NOW(),?,NOW())", "Transfer group" + suffix, adminId, adminId);
        int group = jdbc.queryForObject("SELECT id FROM `group` WHERE name=?", Integer.class, "Transfer group" + suffix);
        grant(second, "group", group, "edit");
        int first = child(pageId, "First" + suffix, "", true);
        int grandchild = child(first, "Grandchild" + suffix, "<p>deep</p>", true);
        label(first, "alpha" + suffix);
        byte[] notes = "Notes for the roundtrip: äöü\n".getBytes(StandardCharsets.UTF_8);
        int file = upload(admin, first, "Notes & plans.txt", notes);
        jdbc.update("UPDATE page SET content=? WHERE id=?", "<p>See <a href=\"/ui/file/" + file + "/download/Notes%20%26%20plans.txt\">the notes</a>, "
                + "<a href=\"/ui/page/" + second + "#part\">the second page</a> and <a href=\"/ui/page/" + otherPageId + "\">a page outside</a>.</p>", first);

        byte[] archive = admin.perform(get("/ui/page/" + pageId + "/export-tree")).andExpect(status().isOk())
                .andExpect(content().contentType("application/zip"))
                .andExpect(header().string("Content-Disposition", org.hamcrest.Matchers.containsString("-export-")))
                .andReturn().getResponse().getContentAsByteArray();
        var entries = unzip(archive);
        String attachmentPath = "pages/" + first + "/files/" + file + "-Notes_plans.txt";
        assertArrayEquals(notes, entries.get(attachmentPath), entries.keySet().toString());
        String firstHtml = text(entries, "pages/" + first + "/page.html");
        assertTrue(firstHtml.contains("href=\"files/" + file + "-Notes_plans.txt\""), firstHtml);
        assertTrue(firstHtml.contains("href=\"../" + second + "/page.html#part\""), firstHtml);
        assertTrue(firstHtml.contains("href=\"/ui/page/" + otherPageId + "\""), "pages outside the export keep their address: " + firstHtml);
        assertTrue(text(entries, "pages/" + first + "/page.md").startsWith("# First" + suffix + "\n"));
        assertTrue(text(entries, "index.html").contains("pages/" + grandchild + "/page.html"));
        JsonNode manifest = JSON.readTree(text(entries, "knowledgeroot-export.json"));
        assertEquals("knowledgeroot-export", manifest.get("format").asString());
        assertEquals(1, manifest.get("version").asInt());
        assertEquals("page", manifest.get("scope").get("type").asString());
        List<Integer> order = ids(manifest.get("pages"));
        assertEquals(List.of(pageId, second, first, grandchild), order, "tree order: parents first, siblings by id");
        JsonNode secondEntry = manifest.get("pages").get(1);
        assertFalse(secondEntry.get("permissions").get("inherit").asBoolean());
        assertEquals(List.of("user:" + reader + ":view", "group:Transfer group" + suffix + ":edit"), grants(secondEntry.get("permissions").get("grants")));
        assertTrue(manifest.get("pages").get(0).get("parent").isNull());

        // Import below another page: four new pages, labels, the attachment, links to the new ids and the permissions by name.
        String result = importFile(admin, "/ui/import?parent=" + otherPageId + "&name=tree.zip", archive).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode imported = JSON.readTree(result);
        assertEquals(4, imported.get("pages").asInt(), result);
        assertEquals(1, imported.get("files").asInt(), result);
        assertEquals(0, imported.get("warnings").size(), result);
        int newRoot = imported.get("pageId").asInt();
        assertEquals(otherPageId, jdbc.queryForObject("SELECT parent FROM page WHERE id=?", Integer.class, newRoot));
        int newFirst = jdbc.queryForObject("SELECT id FROM page WHERE parent=? AND name=?", Integer.class, newRoot, "First" + suffix);
        int newSecond = jdbc.queryForObject("SELECT id FROM page WHERE parent=? AND name=?", Integer.class, newRoot, "Second" + suffix);
        int newGrandchild = jdbc.queryForObject("SELECT id FROM page WHERE parent=? AND name=?", Integer.class, newFirst, "Grandchild" + suffix);
        assertEquals("<p>deep</p>", jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, newGrandchild));
        int newFile = jdbc.queryForObject("SELECT id FROM file WHERE page_id=? AND deleted=FALSE", Integer.class, newFirst);
        assertEquals("Notes & plans.txt", jdbc.queryForObject("SELECT name FROM file WHERE id=?", String.class, newFile));
        String newContent = jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, newFirst);
        assertTrue(newContent.contains("/ui/file/" + newFile + "/download/Notes%20"), newContent);
        assertTrue(newContent.contains("/ui/page/" + newSecond + "#part"), newContent);
        assertTrue(newContent.contains("/ui/page/" + otherPageId), newContent);
        assertEquals(List.of("alpha" + suffix), jdbc.queryForList("SELECT t.name FROM tag t JOIN tag_content tc ON tc.tag_id=t.id WHERE tc.page_id=?", String.class, newFirst));
        assertFalse(jdbc.queryForObject("SELECT inherit_permissions FROM page WHERE id=?", Boolean.class, newSecond));
        assertEquals(List.of("group:" + group + ":edit", "user:" + readerId + ":view"), jdbc.queryForList(
                "SELECT CONCAT(role_type,':',role_id,':',permission_level) AS grant_text FROM page_permission WHERE page_id=? ORDER BY grant_text", String.class, newSecond));
        assertTrue(jdbc.queryForObject("SELECT inherit_permissions FROM page WHERE id=?", Boolean.class, newFirst));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page_history WHERE page_id IN (?,?,?,?)", Integer.class, newRoot, newFirst, newSecond, newGrandchild),
                "an import creates pages, it does not edit them");
        var download = admin.perform(get("/ui/file/" + newFile + "/download/x")).andExpect(status().isOk()).andReturn().getResponse();
        assertArrayEquals(notes, download.getContentAsByteArray());

        // The reader of the original second page may read the imported one too (granted by login).
        login(reader).perform(get("/ui/page/" + newSecond)).andExpect(status().isOk());
    }

    @Test void readersExportOnlyWhatTheyMayReadAndNoPermissions() throws Exception {
        String suffix = "-" + pageId;
        int visible = child(pageId, "Visible" + suffix, "<p>visible</p>", true);
        int hidden = child(pageId, "Hidden" + suffix, "<p>hidden</p>", false);
        grant(hidden, "user", editorId, "edit");
        int belowHidden = child(hidden, "Below hidden" + suffix, "<p>below</p>", true);
        var entries = unzip(login(reader).perform(get("/ui/page/" + pageId + "/export-tree")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
        assertTrue(entries.containsKey("pages/" + visible + "/page.html"));
        assertFalse(entries.containsKey("pages/" + hidden + "/page.html"), entries.keySet().toString());
        assertFalse(entries.containsKey("pages/" + belowHidden + "/page.html"), entries.keySet().toString());
        JsonNode manifest = JSON.readTree(text(entries, "knowledgeroot-export.json"));
        assertEquals(2, manifest.get("pages").size());
        assertTrue(manifest.get("pages").get(0).get("permissions").isNull(), "only administrators export permissions");

        login(outsider).perform(get("/ui/page/" + pageId + "/export-tree")).andExpect(status().isForbidden());
    }

    @Test void importsNeedTheEditPermissionAndRejectBrokenOrForeignArchives() throws Exception {
        byte[] valid = login("integration.admin").perform(get("/ui/page/" + pageId + "/export-tree")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        importFile(login(reader), "/ui/import?parent=" + pageId + "&name=tree.zip", valid).andExpect(status().isForbidden());

        var editorClient = login(editor);
        importFile(editorClient, "/ui/import?parent=" + pageId + "&name=evil.zip",
                zip(Map.of("../evil.txt", "x", "knowledgeroot-export.json", "{}"))).andExpect(status().isBadRequest());
        importFile(editorClient, "/ui/import?parent=" + pageId + "&name=other.zip", zip(Map.of("readme.txt", "x")))
                .andExpect(status().isBadRequest());
        importFile(editorClient, "/ui/import?parent=" + pageId + "&name=broken.zip", "not a zip".getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isBadRequest());
        importFile(editorClient, "/ui/import?parent=" + pageId + "&name=tool.exe", new byte[]{1}).andExpect(status().isBadRequest());
        int before = jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE parent=?", Integer.class, pageId);
        // An archive that names an attachment it does not contain is refused before any page is created.
        String manifest = "{\"format\":\"knowledgeroot-export\",\"version\":1,\"pages\":[{\"id\":1,\"name\":\"A\",\"published\":true,"
                + "\"html\":\"pages/1/page.html\",\"files\":[{\"id\":2,\"name\":\"x.txt\",\"type\":\"text/plain\",\"path\":\"pages/1/files/2-x.txt\"}]}]}";
        importFile(editorClient, "/ui/import?parent=" + pageId + "&name=partial.zip",
                zip(Map.of("knowledgeroot-export.json", manifest, "pages/1/page.html", "<p>a</p>"))).andExpect(status().isBadRequest());
        assertEquals(before, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE parent=?", Integer.class, pageId));

        // The editor may import, but permissions of the archive are not applied for non-administrators.
        String result = importFile(editorClient, "/ui/import?parent=" + pageId + "&name=tree.zip", valid).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString(StandardCharsets.UTF_8);
        JsonNode imported = JSON.readTree(result);
        assertEquals("permissions-skipped", imported.get("warnings").get(0).get("code").asString(), result);
        assertTrue(jdbc.queryForObject("SELECT inherit_permissions FROM page WHERE id=?", Boolean.class, imported.get("pageId").asInt()));
    }

    @Test void singleMarkdownAndHtmlFilesBecomeOnePage() throws Exception {
        var editorClient = login(editor);
        String markdown = "# Meeting notes " + pageId + "\n\n- first point\n- second point\n\n**bold** text\n";
        int md = JSON.readTree(importFile(editorClient, "/ui/import?parent=" + pageId + "&name=notes.md", markdown.getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("pageId").asInt();
        assertEquals("Meeting notes " + pageId, jdbc.queryForObject("SELECT name FROM page WHERE id=?", String.class, md));
        String content = jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, md);
        assertTrue(content.contains("<li>first point</li>") && content.contains("<strong>bold</strong>"), content);
        assertFalse(content.contains("Meeting notes"), "the heading became the name: " + content);

        String html = "<html><head><title>Html page " + pageId + "</title><script>alert(1)</script></head><body><h1>Html page " + pageId
                + "</h1><p onclick=\"x()\">Para</p><script>alert(2)</script></body></html>";
        int page = JSON.readTree(importFile(editorClient, "/ui/import?parent=" + pageId + "&name=page.html", html.getBytes(StandardCharsets.UTF_8))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString()).get("pageId").asInt();
        assertEquals("Html page " + pageId, jdbc.queryForObject("SELECT name FROM page WHERE id=?", String.class, page));
        assertEquals("<p>Para</p>", jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, page).trim());
    }

    @Test void spacesAndTheClientApiExportAndImport() throws Exception {
        var admin = login("integration.admin");
        int space = jdbc.queryForObject("SELECT space_id FROM page WHERE id=?", Integer.class, pageId);
        var entries = unzip(admin.perform(get("/spaces/" + space + "/export")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray());
        assertTrue(entries.containsKey("pages/" + pageId + "/page.html"));
        assertEquals("space", JSON.readTree(text(entries, "knowledgeroot-export.json")).get("scope").get("type").asString());

        byte[] tree = admin.perform(get("/api/v1/pages/" + pageId + "/export-tree")).andExpect(status().isOk())
                .andReturn().getResponse().getContentAsByteArray();
        admin.perform(post("/api/v1/import").param("name", "tree.zip").param("space", String.valueOf(space))
                        .contentType(MediaType.APPLICATION_OCTET_STREAM).content(tree))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.pages").value(1));
        login(outsider).perform(post("/api/v1/import").param("name", "tree.zip").param("parent", String.valueOf(pageId))
                .contentType(MediaType.APPLICATION_OCTET_STREAM).content(tree)).andExpect(status().isForbidden());
    }
}
