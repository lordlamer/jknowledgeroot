package org.knowledgeroot.app.security.user.db;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Collection;
import java.util.HashSet;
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

    /** Ids of the non-deleted groups the user is a direct member of. */
    public Set<Integer> groupsOfUser(int userId) {
        return new HashSet<>(jdbc.sql("""
                        SELECT gm.group_id FROM group_member gm JOIN `group` g ON g.id = gm.group_id
                        WHERE gm.member_id = :user AND gm.member_type = 'user' AND g.deleted = 0""")
                .param("user", userId).query(Integer.class).list());
    }

    /** Ids of the non-deleted users that are direct members of the group. */
    public Set<Integer> usersOfGroup(int groupId) {
        return new HashSet<>(jdbc.sql("""
                        SELECT gm.member_id FROM group_member gm JOIN `user` u ON u.id = gm.member_id
                        WHERE gm.group_id = :group AND gm.member_type = 'user' AND u.deleted = 0""")
                .param("group", groupId).query(Integer.class).list());
    }

    /** Makes the user a member of exactly the given groups; ids of missing or deleted groups are ignored. */
    @Transactional
    public void setGroupsOfUser(int userId, Collection<Integer> groupIds) {
        Set<Integer> wanted = groupIds == null ? Set.of() : new HashSet<>(groupIds);
        Set<Integer> current = groupsOfUser(userId);
        for (Integer groupId : current) {
            if (!wanted.contains(groupId)) remove(groupId, userId);
        }
        for (Integer groupId : wanted) {
            if (groupId != null && !current.contains(groupId)) add(groupId, userId);
        }
        log.debug("Groups of user id={} set to {}", userId, wanted);
    }

    /** Makes exactly the given users direct members of the group; ids of missing or deleted users are ignored. */
    @Transactional
    public void setUsersOfGroup(int groupId, Collection<Integer> userIds) {
        Set<Integer> wanted = userIds == null ? Set.of() : new HashSet<>(userIds);
        Set<Integer> current = usersOfGroup(groupId);
        for (Integer userId : current) {
            if (!wanted.contains(userId)) remove(groupId, userId);
        }
        for (Integer userId : wanted) {
            if (userId != null && !current.contains(userId)) add(groupId, userId);
        }
        log.debug("Members of group id={} set to {}", groupId, wanted);
    }

    private void add(int groupId, int userId) {
        jdbc.sql("""
                        INSERT INTO group_member (group_id, member_id, member_type)
                        SELECT g.id, u.id, 'user' FROM `group` g JOIN `user` u ON u.id = :user
                        WHERE g.id = :group AND g.deleted = 0 AND u.deleted = 0""")
                .param("group", groupId).param("user", userId).update();
    }

    private void remove(int groupId, int userId) {
        jdbc.sql("DELETE FROM group_member WHERE group_id = :group AND member_id = :user AND member_type = 'user'")
                .param("group", groupId).param("user", userId).update();
    }
}
