package org.knowledgeroot.app.security.user.web;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.knowledgeroot.app.security.auth.DatabaseAuthentificationProvider;
import org.knowledgeroot.app.security.auth.PasswordService;
import org.knowledgeroot.app.security.config.WebSecurityConfig;
import org.knowledgeroot.app.security.context.domain.UserContext;
import org.knowledgeroot.app.security.context.domain.UserDetails;
import org.knowledgeroot.app.security.user.db.GroupMembershipService;
import org.knowledgeroot.app.security.user.domain.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.hamcrest.Matchers.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest(AdminController.class)
@Import({WebSecurityConfig.class, PasswordService.class, org.knowledgeroot.app.i18n.UiMessages.class})
class GroupMembershipWebTest {
    @Autowired MockMvc mvc;
    @MockitoBean UserDao users;
    @MockitoBean GroupDao groups;
    @MockitoBean UserContext context;
    @MockitoBean DatabaseAuthentificationProvider provider;
    @MockitoBean org.knowledgeroot.app.security.mfa.SecondFactorService secondFactors;
    @MockitoBean org.knowledgeroot.app.space.SpaceService spaces;
    @MockitoBean org.knowledgeroot.app.security.oidc.OidcAccountService oidcAccounts;
    @MockitoBean GroupMembershipService memberships;

    @BeforeEach
    void setUp() {
        when(context.getUserContext()).thenReturn(UserDetails.builder().userId("1").login("admin").role(UserDetails.Role.ADMIN).build());
        User alice = User.builder().id(new UserId(42)).login("alice").firstName("Alice").active(true).admin(false).build();
        User bob = User.builder().id(new UserId(43)).login("bob").active(false).admin(false).build();
        Group editors = Group.builder().id(new GroupId(7)).name("editors").description("").active(true).build();
        Group readers = Group.builder().id(new GroupId(8)).name("readers").description("").active(true).build();
        when(users.findById(new UserId(42))).thenReturn(alice);
        when(users.listUsers(any())).thenReturn(List.of(alice, bob));
        when(groups.findById(new GroupId(7))).thenReturn(editors);
        when(groups.listGroups(any())).thenReturn(List.of(editors, readers));
        when(oidcAccounts.identityOf(anyInt())).thenReturn(Optional.empty());
        when(memberships.groupsOfUser(42)).thenReturn(Set.of(7));
        when(memberships.usersOfGroup(7)).thenReturn(Set.of(43));
    }

    @Test
    void userEditFormListsGroupsWithCurrentMembershipsChecked() throws Exception {
        mvc.perform(get("/admin/users/42").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"groupsPresent\"")))
                .andExpect(content().string(matchesPattern("(?s).*name=\"groupIds\" value=\"7\"\\s+checked.*")))
                .andExpect(content().string(not(matchesPattern("(?s).*name=\"groupIds\" value=\"8\"\\s+checked.*"))));
    }

    @Test
    void groupEditFormListsUsersWithCurrentMembersChecked() throws Exception {
        mvc.perform(get("/admin/groups/7").with(user("admin").roles("ADMIN")))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("name=\"membersPresent\"")))
                .andExpect(content().string(matchesPattern("(?s).*name=\"userIds\" value=\"43\"\\s+checked.*")))
                .andExpect(content().string(not(matchesPattern("(?s).*name=\"userIds\" value=\"42\"\\s+checked.*"))));
    }

    @Test
    void savingTheUserFormReplacesItsGroups() throws Exception {
        mvc.perform(post("/admin/users/42").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("login", "alice").param("groupsPresent", "true").param("groupIds", "7", "8"))
                .andExpect(status().is3xxRedirection());
        verify(memberships).setGroupsOfUser(42, List.of(7, 8));
    }

    @Test
    void uncheckingEveryGroupRemovesAllMemberships() throws Exception {
        mvc.perform(post("/admin/users/42").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("login", "alice").param("groupsPresent", "true"))
                .andExpect(status().is3xxRedirection());
        verify(memberships).setGroupsOfUser(42, null);
    }

    @Test
    void savingTheGroupFormReplacesItsMembers() throws Exception {
        mvc.perform(post("/admin/groups/7").with(user("admin").roles("ADMIN")).with(csrf())
                        .param("name", "editors").param("membersPresent", "true").param("userIds", "42"))
                .andExpect(status().is3xxRedirection());
        verify(memberships).setUsersOfGroup(7, List.of(42));
    }

    @Test
    void requestsWithoutTheMembershipListLeaveMembershipsAlone() throws Exception {
        mvc.perform(post("/admin/users/42").with(user("admin").roles("ADMIN")).with(csrf()).param("login", "alice"))
                .andExpect(status().is3xxRedirection());
        mvc.perform(post("/admin/groups/7").with(user("admin").roles("ADMIN")).with(csrf()).param("name", "editors"))
                .andExpect(status().is3xxRedirection());
        verifyNoInteractions(memberships);
    }
}
