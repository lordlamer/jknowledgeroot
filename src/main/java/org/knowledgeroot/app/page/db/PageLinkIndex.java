package org.knowledgeroot.app.page.db;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.knowledgeroot.app.page.domain.Page;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PageLinks;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The index of internal links between pages (roadmap 1.3): which pages a page links to, kept for the revision of
 * its content. Every create and update of a page writes it in the same transaction; a catch-up job indexes pages
 * whose index is missing or older (existing pages after the update, content written outside the page services).
 * Queries for the page view only return pages the viewer may read.
 */
@Slf4j
@Repository
@RequiredArgsConstructor
public class PageLinkIndex {
    static final int CATCH_UP_BATCH = 200;
    /** A page lists at most this many linking pages; one more tells that there are more. */
    public static final int BACKLINKS_SHOWN = 50;

    private final JdbcClient jdbc;
    /** Absent when the index is built by hand (tests); then this instance always runs the catch-up. */
    @org.springframework.beans.factory.annotation.Autowired(required = false)
    private org.knowledgeroot.app.cluster.ClusterLease leases;

    @Value("${knowledgeroot.notifications.public-url:}")
    private String publicUrl;

    /** Replaces the outgoing links of a page with those of {@code content}; links to unknown pages are left out. */
    public void index(int pageId, String content) {
        jdbc.sql("DELETE FROM page_link WHERE source_id = :id").param("id", pageId).update();
        Set<Integer> targets = PageLinks.targets(content, publicUrl);
        targets.remove(pageId);
        if (!targets.isEmpty()) {
            jdbc.sql("INSERT INTO page_link (source_id, target_id) SELECT :id, id FROM page WHERE id IN (:targets)")
                    .param("id", pageId).param("targets", targets).update();
        }
        jdbc.sql("UPDATE page SET link_revision = revision WHERE id = :id").param("id", pageId).update();
    }

    /** Pages whose index is missing or older than their content, in batches. */
    @Scheduled(initialDelayString = "PT20S", fixedDelayString = "PT1M")
    public void catchUp() {
        if (leases != null && !leases.leads("page-link-index", java.time.Duration.parse("PT1M"))) return;
        try {
            List<Map.Entry<Integer, String>> batch;
            do {
                batch = jdbc.sql("""
                        SELECT id, content FROM page WHERE link_revision IS NULL OR link_revision <> revision
                        ORDER BY id LIMIT :limit
                        """).param("limit", CATCH_UP_BATCH)
                        .query((rs, row) -> Map.entry(rs.getInt("id"), rs.getString("content") == null ? "" : rs.getString("content"))).list();
                for (var page : batch) index(page.getKey(), page.getValue());
            } while (batch.size() == CATCH_UP_BATCH);
        } catch (RuntimeException ex) {
            log.warn("Page link index catch-up failed; it is retried in a minute.", ex);
        }
    }

    /** Live pages the viewer may read that link to {@code target}, by name; one more than shown tells there are more. */
    public List<Page> backlinks(PageId target, Integer viewer) {
        Map<String, Object> params = new HashMap<>();
        params.put("viewer", viewer);
        params.put("target", target.value());
        params.put("limit", BACKLINKS_SHOWN + 1);
        return jdbc.sql(ReadablePagesSql.CTE + """
                SELECT p.id, p.name FROM page_link l JOIN page p ON p.id = l.source_id
                WHERE l.target_id = :target AND p.id IN (SELECT id FROM readable_pages)
                ORDER BY p.name, p.id LIMIT :limit
                """).params(params).query((rs, row) -> Page.builder().pageId(new PageId(rs.getInt("id")))
                .name(rs.getString("name")).build()).list();
    }

    /** Current names of those {@code ids} the viewer may read. */
    public Map<Integer, String> readableNames(Collection<Integer> ids, Integer viewer) {
        if (ids.isEmpty()) return Map.of();
        Map<String, Object> params = new HashMap<>();
        params.put("viewer", viewer);
        params.put("ids", ids);
        Map<Integer, String> names = new HashMap<>();
        jdbc.sql(ReadablePagesSql.CTE + "SELECT id, name FROM page WHERE id IN (:ids) AND id IN (SELECT id FROM readable_pages)")
                .params(params).query((rs, row) -> names.put(rs.getInt("id"), rs.getString("name"))).list();
        return names;
    }

    /** Earlier names of the pages, from their history. */
    public Map<Integer, Set<String>> formerNames(Collection<Integer> ids) {
        if (ids.isEmpty()) return Map.of();
        Map<Integer, Set<String>> names = new HashMap<>();
        jdbc.sql("SELECT DISTINCT page_id, name FROM page_history WHERE page_id IN (:ids) AND name IS NOT NULL")
                .param("ids", ids)
                .query((rs, row) -> names.computeIfAbsent(rs.getInt("page_id"), key -> new HashSet<>()).add(rs.getString("name"))).list();
        return names;
    }

    /** Of the {@code ids}, those that no longer exist or are in the trash. */
    public Set<Integer> missing(Collection<Integer> ids) {
        if (ids.isEmpty()) return Set.of();
        Set<Integer> live = new HashSet<>(jdbc.sql("SELECT id FROM page WHERE id IN (:ids) AND deleted = 0")
                .param("ids", ids).query(Integer.class).list());
        Set<Integer> missing = new HashSet<>(ids);
        missing.removeAll(live);
        return missing;
    }
}
