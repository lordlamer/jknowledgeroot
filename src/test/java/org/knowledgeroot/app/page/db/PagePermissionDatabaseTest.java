package org.knowledgeroot.app.page.db;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knowledgeroot.app.config.LiquibaseConfig;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PagePermission;
import org.knowledgeroot.app.page.domain.PageCreationService;
import org.knowledgeroot.app.page.domain.PageEditingService;
import org.knowledgeroot.app.page.domain.PageLabelDao;
import org.knowledgeroot.app.page.api.PageDto;
import org.knowledgeroot.app.file.domain.FileDao;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.security.context.domain.UserDetails;
import org.knowledgeroot.app.space.SpaceRepository;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.annotation.EnableTransactionManagement;
import org.springframework.jdbc.datasource.DataSourceTransactionManager;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.mock.env.MockEnvironment;
import org.testcontainers.containers.MariaDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.List;
import java.util.Map;
import javax.sql.DataSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.knowledgeroot.app.page.domain.PagePermission.PermissionLevel.*;
import static org.mockito.Mockito.*;

/** Regression coverage for existing grants, independent of new-page defaults. */
@Testcontainers
class PagePermissionDatabaseTest {
    @Container
    static final MariaDBContainer<?> database = new MariaDBContainer<>(org.knowledgeroot.test.DatabaseImage.MARIADB);
    private JdbcTemplate jdbc;
    private PagePermissionImpl permissions;
    private DataSource dataSource;
    private final PageId page = new PageId(100);
    private final PageId otherPage = new PageId(101);

    @BeforeEach
    void setUp() throws Exception {
        String name = "permissions_" + UUID.randomUUID().toString().replace("-", "");
        var root = new JdbcTemplate(new DriverManagerDataSource(database.getJdbcUrl(), "root", database.getPassword()));
        root.execute("CREATE DATABASE " + name);
        var source = new DriverManagerDataSource(
                "jdbc:mariadb://" + database.getHost() + ":" + database.getMappedPort(3306) + "/" + name,
                "root", database.getPassword());
        new LiquibaseConfig().liquibase(source, new MockEnvironment()).afterPropertiesSet();
        dataSource = source;
        jdbc = new JdbcTemplate(source);
        permissions = new PagePermissionImpl(JdbcClient.create(source), new SpaceRepository(JdbcClient.create(source)));
        jdbc.update("""
                INSERT INTO user (id, login, admin, active, created_by, create_date, changed_by, change_date)
                VALUES (10, 'reader', FALSE, TRUE, 10, NOW(), 10, NOW()),
                       (11, 'other', FALSE, TRUE, 11, NOW(), 11, NOW()),
                       (12, 'admin', TRUE, TRUE, 12, NOW(), 12, NOW())
                """);
        jdbc.update("""
                INSERT INTO page (id, name, active, created_by, create_date, changed_by, change_date)
                VALUES (100, 'protected', TRUE, 12, NOW(), 12, NOW()),
                       (101, 'other', TRUE, 12, NOW(), 12, NOW())
                """);
        jdbc.update("""
                INSERT INTO `group` (id, name, active, created_by, create_date, changed_by, change_date)
                VALUES (20, 'team', TRUE, 12, NOW(), 12, NOW())
                """);
    }

    @Test
    void directGrantDoesNotGiveRightsToAnotherUserOrPage() {
        grant(PagePermission.RoleType.USER, 10, VIEW);
        assertTrue(permissions.hasUserPermission(page, 10, VIEW));
        assertFalse(permissions.hasUserPermission(page, 10, EDIT));
        assertFalse(permissions.hasUserPermission(page, 11, VIEW));
        assertFalse(permissions.hasUserPermission(otherPage, 10, VIEW));
        assertFalse(permissions.hasUserPermission(page, null, VIEW));
    }

    @Test
    void groupEditGrantRequiresCurrentMembership() {
        grant(PagePermission.RoleType.GROUP, 20, EDIT);
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (20, 10, 'user')");
        assertTrue(permissions.hasUserPermission(page, 10, VIEW));
        assertTrue(permissions.hasUserPermission(page, 10, EDIT));
        assertFalse(permissions.hasUserPermission(page, 11, VIEW));
        jdbc.update("DELETE FROM group_member WHERE group_id = 20 AND member_id = 10");
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
    }

    @Test
    void explicitPublicReadGrantRemainsReadableWithoutGrantingEdit() {
        grant(PagePermission.RoleType.GUEST, null, VIEW);
        assertTrue(permissions.hasUserPermission(page, null, VIEW));
        assertTrue(permissions.hasUserPermission(page, 10, VIEW));
        assertFalse(permissions.hasUserPermission(page, null, EDIT));
        assertFalse(permissions.hasUserPermission(otherPage, null, VIEW));
    }

    @Test
    void administratorCanReadAndEditWithoutExplicitGrant() {
        assertTrue(permissions.hasUserPermission(page, 12, VIEW));
        assertTrue(permissions.hasUserPermission(page, 12, EDIT));
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
    }

    @Test
    void updateCannotChangePermissionBelongingToAnotherPage() {
        grant(PagePermission.RoleType.USER, 10, VIEW);
        PagePermission existing = permissions.listPermissionsByPageId(page).getFirst();
        PagePermission update = PagePermission.builder().id(existing.getId()).permissionLevel(EDIT)
                .changedBy(12).changeDate(LocalDateTime.now()).build();
        assertThrows(org.springframework.dao.EmptyResultDataAccessException.class, () -> permissions.updatePermissionForPage(otherPage, update));
        assertEquals(VIEW, permissions.listPermissionsByPageId(page).getFirst().getPermissionLevel());
        permissions.updatePermissionForPage(page, update);
        assertTrue(permissions.hasUserPermission(page, 10, EDIT));
    }

    @Test
    void deleteCannotRemovePermissionBelongingToAnotherPage() {
        grant(PagePermission.RoleType.USER, 10, VIEW);
        int id = permissions.listPermissionsByPageId(page).getFirst().getId();
        assertThrows(org.springframework.dao.EmptyResultDataAccessException.class, () -> permissions.deletePermissionForPage(otherPage, id));
        assertTrue(permissions.hasUserPermission(page, 10, VIEW));
        permissions.deletePermissionForPage(page, id);
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
    }

    @Test
    void newChildAndGrandchildTrackParentRevocationWithoutCreatorBypass() {
        grant(PagePermission.RoleType.USER, 10, EDIT);
        jdbc.update("UPDATE page SET parent = 100 WHERE id = 101");
        permissions.createDefaultPermissions(otherPage, 10);
        jdbc.update("""
                INSERT INTO page (id, parent, name, create_date, change_date)
                VALUES (102, 101, 'grandchild', NOW(), NOW())
                """);
        PageId grandchild = new PageId(102);
        permissions.createDefaultPermissions(grandchild, 10);
        assertTrue(permissions.isInheriting(otherPage));
        assertTrue(permissions.hasUserPermission(grandchild, 10, EDIT));
        assertTrue(permissions.listPermissionsByPageId(otherPage).isEmpty());
        assertFalse(permissions.hasUserPermission(grandchild, null, VIEW));
        jdbc.update("DELETE FROM page_permission WHERE page_id = 100");
        assertFalse(permissions.hasUserPermission(otherPage, 10, VIEW));
        assertFalse(permissions.hasUserPermission(grandchild, 10, VIEW));
    }

    @Test
    void localOverrideIsExplicitAndReenablingInheritanceRemovesIt() {
        grant(PagePermission.RoleType.USER, 10, VIEW);
        jdbc.update("UPDATE page SET parent = 100 WHERE id = 101");
        permissions.createDefaultPermissions(otherPage, 10);
        permissions.setInheriting(otherPage, false, 12);
        assertFalse(permissions.isInheriting(otherPage));
        assertTrue(permissions.hasUserPermission(otherPage, 10, VIEW));
        jdbc.update("DELETE FROM page_permission WHERE page_id = 100");
        assertTrue(permissions.hasUserPermission(otherPage, 10, VIEW));
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
        permissions.setInheriting(otherPage, true, 12);
        assertFalse(permissions.hasUserPermission(otherPage, 10, VIEW));
        assertTrue(permissions.listPermissionsByPageId(otherPage).isEmpty());
    }

    @Test
    void inheritedPermissionsCannotBeChangedThroughLocalGrantEndpoints() {
        grant(PagePermission.RoleType.USER, 10, VIEW);
        jdbc.update("UPDATE page SET parent = 100 WHERE id = 101");
        permissions.createDefaultPermissions(otherPage, 10);
        PagePermission permission = permissions.listPermissionsByPageId(page).getFirst();
        permission.setPageId(otherPage);
        assertThrows(IllegalStateException.class, () -> permissions.createPermission(permission));
        assertThrows(IllegalStateException.class, () -> permissions.updatePermissionForPage(otherPage, permission));
        assertThrows(IllegalStateException.class, () -> permissions.deletePermissionForPage(otherPage, permission.getId()));
        assertTrue(permissions.hasUserPermission(otherPage, 10, VIEW));
    }

    @Test
    void brokenAndCyclicInheritanceFailsClosed() {
        grant(PagePermission.RoleType.GUEST, null, VIEW);
        jdbc.update("UPDATE page SET parent = 101, inherit_permissions = TRUE WHERE id = 100");
        jdbc.update("UPDATE page SET parent = 100, inherit_permissions = TRUE WHERE id = 101");
        assertNull(permissions.permissionSource(page));
        assertFalse(permissions.hasUserPermission(page, null, VIEW));
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
        jdbc.update("UPDATE page SET parent = 999 WHERE id = 101");
        assertFalse(permissions.hasUserPermission(page, null, VIEW));
        assertThrows(IllegalStateException.class, () -> permissions.setInheriting(page, false, 12));
    }

    @Test
    void rootMayInheritFromItsSpaceAndInactiveAccountsCannotUseGrants() {
        grant(PagePermission.RoleType.USER, 10, EDIT);
        permissions.setInheriting(page, true, 12);
        assertTrue(permissions.inheritsFromSpace(page));
        assertTrue(permissions.listPermissionsByPageId(page).isEmpty());
        assertTrue(permissions.hasUserPermission(page, 10, EDIT), "the default space lets signed-in users edit");
        assertFalse(permissions.hasUserPermission(page, null, EDIT));
        permissions.setInheriting(page, false, 12);
        assertFalse(permissions.inheritsFromSpace(page));
        grant(PagePermission.RoleType.USER, 10, EDIT);
        jdbc.update("UPDATE user SET active = FALSE WHERE id = 10");
        assertFalse(permissions.hasUserPermission(page, 10, VIEW));
        assertFalse(permissions.hasUserPermission(page, 999, VIEW));
    }

    @Test
    void authenticatedRootInheritsTheSpaceGrantsAndUsesSessionAuditFields() {
        creationContext(UserDetails.Role.USER, false, mock(PageLabelDao.class)).run(context -> {
            PageDto dto = PageDto.builder().id(999).createdBy(11).changedBy(11).parent(0).name("shared").content("text").build();
            int id = context.getBean(PageCreationService.class).create(dto, List.of());
            assertNotEquals(999, id);
            assertEquals(10, jdbc.queryForObject("SELECT created_by FROM page WHERE id = ?", Integer.class, id));
            assertEquals(10, jdbc.queryForObject("SELECT changed_by FROM page WHERE id = ?", Integer.class, id));
            assertEquals(1, jdbc.queryForObject("SELECT space_id FROM page WHERE id = ?", Integer.class, id));
            // The default space lets guests read and signed-in users edit; the new root inherits that.
            assertTrue(permissions.isInheriting(new PageId(id)));
            assertTrue(permissions.inheritsFromSpace(new PageId(id)));
            assertTrue(permissions.hasUserPermission(new PageId(id), 10, EDIT));
            assertTrue(permissions.hasUserPermission(new PageId(id), 11, EDIT));
            assertTrue(permissions.hasUserPermission(new PageId(id), 12, EDIT));
            assertTrue(permissions.hasUserPermission(new PageId(id), null, VIEW));
            assertFalse(permissions.hasUserPermission(new PageId(id), null, EDIT));
            jdbc.update("DELETE FROM space_permission WHERE role_type = 'guest'");
            assertFalse(permissions.hasUserPermission(new PageId(id), null, VIEW));
        });
    }

    @Test
    void guestRootCreationNeedsTheEditLevelOnTheSpace() {
        creationContext(UserDetails.Role.GUEST, false, mock(PageLabelDao.class)).run(context -> {
            assertThrows(ResponseStatusException.class, () -> context.getBean(PageCreationService.class)
                    .create(PageDto.builder().name("blocked").build(), List.of()));
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM page", Integer.class));
        });
        creationContext(UserDetails.Role.GUEST, true, mock(PageLabelDao.class)).run(context -> {
            int id = context.getBean(PageCreationService.class).create(
                    PageDto.builder().createdBy(12).name("public").content("text").build(), List.of());
            assertNull(jdbc.queryForObject("SELECT created_by FROM page WHERE id = ?", Integer.class, id));
            assertTrue(permissions.hasUserPermission(new PageId(id), null, VIEW));
            assertTrue(permissions.hasUserPermission(new PageId(id), null, EDIT), "space edit lets guests edit inheriting roots");
        });
    }

    @Test
    void guestChildCreationNeedsEditAndInheritsSubsequentChanges() {
        grant(PagePermission.RoleType.GUEST, null, VIEW);
        creationContext(UserDetails.Role.GUEST, false, mock(PageLabelDao.class)).run(context -> {
            var service = context.getBean(PageCreationService.class);
            assertThrows(ResponseStatusException.class, () -> service.create(
                    PageDto.builder().parent(100).name("blocked").build(), List.of()));
            jdbc.update("UPDATE page_permission SET permission_level = 'edit' WHERE page_id = 100");
            int id = service.create(PageDto.builder().parent(100).name("inherited").content("text").build(), List.of());
            assertTrue(permissions.isInheriting(new PageId(id)));
            assertTrue(permissions.hasUserPermission(new PageId(id), null, VIEW));
            jdbc.update("DELETE FROM page_permission WHERE page_id = 100");
            assertFalse(permissions.hasUserPermission(new PageId(id), null, VIEW));
        });
    }

    @Test
    void creationFailureRollsBackPageAndGrants() {
        PageLabelDao labels = mock(PageLabelDao.class);
        doThrow(new DataIntegrityViolationException("test failure")).when(labels).setForPage(any(), any());
        creationContext(UserDetails.Role.USER, false, labels).run(context -> {
            assertThrows(DataIntegrityViolationException.class, () -> context.getBean(PageCreationService.class)
                    .create(PageDto.builder().name("rolled back").content("text").build(), List.of("label")));
            assertEquals(2, jdbc.queryForObject("SELECT COUNT(*) FROM page", Integer.class));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM page_permission", Integer.class));
        });
    }

    @Configuration(proxyBeanMethods = false)
    @EnableTransactionManagement
    static class Transactions {}

    @Test
    void visibleQueryMatchesIndividualPermissionsIncludingBrokenInheritanceAndInactiveUsers() {
        grant(PagePermission.RoleType.USER, 10, NONE);
        grant(PagePermission.RoleType.GROUP, 20, EDIT);
        jdbc.update("INSERT INTO group_member (group_id, member_id, member_type) VALUES (20, 10, 'user')");
        jdbc.update("INSERT INTO page_permission (page_id, role_type, permission_level, create_date, change_date) VALUES (101, 'guest', 'view', NOW(), NOW())");
        insertPage(102, 100, true, false);
        insertPage(103, 102, true, false);
        insertPage(104, 101, false, false);
        insertPage(105, 100, false, false);
        insertPage(110, 111, true, false);
        insertPage(111, 110, true, false);
        insertPage(120, 0, false, true);
        insertPage(121, 120, true, false);
        insertPage(130, 999, true, false);
        jdbc.update("UPDATE user SET active = FALSE WHERE id = 11");
        var dao = new PageImpl(mock(FileDao.class), JdbcClient.create(dataSource), new PageLinkIndex(JdbcClient.create(dataSource)));
        var ids = jdbc.queryForList("SELECT id FROM page ORDER BY id", Integer.class);
        for (Integer viewer : java.util.Arrays.asList(null, 10, 11, 12, 999)) {
            var expected = ids.stream().filter(id -> permissions.hasUserPermission(new PageId(id), viewer, VIEW)).toList();
            var actual = dao.listVisiblePages(org.knowledgeroot.app.page.domain.PageFilter.builder().limit(100).build(), viewer);
            assertEquals(expected, actual.stream().map(p -> p.getPageId().value()).toList(), "viewer=" + viewer);
        }
        jdbc.update("DELETE FROM group_member WHERE member_id = 10");
        assertEquals(List.of(101), dao.listVisiblePages(new org.knowledgeroot.app.page.domain.PageFilter(), 10)
                .stream().map(p -> p.getPageId().value()).toList());
    }

    @Test
    void contentFilterAndPaginationApplyAfterPermissionsAndHidePrivateParent() {
        insertPage(102, 100, false, false);
        insertPage(103, 100, false, false);
        jdbc.update("UPDATE page SET content = 'a 100%_match b' WHERE id IN (100, 102, 103)");
        jdbc.update("INSERT INTO page_permission (page_id, role_type, permission_level, create_date, change_date) VALUES (102, 'guest', 'view', NOW(), NOW()), (103, 'guest', 'view', NOW(), NOW())");
        var files = mock(FileDao.class);
        var client = spy(JdbcClient.create(dataSource));
        var dao = new PageImpl(files, client, new PageLinkIndex(client));
        var filter = org.knowledgeroot.app.page.domain.PageFilter.builder().content("100%_match").start(1).limit(1).build();
        var result = dao.listVisiblePages(filter, null);
        assertEquals(1, result.size());
        assertEquals(103, result.getFirst().getPageId().value());
        assertNull(result.getFirst().getParent());
        verify(client, times(1)).sql(anyString());
        verifyNoInteractions(files);
        assertEquals(3, dao.listPages(org.knowledgeroot.app.page.domain.PageFilter.builder().content("100%_match").build()).size());
        assertTrue(dao.listVisiblePages(org.knowledgeroot.app.page.domain.PageFilter.builder().content("100X_match").build(), null).isEmpty());
    }

    @Test
    void boundedSearchOnFiveThousandPagesFindsLateReadableResults() {
        var rows = java.util.stream.IntStream.range(1000, 6000).mapToObj(id -> new Object[]{id, "needle " + id}).toList();
        jdbc.batchUpdate("INSERT INTO page (id, name, content, active, create_date, change_date) VALUES (?, ?, 'body', TRUE, NOW(), NOW())", rows);
        jdbc.update("INSERT INTO page_permission (page_id, role_type, permission_level, create_date, change_date) SELECT id, 'guest', 'view', NOW(), NOW() FROM page WHERE id >= 5980");
        awaitFullTextIndex("needle", rows.size());
        var client = spy(JdbcClient.create(dataSource));
        var dao = new PageImpl(mock(FileDao.class), client, new PageLinkIndex(client));
        long begin = System.nanoTime();
        var result = dao.listVisiblePages(org.knowledgeroot.app.page.domain.PageFilter.builder().query("needle").start(5).limit(10).build(), null);
        System.out.println("R10 search: 5000 pages, one query, " + ((System.nanoTime() - begin) / 1_000_000) + " ms");
        // Ranked search (R68): equal hits come newest first, so the window runs from the highest id down.
        assertEquals(java.util.stream.IntStream.range(5985, 5995).boxed().sorted(java.util.Comparator.reverseOrder()).toList(), result.stream().map(p -> p.getPageId().value()).toList());
        verify(client, times(1)).sql(anyString());
    }

    /**
     * InnoDB can lag behind a large batch insert before the full-text index finds the new rows; the search
     * then falls back to the substring query and runs twice. Wait until the index sees them, so the test
     * counts the queries of the search and not the state of the index.
     */
    private void awaitFullTextIndex(String word, int expected) {
        long deadline = System.nanoTime() + java.util.concurrent.TimeUnit.SECONDS.toNanos(30);
        while (true) {
            Integer found = jdbc.queryForObject(
                    "SELECT COUNT(*) FROM page WHERE MATCH(name, content) AGAINST(? IN BOOLEAN MODE)", Integer.class, word);
            if (found != null && found >= expected) return;
            if (System.nanoTime() > deadline) fail("full-text index found " + found + " of " + expected + " rows for '" + word + "'");
            try {
                Thread.sleep(100);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                throw new IllegalStateException(e);
            }
        }
    }

    private void insertPage(int id, int parent, boolean inherit, boolean deleted) {
        jdbc.update("INSERT INTO page (id, parent, name, inherit_permissions, deleted, create_date, change_date) VALUES (?, ?, 'fixture', ?, ?, NOW(), NOW())",
                id, parent, inherit, deleted);
    }

    @Test
    void labelFailureRollsBackContentAuditAndLabelReplacement() {
        PageLabelImpl labels = spy(new PageLabelImpl(JdbcClient.create(dataSource)));
        labels.setForPage(page, List.of("original"));
        var before = jdbc.queryForMap("SELECT * FROM page WHERE id = 100");
        doAnswer(call -> {
            call.callRealMethod();
            throw new DataIntegrityViolationException("failure after replacing labels");
        }).when(labels).setForPage(page, List.of("replacement"));
        editingContext(UserDetails.Role.ADMIN, labels).run(context -> {
            assertThrows(DataIntegrityViolationException.class, () -> context.getBean(PageEditingService.class)
                    .edit(page, editDto(), List.of("replacement"), Map.of(), List.of(), List.of()));
            assertEquals(before, jdbc.queryForMap("SELECT * FROM page WHERE id = 100"));
            assertEquals(List.of("original"), labels.listForPage(page));
            assertEquals(0, jdbc.queryForObject("SELECT COUNT(*) FROM tag WHERE name = 'replacement'", Integer.class));
        });
    }

    @Test
    void latePermissionFailureRollsBackContentLabelsAndEveryGrantChange() {
        var labels = new PageLabelImpl(JdbcClient.create(dataSource));
        labels.setForPage(page, List.of("original"));
        grant(PagePermission.RoleType.USER, 10, VIEW);
        grant(PagePermission.RoleType.GROUP, 20, VIEW);
        var grants = permissions.listPermissionsByPageId(page);
        int updated = grants.get(0).getId();
        int deleted = grants.get(1).getId();
        var before = jdbc.queryForList("SELECT * FROM page_permission ORDER BY id");
        editingContext(UserDetails.Role.ADMIN, labels).run(context -> {
            assertThrows(ResponseStatusException.class, () -> context.getBean(PageEditingService.class).edit(
                    page, editDto(), List.of("replacement"), Map.of("" + updated, "edit"), List.of("" + deleted),
                    List.of(Map.of("roleType", "guest", "permissionLevel", "view"),
                            Map.of("roleType", "guest", "permissionLevel", "invalid"))));
            assertEquals("protected", jdbc.queryForObject("SELECT name FROM page WHERE id = 100", String.class));
            assertEquals(List.of("original"), labels.listForPage(page));
            assertEquals(before, jdbc.queryForList("SELECT * FROM page_permission ORDER BY id"));
        });
    }

    @Test
    void foreignPermissionIdRollsBackEditorSubmission() {
        var labels = new PageLabelImpl(JdbcClient.create(dataSource));
        editingContext(UserDetails.Role.ADMIN, labels).run(context -> {
            assertThrows(org.springframework.dao.EmptyResultDataAccessException.class, () -> context.getBean(PageEditingService.class)
                    .edit(page, editDto(), List.of("replacement"), Map.of("99999", "edit"), List.of(), List.of()));
            assertEquals("protected", jdbc.queryForObject("SELECT name FROM page WHERE id = 100", String.class));
            assertTrue(labels.listForPage(page).isEmpty());
        });
    }

    @Test
    void successfulEditCommitsTogetherAndPreservesCreationAndScheduling() {
        var labels = new PageLabelImpl(JdbcClient.create(dataSource));
        jdbc.update("UPDATE page SET time_start = '2026-01-02 03:04:05', active = FALSE WHERE id = 100");
        var original = jdbc.queryForMap("SELECT created_by, create_date, time_start, active FROM page WHERE id = 100");
        editingContext(UserDetails.Role.ADMIN, labels).run(context -> {
            context.getBean(PageEditingService.class).edit(page, editDto(), List.of("replacement"), Map.of(), List.of(),
                    List.of(Map.of("roleType", "guest", "permissionLevel", "view")));
            assertEquals("updated", jdbc.queryForObject("SELECT name FROM page WHERE id = 100", String.class));
            assertEquals(12, jdbc.queryForObject("SELECT changed_by FROM page WHERE id = 100", Integer.class));
            assertEquals(original, jdbc.queryForMap("SELECT created_by, create_date, time_start, active FROM page WHERE id = 100"));
            assertEquals(List.of("replacement"), labels.listForPage(page));
            var grant = permissions.listPermissionsByPageId(page).getFirst();
            assertEquals(12, grant.getCreatedBy());
            assertEquals(12, grant.getChangedBy());
        });
    }

    @Test
    void guestEditAndRestUpdateUseActualAuditIdentity() {
        var labels = new PageLabelImpl(JdbcClient.create(dataSource));
        grant(PagePermission.RoleType.GUEST, null, EDIT);
        editingContext(UserDetails.Role.GUEST, labels).run(context -> {
            context.getBean(PageEditingService.class).edit(page, editDto(), List.of(), Map.of(), List.of(), List.of());
            assertNull(jdbc.queryForObject("SELECT changed_by FROM page WHERE id = 100", Integer.class));
        });
        editingContext(UserDetails.Role.USER, labels).run(context -> {
            var result = context.getBean(PageEditingService.class).update(page, editDto());
            assertEquals(10, result.getChangedBy());
            assertEquals(12, result.getCreatedBy());
            assertEquals(10, jdbc.queryForObject("SELECT changed_by FROM page WHERE id = 100", Integer.class));
        });
    }

    private PageDto editDto() {
        return PageDto.builder().id(999).name("updated").content("<p>new text</p>")
                .revision(jdbc.queryForObject("SELECT revision FROM page WHERE id = 100", Long.class))
                .createdBy(999).changedBy(999).active(true).deleted(false).build();
    }

    private ApplicationContextRunner editingContext(UserDetails.Role role, PageLabelDao labels) {
        UserContext users = mock(UserContext.class);
        when(users.getUserContext()).thenReturn(UserDetails.builder()
                .userId(role == UserDetails.Role.ADMIN ? "12" : "10").role(role).build());
        return new ApplicationContextRunner().withUserConfiguration(Transactions.class)
                .withBean("transactionManager", DataSourceTransactionManager.class, () -> new DataSourceTransactionManager(dataSource))
                .withBean(PageEditingService.class, () -> new PageEditingService(
                        new PageImpl(mock(FileDao.class), JdbcClient.create(dataSource), new PageLinkIndex(JdbcClient.create(dataSource))), permissions, labels, users,
                        new PageDraftImpl(JdbcClient.create(dataSource)), event -> { }, new PageTrashImpl(JdbcClient.create(dataSource))));
    }

    /** {@code guestMayEditSpace} raises the default space's guest grant from view to edit, the new way to allow guest root pages. */
    private ApplicationContextRunner creationContext(UserDetails.Role role, boolean guestMayEditSpace, PageLabelDao labels) {
        UserContext users = mock(UserContext.class);
        when(users.getUserContext()).thenReturn(UserDetails.builder().userId("10").login("reader").role(role).build());
        jdbc.update("UPDATE space_permission SET permission_level = ? WHERE space_id = 1 AND role_type = 'guest'",
                guestMayEditSpace ? "edit" : "view");
        var client = JdbcClient.create(dataSource);
        var pages = new PageImpl(mock(FileDao.class), client, new PageLinkIndex(client));
        var spaces = new SpaceService(new SpaceRepository(client), pages, permissions, users,
                mock(org.knowledgeroot.app.security.user.domain.UserDao.class), mock(org.knowledgeroot.app.security.user.domain.GroupDao.class));
        return new ApplicationContextRunner().withUserConfiguration(Transactions.class)
                .withBean("transactionManager", DataSourceTransactionManager.class, () -> new DataSourceTransactionManager(dataSource))
                .withBean(PageCreationService.class, () -> new PageCreationService(pages, permissions, labels, users, spaces, event -> {}));
    }

    private void grant(PagePermission.RoleType type, Integer roleId, PagePermission.PermissionLevel level) {
        LocalDateTime now = LocalDateTime.now();
        permissions.createPermission(PagePermission.builder().pageId(page).roleType(type).roleId(roleId)
                .permissionLevel(level).createdBy(12).changedBy(12).createDate(now).changeDate(now).build());
    }
}
