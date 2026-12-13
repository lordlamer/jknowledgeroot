package org.knowledgeroot.app.transfer;

import lombok.RequiredArgsConstructor;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/** Database access of export and import (R67) that the page services do not offer: grants by name and the content fix-up. */
@Repository
@RequiredArgsConstructor
class TransferRepository {
    private final JdbcClient jdbc;

    /** The local grants of a page with users named by login and groups by name. */
    List<TransferManifest.Grant> grants(int pageId) {
        return jdbc.sql("""
                SELECT pp.role_type, pp.permission_level, u.login, g.name AS group_name FROM page_permission pp
                LEFT JOIN `user` u ON pp.role_type = 'user' AND u.id = pp.role_id
                LEFT JOIN `group` g ON pp.role_type = 'group' AND g.id = pp.role_id
                WHERE pp.page_id = :page ORDER BY pp.id
                """).param("page", pageId).query((rs, row) -> {
            String type = rs.getString("role_type");
            String name = switch (type) {
                case "user" -> rs.getString("login");
                case "group" -> rs.getString("group_name");
                default -> null;
            };
            return new TransferManifest.Grant(type, name, rs.getString("permission_level"));
        }).list();
    }

    Optional<Integer> userByLogin(String login) {
        return jdbc.sql("SELECT id FROM `user` WHERE login = :login AND active = TRUE").param("login", login)
                .query(Integer.class).optional();
    }

    Optional<Integer> groupByName(String name) {
        return jdbc.sql("SELECT id FROM `group` WHERE name = :name AND active = TRUE").param("name", name)
                .query(Integer.class).optional();
    }

    /** Replaces the local grants of a page that no longer inherits. */
    void replaceGrants(int pageId, List<ResolvedGrant> grants, Integer actor) {
        jdbc.sql("DELETE FROM page_permission WHERE page_id = :page").param("page", pageId).update();
        LocalDateTime now = LocalDateTime.now();
        for (ResolvedGrant grant : grants) {
            jdbc.sql("""
                    INSERT INTO page_permission (page_id, role_type, role_id, permission_level, created_by, create_date, changed_by, change_date)
                    VALUES (:page, :type, :role, :level, :actor, :now, :actor, :now)
                    """).param("page", pageId).param("type", grant.type()).param("role", grant.roleId())
                    .param("level", grant.level()).param("actor", actor).param("now", now).update();
        }
    }

    /**
     * Sets the content of a page this import has just created in the same transaction, once the links to its new
     * neighbours and attachments are known; no history entry, as the page has no earlier state.
     */
    void setImportedContent(int pageId, String content) {
        int updated = jdbc.sql("UPDATE page SET content = :content WHERE id = :page")
                .param("content", content).param("page", pageId).update();
        if (updated != 1) throw new IllegalStateException("Imported page " + pageId + " no longer exists");
    }

    record ResolvedGrant(String type, Integer roleId, String level) {}
}
