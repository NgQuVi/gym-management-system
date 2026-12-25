package com.gymmanagement.api.admin.controller;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.gymmanagement.api.admin.member.AvatarStorage;
import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.GymApiMemberClient.MemberPage;
import com.gymmanagement.api.admin.member.GymApiMemberClient.MemberView;
import com.gymmanagement.api.admin.security.AdminSecurityConfig;
import com.gymmanagement.api.admin.security.AdminTokenRevocationHandler;
import com.gymmanagement.api.admin.security.GymApiAuthenticationProvider;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import com.gymmanagement.api.admin.security.PortalAccountGuard;
import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.shared.security.JwtService;
import com.gymmanagement.api.shared.security.SecurityConfig;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = MemberManagementController.class,
        excludeFilters = @org.springframework.context.annotation.ComponentScan.Filter(
                type = org.springframework.context.annotation.FilterType.ASSIGNABLE_TYPE,
                classes = com.gymmanagement.api.admin.member.MemberWebConfig.class))
@Import({SecurityConfig.class, AdminSecurityConfig.class, PortalAccountGuard.class})
class MemberManagementViewTest {
    @Autowired private MockMvc mvc;
    @MockitoBean private GymApiMemberClient client;
    @MockitoBean private AvatarStorage avatars;
    @MockitoBean private AppUserRepository accounts;
    @MockitoBean private JwtService jwt;
    @MockitoBean private GymApiAuthenticationProvider provider;
    @MockitoBean private AdminTokenRevocationHandler logout;

    @Test
    void staffListShowsActualMembershipStates() throws Exception {
        when(client.findAll(any(), any(), any(), any(), anyInt())).thenReturn(new MemberPage(List.of(
                member("ACTIVE", "Gói A", "ACTIVE"),
                member("ON_HOLD", "Gói B", "ON_HOLD"),
                member("EXPIRED", null, null)), 0, 1, 3, true, true));

        mvc.perform(get("/staff/members").with(authentication(staff())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Gói A · Đang sử dụng")))
                .andExpect(content().string(containsString("Gói B · Đang bảo lưu")))
                .andExpect(content().string(containsString("Đã hết hạn")));
    }

    @Test
    void staffDetailShowsExpiredInsteadOfNoPackage() throws Exception {
        MemberView expired = member("EXPIRED", null, null);
        when(client.findById(any(), eq(expired.id()))).thenReturn(expired);
        when(client.findSubscriptions(any(), eq(expired.id()))).thenReturn(List.of());

        mvc.perform(get("/staff/members/" + expired.id()).with(authentication(staff())))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Đã hết hạn")));
    }

    @Test
    void receptionistCannotDeleteMemberThroughApi() throws Exception {
        mvc.perform(delete("/api/v1/members/" + UUID.randomUUID())
                        .with(authentication(staff())))
                .andExpect(status().isForbidden());
    }

    private UsernamePasswordAuthenticationToken staff() {
        UUID accountId = UUID.randomUUID();
        GymApiPrincipal principal = new GymApiPrincipal(accountId.toString(), "Lễ tân", "0903000000",
                "staff@test.local", "RECEPTIONIST", "token", "refresh");
        when(accounts.findById(accountId)).thenReturn(Optional.of(new AppUser(
                "0903000000", "staff@test.local", "hash", UserRole.RECEPTIONIST, false)));
        return new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_RECEPTIONIST")));
    }

    private MemberView member(String membershipStatus, String packageName, String packageStatus) {
        return new MemberView(UUID.randomUUID().toString(), UUID.randomUUID().toString(),
                "Hội viên " + membershipStatus, "0903000001", "member@test.local",
                LocalDate.of(2000, 1, 1), "MALE", null, null, null, null,
                "MEMBER", "ACTIVE", packageName, packageStatus, membershipStatus,
                LocalDate.now(), false, Instant.now(), Instant.now());
    }
}
