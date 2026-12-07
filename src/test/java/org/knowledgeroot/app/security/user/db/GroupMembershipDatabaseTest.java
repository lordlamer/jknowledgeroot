package org.knowledgeroot.app.security.user.db;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knowledgeroot.app.config.LiquibaseConfig;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.env.MockEnvironment;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class GroupMembershipDatabaseTest {
    @Container static final MariaDBContainer<?> database = new MariaDBContainer<>(org.knowledgeroot.test.DatabaseImage.MARIADB);
    private JdbcTemplate jdbc;
    private GroupMembershipService memberships;

    @BeforeEach
    void setUp() throws Exception {
        String name = "memberships_" + UUID.randomUUID().toString().replace("-", "");
        var root = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), "root", database.getPassword()));
        root.execute("CREATE DATABASE " + name);
        var source = new DriverManagerDataSource("jdbc:mariadb://" + database.getHost() + ":"
                + database.getMappedPort(3306) + "/" + name, "root", database.getPassword());
        new LiquibaseConfig().liquibase(source, new MockEnvironment()).afterPropertiesSet();
        jdbc = new JdbcTemplate(source);
        memberships = new GroupMembershipService(JdbcClient.create(source));
        user(10, "alice", "Alice", "Smith", "alice@example.org", true, false);
        user(11, "bob", "", "", "bob@example.org", false, false);
        user(12, "carol", "Carol", "", "carol@example.org", true, true);
        user(13, "dave_%", "", "", "", true, false);
        for (int id : new int[]{20, 21, 22}) {
            jdbc.update("""
                    INSERT INTO `group` (id, name, description, active, deleted, created_by, create_date, changed_by, change_date)
                    VALUES (?, ?, '', TRUE, ?, 1, NOW(), 1, NOW())""", id, "group" + id, id == 22);
        }
    }

    private void user(int id, String login, String first, String last, String email, boolean active, boolean deleted) {
        jdbc.update("""
                INSERT INTO user (id, login, first_name, last_name, email, password, active, admin, deleted, created_by, create_date, changed_by, change_date)
                VALUES (?, ?, ?, ?, ?, 'x', ?, FALSE, ?, 1, NOW(), 1, NOW())""", id, login, first, last, email, active, deleted);
    }

    @Test
    void groupsOfAUserAreReplacedByTheSelection() {
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (20, 10, 'user')");
        memberships.setGroupsOfUser(10, List.of(21));
        assertEquals(Set.of(21), memberships.groupsOfUser(10));
        memberships.setGroupsOfUser(10, null);
        assertEquals(Set.of(), memberships.groupsOfUser(10));
    }

    @Test
    void usersAreAddedOnceAndRemovedWithoutTouchingNestedGroups() {
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (20, 21, 'group')");
        memberships.addUser(20, 11);
        memberships.addUser(20, 10);
        memberships.addUser(20, 10);
        assertEquals(List.of(new GroupMembershipService.Member(10, "alice", "Alice Smith", true),
                new GroupMembershipService.Member(11, "bob", "", false)), memberships.members(20));
        memberships.removeUser(20, 10);
        assertEquals(List.of(11), memberships.members(20).stream().map(GroupMembershipService.Member::id).toList());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM group_member WHERE group_id = 20 AND member_type = 'group'", Integer.class));
    }

    @Test
    void deletedOrUnknownUsersAndGroupsAreNotAdded() {
        memberships.addUser(20, 12);
        memberships.addUser(20, 999);
        memberships.addUser(22, 10);
        memberships.setGroupsOfUser(11, List.of(22, 999));
        assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM group_member", Integer.class));
    }

    @Test
    void membersOfAGroupAreReplacedByTheSelection() {
        memberships.addUser(20, 10);
        // Duplicates and deleted users (carol) are ignored.
        memberships.setMembers(20, List.of(11, 13, 13, 12));
        assertEquals(List.of(11, 13), memberships.members(20).stream().map(GroupMembershipService.Member::id).toList());
        memberships.setMembers(20, null);
        assertEquals(List.of(), memberships.members(20));
    }

    @Test
    void membershipsInDeletedGroupsAreNotShownAndThereforeKept() {
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (22, 10, 'user')");
        memberships.setGroupsOfUser(10, List.of());
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM group_member WHERE group_id = 22 AND member_id = 10", Integer.class));
    }

    @Test
    void candidatesMatchLoginNameOrEmailExcludingMembersAndDeletedUsers() {
        memberships.addUser(20, 10);
        // A blank query lists every non-member (for the list shown on focus).
        List<String> all = logins(memberships.candidates(20, "  ", 20));
        assertTrue(all.containsAll(List.of("bob", "dave_%")) && !all.contains("alice") && !all.contains("carol"), all.toString());
        assertEquals(List.of("bob"), logins(memberships.candidates(20, "BOB@example", 20)));
        assertEquals(List.of(), logins(memberships.candidates(20, "smith", 20)));
        assertEquals(List.of("alice"), logins(memberships.candidates(21, "alice smith", 20)));
        assertEquals(List.of(), logins(memberships.candidates(20, "carol", 20)));
        // LIKE wildcards in the query are taken literally.
        assertEquals(List.of("dave_%"), logins(memberships.candidates(20, "_%", 20)));
        assertEquals(List.of("alice"), logins(memberships.candidates(21, "a", 1)));
    }

    @Test
    void summariesCountMembersAndListTheFirstLogins() {
        memberships.addUser(20, 11);
        memberships.addUser(20, 10);
        memberships.addUser(20, 13);
        memberships.addUser(21, 10);
        Map<Integer, GroupMembershipService.Summary> summaries = memberships.summaries(2);
        assertEquals(new GroupMembershipService.Summary(3, List.of("alice", "bob")), summaries.get(20));
        assertEquals(1, summaries.get(20).more());
        assertEquals(new GroupMembershipService.Summary(1, List.of("alice")), summaries.get(21));
        assertEquals(Set.of(20, 21), summaries.keySet());
    }

    private static List<String> logins(List<GroupMembershipService.Member> members) {
        return members.stream().map(GroupMembershipService.Member::login).toList();
    }
}
