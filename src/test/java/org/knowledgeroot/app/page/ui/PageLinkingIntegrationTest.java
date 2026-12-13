package org.knowledgeroot.app.page.ui;

import org.junit.jupiter.api.Test;
import org.knowledgeroot.app.page.db.PageLinkIndex;
import org.knowledgeroot.app.page.domain.PageTrashService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.UUID;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Page linking (roadmap 1.3): link index, pages linking here, renamed and missing link targets, suggestions and the trash. */
class PageLinkingIntegrationTest extends IsolatedApplicationTest {
    @Autowired PageLinkIndex linkIndex;
    @Autowired PageTrashService trashService;

    private int child(int parent, String name, String content) {
        jdbc.update("INSERT INTO page (parent,space_id,name,content,active,inherit_permissions,created_by,create_date,changed_by,change_date) "
                + "SELECT id,space_id,?,?,TRUE,TRUE,?,NOW(),?,NOW() FROM page WHERE id=?", name, content, adminId, adminId, parent);
        return jdbc.queryForObject("SELECT id FROM page WHERE name=?", Integer.class, name);
    }

    private int space(int page) {
        return jdbc.queryForObject("SELECT space_id FROM page WHERE id=?", Integer.class, page);
    }

    private long revision(int page) {
        return jdbc.queryForObject("SELECT revision FROM page WHERE id=?", Long.class, page);
    }

    private void save(Client client, int page, String name, String content) throws Exception {
        String body = "{\"name\":" + json(name) + ",\"content\":" + json(content) + ",\"revision\":" + revision(page) + "}";
        client.perform(put("/api/v1/pages/" + page).contentType(MediaType.APPLICATION_JSON).content(body)).andExpect(status().isOk());
    }

    private static String json(String value) {
        return "\"" + value.replace("\\", "\\\\").replace("\"", "\\\"") + "\"";
    }

    @Test void savedLinksAreIndexedAndPagesLinkingHereRespectPermissions() throws Exception {
        var admin = login("integration.admin");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        int visible = child(pageId, "Visible source " + suffix, "<p>x</p>");
        int hidden = child(otherPageId, "Hidden source " + suffix, "<p>x</p>");
        save(admin, visible, "Visible source " + suffix, "<p>See <a href=\"/ui/page/" + pageId + "#part\">the target</a>.</p>");
        save(admin, hidden, "Hidden source " + suffix, "<p><a href=\"/ui/page/" + pageId + "\">target</a> and <a href=\"/ui/page/999999999\">nothing</a></p>");
        assertEquals(List.of(visible, hidden), jdbc.queryForList("SELECT source_id FROM page_link WHERE target_id=? ORDER BY source_id", Integer.class, pageId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page_link WHERE target_id=999999999", Integer.class), "unknown pages are not indexed");

        var readerClient = login(reader);
        readerClient.perform(get("/ui/page/" + pageId)).andExpect(status().isOk())
                .andExpect(content().string(containsString("Visible source " + suffix)))
                .andExpect(content().string(not(containsString("Hidden source " + suffix))));
        readerClient.perform(get("/api/v1/pages/" + pageId + "/backlinks")).andExpect(status().isOk())
                .andExpect(jsonPath("$.pages.length()").value(1)).andExpect(jsonPath("$.pages[0].id").value(visible))
                .andExpect(jsonPath("$.hasMore").value(false));
        admin.perform(get("/api/v1/pages/" + pageId + "/backlinks")).andExpect(jsonPath("$.pages.length()").value(2));

        // Removing the link removes it from the index.
        save(admin, visible, "Visible source " + suffix, "<p>no link any more</p>");
        assertEquals(List.of(hidden), jdbc.queryForList("SELECT source_id FROM page_link WHERE target_id=?", Integer.class, pageId));
    }

    @Test void pagesWrittenOutsideTheServicesAreIndexedByTheCatchUp() {
        int source = child(pageId, "Raw source " + pageId, "<p><a href=\"/ui/page/" + otherPageId + "\">other</a></p>");
        assertNull(jdbc.queryForObject("SELECT link_revision FROM page WHERE id=?", Long.class, source));
        linkIndex.catchUp();
        assertEquals(List.of(otherPageId), jdbc.queryForList("SELECT target_id FROM page_link WHERE source_id=?", Integer.class, source));
        assertEquals(revision(source), jdbc.queryForObject("SELECT link_revision FROM page WHERE id=?", Long.class, source));
    }

    @Test void renamedTargetsShowTheirCurrentNameAndGoneTargetsAreMarked() throws Exception {
        var admin = login("integration.admin");
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        int target = child(pageId, "Old title " + suffix, "<p>t</p>");
        int gone = child(pageId, "Gone " + suffix, "<p>g</p>");
        int secret = child(otherPageId, "Secret old " + suffix, "<p>s</p>");
        int source = child(pageId, "Source " + suffix, "<p>x</p>");
        save(admin, target, "New title " + suffix, "<p>t</p>");
        save(admin, secret, "Secret new " + suffix, "<p>s</p>");
        save(admin, source, "Source " + suffix, "<p><a href=\"/ui/page/" + target + "\">Old title " + suffix + "</a>, "
                + "<a href=\"/ui/page/" + target + "\">read this</a>, <a href=\"/ui/page/" + gone + "\">Gone " + suffix + "</a>, "
                + "<a href=\"/ui/page/" + secret + "\">Secret old " + suffix + "</a></p>");
        admin.perform(delete("/ui/page/" + gone).param("revision", String.valueOf(revision(gone)))).andExpect(status().is3xxRedirection());

        String html = login(reader).perform(get("/ui/page/" + source)).andExpect(status().isOk()).andReturn().getResponse()
                .getContentAsString(StandardCharsets.UTF_8);
        assertTrue(html.contains(">New title " + suffix + "</a>"), "the renamed page shows its current name");
        assertFalse(html.contains(">Old title " + suffix + "</a>"));
        assertTrue(html.contains(">read this</a>"), "own link texts stay");
        assertTrue(html.contains("kr-link-missing"), "a link to a page in the trash is marked");
        assertTrue(html.contains(">Secret old " + suffix + "</a>") && !html.contains("Secret new " + suffix),
                "the name of a page the reader may not see is not revealed");
        assertTrue(jdbc.queryForObject("SELECT content FROM page WHERE id=?", String.class, source).contains(">Old title " + suffix + "</a>"),
                "the stored content is not changed");
    }

    @Test void suggestionsMatchTitlesOfReadablePages() throws Exception {
        String suffix = UUID.randomUUID().toString().substring(0, 8);
        child(pageId, "Zebra handbook " + suffix, "<p>z</p>");
        child(pageId, "Handbook zebra " + suffix, "<p>z</p>");
        child(otherPageId, "Zebra hidden " + suffix, "<p>z</p>");
        var readerClient = login(reader);
        readerClient.perform(get("/api/v1/pages/suggest").param("q", "zebra"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Zebra handbook " + suffix))
                .andExpect(jsonPath("$[?(@.name == 'Handbook zebra " + suffix + "')]").exists())
                .andExpect(jsonPath("$[?(@.name == 'Zebra hidden " + suffix + "')]").doesNotExist())
                .andExpect(jsonPath("$[0].path[0]").value(org.hamcrest.Matchers.startsWith("protected-")));
    }

    @Test void deletingTakesSubPagesToTheTrashFromWhereTheyAreRestored() throws Exception {
        int child = child(pageId, "Trash child " + pageId, "<p>c</p>");
        int grandchild = child(child, "Trash grandchild " + pageId, "<p>g</p>");
        int space = space(pageId);
        var editorClient = login(editor);
        editorClient.perform(delete("/ui/page/" + pageId).param("revision", "0")).andExpect(status().is3xxRedirection());
        assertEquals(3, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE id IN (?,?,?) AND deleted=1 AND trash_root=? AND deleted_by=?",
                Integer.class, pageId, child, grandchild, pageId, editorId));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM page_history WHERE page_id=?", Integer.class, pageId), "the page keeps a version");

        editorClient.perform(get("/spaces/" + space + "/trash")).andExpect(status().isOk())
                .andExpect(content().string(containsString("protected-")))
                .andExpect(content().string(not(containsString("Trash child " + pageId))));
        editorClient.perform(get("/api/v1/spaces/" + space + "/trash")).andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.pageId == " + pageId + ")].pages").value(3));
        // Others may create top-level pages in the default space, but this page had its own permissions.
        var outsiderClient = login(outsider);
        outsiderClient.perform(get("/spaces/" + space + "/trash")).andExpect(status().isOk())
                .andExpect(content().string(not(containsString("protected-"))));
        outsiderClient.perform(post("/spaces/" + space + "/trash/" + pageId + "/restore")).andExpect(status().isForbidden());
        editorClient.perform(post("/spaces/" + space + "/trash/" + pageId + "/restore"))
                .andExpect(status().is3xxRedirection()).andExpect(redirectedUrl("/ui/page/" + pageId + "?trigger=reload-sidebar"));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE id IN (?,?,?) AND (deleted=1 OR deleted_at IS NOT NULL OR trash_root IS NOT NULL)",
                Integer.class, pageId, child, grandchild));
        login(reader).perform(get("/ui/page/" + grandchild)).andExpect(status().isOk());
    }

    @Test void aSubPageTheUserMayNotEditBlocksTheDeletion() throws Exception {
        int child = child(pageId, "Protected child " + pageId, "<p>c</p>");
        jdbc.update("UPDATE page SET inherit_permissions=FALSE WHERE id=?", child);
        grant(child, "user", readerId, "view");
        login(editor).perform(delete("/ui/page/" + pageId).param("revision", "0")).andExpect(status().isForbidden());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE id IN (?,?) AND deleted=1", Integer.class, pageId, child));
    }

    @Test void expiredDeletionsArePurgedWithAttachmentsAndAdministratorsCanEmptyEntries() throws Exception {
        var editorClient = login(editor);
        byte[] bytes = ("purge me " + UUID.randomUUID()).getBytes(StandardCharsets.UTF_8);
        editorClient.perform(multipart("/ui/file").file(new MockMultipartFile("file", "purge.txt", "text/plain", bytes))
                .param("pageId", String.valueOf(pageId))).andExpect(status().is3xxRedirection());
        String key = jdbc.queryForObject("SELECT hash FROM file WHERE page_id=?", String.class, pageId);
        assertTrue(Files.exists(STORAGE.resolve(key)));
        int child = child(pageId, "Purged child " + pageId, "<p>c</p>");
        editorClient.perform(delete("/ui/page/" + pageId).param("revision", "0")).andExpect(status().is3xxRedirection());

        trashService.purgeExpired();
        assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE id IN (?,?)", Integer.class, pageId, child), "not yet expired");
        jdbc.update("UPDATE page SET deleted_at = deleted_at - INTERVAL 31 DAY WHERE trash_root=?", pageId);
        trashService.purgeExpired();
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE id IN (?,?)", Integer.class, pageId, child));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM file WHERE hash=?", Integer.class, key));
        assertFalse(Files.exists(STORAGE.resolve(key)), "the stored object goes with the last attachment using it");

        // Emptying an entry right away is for space administrators only.
        int space = space(otherPageId);
        var admin = login("integration.admin");
        admin.perform(delete("/ui/page/" + otherPageId).param("revision", "0")).andExpect(status().is3xxRedirection());
        login(editor).perform(delete("/spaces/" + space + "/trash/" + otherPageId)).andExpect(status().isForbidden());
        admin.perform(delete("/api/v1/trash/" + otherPageId)).andExpect(status().isNoContent());
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page WHERE id=?", Integer.class, otherPageId));
    }
}
