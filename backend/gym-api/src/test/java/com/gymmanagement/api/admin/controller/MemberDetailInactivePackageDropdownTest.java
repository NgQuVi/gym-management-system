package com.gymmanagement.api.admin.controller;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

import com.gymmanagement.api.admin.member.AvatarStorage;
import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.GymApiMemberClient.MemberView;
import com.gymmanagement.api.admin.member.GymApiMemberClient.PackageView;
import com.gymmanagement.api.admin.member.GymApiMemberClient.SubscriptionView;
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
import java.math.BigDecimal;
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
class MemberDetailInactivePackageDropdownTest {

    @Autowired MockMvc mvc;
    @MockitoBean GymApiMemberClient client;
    @MockitoBean AvatarStorage avatarStorage;
    @MockitoBean AppUserRepository accounts;
    @MockitoBean JwtService jwt;
    @MockitoBean GymApiAuthenticationProvider provider;
    @MockitoBean AdminTokenRevocationHandler logout;

    @Test
    void hidesInactivePackagesFromRenewalDropdownWhileKeepingCurrentSubscriptionDisplay() throws Exception {
        String memberId = UUID.randomUUID().toString();
        String activePkgId = UUID.randomUUID().toString();
        String inactivePkgId = UUID.randomUUID().toString();
        Instant now = Instant.now();
        LocalDate today = LocalDate.of(2026, 12, 18);

        when(client.findById(any(), eq(memberId))).thenReturn(new MemberView(
                memberId, UUID.randomUUID().toString(), "Member A", "0901234567", "membera@gym.local",
                LocalDate.of(1999, 1, 1), "MALE", null, null, null, null,
                "MEMBER", "ACTIVE", "Gói 1", "ACTIVE", "ACTIVE", today.plusDays(9), false, now, now));

        when(client.findSubscriptions(any(), eq(memberId))).thenReturn(List.of(
                new SubscriptionView(UUID.randomUUID().toString(), "Gói 1", 30,
                        today.minusDays(20), today.plusDays(9), 0, 0, "ACTIVE", now)));

        when(client.findPackages(any())).thenReturn(List.of(
                new PackageView(activePkgId, "PKG-2", "Gói Đang Kinh Doanh", "Mô tả",
                        30, new BigDecimal("600000"), 0, "ACTIVE", now),
                new PackageView(inactivePkgId, "PKG-1", "Gói 1", "Đã tạm ngưng",
                        30, new BigDecimal("500000"), 0, "INACTIVE", now)));

        when(client.findCheckIns(any(), eq(memberId))).thenReturn(List.of());
        when(client.findMeasurements(any(), eq(memberId))).thenReturn(List.of());

        mvc.perform(get("/admin/members/" + memberId).with(authentication(portal(UserRole.ADMIN))))
                .andExpect(status().isOk())
                .andExpect(view().name("members/detail"))
                .andExpect(content().string(containsString("<td>Gói 1</td>")))
                .andExpect(content().string(containsString("value=\"" + activePkgId + "\"")))
                .andExpect(content().string(not(containsString("value=\"" + inactivePkgId + "\""))));

        mvc.perform(get("/staff/members/" + memberId).with(authentication(portal(UserRole.RECEPTIONIST))))
                .andExpect(status().isOk())
                .andExpect(view().name("members/detail"))
                .andExpect(content().string(containsString("<td>Gói 1</td>")))
                .andExpect(content().string(containsString("value=\"" + activePkgId + "\"")))
                .andExpect(content().string(not(containsString("value=\"" + inactivePkgId + "\""))));
    }

    private UsernamePasswordAuthenticationToken portal(UserRole role) {
        UUID accountId = UUID.randomUUID();
        var principal = new GymApiPrincipal(accountId.toString(), "Nhân sự", "0909999999",
                "staff@gym.local", role.name(), "token", "refresh");
        when(accounts.findById(accountId)).thenReturn(Optional.of(
                new AppUser("0909999999", "staff@gym.local", "hash", role, false)));
        return new UsernamePasswordAuthenticationToken(principal, null,
                List.of(new SimpleGrantedAuthority("ROLE_" + role.name())));
    }
}
