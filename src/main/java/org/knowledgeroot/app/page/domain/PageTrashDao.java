package org.knowledgeroot.app.page.domain;

import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * The trash of a space (roadmap 1.3): a deletion takes a page with its live sub-pages; they keep their place in
 * the tree and carry when, by whom and with which page they were deleted.
 */
public interface PageTrashDao {

    /** One deletion as the trash lists it: its top page and how many pages it took. */
    record Entry(int pageId, String name, int spaceId, int parent, boolean inherits, LocalDateTime deletedAt, Integer deletedBy,
                 String deletedByLogin, int pages) {}

    /** Whether the page's own grants give the user (directly, through a group or as guest) the edit level. */
    boolean grantsEdit(int pageId, Integer userId);

    /** Live pages below a page, parents before children. */
    List<Integer> liveDescendants(PageId root);

    /** Marks the pages deleted as part of the deletion of {@code root}. */
    void markDeleted(Collection<Integer> ids, int root, Integer actor, LocalDateTime at);

    /** The deletions of a space, newest first: deleted pages whose parent is live or that are at the top level. */
    List<Entry> entries(int spaceId);

    /** The deletion whose top page is {@code pageId}, if it is in the trash. */
    Optional<Entry> entry(int pageId);

    /** The pages of the deletion of {@code entry}. */
    List<Integer> pagesOf(Entry entry);

    /** Takes the pages out of the trash. */
    void restore(Collection<Integer> ids);

    /** Deleted pages whose deletion is older than {@code cutoff}, at most {@code limit}. */
    List<Integer> expired(LocalDateTime cutoff, int limit);

    /** Whether a live page has one of the pages as parent; locks what it finds (a concurrent creation). */
    boolean hasLiveChildren(Collection<Integer> parents);

    /** Removes the pages for good, with history, permissions, labels, links and attachment rows. */
    void purge(Collection<Integer> ids);
}
