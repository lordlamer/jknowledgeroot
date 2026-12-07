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
import java.util.Set;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
        for (int id : new int[]{10, 11, 12}) {
            jdbc.update("""
                    INSERT INTO user (id, login, password, active, admin, deleted, created_by, create_date, changed_by, change_date)
                    VALUES (?, ?, 'x', TRUE, FALSE, ?, 1, NOW(), 1, NOW())""", id, "user" + id, id == 12);
        }
        for (int id : new int[]{20, 21, 22}) {
            jdbc.update("""
                    INSERT INTO `group` (id, name, description, active, deleted, created_by, create_date, changed_by, change_date)
                    VALUES (?, ?, '', TRUE, ?, 1, NOW(), 1, NOW())""", id, "group" + id, id == 22);
        }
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
    void membersOfAGroupAreReplacedByTheSelection() {
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (20, 10, 'user')");
        memberships.setUsersOfGroup(20, List.of(10, 11));
        assertEquals(Set.of(10, 11), memberships.usersOfGroup(20));
        memberships.setUsersOfGroup(20, List.of(11));
        assertEquals(Set.of(11), memberships.usersOfGroup(20));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM group_member WHERE group_id = 20", Integer.class));
    }

    @Test
    void deletedOrUnknownCounterpartsAreNotAddedAndNestedGroupsStay() {
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (20, 21, 'group')");
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (22, 10, 'user')");
        memberships.setUsersOfGroup(20, List.of(12, 999));
        memberships.setGroupsOfUser(11, List.of(22, 999));
        memberships.setGroupsOfUser(10, List.of());
        assertEquals(Set.of(), memberships.usersOfGroup(20));
        assertEquals(Set.of(), memberships.groupsOfUser(11));
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM group_member WHERE group_id = 20 AND member_type = 'group'", Integer.class));
        // The membership in the deleted group is not shown and therefore not removed.
        assertEquals(1, jdbc.queryForObject("SELECT COUNT(*) FROM group_member WHERE group_id = 22 AND member_id = 10", Integer.class));
    }
}
