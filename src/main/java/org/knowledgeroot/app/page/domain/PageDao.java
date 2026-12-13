package org.knowledgeroot.app.page.domain;

import java.util.List;
import java.util.Optional;

public interface PageDao {
    /**
     * find pages
     * @return
     */
    List<Page> listPages(PageFilter pageFilter);

    /** Visible results, including parent redaction, with permissions applied before LIMIT. */
    List<Page> listVisiblePages(PageFilter pageFilter, Integer viewer);

    /** Navigation metadata only; 50 visible entries plus one continuation indicator. */
    /** Visible children of {@code parent}; for the top level ({@code parent = 0}) the root pages of {@code spaceId}. */
    List<Page> listNavigationPages(int spaceId, int parent, int after, Integer viewer);
    Optional<Page> findNavigationPage(PageId id, Integer viewer);

    /** The given parents that have at least one child the viewer may see. */
    java.util.Set<Integer> parentsWithVisibleChildren(java.util.Collection<Integer> parents, Integer viewer);

    /**
     * find page by given id
     * @param pageId
     * @return
     */
    Page findById(PageId pageId);

    /**
     * create page from domain object
     * @param page
     */
    int createPage(Page page);

    /**
     * update existing page
     * @param page
     */
    void updatePage(Page page);

    /** Saved versions, newest first; at most 51 entries for pagination. */
    List<PageRevision> listRevisions(PageId id, int start);
    PageRevision findRevision(PageId id, int historyId);


    /**
     * Get page hierarchy from root to current page for breadcrumb navigation
     * @param pageId ID of the current page
     * @return List of pages ordered from root to current page
     */
    List<Page> getPageHierarchy(PageId pageId);

    /**
     * Every page of a space the viewer may read (id, raw parent, name), ordered by id, at most {@code limit}
     * rows: the input of the space and tree export (R67). A page whose parent is not readable keeps that parent
     * id; the caller decides whether such a page is reachable.
     */
    List<Page> listReadablePagesOfSpace(int spaceId, Integer viewer, int limit);
}
