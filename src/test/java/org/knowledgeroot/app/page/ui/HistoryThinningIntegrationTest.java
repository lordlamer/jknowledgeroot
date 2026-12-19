package org.knowledgeroot.app.page.ui;

import org.junit.jupiter.api.Test;
import org.knowledgeroot.app.page.db.PageHistoryThinning;
import org.springframework.beans.factory.annotation.Autowired;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The job that thins out old page versions (roadmap 1.3) against the database. */
class HistoryThinningIntegrationTest extends IsolatedApplicationTest {
    @Autowired PageHistoryThinning thinning;

    private int version(int page, String name, LocalDateTime changedAt, String label) {
        jdbc.update("""
                INSERT INTO page_history (page_id, version, parent, name, content, created_by, create_date, changed_by,
                    change_date, active, deleted, labels_captured) VALUES (?, 0, 0, ?, 'old', ?, ?, ?, ?, TRUE, FALSE, TRUE)""",
                page, name, adminId, changedAt, adminId, changedAt);
        int id = jdbc.queryForObject("SELECT MAX(id) FROM page_history WHERE page_id = ?", Integer.class, page);
        if (label != null) jdbc.update("INSERT INTO page_history_label (history_id, name) VALUES (?, ?)", id, label);
        return id;
    }

    private List<Integer> versions(int page) {
        return jdbc.queryForList("SELECT id FROM page_history WHERE page_id = ? ORDER BY id", Integer.class, page);
    }

    @Test void oldVersionsAreThinnedButDeletedPagesAndRecentVersionsStay() {
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime old = now.minusDays(60);
        int first = version(pageId, "protected", old.withHour(8), "keep");
        int same = version(pageId, "protected", old.withHour(9), "gone");
        int last = version(pageId, "protected", old.withHour(10), null);
        int recentA = version(pageId, "protected", now.minusDays(1), null);
        int recentB = version(pageId, "protected", now.minusHours(1), null);
        // A page in the trash keeps its whole history.
        int a = version(otherPageId, "other", old.withHour(8), null);
        int b = version(otherPageId, "other", old.withHour(9), null);
        int c = version(otherPageId, "other", old.withHour(10), null);
        jdbc.update("UPDATE page SET deleted = TRUE WHERE id = ?", otherPageId);

        int removed = thinning.thin(now);
        assertEquals(1, removed);
        assertEquals(List.of(first, last, recentA, recentB), versions(pageId));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page_history_label WHERE history_id = ?", Integer.class, same),
                "labels go with their version");
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM page_history_label WHERE history_id = ?", Integer.class, first));
        assertEquals(List.of(a, b, c), versions(otherPageId));
        // A second run finds nothing more.
        assertEquals(0, thinning.thin(now));
    }
}
