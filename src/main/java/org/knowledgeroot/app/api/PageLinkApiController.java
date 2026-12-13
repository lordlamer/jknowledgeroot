package org.knowledgeroot.app.api;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.db.PageLinkIndex;
import org.knowledgeroot.app.page.domain.PageId;
import org.knowledgeroot.app.page.domain.PagePermission;
import org.knowledgeroot.app.page.domain.PageTrashService;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.annotation.JsonSerialize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

/** Page linking (roadmap 1.3): pages that link to a page, and the trash of a space. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class PageLinkApiController {
    private final ApiSupport api;
    private final PageLinkIndex links;
    private final PageTrashService trash;

    record Backlinks(List<ApiModels.PageRef> pages, boolean hasMore) {}

    record TrashItem(int pageId, String name, Integer parent, @JsonSerialize(using = ServerTime.class) LocalDateTime deletedAt,
                     String deletedBy, int pages, @JsonSerialize(using = ServerTime.class) LocalDateTime purgeAt, boolean canPurge) {}

    /** Pages the caller may read that link to the page; at most 50, {@code hasMore} when there are more. */
    @GetMapping("/pages/{id}/backlinks")
    Backlinks backlinks(@PathVariable int id) {
        api.require(id, PagePermission.PermissionLevel.VIEW);
        var found = links.backlinks(new PageId(id), api.viewer());
        return new Backlinks(found.stream().limit(PageLinkIndex.BACKLINKS_SHOWN)
                .map(page -> new ApiModels.PageRef(page.getPageId().value(), page.getName())).toList(),
                found.size() > PageLinkIndex.BACKLINKS_SHOWN);
    }

    /** The deletions of a space the caller may restore. */
    @GetMapping("/spaces/{id}/trash")
    List<TrashItem> trash(@PathVariable int id) {
        return trash.list(id).stream().map(item -> new TrashItem(item.entry().pageId(), item.entry().name(),
                item.entry().parent() > 0 ? item.entry().parent() : null, item.entry().deletedAt(), item.entry().deletedByLogin(),
                item.entry().pages(), item.purgeAt(), item.canPurge())).toList();
    }

    /** Restores a deletion with its sub-pages; returns the restored page ids. */
    @PostMapping("/trash/{pageId}/restore")
    List<Integer> restore(@PathVariable int pageId) {
        return trash.restore(pageId);
    }

    /** Removes a deletion for good (space administrators). */
    @DeleteMapping("/trash/{pageId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void purge(@PathVariable int pageId) {
        trash.purge(pageId);
    }
}
