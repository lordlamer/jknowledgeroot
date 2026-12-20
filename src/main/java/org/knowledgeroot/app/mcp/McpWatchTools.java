package org.knowledgeroot.app.mcp;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.notification.NotificationRepository.Notification;
import org.knowledgeroot.app.notification.NotificationService;
import org.springframework.ai.mcp.annotation.McpTool;
import org.springframework.ai.mcp.annotation.McpToolParam;
import org.springframework.context.i18n.LocaleContextHolder;
import org.springframework.stereotype.Component;

import java.util.List;

import static org.knowledgeroot.app.mcp.McpToolSupport.params;

/** Watching pages and spaces and the notification history for assistants (roadmap 1.3, from R66). */
@Component
@RequiredArgsConstructor
public class McpWatchTools {
    private final McpToolSupport support;
    private final McpPages access;
    private final NotificationService notifications;

    public record WatchedPage(int id, String name, McpModels.SpaceRef space, String url) {}
    public record WatchedSpace(int id, String key, String name) {}
    public record Watched(List<WatchedPage> pages, List<WatchedSpace> spaces) {}
    public record Entry(int id, String kind, String text, String detail, Integer pageId, String url, String createdAt, boolean unread) {}
    public record Entries(List<Entry> items, int unread, int start, boolean hasMore) {}

    @McpTool(name = "list_watched", generateOutputSchema = false,
            description = "The pages and spaces the user watches. Watchers are told about publications, comments, moves, "
                    + "deletions and restores there.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = true, idempotentHint = true, openWorldHint = false))
    public Watched listWatched() {
        return support.read("list_watched", () -> {
            int user = McpToolSupport.userId();
            var pages = notifications.watchedPages(user).stream().filter(page -> access.canView(page.id()))
                    .map(page -> new WatchedPage(page.id(), page.name(), access.spaceRef(page.spaceId()), access.pageUrl(page.id()))).toList();
            var spaces = notifications.watchedSpaces(user).stream()
                    .map(space -> new WatchedSpace(space.id(), space.key(), space.name())).toList();
            return new Watched(pages, spaces);
        });
    }

    @McpTool(name = "watch", generateOutputSchema = false,
            description = "Starts watching a page or a whole space (give exactly one of page and space), or stops with "
                    + "watching=false. Watching needs the read permission.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public String watch(
            @McpToolParam(description = "Page id", required = false) Integer page,
            @McpToolParam(description = "Space id (from list_spaces)", required = false) Integer space,
            @McpToolParam(description = "true to watch, false to stop (default true)", required = false) Boolean watching) {
        return support.write("watch", params("page", page, "space", space, "watching", watching), () -> {
            if ((page == null) == (space == null)) throw new McpToolException("Give either page or space.");
            int user = McpToolSupport.userId();
            boolean on = watching == null || watching;
            if (page != null) {
                if (on) {
                    access.readable(page);
                    notifications.watchPage(user, page);
                    return "Watching the page.";
                }
                notifications.unwatchPage(user, page);
                return "No longer watching the page.";
            }
            if (on) {
                access.requireSpace(space);
                notifications.watchSpace(user, space);
                return "Watching the space.";
            }
            notifications.unwatchSpace(user, space);
            return "No longer watching the space.";
        });
    }

    @McpTool(name = "list_notifications", generateOutputSchema = false,
            description = "The user's notifications, newest first, 50 per call: what happened on watched pages and spaces "
                    + "and where the user was mentioned. mark_read=true (needs the write scope) marks all as read afterwards.",
            annotations = @McpTool.McpAnnotations(readOnlyHint = false, destructiveHint = false, idempotentHint = true, openWorldHint = false))
    public Entries listNotifications(
            @McpToolParam(description = "Offset of the first entry (0, 50, 100, ...)", required = false) Integer start,
            @McpToolParam(description = "Mark all notifications as read (default false)", required = false) Boolean mark_read) {
        java.util.function.Supplier<Entries> body = () -> {
            int user = McpToolSupport.userId();
            int offset = start == null || start < 0 ? 0 : Math.min(start, 100_000);
            int unread = notifications.unread(user);
            List<Notification> found = notifications.history(user, offset);
            var locale = LocaleContextHolder.getLocale();
            var items = found.stream().limit(NotificationService.PAGE_SIZE).map(entry -> new Entry(entry.id(), entry.kind(),
                    notifications.line(entry, locale), entry.detail(), entry.pageId(),
                    entry.pageId() == null || NotificationService.DELETED.equals(entry.kind()) ? null : access.pageUrl(entry.pageId()),
                    McpModels.time(entry.createDate()), entry.unread())).toList();
            if (Boolean.TRUE.equals(mark_read)) notifications.markRead(user);
            return new Entries(items, unread, offset, found.size() > NotificationService.PAGE_SIZE);
        };
        var parameters = params("start", start, "mark_read", mark_read);
        // Reading the history is a read; marking it read changes state and needs the write scope.
        return Boolean.TRUE.equals(mark_read) ? support.write("list_notifications", parameters, body)
                : support.read("list_notifications", parameters, body);
    }
}
