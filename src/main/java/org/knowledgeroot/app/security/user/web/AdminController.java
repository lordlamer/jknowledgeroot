package org.knowledgeroot.app.security.user.web;

import io.github.wimdeblauwe.htmx.spring.boot.mvc.HtmxRequest;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.knowledgeroot.app.security.auth.PasswordService;
import org.knowledgeroot.app.security.user.api.filter.GroupFilter;
import org.knowledgeroot.app.security.user.api.filter.UserFilter;
import org.knowledgeroot.app.security.user.domain.*;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;

import java.time.LocalDateTime;

@Controller
@Slf4j
@RequiredArgsConstructor
public class AdminController {
    /** Logins shown on a group card before "+n more". */
    private static final int SHOWN_MEMBERS = 5;
    /** Suggestions offered in the member field of a group. */
    private static final int CANDIDATE_LIMIT = 50;

    private final UserDao userImpl;
    private final org.knowledgeroot.app.i18n.UiMessages uiMessages;
    private final GroupDao groupImpl;
    private final PasswordService passwords;
    private final org.knowledgeroot.app.security.mfa.SecondFactorService secondFactors;
    private final org.knowledgeroot.app.space.SpaceService spaces;
    private final org.knowledgeroot.app.security.oidc.OidcAccountService oidcAccounts;
    private final org.knowledgeroot.app.security.user.db.GroupMembershipService memberships;

    /**
     * get all users
     */
    @GetMapping("/admin/users")
    public String showUsers(
            Model model,
            HtmxRequest htmxRequest
    ) {
        model.addAttribute(
                "users",
                userImpl.listUsers(
                        new UserFilter()
                )
        );
        model.addAttribute("ssoUsers", oidcAccounts.linkedUserIds());

        if(htmxRequest.isHtmxRequest()) {
            return "admin/users :: body";
        }

        return "admin/users";
    }

    /**
     * create new user form
     */
    @GetMapping("/admin/users/create")
    public String createUser(HtmxRequest htmxRequest) {
        if(htmxRequest.isHtmxRequest()) {
            return "admin/user/new :: body";
        }

        return "admin/user/new";
    }

    @PostMapping("/admin/users")
    public String saveUser(UserDto user) {
        log.debug("Create new user: login={}", user.getLogin());

        User newUser = User.builder()
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .login(user.getLogin())
                .email(user.getEmail())
                .password(passwords.encodeNewPassword(user.getPassword()))
                .admin(Boolean.TRUE.equals(user.getAdmin()))
                .language(org.knowledgeroot.app.i18n.Languages.normalise(user.getLanguage()))
                .timezone("UTC")
                .timeStart(LocalDateTime.now())
                .timeEnd(LocalDateTime.now())
                .active(true)
                .createdBy(1)
                .createDate(LocalDateTime.now())
                .changedBy(1)
                .changeDate(LocalDateTime.now())
                .deleted(false)
                .build();

        userImpl.createUser(newUser);

        return "redirect:/admin/users";
    }

    /**
     * show user edit form
     * @param id user id
     */
    @GetMapping("/admin/users/{id}")
    public String editUser(
            @PathVariable Integer id,
            Model model,
            HtmxRequest htmxRequest
    ) {
        model.addAttribute(
                "user",
                userImpl.findById(new UserId(id))
        );
        model.addAttribute("mfa", secondFactors.status(id));
        model.addAttribute("identity", oidcAccounts.identityOf(id).orElse(null));
        // Inactive groups are listed too, so saving the form keeps memberships in them.
        var existingGroups = new GroupFilter();
        existingGroups.setDeleted(false);
        model.addAttribute("groups", groupImpl.listGroups(existingGroups));
        model.addAttribute("memberOf", memberships.groupsOfUser(id));

        if(htmxRequest.isHtmxRequest()) {
            return "admin/user/edit :: body";
        }

        return "admin/user/edit";
    }

    /** Removes a user's second factor, for example after a lost phone; the user may set up a new one. */
    @PostMapping("/admin/users/{id}/mfa/reset")
    public String resetSecondFactor(@PathVariable Integer id) {
        secondFactors.remove(id);
        log.info("Second factor reset for user id={}", id);
        return "redirect:/admin/users/" + id;
    }

    @PostMapping("/admin/users/{id}")
    public String updateUser(@PathVariable Integer id, UserDto userDto,
                             @RequestParam(required = false) java.util.List<Integer> groupIds,
                             @RequestParam(required = false) Boolean groupsPresent) {
        // load user
        User user = userImpl.findById(new UserId(id));

        String replacement = passwords.encodeReplacement(userDto.getPassword());

        // update user
        user.setFirstName(userDto.getFirstName());
        user.setLastName(userDto.getLastName());
        user.setLogin(userDto.getLogin());
        user.setEmail(userDto.getEmail());
        user.setAdmin(Boolean.TRUE.equals(userDto.getAdmin()));
        // Only the user form carries the switch; other callers leave the setting alone.
        if (Boolean.TRUE.equals(userDto.getLocalLoginPresent())) user.setLocalLogin(Boolean.TRUE.equals(userDto.getLocalLogin()));
        user.setLanguage(org.knowledgeroot.app.i18n.Languages.normalise(userDto.getLanguage()));

        // update password if new password is set
        if (replacement != null) {
            user.setPassword(replacement);
        }

        userImpl.updateUser(user);
        // Only the user form carries the group list; other callers leave the memberships alone.
        if (Boolean.TRUE.equals(groupsPresent)) memberships.setGroupsOfUser(id, groupIds);

        log.debug("User updated: id={}, login={}", id, user.getLogin());

        return "redirect:/admin/users";
    }

    /**
     * delete user
     * @param id user id
     */
    @DeleteMapping("/admin/users/{id}")
    public ResponseEntity<String> deleteUser(@PathVariable Integer id, Model model) {
        log.info("Delete user with id: {}", id);

        // delete user
        userImpl.deleteUserById(new UserId(id));

        return ResponseEntity.ok().body("");
    }

    /**
     * show all groups
     */
    @GetMapping("/admin/groups")
    public String showGroups(
            Model model,
            HtmxRequest htmxRequest
    ) {

        model.addAttribute(
                "groups",
                groupImpl.listGroups(
                        new GroupFilter()
                )
        );
        model.addAttribute("memberSummaries", memberships.summaries(SHOWN_MEMBERS));

        if(htmxRequest.isHtmxRequest()) {
            return "admin/groups :: body";
        }

        return "admin/groups";
    }

    /**
     * create new group form
     */
    @GetMapping("/admin/groups/create")
    public String createGroup(HtmxRequest htmxRequest) {
        if (htmxRequest.isHtmxRequest()) {
            return "admin/group/new :: body";
        }

        return "admin/group/new";
    }

    /**
     * save new group and redirect to group list
     * @param group group object
     */
    @PostMapping("/admin/groups")
    public String saveGroup(GroupDto group) {
        log.debug("Create new group: {}", group);

        Group newGroup = Group.builder()
                .name(group.getName())
                .description(group.getDescription())
                .active(true)
                .createdBy(1)
                .createDate(LocalDateTime.now())
                .changedBy(1)
                .changeDate(LocalDateTime.now())
                .deleted(false)
                .build();

        groupImpl.createGroup(newGroup);

        return "redirect:/admin/groups";
    }

    @PostMapping("/admin/groups/{id}")
    public String updateGroup(@PathVariable Integer id, GroupDto groupDto,
                              @RequestParam(required = false) java.util.List<Integer> userIds,
                              @RequestParam(required = false) Boolean membersPresent) {
        // load group
        Group group = groupImpl.findById(new GroupId(id));

        // update group
        group.setName(groupDto.getName());
        group.setDescription(groupDto.getDescription());

        groupImpl.updateGroup(group);
        // Only forms that show the member field set members; an empty selection then removes them all.
        if (Boolean.TRUE.equals(membersPresent)) memberships.setMembers(id, userIds);

        log.debug("Group updated: {}", group);

        return "redirect:/admin/groups";
    }

    /**
     * show group edit form
     * @param id group id
     */
    @GetMapping("/admin/groups/{id}")
    public String editGroup(
            @PathVariable Integer id,
            Model model,
            HtmxRequest htmxRequest
    ) {
        model.addAttribute(
                "group",
                groupImpl.findById(new GroupId(id))
        );
        model.addAttribute("members", memberships.members(id));

        if(htmxRequest.isHtmxRequest()) {
            return "admin/group/edit :: body";
        }

        return "admin/group/edit";
    }

    /** Users matching {@code q} that are not members of the group yet, for the member field on the group page. */
    @GetMapping(value = "/admin/groups/{id}/member-candidates", produces = org.springframework.http.MediaType.APPLICATION_JSON_VALUE)
    @org.springframework.web.bind.annotation.ResponseBody
    public java.util.List<org.knowledgeroot.app.security.user.db.GroupMembershipService.Member> groupMemberCandidates(
            @PathVariable Integer id, @RequestParam(required = false) String q) {
        String query = q == null ? "" : q.strip();
        if (query.length() > 255) query = query.substring(0, 255);
        return memberships.candidates(id, query, CANDIDATE_LIMIT);
    }

    /**
     * delete group
     * @param id group id
     */
    @DeleteMapping("/admin/groups/{id}")
    public ResponseEntity<String> deleteGroup(@PathVariable Integer id, Model model) {
        log.info("Delete group with id: {}", id);

        // delete group
        groupImpl.deleteGroupById(new GroupId(id));

        return ResponseEntity.ok().body("");
    }

    /**
     * show permissions
     */
    @GetMapping("/admin/permissions")
    public String showPermissions(@RequestParam(required = false) String saved, Model model, HtmxRequest htmxRequest) {
        permissionsModel(model);
        model.addAttribute("saved", saved != null);
        if (htmxRequest.isHtmxRequest()) {
            return "admin/permissions :: body";
        }

        return "admin/permissions";
    }

    /** Grants the global right to create spaces to a user, a group or every signed-in user. */
    @PostMapping("/admin/permissions/create-space")
    public String allowSpaceCreation(@RequestParam String roleType, @RequestParam(required = false) Integer roleId,
                                     Model model, HtmxRequest htmxRequest) {
        try {
            spaces.allowSpaceCreation(roleType, roleId);
        } catch (org.springframework.web.server.ResponseStatusException e) {
            if (e.getStatusCode().value() != 400 && e.getStatusCode().value() != 409) throw e;
            permissionsModel(model);
            model.addAttribute("error", uiMessages.reason(e));
            return htmxRequest.isHtmxRequest() ? "admin/permissions :: body" : "admin/permissions";
        }
        return "redirect:/admin/permissions?saved";
    }

    @PostMapping("/admin/permissions/create-space/{grantId}/delete")
    public String revokeSpaceCreation(@PathVariable int grantId) {
        spaces.revokeSpaceCreation(grantId);
        return "redirect:/admin/permissions?saved";
    }

    private void permissionsModel(Model model) {
        model.addAttribute("spaceCreators", spaces.spaceCreators());
        model.addAttribute("users", userImpl.listUsers(activeUsers()));
        model.addAttribute("groups", groupImpl.listGroups(activeGroups()));
    }

    private static UserFilter activeUsers() {
        var filter = new UserFilter();
        filter.setActive(true);
        filter.setDeleted(false);
        return filter;
    }

    private static GroupFilter activeGroups() {
        var filter = new GroupFilter();
        filter.setActive(true);
        filter.setDeleted(false);
        return filter;
    }
}
