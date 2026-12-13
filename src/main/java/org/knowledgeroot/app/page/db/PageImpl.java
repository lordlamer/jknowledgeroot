package org.knowledgeroot.app.page.db;

import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.file.domain.FileDao;
import org.knowledgeroot.app.file.domain.FileFilter;
import org.knowledgeroot.app.page.domain.Page;
import org.knowledgeroot.app.page.domain.PageDao;
import org.knowledgeroot.app.page.domain.PageFilter;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PageRevision;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.util.Assert;

import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.*;

@Service
@Transactional
@RequiredArgsConstructor
public class PageImpl implements PageDao {
    private final FileDao fileImpl;
    private final JdbcClient jdbcClient;
    private final PageLinkIndex links;

    @Override
    public List<Page> listNavigationPages(int spaceId, int parent, int after, Integer viewer) {
        org.knowledgeroot.app.util.RequestValidation.require(parent >= 0 && after >= 0);
        if (parent == 0) return navigationPages("space_id = :space AND parent = 0 AND id > :after ORDER BY id LIMIT 51",
                Map.of("space", spaceId, "after", after), viewer);
        return navigationPages("parent = :parent AND id > :after ORDER BY id LIMIT 51",
                Map.of("parent", parent, "after", after), viewer);
    }

    @Override
    public Optional<Page> findNavigationPage(PageId id, Integer viewer) {
        return navigationPages("id = :id LIMIT 1", Map.of("id", id.value()), viewer).stream().findFirst();
    }

    @Override
    public java.util.Set<Integer> parentsWithVisibleChildren(java.util.Collection<Integer> parents, Integer viewer) {
        if (parents.isEmpty()) return java.util.Set.of();
        Map<String, Object> params = new HashMap<>();
        params.put("viewer", viewer);
        params.put("parents", parents);
        return new java.util.HashSet<>(jdbcClient.sql(ReadablePagesSql.CTE + """
                SELECT DISTINCT parent FROM page WHERE parent IN (:parents) AND id IN (SELECT id FROM readable_pages)
                """).params(params).query(Integer.class).list());
    }

    @Override
    public List<Page> listReadablePagesOfSpace(int spaceId, Integer viewer, int limit) {
        org.knowledgeroot.app.util.RequestValidation.require(limit > 0);
        Map<String, Object> params = new HashMap<>();
        params.put("viewer", viewer);
        params.put("space", spaceId);
        params.put("limit", limit);
        return jdbcClient.sql(ReadablePagesSql.CTE + """
                SELECT id, parent, name FROM page
                WHERE space_id = :space AND id IN (SELECT id FROM readable_pages) ORDER BY id LIMIT :limit
                """).params(params).query((rs, row) -> Page.builder().pageId(new PageId(rs.getInt("id")))
                .parent(rs.getInt("parent")).name(rs.getString("name")).spaceId(spaceId).build()).list();
    }

    private List<Page> navigationPages(String condition, Map<String, Object> arguments, Integer viewer) {
        Map<String, Object> params = new HashMap<>(arguments);
        params.put("viewer", viewer);
        return jdbcClient.sql(ReadablePagesSql.CTE + """
                SELECT id, name, revision, space_id, published,
                    CASE WHEN parent = 0 OR parent IN (SELECT id FROM readable_pages) THEN parent ELSE NULL END AS parent
                FROM page WHERE id IN (SELECT id FROM readable_pages) AND
                """ + condition).params(params).query((rs, row) -> Page.builder()
                .pageId(new PageId(rs.getInt("id"))).name(rs.getString("name")).spaceId(rs.getInt("space_id"))
                .revision(rs.getLong("revision")).parent(rs.getObject("parent", Integer.class))
                .published(rs.getBoolean("published")).build()).list();
    }

    /**
     * find pages
     *
     * @param pageFilter
     * @return
     */
    @Override
    public List<Page> listPages(PageFilter pageFilter) {
        return search(pageFilter, null, false);
    }

    @Override
    public List<Page> listVisiblePages(PageFilter pageFilter, Integer viewer) {
        pageFilter.setStart(org.knowledgeroot.app.util.RequestValidation.start(pageFilter.getStart()));
        if (pageFilter.getLimit() == null) pageFilter.setLimit(50);
        org.knowledgeroot.app.util.RequestValidation.require(pageFilter.getLimit() > 0 && pageFilter.getLimit() <= 101);
        return search(pageFilter, viewer, true);
    }

    /**
     * Label hits and attachment hits as sets the database materialises once per query (R68); correlated
     * subqueries per candidate row or an IN (... UNION ...) made the ranking orders of magnitude slower.
     */
    private static final String FULLTEXT_JOIN = """
            LEFT JOIN (SELECT DISTINCT tc.page_id FROM tag_content tc JOIN tag t ON t.id = tc.tag_id
                       WHERE MATCH(t.name) AGAINST(:fulltext IN BOOLEAN MODE)) label_hit ON label_hit.page_id = page.id
            LEFT JOIN (SELECT f.page_id, MIN(f.id) AS file_id FROM file f JOIN file_text ft ON ft.file_id = f.id
                       WHERE f.deleted = 0 AND MATCH(ft.text) AGAINST(:fulltext IN BOOLEAN MODE) GROUP BY f.page_id) search_hit
                   ON search_hit.page_id = page.id""";
    /** A page matches in title or content, in a label, or in the text of an attachment. */
    private static final String FULLTEXT_MATCH = "(MATCH(name, content) AGAINST(:fulltext IN BOOLEAN MODE) OR label_hit.page_id IS NOT NULL OR search_hit.file_id IS NOT NULL)";
    /**
     * Ranking tiers: a title hit, a label hit, a content hit, a hit only in an attachment; newest change first within a
     * tier. Boolean tiers rather than InnoDB relevance values, whose weights can differ between rows right after bulk
     * inserts and would make the order and the pagination unstable.
     */
    private static final String FULLTEXT_SCORE = "(MATCH(name) AGAINST(:fulltext IN BOOLEAN MODE) > 0) DESC, "
            + "(label_hit.page_id IS NOT NULL) DESC, "
            + "(MATCH(name, content) AGAINST(:fulltext IN BOOLEAN MODE) > 0) DESC, "
            + "(search_hit.file_id IS NOT NULL) DESC";
    private static final String FULLTEXT_ATTACHMENT = "search_hit.file_id AS search_attachment_id, (SELECT f.name FROM file f WHERE f.id = search_hit.file_id) AS search_attachment";

    /**
     * A query runs against the full-text indexes first, ranked by title, labels, content and attachments;
     * when that finds nothing (short words, stop words, parts of words) the substring search of old answers.
     */
    private List<Page> search(PageFilter pageFilter, Integer viewer, boolean visibleOnly) {
        String fullText = pageFilter.getQuery() == null ? null : SearchTerms.booleanQuery(pageFilter.getQuery());
        if (fullText != null) {
            List<Page> ranked = queryPages(pageFilter, viewer, visibleOnly, fullText);
            if (!ranked.isEmpty()) return ranked;
        }
        return queryPages(pageFilter, viewer, visibleOnly, null);
    }

    private List<Page> queryPages(PageFilter pageFilter, Integer viewer, boolean visibleOnly, String fullText) {
        StringBuilder sql = new StringBuilder(visibleOnly ? ReadablePagesSql.CTE : "");
        sql.append("""
                SELECT 
                    id as pageId,
                    revision,
                    space_id,
                    %s,
                    name,
                    content,
                    time_start,
                    time_end,
                    active,
                    created_by,
                    create_date,
                    changed_by,
                    change_date,
                    active,
                    deleted,
                    published,
                    %s
                FROM
                    page %s
        """.formatted(visibleOnly
                ? "CASE WHEN parent = 0 OR parent IN (SELECT id FROM readable_pages) THEN parent ELSE NULL END AS parent"
                : "parent",
                fullText != null ? FULLTEXT_ATTACHMENT : "NULL AS search_attachment_id, NULL AS search_attachment",
                fullText != null ? FULLTEXT_JOIN : ""));

        Map<String, Object> params = new HashMap<>();
        Map<String, String> sqlParams = new LinkedHashMap<>();
        if (visibleOnly) {
            params.put("viewer", viewer);
            sqlParams.put("visible", "id IN (SELECT id FROM readable_pages)");
        }
        if (pageFilter.getQuery() != null && fullText != null) {
            sqlParams.put("query", FULLTEXT_MATCH);
            params.put("fulltext", fullText);
        } else if (pageFilter.getQuery() != null) {
            sqlParams.put("query", "(name LIKE :query ESCAPE '!' OR content LIKE :query ESCAPE '!')");
            params.put("query", literalPattern(pageFilter.getQuery()));
        }

        if (pageFilter.getId() != null) {
            sqlParams.put("id", "id = :id");
            params.put("id", pageFilter.getId());
        }

        if (pageFilter.getSpaceId() != null) {
            sqlParams.put("space", "space_id = :space");
            params.put("space", pageFilter.getSpaceId());
        }

        if (pageFilter.getParent() != null) {
            sqlParams.put("parent", "parent = :parent");
            params.put("parent", pageFilter.getParent());
        }

        if (pageFilter.getName() != null) {
            sqlParams.put("name", "name like :name ESCAPE '!'");
            params.put("name", literalPattern(pageFilter.getName()));
        }

        if (pageFilter.getContent() != null) {
            sqlParams.put("content", "content like :content ESCAPE '!'");
            params.put("content", literalPattern(pageFilter.getContent()));
        }

        if (pageFilter.getTimeStartBegin() != null) {
            sqlParams.put("time_start_begin", "time_start >= :time_start_begin");
            params.put("time_start_begin", pageFilter.getTimeStartBegin());
        }

        if (pageFilter.getTimeStartEnd() != null) {
            sqlParams.put("time_start_end", "time_start <= :time_start_end");
            params.put("time_start_end", pageFilter.getTimeStartEnd());
        }

        if (pageFilter.getTimeEndBegin() != null) {
            sqlParams.put("time_end_begin", "time_end >= :time_end_begin");
            params.put("time_end_begin", pageFilter.getTimeEndBegin());
        }

        if (pageFilter.getTimeEndEnd() != null) {
            sqlParams.put("time_end_end", "time_end <= :time_end_end");
            params.put("time_end_end", pageFilter.getTimeEndEnd());
        }

        if (pageFilter.getActive() != null) {
            sqlParams.put("active", "active = :active");
            params.put("active", pageFilter.getActive());
        }

        if (pageFilter.getCreatedBy() != null) {
            sqlParams.put("created_by", "created_by = :created_by");
            params.put("created_by", pageFilter.getCreatedBy());
        }

        if (pageFilter.getCreateDateBegin() != null) {
            sqlParams.put("create_date_begin", "create_date >= :create_date_begin");
            params.put("create_date_begin", pageFilter.getCreateDateBegin());
        }

        if (pageFilter.getCreateDateEnd() != null) {
            sqlParams.put("create_date_end", "create_date <= :create_date_end");
            params.put("create_date_end", pageFilter.getCreateDateEnd());
        }

        if (pageFilter.getChangedBy() != null) {
            sqlParams.put("changed_by", "changed_by = :changed_by");
            params.put("changed_by", pageFilter.getChangedBy());
        }

        if (pageFilter.getChangeDateBegin() != null) {
            sqlParams.put("change_date_begin", "change_date >= :change_date_begin");
            params.put("change_date_begin", pageFilter.getChangeDateBegin());
        }

        if (pageFilter.getChangeDateEnd() != null) {
            sqlParams.put("change_date_end", "change_date <= :change_date_end");
            params.put("change_date_end", pageFilter.getChangeDateEnd());
        }

        if (pageFilter.getDeleted() != null) {
            sqlParams.put("deleted", "deleted = :deleted");
            params.put("deleted", pageFilter.getDeleted());
        }

        if (pageFilter.getLabel() != null) {
            sqlParams.put("label", "id IN (SELECT tc.page_id FROM tag_content tc JOIN tag t ON t.id = tc.tag_id WHERE t.name = :label)");
            params.put("label", pageFilter.getLabel());
        }

        if (!sqlParams.isEmpty()) sql.append(" WHERE ").append(String.join(" AND ", sqlParams.values()));
        if (fullText != null) sql.append(" ORDER BY ").append(FULLTEXT_SCORE).append(", change_date DESC, id DESC");
        // The substring fallback of a search keeps the order of the ranked search (newest first), so a window that
        // falls back (an index not yet synced after a bulk insert, a word too short) does not flip its order.
        else sql.append(Boolean.TRUE.equals(pageFilter.getNewestFirst()) || pageFilter.getQuery() != null
                ? " ORDER BY change_date DESC, id DESC" : " ORDER BY id ASC");

        if(pageFilter.getLimit() != null && pageFilter.getStart() != null) {
            params.put("limit", pageFilter.getLimit());
            params.put("start", pageFilter.getStart());
            sql.append(" LIMIT :start, :limit");
        } else if(pageFilter.getLimit() != null) {
            params.put("limit", pageFilter.getLimit());
            sql.append(" LIMIT :limit");
        } else if(pageFilter.getStart() != null) {
            params.put("start", pageFilter.getStart());
            sql.append(" LIMIT :start, 18446744073709551615");
        }

        List<Page> pages = jdbcClient.sql(sql.toString())
                .params(params)
                .query(
                        (rs, rowNum) -> {
                            // Sichere Umwandlung von Timestamp zu LocalDateTime mit Null-Prüfung
                            LocalDateTime timeStart = null;
                            LocalDateTime timeEnd = null;
                            LocalDateTime createDate = null;
                            LocalDateTime changeDate = null;

                            Timestamp timestampTimeStart = rs.getTimestamp("time_start");
                            if (timestampTimeStart != null) {
                                timeStart = timestampTimeStart.toLocalDateTime();
                            }

                            Timestamp timestampTimeEnd = rs.getTimestamp("time_end");
                            if (timestampTimeEnd != null) {
                                timeEnd = timestampTimeEnd.toLocalDateTime();
                            }

                            Timestamp timestampCreateDate = rs.getTimestamp("create_date");
                            if (timestampCreateDate != null) {
                                createDate = timestampCreateDate.toLocalDateTime();
                            }

                            Timestamp timestampChangeDate = rs.getTimestamp("change_date");
                            if (timestampChangeDate != null) {
                                changeDate = timestampChangeDate.toLocalDateTime();
                            }

                            return Page.builder()
                                    .pageId(new PageId(rs.getInt("pageId")))
                                    .revision(rs.getLong("revision"))
                                    .searchAttachmentId(rs.getObject("search_attachment_id", Integer.class))
                                    .searchAttachment(rs.getString("search_attachment"))
                                    .searchAttachmentId(rs.getObject("search_attachment_id", Integer.class))
                                    .searchAttachment(rs.getString("search_attachment"))
                                    .spaceId(rs.getInt("space_id"))
                                    .parent(rs.getObject("parent", Integer.class))
                                    .name(rs.getString("name"))
                                    .content(rs.getString("content"))
                                    .timeStart(timeStart)
                                    .timeEnd(timeEnd)
                                    .active(rs.getBoolean("active"))
                                    .createdBy(rs.getObject("created_by") != null ? rs.getInt("created_by") : null)
                                    .createDate(createDate)
                                    .changedBy(rs.getObject("changed_by") != null ? rs.getInt("changed_by") : null)
                                    .changeDate(changeDate)
                                    .active(rs.getBoolean("active"))
                                    .deleted(rs.getBoolean("deleted"))
                                    .published(rs.getBoolean("published"))
                                    .build();
                        }
                )
                .list();

        // add files to pages
        if (!visibleOnly) addFilesToPages(pages);

        return pages;
    }

    /**
     * find page by given id
     *
     * @param pageId
     * @return
     */
    @Override
    public Page findById(PageId pageId) {
        return jdbcClient.sql("""
                SELECT 
                    p.id as pageId,
                    p.revision,
                    p.space_id,
                    p.parent,
                    p.name,
                    p.content,
                    p.time_start,
                    p.time_end,
                    p.active,
                    p.created_by,
                    cu.login as created_by_login,
                    p.create_date,
                    p.changed_by,
                    uu.login as changed_by_login,
                    p.change_date,
                    p.active,
                    p.deleted,
                    p.published
                FROM
                    page p
                LEFT JOIN user cu ON cu.id = p.created_by
                LEFT JOIN user uu ON uu.id = p.changed_by
                WHERE 
                    p.id = :id
                """)
                .param("id", pageId.value())
                .query(
                        (rs, rowNum) -> {
                            // Sichere Umwandlung von Timestamp zu LocalDateTime mit Null-Prüfung
                            LocalDateTime timeStart = null;
                            LocalDateTime timeEnd = null;
                            LocalDateTime createDate = null;
                            LocalDateTime changeDate = null;

                            Timestamp timestampTimeStart = rs.getTimestamp("time_start");
                            if (timestampTimeStart != null) {
                                timeStart = timestampTimeStart.toLocalDateTime();
                            }

                            Timestamp timestampTimeEnd = rs.getTimestamp("time_end");
                            if (timestampTimeEnd != null) {
                                timeEnd = timestampTimeEnd.toLocalDateTime();
                            }

                            Timestamp timestampCreateDate = rs.getTimestamp("create_date");
                            if (timestampCreateDate != null) {
                                createDate = timestampCreateDate.toLocalDateTime();
                            }

                            Timestamp timestampChangeDate = rs.getTimestamp("change_date");
                            if (timestampChangeDate != null) {
                                changeDate = timestampChangeDate.toLocalDateTime();
                            }

                            return Page.builder()
                                    .pageId(new PageId(rs.getInt("pageId")))
                                    .revision(rs.getLong("revision"))
                                    .spaceId(rs.getInt("space_id"))
                                    .parent(rs.getInt("parent"))
                                    .name(rs.getString("name"))
                                    .content(rs.getString("content"))
                                    .timeStart(timeStart)
                                    .timeEnd(timeEnd)
                                    .active(rs.getBoolean("active"))
                                    .createdBy(rs.getObject("created_by") != null ? rs.getInt("created_by") : null)
                                    .createdByLogin(rs.getString("created_by_login"))
                                    .createDate(createDate)
                                    .changedBy(rs.getObject("changed_by") != null ? rs.getInt("changed_by") : null)
                                    .changedByLogin(rs.getString("changed_by_login"))
                                    .changeDate(changeDate)
                                    .active(rs.getBoolean("active"))
                                    .deleted(rs.getBoolean("deleted"))
                                    .published(rs.getBoolean("published"))
                                    .build();
                        }
                )
                .single();
    }

    /**
     * create page from domain object
     *
     * @param page page to create
     */
    @Override
    public int createPage(Page page) {
        requireLiveParent(page);
        KeyHolder keyHolder = new GeneratedKeyHolder();
        // Children live in their parent's space; roots in the named space or the default space.
        Integer spaceId = page.getParent() != null && page.getParent() > 0
                ? jdbcClient.sql("SELECT space_id FROM page WHERE id = ?").param(page.getParent()).query(Integer.class).single()
                : page.getSpaceId() != null ? page.getSpaceId()
                : jdbcClient.sql("SELECT MIN(id) FROM space").query(Integer.class).single();
        page.setSpaceId(spaceId);

        int update = jdbcClient.sql("""
                INSERT INTO page (
                    space_id,
                    parent,
                    name,
                    content,
                    time_start,
                    time_end,
                    active,
                    created_by,
                    create_date,
                    changed_by,
                    change_date,
                    deleted,
                    published
                ) VALUES (
                    ?,?,?,?,?,?,?,?,?,?,?,?,?
                )
                """)
                .params(
                        spaceId,
                        page.getParent(),
                        page.getName(),
                        page.getContent(),
                        page.getTimeStart(),
                        page.getTimeEnd(),
                        page.getActive(),
                        page.getCreatedBy(),
                        page.getCreateDate(),
                        page.getChangedBy(),
                        page.getChangeDate(),
                        page.getDeleted(),
                        page.isPublished()
                )
                .update(keyHolder);

        Assert.state(update == 1, "Failed to create page: " + page.getName());

        int id = keyHolder.getKey().intValue();
        links.index(id, page.getContent());
        return id;
    }

    /**
     * update existing page
     *
     * @param page page to update
     */
    @Override
    public void updatePage(Page page) {
        requireLiveParent(page);
        long current = jdbcClient.sql("SELECT revision FROM page WHERE id = ? FOR UPDATE")
                .param(page.getPageId().value()).query(Long.class).single();
        if (!Objects.equals(page.getRevision(), current)) conflict();
        if (Boolean.TRUE.equals(page.getDeleted()) && !jdbcClient.sql(
                "SELECT id FROM page WHERE parent = ? AND deleted = FALSE LIMIT 1 FOR UPDATE")
                .param(page.getPageId().value()).query(Integer.class).list().isEmpty()) conflict();
        snapshot(page.getPageId());
        int update = jdbcClient.sql("""
                UPDATE page SET
                    name = ?,
                    content = ?,
                    time_start = ?,
                    time_end = ?,
                    active = ?,
                    changed_by = ?,
                    change_date = ?,
                    deleted = ?,
                    published = ?,
                    revision = revision + 1
                WHERE
                    id = ? AND revision = ?
                """)
                .params(
                        page.getName(),
                        page.getContent(),
                        page.getTimeStart(),
                        page.getTimeEnd(),
                        page.getActive(),
                        page.getChangedBy(),
                        page.getChangeDate(),
                        page.getDeleted(),
                        page.isPublished(),
                        page.getPageId().value(),
                        page.getRevision()
                )
                .update();

        Assert.state(update == 1, "Failed to update page: " + page.getName());
        page.setRevision(current + 1);
        links.index(page.getPageId().value(), page.getContent());
        // A page restored from its history leaves the trash; sub-pages deleted with it stay there as their own entry.
        if (!Boolean.TRUE.equals(page.getDeleted())) {
            jdbcClient.sql("UPDATE page SET deleted_at = NULL, deleted_by = NULL, trash_root = NULL WHERE id = ? AND deleted_at IS NOT NULL")
                    .param(page.getPageId().value()).update();
        }
    }

    @Override
    public List<org.knowledgeroot.app.page.domain.PageRevision> listRevisions(PageId id, int start) {
        return jdbcClient.sql("SELECT id, version, name, change_date, labels_captured FROM page_history WHERE page_id = ? ORDER BY id DESC LIMIT 51 OFFSET ?")
                .params(id.value(), start).query((rs, row) -> new org.knowledgeroot.app.page.domain.PageRevision(
                        rs.getInt("id"), rs.getLong("version"), rs.getString("name"), null,
                        rs.getTimestamp("change_date").toLocalDateTime(), rs.getBoolean("labels_captured"), List.of())).list();
    }

    @Override
    public org.knowledgeroot.app.page.domain.PageRevision findRevision(PageId id, int historyId) {
        var previous = jdbcClient.sql("SELECT id, version, name, content, change_date, labels_captured FROM page_history WHERE page_id = ? AND id = ?")
                .params(id.value(), historyId).query((rs, row) -> new org.knowledgeroot.app.page.domain.PageRevision(
                        rs.getInt("id"), rs.getLong("version"), rs.getString("name"),
                        org.knowledgeroot.app.sanitizer.Sanitizer.sanitize(rs.getString("content")),
                        rs.getTimestamp("change_date").toLocalDateTime(), rs.getBoolean("labels_captured"),
                        List.of())).single();
        var names = jdbcClient.sql("SELECT name FROM page_history_label WHERE history_id = ? ORDER BY name")
                .param(historyId).query(String.class).list();
        return new org.knowledgeroot.app.page.domain.PageRevision(previous.id(), previous.revision(), previous.name(),
                previous.content(), previous.changedAt(), previous.labelsCaptured(), names);
    }

    private void requireLiveParent(Page page) {
        if (page.getParent() != null && page.getParent() > 0) {
            var live = jdbcClient.sql("SELECT deleted FROM page WHERE id = ? FOR UPDATE")
                    .param(page.getParent()).query(Boolean.class).optional();
            if (live.isEmpty() || live.get()) conflict();
        }
    }

    private static void conflict() {
        throw new org.springframework.web.server.ResponseStatusException(org.springframework.http.HttpStatus.CONFLICT,
                "Page changed or hierarchy prevents this operation");
    }

    private void snapshot(PageId id) {
        var key = new GeneratedKeyHolder();
        jdbcClient.sql("""
                INSERT INTO page_history (page_id, version, parent, name, content, time_start, time_end,
                    created_by, create_date, changed_by, change_date, active, deleted, labels_captured)
                SELECT id, revision, parent, name, content, time_start, time_end, created_by, create_date,
                    changed_by, change_date, active, deleted, TRUE FROM page WHERE id = ?
                """).param(id.value()).update(key);
        jdbcClient.sql("""
                INSERT INTO page_history_label (history_id, name)
                SELECT DISTINCT ?, t.name FROM tag t JOIN tag_content tc ON tc.tag_id=t.id WHERE tc.page_id=?
                """).params(key.getKey().intValue(), id.value()).update();
    }

    private static String literalPattern(String value) {
        return "%" + value.replace("!", "!!").replace("%", "!%").replace("_", "!_") + "%";
    }

    @Override
    public List<Page> getPageHierarchy(PageId pageId) {
        List<Page> hierarchy = new ArrayList<>();
        Set<Integer> visitedIds = new HashSet<>();  // Für Erkennung von Zirkelbezügen

        // Get current page
        Page currentPage = findById(pageId);
        if (currentPage == null || currentPage.getDeleted()) {
            return hierarchy;
        }

        // Add current page to hierarchy and mark as visited
        hierarchy.add(currentPage);
        visitedIds.add(currentPage.getPageId().value());

        // Recursively get all parents
        int parentId = currentPage.getParent();
        while (parentId != 0) {  // 0 indicates root level
            // Prüfe auf Zirkelbezüge
            if (visitedIds.contains(parentId)) {
                // Log warning about circular reference
                System.err.println("Circular reference detected in page hierarchy at page ID: " + parentId);
                break;
            }

            Page parentPage = findById(new PageId(parentId));
            // Prüfe ob Parent existiert und nicht gelöscht ist
            if (parentPage == null || parentPage.getDeleted()) {
                break;
            }

            // Add parent to beginning of list to maintain root->leaf order
            hierarchy.add(0, parentPage);
            visitedIds.add(parentId);
            parentId = parentPage.getParent();
        }

        return hierarchy;
    }

    /**
     * add files to pages
     * @param pages
     * @return
     */
    private List<Page> addFilesToPages(List<Page> pages) {
        for(Page page : pages) {
            page.setFiles(
                addFilesToPage(page).getFiles()
            );
        }

        return pages;
    }

    /**
     * add files to page
     * @param page
     * @return
     */
    private Page addFilesToPage(Page page) {
        page.setFiles(
                fileImpl.listFiles(
                        FileFilter.builder()
                                .pageId(page.getPageId())
                                .build()
                )
        );

        return page;
    }
}
