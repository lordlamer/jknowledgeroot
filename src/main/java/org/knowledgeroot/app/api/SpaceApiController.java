package org.knowledgeroot.app.api;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.domain.PageFilter;
import org.knowledgeroot.app.space.CurrentSpace;
import org.knowledgeroot.app.space.Space;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Spaces for app clients: the ones the viewer may enter, their details and root pages. */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
class SpaceApiController {
    private final ApiSupport api;
    private final SpaceService spaces;
    private final CurrentSpace currentSpace;
    private final org.knowledgeroot.app.page.domain.PageDao pages;
    private final org.knowledgeroot.app.page.template.PageTemplateService templates;
    private final org.knowledgeroot.app.notification.NotificationService notifications;

    /** Spaces the viewer may enter; {@code current} marks the one the session last opened. */
    @GetMapping("/spaces")
    List<ApiModels.SpaceInfo> list() {
        int current = currentSpace.currentId();
        return spaces.visibleSpaces().stream().map(space -> info(space, space.getId() == current)).toList();
    }

    @GetMapping("/spaces/{id}")
    ApiModels.SpaceDetail detail(@PathVariable int id) {
        spaces.requireView(id);
        Space space = spaces.space(id);
        var roots = new PageFilter();
        roots.setSpaceId(id);
        roots.setParent(0);
        roots.setDeleted(false);
        roots.setLimit(101);
        var rootPages = pages.listVisiblePages(roots, api.viewer()).stream().limit(100).map(ApiModels.PageRef::of).toList();
        return new ApiModels.SpaceDetail(info(space, currentSpace.currentId() == id), rootPages);
    }

    /** The page templates of a space (R65) for the app's "new page" screen; needs the view level on the space. */
    @GetMapping("/spaces/{id}/templates")
    List<ApiModels.Template> templates(@PathVariable int id) {
        return templates.listForSpace(id).stream().map(ApiModels.Template::of).toList();
    }

    /** Adds a template to the space; space administrators only (roadmap 1.3). */
    @PostMapping("/spaces/{id}/templates")
    @ResponseStatus(HttpStatus.CREATED)
    ApiModels.Template createTemplate(@PathVariable int id, @RequestBody ApiModels.TemplateInput input) {
        api.requireUser();
        return ApiModels.Template.of(templates.create(id, input.name(), input.content(), input.labels()));
    }

    /** One template; needs the view level on its space. */
    @GetMapping("/templates/{id}")
    ApiModels.Template template(@PathVariable int id) {
        return ApiModels.Template.of(templates.template(id));
    }

    /** Replaces name, content and labels of a template; space administrators only (roadmap 1.3). */
    @PutMapping("/templates/{id}")
    ApiModels.Template updateTemplate(@PathVariable int id, @RequestBody ApiModels.TemplateInput input) {
        api.requireUser();
        return ApiModels.Template.of(templates.update(id, input.name(), input.content(), input.labels()));
    }

    @DeleteMapping("/templates/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void deleteTemplate(@PathVariable int id) {
        api.requireUser();
        templates.delete(id);
    }

    /** Remembers the space for the session, like the switcher in the web sidebar. */
    @PostMapping("/spaces/{id}/open")
    ApiModels.SpaceInfo open(@PathVariable int id) {
        spaces.requireView(id);
        currentSpace.switchTo(id);
        return info(spaces.space(id), true);
    }

    private ApiModels.SpaceInfo info(Space space, boolean current) {
        if (space == null) throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Space not found.");
        return new ApiModels.SpaceInfo(space.getId(), space.getKey(), space.getName(), space.getDescription(),
                space.getHomePageId(), space.isArchived(), spaces.canCreateRootPage(space.getId()), spaces.canManage(space.getId()), current,
                api.viewer() != null && notifications.watchesSpace(api.viewer(), space.getId()));
    }
}
