package org.knowledgeroot.app.page.ui;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.knowledgeroot.app.file.domain.FileDao;
import org.knowledgeroot.app.file.domain.FileFilter;
import org.knowledgeroot.app.file.domain.UploadPolicy;
import org.knowledgeroot.app.page.api.PageDto;

import org.knowledgeroot.app.page.domain.*;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.security.context.domain.UserDetails;
import org.knowledgeroot.app.security.user.api.filter.GroupFilter;
import org.knowledgeroot.app.security.user.api.filter.UserFilter;
import org.knowledgeroot.app.security.user.domain.GroupDao;
import org.knowledgeroot.app.security.user.domain.UserDao;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.ModelAndView;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Controller
@Slf4j
@RequiredArgsConstructor
public class PageController {
    /** Sub-pages listed below the content; the rest are in the sidebar tree. */
    static final int CHILDREN_SHOWN = 50;

    private final PageDao pageImpl;
    private final PagePermissionDao pagePermissionImpl;
    private final PageStarDao pageStarDao;
    private final PageCommentDao pageCommentDao;
    private final PageLabelDao pageLabelDao;
    private final UserDao userImpl;
    private final GroupDao groupImpl;
    private final UserContext userContext;
    private final PageCreationService pageCreationService;
    private final org.knowledgeroot.app.space.CurrentSpace currentSpace;
    private final org.knowledgeroot.app.space.SpaceService spaceService;
    private final org.knowledgeroot.app.frontend.web.LayoutDefines layout;
    private final PageEditingService pageEditingService;
    private final FileDao fileDao;
    private final UploadPolicy uploadPolicy;
    private final org.knowledgeroot.app.page.template.PageTemplateService pageTemplates;
    private final org.knowledgeroot.app.notification.NotificationService pageNotifications;
    private final PageLinkRenderer linkRenderer;
    private final org.knowledgeroot.app.page.db.PageLinkIndex pageLinks;


    /**
     * Get the current user ID for permission checks.
     * Returns null for guest users or unparsable IDs. Null indicates guest context
     * and is supported by permission checks (falls back to guest permissions).
     */
    private Integer getCurrentUserId() {
        UserDetails currentUser = userContext.getUserContext();
        if (currentUser.isGuest()) {
            return null; // Guest users have no DB user id
        }
        try {
            return Integer.valueOf(currentUser.getUserId());
        } catch (NumberFormatException e) {
            // If userId is not a valid integer, treat as guest
            return null;
        }
    }

    /**
     * Parse a comma-separated label string into a list of labels. Returns an
     * empty list (never null) — callers can replace the page's full label set
     * by always calling setForPage with the result.
     */
    private List<String> parseLabels(String labelsJoined) {
        org.knowledgeroot.app.util.RequestValidation.text(labelsJoined, 4096);
        if (labelsJoined == null || labelsJoined.isBlank()) {
            return List.of();
        }
        List<String> out = new ArrayList<>();
        for (String part : labelsJoined.split(",")) {
            String trimmed = part.trim();
            if (!trimmed.isEmpty()) {
                out.add(trimmed);
            }
        }
        return out;
    }

    /** Form for a new top-level page in {@code space}, by default the space the sidebar shows. */
    @GetMapping("/ui/page/new")
    public String showNewPage(@RequestParam(name = "space", required = false) Integer space,
                              @RequestParam(name = "template", required = false) Integer template,
                              @RequestParam(name = "name", required = false) String name,
                              Model model, HtmxRequest htmxRequest) {
        int spaceId = space != null ? space : currentSpace.currentId();
        pageCreationService.requireCanCreate(null, spaceId);
        model.addAttribute("space", spaceService.space(spaceId));
        addTemplateModel(spaceId, template, name, model);
        if(htmxRequest.isHtmxRequest()) {
            return "page/new :: body";
        }

        return "page/new";
    }

    @GetMapping("/ui/page/{pageId}")
    public String showPage(
            @PathVariable("pageId") Integer pageId,
            @RequestParam(name = "trigger", required = false) String trigger,
            Model model,
            HttpServletResponse response,
            HtmxRequest htmxRequest
    ) {
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();

        // Berechtigungsprüfung für das Anzeigen der Seite
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.VIEW)) {
            // Keine Berechtigung - umleiten zur Startseite
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Page page = pageImpl.findById(pid);
        List<Page> hierarchy = pageImpl.getPageHierarchy(pid).stream()
                .filter(ancestor -> pagePermissionImpl.hasUserPermission(
                        ancestor.getPageId(), currentUserId, PagePermission.PermissionLevel.VIEW))
                .toList();

        model.addAttribute("page", page);
        model.addAttribute("breadcrumb", hierarchy);
        // The sidebar follows the page into its space; a change also refreshes switcher, sidebar head, tree and favourites.
        boolean spaceChanged = currentSpace.follow(page.getSpaceId());
        if (spaceChanged) layout.spaceChanged(model, response, htmxRequest.isHtmxRequest());
        model.addAttribute("space", page.getSpaceId() == null ? null : spaceService.space(page.getSpaceId()));

        // Prüfen der Bearbeitungsberechtigungen
        boolean canEdit = pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT);
        model.addAttribute("canEdit", canEdit);
        // Editors see whether a working copy waits for publication; a draft page shows its working copy (R62).
        PageDraft draft = canEdit ? pageEditingService.draft(pid).orElse(null) : null;
        model.addAttribute("draft", draft);
        model.addAttribute("draftStale", draft != null && draft.isStale(page.getRevision()));
        // Headings get anchors for the table of contents beside the content.
        // Links show the current name of renamed pages and mark pages that are gone.
        PageOutline outline = PageOutline.of(linkRenderer.render(
                draft != null && !page.isPublished() ? draft.content() : page.getContent(), currentUserId));
        model.addAttribute("pageContent", outline.html());
        model.addAttribute("outline", outline.entries());

        // Sub-pages the viewer may see, as on the sidebar; the 51st entry only says that there are more.
        List<Page> children = pageImpl.listNavigationPages(
                page.getSpaceId() == null ? 0 : page.getSpaceId(), pageId, 0, currentUserId);
        model.addAttribute("children", children.size() > CHILDREN_SHOWN ? children.subList(0, CHILDREN_SHOWN) : children);
        model.addAttribute("moreChildren", children.size() > CHILDREN_SHOWN);

        // Star button — only for authenticated users
        boolean canStar = currentUserId != null;
        model.addAttribute("canStar", canStar);
        model.addAttribute("pageId", pageId);
        model.addAttribute("starred", canStar && pageStarDao.isStarred(currentUserId, pid));
        model.addAttribute("watching", canStar && pageNotifications.watchesPage(currentUserId, pageId));

        // Attachments and upload limits for the upload dialog
        model.addAttribute("files", fileDao.listFiles(FileFilter.builder().pageId(pid).build()));
        model.addAttribute("uploadMaxFileBytes", uploadPolicy.maxFileBytes());
        model.addAttribute("uploadMaxFiles", uploadPolicy.maxFiles());

        // Labels
        model.addAttribute("labels", pageLabelDao.listForPage(pid));

        // Pages the viewer may read that link here; the 51st entry only says that there are more.
        List<Page> backlinks = pageLinks.backlinks(pid, currentUserId);
        model.addAttribute("backlinks", backlinks.size() > org.knowledgeroot.app.page.db.PageLinkIndex.BACKLINKS_SHOWN
                ? backlinks.subList(0, org.knowledgeroot.app.page.db.PageLinkIndex.BACKLINKS_SHOWN) : backlinks);
        model.addAttribute("moreBacklinks", backlinks.size() > org.knowledgeroot.app.page.db.PageLinkIndex.BACKLINKS_SHOWN);

        // Comments (anyone can read; only logged-in users see the composer)
        UserDetails currentUser = userContext.getUserContext();
        model.addAttribute("comments", pageCommentDao.listForPage(pid));
        model.addAttribute("canComment", currentUserId != null);
        model.addAttribute("currentUserId", currentUserId);
        model.addAttribute("currentIsAdmin", currentUser.isAdmin());
        model.addAttribute("currentInitial",
                currentUser.isGuest() || currentUser.getLogin() == null || currentUser.getLogin().isEmpty()
                        ? "?"
                        : currentUser.getLogin().substring(0, 1).toUpperCase());

        // trigger reload sidebar (a space change already did)
        if(!spaceChanged && "reload-sidebar".equals(trigger))
            response.addHeader("HX-Trigger", "reload-sidebar");

        if(htmxRequest.isHtmxRequest()) {
            response.addHeader("HX-Push-Url", "/ui/page/" + pageId);

            return "page/show :: body";
        }

        return "page/show";
    }

    @GetMapping("/ui/page/{pageId}/edit")
    public String showEditPage(
            @PathVariable("pageId") Integer pageId,
            @RequestParam(name = "trigger", required = false) String trigger,
            Model model,
            HttpServletResponse response,
            HtmxRequest htmxRequest
    ) {
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            // Keine Berechtigung - umleiten oder Fehlermeldung anzeigen
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Page page = pageImpl.findById(pid);

        model.addAttribute("page", page);
        addPermissionModel(pid, model);
        addDraftModel(page, model);

        // trigger reload sidebar
        if(trigger != null && trigger.equals("reload-sidebar"))
            response.addHeader("HX-Trigger", "reload-sidebar");

        if(htmxRequest.isHtmxRequest()) {
            response.addHeader("HX-Push-Url", "/ui/page/" + pageId + "/edit");
            return "page/edit :: body";
        }

        return "page/edit";
    }

    /** The editor starts from the working copy when there is one, otherwise from the published page (R62). */
    private void addDraftModel(Page page, Model model) {
        PageId pid = page.getPageId();
        PageDraft draft = pageEditingService.draft(pid).orElse(null);
        model.addAttribute("draft", draft);
        model.addAttribute("draftStale", draft != null && draft.isStale(page.getRevision()));
        model.addAttribute("editName", draft != null ? draft.name() : page.getName());
        model.addAttribute("editContent", draft != null ? draft.content() : page.getContent());
        model.addAttribute("labelsJoined", String.join(", ", draft != null ? draft.labels() : pageLabelDao.listForPage(pid)));
        // Name shown at this user's caret in other browsers (R63).
        UserDetails user = userContext.getUserContext();
        model.addAttribute("collabUser", user.isGuest() || user.getLogin() == null ? "guest" : user.getLogin());
    }

    /** Autosave of the editor: stores the working copy and answers with its state as JSON. */
    @PostMapping("/ui/page/{pageId}/draft")
    @ResponseBody
    public Map<String, Object> saveDraft(@PathVariable("pageId") Integer pageId,
                                         @RequestParam(name = "name", required = false) String name,
                                         @RequestParam(name = "content", required = false) String content,
                                         @RequestParam(name = "labels", required = false) String labelsJoined,
                                         @RequestParam(name = "revision", required = false) Long revision,
                                         @RequestParam(name = "live", defaultValue = "false") boolean live) {
        PageId pid = new PageId(pageId);
        PageDraft draft = pageEditingService.saveDraft(pid, name, content, parseLabels(labelsJoined), revision, live);
        Page page = pageImpl.findById(pid);
        Map<String, Object> state = new HashMap<>();
        state.put("savedAt", draft.changeDate().toString());
        state.put("savedBy", draft.changedByLogin());
        state.put("stale", draft.isStale(page.getRevision()));
        return state;
    }

    /** Drops the working copy and shows the editor with the published page again. */
    @PostMapping("/ui/page/{pageId}/draft/discard")
    public ModelAndView discardDraft(@PathVariable("pageId") Integer pageId) {
        pageEditingService.discardDraft(new PageId(pageId));
        return new ModelAndView("redirect:/ui/page/" + pageId + "/edit");
    }

    /** Publishes the working copy, or a draft page as it is, as a new version. */
    @PostMapping("/ui/page/{pageId}/publish")
    public ModelAndView publish(@PathVariable("pageId") Integer pageId,
                                @RequestParam(name = "revision", required = false) Long revision) {
        pageEditingService.publish(new PageId(pageId), revision);
        return new ModelAndView("redirect:/ui/page/" + pageId + "?trigger=reload-sidebar");
    }

    @GetMapping("/ui/page/{pageId}/new")
    public String showNewPage(
            @PathVariable("pageId") Integer pageId,
            @RequestParam(name = "trigger", required = false) String trigger,
            @RequestParam(name = "template", required = false) Integer template,
            @RequestParam(name = "name", required = false) String name,
            Model model,
            HttpServletResponse response,
            HtmxRequest htmxRequest
    ) {
        pageCreationService.requireCanCreate(pageId);
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            // Keine Berechtigung - umleiten oder Fehlermeldung anzeigen
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Page parent = pageImpl.findById(pid);
        model.addAttribute("page", parent);
        addTemplateModel(parent.getSpaceId(), template, name, model);

        // trigger reload sidebar
        if(trigger != null && trigger.equals("reload-sidebar"))
            response.addHeader("HX-Trigger", "reload-sidebar");

        if(htmxRequest.isHtmxRequest()) {
            return "page/new :: body";
        }

        return "page/new";
    }

    @PostMapping("/ui/page/{pageId}/edit")
    public ModelAndView editPage(
            @PathVariable("pageId") Integer pageId,
            @ModelAttribute PageDto pageDto,
            @RequestParam(name = "labels", required = false) String labelsJoined,
            @RequestParam(name = "live", defaultValue = "false") boolean live,
            @RequestParam MultiValueMap<String, String> allParams
    ) {
        boolean hasPermissionChanges = allParams.keySet().stream().anyMatch(key ->
                key.startsWith("permissionUpdates") || key.startsWith("permissionDeletions")
                        || key.startsWith("permissionAdditions"));
        if (hasPermissionChanges) {
            requireLocalPermissionManagement(new PageId(pageId));
        }
        // Parse permission parameters manually from form data
        Map<String, String> permissionUpdates = parsePermissionUpdates(allParams);
        List<String> permissionDeletions = parsePermissionDeletions(allParams);
        List<Map<String, String>> permissionAdditions = parsePermissionAdditions(allParams);
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            // Keine Berechtigung - umleiten oder Fehlermeldung anzeigen
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        pageEditingService.edit(pid, pageDto, parseLabels(labelsJoined),
                permissionUpdates, permissionDeletions, permissionAdditions, live);
        return new ModelAndView("redirect:/ui/page/" + pageId + "?trigger=reload-sidebar");
    }
    /**
     * The templates of the space a new page goes into (R65) and, when one was chosen, its name, labels and
     * content as the form's starting values. A name the user already typed wins over the template's.
     */
    private void addTemplateModel(Integer spaceId, Integer templateId, String typedName, Model model) {
        // A page without a known space (slice tests) simply gets no templates.
        model.addAttribute("templates", spaceId == null ? java.util.List.of() : pageTemplates.listForSpace(spaceId));
        org.knowledgeroot.app.page.template.PageTemplate template = spaceId == null || templateId == null || templateId <= 0 ? null
                : pageTemplates.templateFor(spaceId, templateId);
        model.addAttribute("template", template);
        String name = typedName == null || typedName.isBlank() ? (template == null ? "" : template.name()) : typedName.trim();
        model.addAttribute("editName", name);
        model.addAttribute("labelsJoined", template == null ? "" : String.join(", ", template.labels()));
        model.addAttribute("editContent", template == null ? "" : template.content());
    }

    @PostMapping("/ui/page/new")
    public ModelAndView createNewPage(
            @ModelAttribute PageDto pageDto,
            @RequestParam(name = "labels", required = false) String labelsJoined
    ) {
        int newPageId = pageCreationService.create(pageDto, parseLabels(labelsJoined));

        // Redirect to the new page
        return new ModelAndView("redirect:/ui/page/" + newPageId + "?trigger=reload-sidebar");
    }

    @DeleteMapping("/ui/page/{pageId}")
    public ModelAndView deletePage(@PathVariable("pageId") Integer pageId,
                                  @RequestParam(required = false) Long revision) {
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            // Keine Berechtigung - umleiten
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        pageEditingService.delete(pid, revision);

        return new ModelAndView("redirect:/ui/welcome?trigger=reload-sidebar");
    }

    // Berechtigungsverwaltung

    @GetMapping("/ui/page/{pageId}/permissions")
    public String showPagePermissions(
            @PathVariable("pageId") Integer pageId,
            Model model,
            HtmxRequest htmxRequest
    ) {
        requirePermissionAdministrator();
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            // Keine Berechtigung - umleiten
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        Page page = pageImpl.findById(pid);
        model.addAttribute("page", page);
        addPermissionModel(pid, model);
        addDraftModel(page, model);

        if(htmxRequest.isHtmxRequest()) {
            return "page/edit :: body";
        }

        return "page/edit";
    }

    @PostMapping("/ui/page/{pageId}/permission")
    public String addPermission(
            @PathVariable("pageId") Integer pageId,
            @RequestParam("roleType") String roleType,
            @RequestParam(value = "roleId", required = false) Integer roleId,
            @RequestParam("permissionLevel") String permissionLevel,
            Model model
    ) {
        requireLocalPermissionManagement(new PageId(pageId));
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            // Keine Berechtigung - umleiten
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        LocalDateTime now = LocalDateTime.now();

        PagePermission permission = PagePermission.builder()
                .pageId(pid)
                .roleType(PagePermission.RoleType.fromString(roleType))
                .roleId(roleId)
                .permissionLevel(PagePermission.PermissionLevel.fromString(permissionLevel))
                .createdBy(currentUserId)
                .createDate(now)
                .changedBy(currentUserId)
                .changeDate(now)
                .build();

        pagePermissionImpl.createPermission(permission);

        // Berechtigungen neu laden
        addPermissionModel(pid, model);
        model.addAttribute("page", pageImpl.findById(pid));

        return "page/edit :: #permissions-content";
    }

    @PutMapping("/ui/page/{pageId}/permission/{permissionId}")
    public ResponseEntity<String> updatePermission(
            @PathVariable("pageId") Integer pageId,
            @PathVariable("permissionId") Integer permissionId,
            @RequestParam("permissionLevel") String permissionLevel
    ) {
        requireLocalPermissionManagement(new PageId(pageId));
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body("Keine Berechtigung");
        }

        PagePermission permission = PagePermission.builder()
                .id(permissionId)
                .permissionLevel(PagePermission.PermissionLevel.fromString(permissionLevel))
                .changedBy(currentUserId)
                .changeDate(LocalDateTime.now())
                .build();

        pagePermissionImpl.updatePermissionForPage(pid, permission);

        return ResponseEntity.ok("Berechtigung aktualisiert");
    }

    @DeleteMapping("/ui/page/{pageId}/permission/{permissionId}")
    public String deletePermission(
            @PathVariable("pageId") Integer pageId,
            @PathVariable("permissionId") Integer permissionId,
            Model model
    ) {
        requireLocalPermissionManagement(new PageId(pageId));
        // Berechtigungsprüfung
        PageId pid = new PageId(pageId);
        Integer currentUserId = getCurrentUserId();
        if (!pagePermissionImpl.hasUserPermission(pid, currentUserId, PagePermission.PermissionLevel.EDIT)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }

        pagePermissionImpl.deletePermissionForPage(pid, permissionId);

        // Berechtigungen neu laden
        addPermissionModel(pid, model);
        model.addAttribute("page", pageImpl.findById(pid));

        return "page/edit :: #permissions-content";
    }

    private void requirePermissionAdministrator() {
        if (!userContext.getUserContext().isAdmin()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    private void requireLocalPermissionManagement(PageId pageId) {
        requirePermissionAdministrator();
        if (pagePermissionImpl.isInheriting(pageId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Switch to local permissions first");
        }
    }

    private void addPermissionModel(PageId pageId, Model model) {
        boolean canManage = userContext.getUserContext().isAdmin();
        model.addAttribute("canManagePermissions", canManage);
        if (canManage) {
            boolean inherits = pagePermissionImpl.isInheriting(pageId);
            model.addAttribute("inheritsPermissions", inherits);
            model.addAttribute("permissionSource", pagePermissionImpl.permissionSource(pageId));
            model.addAttribute("permissions", inherits ? List.of() : pagePermissionImpl.listPermissionsByPageId(pageId));
        }
    }

    @PostMapping("/ui/page/{pageId}/permission-mode")
    public ModelAndView changePermissionMode(@PathVariable Integer pageId, @RequestParam boolean inherit) {
        requirePermissionAdministrator();
        try {
            pagePermissionImpl.setInheriting(new PageId(pageId), inherit, getCurrentUserId());
        } catch (IllegalStateException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invalid permission inheritance");
        }
        return new ModelAndView("redirect:/ui/page/" + pageId + "/edit");
    }

    // REST-API-Endpunkte für Benutzer- und Gruppeninformationen

    @GetMapping("/api/users")
    @ResponseBody
    public ResponseEntity<?> getUsers() {
        requirePermissionAdministrator();
        try {
            // Create filter for active and non-deleted users
            UserFilter filter = new UserFilter();
            filter.setActive(true);
            filter.setDeleted(false);

            var users = userImpl.listUsers(filter);
            var userList = users.stream()
                .map(user -> Map.of(
                    "id", user.getId().value(),
                    "firstName", user.getFirstName(),
                    "lastName", user.getLastName()
                ))
                .toList();
            return ResponseEntity.ok(userList);
        } catch (Exception e) {
            log.error("Could not load permission choices", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Could not retrieve users");
        }
    }

    @GetMapping("/api/groups")
    @ResponseBody
    public ResponseEntity<?> getGroups() {
        requirePermissionAdministrator();
        try {
            // Create filter for active and non-deleted groups
            GroupFilter filter = new GroupFilter();
            filter.setActive(true);
            filter.setDeleted(false);

            var groups = groupImpl.listGroups(filter);
            var groupList = groups.stream()
                .map(group -> Map.of(
                    "id", group.getId().value(),
                    "name", group.getName()
                ))
                .toList();
            return ResponseEntity.ok(groupList);
        } catch (Exception e) {
            log.error("Could not load permission choices", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body("Could not retrieve groups");
        }
    }

    // Helper methods to parse permission parameters from form data
    private Map<String, String> parsePermissionUpdates(MultiValueMap<String, String> allParams) {
        Map<String, String> updates = new HashMap<>();
        Pattern pattern = Pattern.compile("permissionUpdates\\[(\\d+)\\]");

        for (String key : allParams.keySet()) {
            Matcher matcher = pattern.matcher(key);
            if (matcher.matches()) {
                String permissionId = matcher.group(1);
                String value = allParams.getFirst(key);
                if (value != null) {
                    updates.put(permissionId, value);
                }
            }
        }
        return updates;
    }

    private List<String> parsePermissionDeletions(MultiValueMap<String, String> allParams) {
        List<String> deletions = new ArrayList<>();
        List<String> values = allParams.get("permissionDeletions[]");
        if (values != null) {
            deletions.addAll(values);
        }
        return deletions;
    }

    private List<Map<String, String>> parsePermissionAdditions(MultiValueMap<String, String> allParams) {
        List<Map<String, String>> additions = new ArrayList<>();
        Map<Integer, Map<String, String>> additionsByIndex = new HashMap<>();

        Pattern pattern = Pattern.compile("permissionAdditions\\[(\\d+)\\]\\[(\\w+)\\]");

        for (String key : allParams.keySet()) {
            Matcher matcher = pattern.matcher(key);
            if (matcher.matches()) {
                int index = Integer.parseInt(matcher.group(1));
                String field = matcher.group(2);
                String value = allParams.getFirst(key);

                additionsByIndex.computeIfAbsent(index, k -> new HashMap<>()).put(field, value);
            }
        }

        additionsByIndex.entrySet().stream().sorted(Map.Entry.comparingByKey())
                .forEach(entry -> additions.add(entry.getValue()));
        return additions;
    }
}
