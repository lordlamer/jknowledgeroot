package org.knowledgeroot.app.api;

import org.knowledgeroot.app.file.domain.File;
import org.knowledgeroot.app.page.domain.Page;
import org.knowledgeroot.app.page.domain.PageComment;
import org.knowledgeroot.app.page.domain.PagePermission;
import org.knowledgeroot.app.page.domain.PageRevision;
import org.knowledgeroot.app.page.domain.RevisionDiff;
import org.knowledgeroot.app.security.user.domain.Group;
import org.knowledgeroot.app.security.user.domain.User;

import tools.jackson.databind.annotation.JsonSerialize;

import java.time.LocalDateTime;
import java.util.List;

/** JSON shapes of the client API. Field names are part of the public contract. */
public final class ApiModels {
    private ApiModels() {}

    public record CurrentUser(int id, String login, String firstName, String lastName, String email, boolean admin) {}

    public record Csrf(String headerName, String token) {}

    /** {@code singleSignOn} names the OpenID Connect provider (R64) when one is configured, null otherwise. */
    public record Capabilities(boolean canCreateRootPage, boolean recoveryEnabled, long uploadMaxFileBytes,
                               int uploadMaxFiles, String singleSignOn) {}

    /** pending: the password was accepted and a code (requirement verify) or an enrolment (enrol) is owed. */
    public record SecondFactor(boolean pending, String requirement, boolean enrolled, String policy) {}

    public record SessionInfo(boolean authenticated, CurrentUser user, Capabilities capabilities, Csrf csrf,
                              String serverVersion, SecondFactor mfa) {}

    public record CodeRequest(String code) {}

    public record SecondFactorStatus(boolean enrolled, @JsonSerialize(using = ServerTime.class) LocalDateTime enrolledAt,
                                     int recoveryCodesLeft, boolean required, String policy) {}

    /** Shown once; {@code qrSvg} is an inline SVG of the otpauth URI, {@code secret} the manual key. */
    public record SecondFactorEnrolment(String secret, String otpauthUri, String qrSvg) {}

    /** {@code authenticated} is true when a pending sign-in was completed by the confirmation. */
    public record SecondFactorConfirmed(List<String> recoveryCodes, boolean authenticated) {}

    public record SecondFactorRemoval(String currentPassword, String code) {}

    public record LoginRequest(String username, String password) {}

    public record EmailRequest(String email) {}

    public record SpaceInfo(int id, String key, String name, String description, Integer homePageId, boolean archived,
                            boolean canCreateRootPage, boolean canManage, boolean current, boolean watched) {}

    public record SpaceDetail(SpaceInfo space, List<PageRef> rootPages) {}

    /** Space of a page as seen in page details and search hits. */
    public record SpaceRef(int id, String key, String name) {}

    /** A page offered by the link suggestions of the editor. */
    public record PageSuggestion(int id, String name, List<String> path, SpaceRef space) {}

    public record PageRef(int id, String name) {
        static PageRef of(Page page) { return new PageRef(page.getPageId().value(), page.getName()); }
    }

    public record TreeNode(int id, String name, Integer parent, long revision, boolean hasChildren, boolean starred, boolean draft) {}

    public record TreeResponse(PageRef parent, List<TreeNode> items, Integer nextAfter) {}

    public record FileInfo(int id, int pageId, String name, Integer size, String type, Integer downloads,
                           Integer createdBy, @JsonSerialize(using = ServerTime.class) LocalDateTime createDate) {
        static FileInfo of(File file) {
            return new FileInfo(file.getId(), file.getPageId(), file.getName(), file.getSize(), file.getType(),
                    file.getDownloads(), file.getCreatedBy(), file.getCreateDate());
        }
    }

    public record PageDetail(int id, long revision, SpaceRef space, Integer parent, String name, String content, List<String> labels,
                             List<PageRef> breadcrumb, boolean deleted,
                             Integer createdBy, String createdByLogin, @JsonSerialize(using = ServerTime.class) LocalDateTime createDate,
                             Integer changedBy, String changedByLogin, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate,
                             boolean canEdit, boolean canStar, boolean starred, boolean canComment,
                             boolean canManagePermissions, List<FileInfo> files, int commentCount,
                             boolean published, boolean hasWorkingCopy, boolean watched) {}

    /** The working copy of a page (R62): autosaved editor state that readers do not see yet. */
    public record WorkingCopy(int pageId, String name, String content, List<String> labels, long baseRevision, boolean stale,
                              Integer changedBy, String changedByLogin, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate) {}

    public record PublishInput(Long revision) {}

    /**
     * {@code space} names the space of a new root page; children take the parent's space. {@code template} (R65)
     * fills name, content and labels of a new page from a template of that space where they are not given.
     */
    public record PageInput(Integer parent, Integer space, String name, String content, List<String> labels, Long revision,
                            Boolean published, Integer template) {}

    /** A page template of a space (R65): the starting name, content and labels for a new page. */
    public record Template(int id, int spaceId, String name, String content, List<String> labels,
                           Integer changedBy, String changedByLogin, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate) {
        static Template of(org.knowledgeroot.app.page.template.PageTemplate template) {
            return new Template(template.id(), template.spaceId(), template.name(), template.content(), template.labels(),
                    template.changedBy(), template.changedByLogin(), template.changeDate());
        }
    }

    public record Created(int id) {}

    /** Name, content (HTML, sanitized) and labels of a page template. */
    public record TemplateInput(String name, String content, List<String> labels) {}

    public record Comment(int id, int pageId, Integer userId, String authorName, String authorLogin, String content,
                          @JsonSerialize(using = ServerTime.class) LocalDateTime createDate, boolean canDelete) {
        static Comment of(PageComment comment, Integer viewer, boolean admin) {
            boolean own = comment.getUserId() != null && comment.getUserId().equals(viewer);
            return new Comment(comment.getId(), comment.getPageId().value(), comment.getUserId(),
                    comment.getAuthorDisplayName(), comment.getAuthorLogin(), comment.getContent(),
                    comment.getCreateDate(), viewer != null && (own || admin));
        }
    }

    public record CommentInput(String content) {}

    public record PermissionEntry(int id, String roleType, Integer roleId, String roleName, String level) {
        static PermissionEntry of(PagePermission permission) {
            return new PermissionEntry(permission.getId(), permission.getRoleType().getValue(), permission.getRoleId(),
                    permission.getRoleName(), permission.getPermissionLevel().getValue());
        }
    }

    public record PermissionInfo(int pageId, boolean inherits, PageRef source, boolean hasParent,
                                 List<PermissionEntry> entries) {}

    public record PermissionInput(String roleType, Integer roleId, String level) {}

    public record PermissionModeInput(boolean inherit) {}

    public record Principal(int id, String name, String detail) {}

    public record Principals(List<Principal> users, List<Principal> groups) {}

    public record RevisionSummary(int id, long revision, String name, @JsonSerialize(using = ServerTime.class) LocalDateTime changedAt, boolean labelsCaptured) {
        static RevisionSummary of(PageRevision revision) {
            return new RevisionSummary(revision.id(), revision.revision(), revision.name(), revision.changedAt(),
                    revision.labelsCaptured());
        }
    }

    public record HistoryPage(int id, String name, long revision, boolean deleted, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate) {
        static HistoryPage of(Page page) {
            return new HistoryPage(page.getPageId().value(), page.getName(), page.getRevision(),
                    Boolean.TRUE.equals(page.getDeleted()), page.getChangeDate());
        }
    }

    public record HistoryResponse(HistoryPage page, List<RevisionSummary> items, int start, boolean hasNext) {}

    public record RevisionDetail(int id, long revision, String name, String content, @JsonSerialize(using = ServerTime.class) LocalDateTime changedAt,
                                 boolean labelsCaptured, List<String> labels, HistoryPage page) {}

    public record DiffPart(String kind, String text) {
        static List<DiffPart> of(List<RevisionDiff.Part> parts) {
            return parts.stream().map(part -> new DiffPart(part.kind(), part.text())).toList();
        }
    }

    public record CompareSide(int id, long revision, String name, @JsonSerialize(using = ServerTime.class) LocalDateTime changedAt, boolean current) {}

    public record CompareResponse(HistoryPage page, CompareSide left, CompareSide right, List<DiffPart> nameDiff,
                                  List<DiffPart> textDiff, List<DiffPart> contentDiff) {}

    public record RevisionInput(Long revision) {}

    /** {@code space}: the space whose top level receives the page when {@code parent} is 0. */
    public record MoveInput(int parent, Integer space, Long revision) {}

    public record MoveOptions(PageRef page, int currentParent, List<PageRef> currentPath, int parent, SpaceRef space,
                              List<PageRef> destinationPath, List<MoveCandidate> items, int start, boolean hasNext,
                              boolean alreadyHere, boolean validDestination, boolean inherits) {}

    public record MoveCandidate(int id, String name) {}

    /** {@code attachment} names the attachment whose text matched (R68), null when the page itself did. */
    public record SearchHit(int id, String name, String snippet, List<String> path, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate, SpaceRef space, boolean draft,
                            String attachment) {}

    public record SearchResponse(String query, List<SearchHit> items, int start, boolean hasNext) {}

    public record DeletedPage(int id, String name, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate, String changedByLogin) {}

    public record DeletedResponse(List<DeletedPage> items, int start, boolean hasNext) {}

    public record Profile(String login, String email, String firstName, String lastName) {}

    public record PasswordChange(String currentPassword, String newPassword, String confirmPassword) {}

    public record RecoveryStatus(boolean enabled, String email, boolean verified) {}

    public record CurrentPassword(String currentPassword) {}

    public record AdminUser(int id, String login, String firstName, String lastName, String email, boolean admin,
                            boolean active, @JsonSerialize(using = ServerTime.class) LocalDateTime createDate, @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate) {
        static AdminUser of(User user) {
            return new AdminUser(user.getId().value(), user.getLogin(), user.getFirstName(), user.getLastName(),
                    user.getEmail(), Boolean.TRUE.equals(user.getAdmin()), Boolean.TRUE.equals(user.getActive()),
                    user.getCreateDate(), user.getChangeDate());
        }
    }

    public record AdminUserInput(String login, String firstName, String lastName, String email, String password,
                                 Boolean admin, Boolean active) {}

    public record AdminGroup(int id, String name, String description, boolean active, @JsonSerialize(using = ServerTime.class) LocalDateTime createDate,
                             @JsonSerialize(using = ServerTime.class) LocalDateTime changeDate) {
        static AdminGroup of(Group group) {
            return new AdminGroup(group.getId().value(), group.getName(), group.getDescription(),
                    Boolean.TRUE.equals(group.getActive()), group.getCreateDate(), group.getChangeDate());
        }
    }

    public record AdminGroupInput(String name, String description) {}

    /** One entry of the notification history (R66); {@code text} is the ready sentence in the request language. */
    public record NotificationEntry(int id, String kind, Integer pageId, String pageName, String actorLogin, String detail, String text,
                                    @JsonSerialize(using = ServerTime.class) LocalDateTime createDate, boolean unread) {}

    public record NotificationList(List<NotificationEntry> items, int start, boolean hasNext, int unread) {}

    /** {@code frequency} is immediate, hourly, daily or never; {@code mailsEnabled} says whether the server sends mails at all. */
    public record NotificationPreference(String frequency, Boolean mentions, Boolean mailsEnabled) {}
}
