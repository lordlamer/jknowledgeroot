package org.knowledgeroot.app.page.domain;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.knowledgeroot.app.file.domain.FileDao;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

/**
 * The trash of a space (roadmap 1.3). A deletion takes the page with all its sub-pages; within the retention
 * period ({@code KR_TRASH_RETENTION}, 30 days) space administrators, the user who deleted it and anyone who may
 * create pages at its place can restore it as a whole. After that a job removes it for good, with its history and
 * attachments; space administrators can also empty an entry right away.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class PageTrashService {
    private static final int PURGE_BATCH = 100;

    private final PageTrashDao trash;
    private final PagePermissionDao permissions;
    private final SpaceService spaces;
    private final UserContext users;
    private final FileDao files;
    private final TransactionTemplate transactions;
    private final org.knowledgeroot.app.cluster.ClusterLease leases;
    private final org.springframework.context.ApplicationEventPublisher events;

    @Value("${knowledgeroot.trash.retention:30d}")
    private Duration retention;

    /** One deletion with the date it is removed for good and whether the viewer may empty it. */
    public record Item(PageTrashDao.Entry entry, LocalDateTime purgeAt, boolean canPurge) {}

    /** The deletions of a space the viewer may restore, newest first. */
    public List<Item> list(int spaceId) {
        spaces.requireView(spaceId);
        boolean manage = spaces.canManage(spaceId);
        return trash.entries(spaceId).stream().filter(entry -> manage || mayRestore(entry))
                .map(entry -> new Item(entry, purgeAt(entry), manage)).toList();
    }

    /** Whether the viewer could see anything in the trash of this space (for the link to it). */
    public boolean available(int spaceId) {
        return !users.getUserContext().isGuest() && (spaces.canManage(spaceId) || spaces.canCreateRootPage(spaceId)
                || !list(spaceId).isEmpty());
    }

    /** Restores the deletion whose top page is {@code pageId}; returns the restored page ids. */
    @Transactional
    public List<Integer> restore(int pageId) {
        PageTrashDao.Entry entry = entry(pageId);
        if (!spaces.canManage(entry.spaceId()) && !mayRestore(entry)) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        List<Integer> pages = trash.pagesOf(entry);
        trash.restore(pages);
        var user = users.getUserContext();
        events.publishEvent(new PageRestored(new PageId(entry.pageId()), user.isGuest() ? null : Integer.valueOf(user.getUserId()),
                pages.size() - 1));
        return pages;
    }

    /** Removes a deletion for good; only space administrators. */
    public void purge(int pageId) {
        PageTrashDao.Entry entry = entry(pageId);
        if (!spaces.canManage(entry.spaceId())) throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        remove(trash.pagesOf(entry));
    }

    /** Removes deletions older than the retention period, in batches. */
    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "PT1H")
    public void purgeExpired() {
        if (retention == null || retention.isZero() || retention.isNegative()) return;
        if (!leases.leads("trash-purge", java.time.Duration.parse("PT1H"))) return;
        try {
            List<Integer> batch;
            do {
                batch = trash.expired(LocalDateTime.now().minus(retention), PURGE_BATCH);
                remove(batch);
            } while (batch.size() == PURGE_BATCH);
        } catch (RuntimeException ex) {
            log.warn("Emptying the trash failed; it is retried in an hour.", ex);
        }
    }

    private void remove(List<Integer> pages) {
        if (pages.isEmpty()) return;
        // Rows first in one transaction; stored objects only once no attachment refers to them any more.
        Set<String> keys = transactions.execute(status -> {
            Set<String> used = files.storageKeysOfPages(pages);
            trash.purge(pages);
            return used;
        });
        files.deleteUnreferencedObjects(keys);
    }

    private PageTrashDao.Entry entry(int pageId) {
        org.knowledgeroot.app.util.RequestValidation.id(pageId);
        return trash.entry(pageId).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Not in the trash."));
    }

    /**
     * The user who deleted it, and whoever could edit it: where it inherited, who may create pages at its place;
     * where it had its own permissions, who had the edit level on it. Nobody else learns its name.
     */
    private boolean mayRestore(PageTrashDao.Entry entry) {
        var user = users.getUserContext();
        if (user.isGuest()) return false;
        if (user.isAdmin()) return true;
        Integer actor = Integer.valueOf(user.getUserId());
        if (actor.equals(entry.deletedBy()) && spaces.canView(entry.spaceId())) return true;
        if (!entry.inherits()) return spaces.canView(entry.spaceId()) && trash.grantsEdit(entry.pageId(), actor);
        return entry.parent() > 0
                ? permissions.hasUserPermission(new PageId(entry.parent()), actor, PagePermission.PermissionLevel.EDIT)
                : spaces.canCreateRootPage(entry.spaceId());
    }

    private LocalDateTime purgeAt(PageTrashDao.Entry entry) {
        return retention == null || retention.isZero() || retention.isNegative() ? null : entry.deletedAt().plus(retention);
    }
}
