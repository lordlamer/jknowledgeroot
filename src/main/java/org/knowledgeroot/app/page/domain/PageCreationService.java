package org.knowledgeroot.app.page.domain;

import lombok.RequiredArgsConstructor;
import org.knowledgeroot.app.page.api.PageDto;
import org.knowledgeroot.app.page.api.PageDtoConverter;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.space.SpaceService;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
@RequiredArgsConstructor
public class PageCreationService {
    private final PageDao pages;
    private final PagePermissionDao permissions;
    private final PageLabelDao labels;
    private final UserContext users;
    private final SpaceService spaces;
    private final org.springframework.context.ApplicationEventPublisher events;

    /** Children need edit access to the parent; root pages the edit level on the space (default space when unnamed). */
    public void requireCanCreate(Integer parent) {
        requireCanCreate(parent, null);
    }

    public void requireCanCreate(Integer parent, Integer spaceId) {
        if (parent != null && parent < 0) throw new ResponseStatusException(HttpStatus.BAD_REQUEST);
        var user = users.getUserContext();
        Integer userId = user.isGuest() ? null : Integer.valueOf(user.getUserId());
        if (parent != null && parent > 0) {
            if (!permissions.hasUserPermission(new PageId(parent), userId, PagePermission.PermissionLevel.EDIT)) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN);
            }
        } else if (!spaces.canCreateRootPage(spaceId == null ? spaces.defaultSpace().getId() : spaceId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN);
        }
    }

    @Transactional
    public int create(PageDto dto, List<String> pageLabels) {
        return create(dto, pageLabels, true);
    }

    /**
     * Creates the page; {@code announce} false skips the notification to the space's watchers, for imports that
     * create many pages at once (R67).
     */
    @Transactional
    public int create(PageDto dto, List<String> pageLabels, boolean announce) {
        if (dto.getSpaceId() != null) spaces.space(dto.getSpaceId());
        requireCanCreate(dto.getParent(), dto.getSpaceId());
        PageInput.validate(dto);
        PageInput.labels(pageLabels);
        var user = users.getUserContext();
        Integer actor = user.isGuest() ? null : Integer.valueOf(user.getUserId());
        LocalDateTime now = LocalDateTime.now();
        dto.setId(null);
        dto.setRevision(0L);
        dto.setParent(dto.getParent() == null ? 0 : dto.getParent());
        dto.setCreatedBy(actor);
        dto.setChangedBy(actor);
        dto.setCreateDate(now);
        dto.setChangeDate(now);
        dto.setActive(true);
        dto.setDeleted(false);
        int id = pages.createPage(new PageDtoConverter().convertBtoA(dto));
        permissions.createDefaultPermissions(new PageId(id), actor);
        labels.setForPage(new PageId(id), pageLabels);
        // A page created as published is news for the watchers of its space (R66); a draft is not yet.
        if (announce && !Boolean.FALSE.equals(dto.getPublished())) events.publishEvent(new PagePublished(new PageId(id), actor, null));
        return id;
    }
}
