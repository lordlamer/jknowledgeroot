package org.knowledgeroot.app.page.db;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PageTrashDao;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
@RequiredArgsConstructor
public class PageTrashImpl implements PageTrashDao {
    private static final String ENTRY = """
            SELECT p.id, p.name, p.space_id, p.parent, p.inherit_permissions, p.deleted_at, p.deleted_by, u.login AS deleted_by_login,
                (SELECT COUNT(*) FROM page t WHERE t.deleted = 1 AND t.trash_root = p.trash_root AND t.deleted_at = p.deleted_at) AS pages
            FROM page p LEFT JOIN `user` u ON u.id = p.deleted_by
            WHERE p.deleted = 1 AND p.deleted_at IS NOT NULL
              AND (p.parent = 0 OR EXISTS (SELECT 1 FROM page parent WHERE parent.id = p.parent AND parent.deleted = 0))
            """;

    private final JdbcClient jdbc;

    @Override
    public List<Integer> liveDescendants(PageId root) {
        return jdbc.sql("""
                WITH RECURSIVE below (id, depth) AS (
                    SELECT id, 1 FROM page WHERE parent = :root AND deleted = 0
                    UNION ALL
                    SELECT child.id, below.depth + 1 FROM page child JOIN below ON child.parent = below.id WHERE child.deleted = 0
                )
                SELECT id FROM below ORDER BY depth, id
                """).param("root", root.value()).query(Integer.class).list();
    }

    @Override
    public void markDeleted(Collection<Integer> ids, int root, Integer actor, LocalDateTime at) {
        if (ids.isEmpty()) return;
        jdbc.sql("""
                UPDATE page SET deleted = 1, deleted_at = :at, deleted_by = :actor, trash_root = :root
                WHERE id IN (:ids)
                """).param("at", Timestamp.valueOf(at)).param("actor", actor).param("root", root).param("ids", ids).update();
    }

    @Override
    public List<Entry> entries(int spaceId) {
        return jdbc.sql(ENTRY + " AND p.space_id = :space ORDER BY p.deleted_at DESC, p.id DESC")
                .param("space", spaceId).query(this::mapEntry).list();
    }

    @Override
    public Optional<Entry> entry(int pageId) {
        return jdbc.sql(ENTRY + " AND p.id = :id").param("id", pageId).query(this::mapEntry).optional();
    }

    private Entry mapEntry(java.sql.ResultSet rs, int row) throws java.sql.SQLException {
        return new Entry(rs.getInt("id"), rs.getString("name"), rs.getInt("space_id"), rs.getInt("parent"),
                rs.getBoolean("inherit_permissions"), rs.getTimestamp("deleted_at").toLocalDateTime(), rs.getObject("deleted_by", Integer.class),
                rs.getString("deleted_by_login"), rs.getInt("pages"));
    }

    @Override
    public List<Integer> pagesOf(Entry entry) {
        // The deletion's pages below its top page (a page restored from history before may have split a deletion).
        return jdbc.sql("""
                WITH RECURSIVE taken (id) AS (
                    SELECT id FROM page WHERE id = :top AND deleted = 1
                    UNION ALL
                    SELECT child.id FROM page child JOIN taken ON child.parent = taken.id
                    WHERE child.deleted = 1 AND child.trash_root = :root AND child.deleted_at = :at
                )
                SELECT id FROM taken
                """).param("top", entry.pageId())
                .param("root", jdbc.sql("SELECT trash_root FROM page WHERE id = :id").param("id", entry.pageId()).query(Integer.class).single())
                .param("at", Timestamp.valueOf(entry.deletedAt())).query(Integer.class).list();
    }

    @Override
    public void restore(Collection<Integer> ids) {
        if (ids.isEmpty()) return;
        jdbc.sql("UPDATE page SET deleted = 0, deleted_at = NULL, deleted_by = NULL, trash_root = NULL WHERE id IN (:ids)")
                .param("ids", ids).update();
    }

    @Override
    public List<Integer> expired(LocalDateTime cutoff, int limit) {
        return jdbc.sql("SELECT id FROM page WHERE deleted = 1 AND deleted_at IS NOT NULL AND deleted_at < :cutoff ORDER BY deleted_at, id LIMIT :limit")
                .param("cutoff", Timestamp.valueOf(cutoff)).param("limit", limit).query(Integer.class).list();
    }

    @Override
    public boolean grantsEdit(int pageId, Integer userId) {
        return !jdbc.sql("""
                SELECT 1 FROM page_permission g WHERE g.page_id = :page AND g.permission_level = 'edit' AND (
                    g.role_type = 'guest'
                    OR (g.role_type = 'user' AND g.role_id = :user)
                    OR (g.role_type = 'group' AND EXISTS (SELECT 1 FROM group_member m WHERE m.group_id = g.role_id
                        AND m.member_type = 'user' AND m.member_id = :user)))
                LIMIT 1
                """).param("page", pageId).param("user", userId).query(Integer.class).list().isEmpty();
    }

    @Override
    public boolean hasLiveChildren(Collection<Integer> parents) {
        if (parents.isEmpty()) return false;
        return !jdbc.sql("SELECT id FROM page WHERE parent IN (:parents) AND deleted = 0 LIMIT 1 FOR UPDATE")
                .param("parents", parents).query(Integer.class).list().isEmpty();
    }

    @Override
    public void purge(Collection<Integer> ids) {
        if (ids.isEmpty()) return;
        // Foreign keys remove history, permissions, labels, links, drafts, watches and attachment rows with the page.
        jdbc.sql("DELETE FROM page WHERE id IN (:ids) AND deleted = 1").param("ids", ids).update();
    }
}
