package org.knowledgeroot.app.security.user.db;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Direct user memberships of groups ({@code group_member} rows of type {@code user}), as edited on
 * the admin pages for users and groups. Nested group memberships are left alone.
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class GroupMembershipService {
    private final JdbcClient jdbc;

    /** A user as shown in member lists and search results. */
    public record Member(int id, String login, String name, boolean active) {}

    /** Number of members and the first logins of one group, for the group list. */
    public record Summary(int count, List<String> logins) {
        public int more() {
            return count - logins.size();
        }
    }

    /** Ids of the non-deleted groups the user is a direct member of. */
    public Set<Integer> groupsOfUser(int userId) {
        return new HashSet<>(jdbc.sql("""
                        SELECT gm.group_id FROM group_member gm JOIN `group` g ON g.id = gm.group_id
                        WHERE gm.member_id = :user AND gm.member_type = 'user' AND g.deleted = 0""")
                .param("user", userId).query(Integer.class).list());
    }

    /** The non-deleted users that are direct members of the group, ordered by login. */
    public List<Member> members(int groupId) {
        return jdbc.sql("""
                        SELECT DISTINCT u.id, u.login, u.first_name, u.last_name, u.active
                        FROM group_member gm JOIN `user` u ON u.id = gm.member_id
                        WHERE gm.group_id = :group AND gm.member_type = 'user' AND u.deleted = 0
                        ORDER BY u.login, u.id""")
                .param("group", groupId).query((rs, row) -> member(rs)).list();
    }

    /**
     * Non-deleted users that are not yet members of the group and whose login, name or e-mail
     * address contains the query; at most {@code limit}, ordered by login. A blank query matches all of them, so the field can list users before anything is typed.
     */
    public List<Member> candidates(int groupId, String query, int limit) {
        String trimmed = query == null ? "" : query.trim();
        String pattern = "%" + trimmed.toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return jdbc.sql("""
                        SELECT u.id, u.login, u.first_name, u.last_name, u.active FROM `user` u
                        WHERE u.deleted = 0
                          AND (LOWER(u.login) LIKE :pattern OR LOWER(u.email) LIKE :pattern
                               OR LOWER(CONCAT_WS(' ', u.first_name, u.last_name)) LIKE :pattern)
                          AND NOT EXISTS (SELECT 1 FROM group_member gm
                                          WHERE gm.group_id = :group AND gm.member_id = u.id AND gm.member_type = 'user')
                        ORDER BY u.login, u.id LIMIT :limit""")
                .param("pattern", pattern).param("group", groupId).param("limit", limit)
                .query((rs, row) -> member(rs)).list();
    }

    /** Member count and the first {@code shown} logins of every group that has members. */
    public Map<Integer, Summary> summaries(int shown) {
        Map<Integer, List<String>> logins = new HashMap<>();
        jdbc.sql("""
                        SELECT DISTINCT gm.group_id, u.login FROM group_member gm JOIN `user` u ON u.id = gm.member_id
                        WHERE gm.member_type = 'user' AND u.deleted = 0
                        ORDER BY gm.group_id, u.login""")
                .query(rs -> {
                    logins.computeIfAbsent(rs.getInt("group_id"), id -> new java.util.ArrayList<>()).add(rs.getString("login"));
                });
        Map<Integer, Summary> summaries = new HashMap<>();
        logins.forEach((group, all) -> summaries.put(group, new Summary(all.size(), List.copyOf(all.subList(0, Math.min(shown, all.size()))))));
        return summaries;
    }

    /** Makes the user a member of exactly the given groups; ids of missing or deleted groups are ignored. */
    @Transactional
    public void setGroupsOfUser(int userId, Collection<Integer> groupIds) {
        Set<Integer> wanted = groupIds == null ? Set.of() : new HashSet<>(groupIds);
        Set<Integer> current = groupsOfUser(userId);
        for (Integer groupId : current) {
            if (!wanted.contains(groupId)) removeUser(groupId, userId);
        }
        for (Integer groupId : wanted) {
            if (groupId != null && !current.contains(groupId)) addUser(groupId, userId);
        }
        log.debug("Groups of user id={} set to {}", userId, wanted);
    }

    /**
     * Makes exactly the given users direct members of the group; ids of missing or deleted users are ignored.
     * Deleted users that are still in the table are not shown on the page and therefore kept.
     */
    @Transactional
    public void setMembers(int groupId, Collection<Integer> userIds) {
        Set<Integer> wanted = userIds == null ? Set.of() : new HashSet<>(userIds);
        Set<Integer> current = new HashSet<>(members(groupId).stream().map(Member::id).toList());
        Set<Integer> added = new HashSet<>();
        Set<Integer> removed = new HashSet<>();
        for (Integer userId : current) {
            if (!wanted.contains(userId)) { removeUser(groupId, userId); removed.add(userId); }
        }
        for (Integer userId : wanted) {
            if (userId != null && !current.contains(userId)) { addUser(groupId, userId); added.add(userId); }
        }
        if (!added.isEmpty() || !removed.isEmpty())
            log.info("Members of group id={} changed: added {}, removed {}", groupId, added, removed);
    }

    /** Adds the user to the group unless one of them is missing or deleted or the user is a member already. */
    public void addUser(int groupId, int userId) {
        jdbc.sql("""
                        INSERT INTO group_member (group_id, member_id, member_type)
                        SELECT g.id, u.id, 'user' FROM `group` g JOIN `user` u ON u.id = :user
                        WHERE g.id = :group AND g.deleted = 0 AND u.deleted = 0
                          AND NOT EXISTS (SELECT 1 FROM group_member gm
                                          WHERE gm.group_id = :group AND gm.member_id = :user AND gm.member_type = 'user')""")
                .param("group", groupId).param("user", userId).update();
    }

    /** Removes the user's direct membership in the group. */
    public void removeUser(int groupId, int userId) {
        jdbc.sql("DELETE FROM group_member WHERE group_id = :group AND member_id = :user AND member_type = 'user'")
                .param("group", groupId).param("user", userId).update();
    }

    private static Member member(java.sql.ResultSet rs) throws java.sql.SQLException {
        String name = String.join(" ", java.util.stream.Stream.of(rs.getString("first_name"), rs.getString("last_name"))
                .filter(part -> part != null && !part.isBlank()).toList());
        return new Member(rs.getInt("id"), rs.getString("login"), name, rs.getBoolean("active"));
    }
}
