package com.gymmanagement.api.admin.controller;

import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.GymApiMemberClient.TrainingHistoryStatsView;
import com.gymmanagement.api.admin.member.GymApiMemberClient.TrainingHistoryView;
import com.gymmanagement.api.admin.security.AdminSecurityConfig;
import com.gymmanagement.api.admin.security.AdminTokenRevocationHandler;
import com.gymmanagement.api.admin.security.GymApiAuthenticationProvider;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import com.gymmanagement.api.admin.security.PortalAccountGuard;
import com.gymmanagement.api.attendance.controller.OperationsController;
import com.gymmanagement.api.attendance.service.CheckInService;
import com.gymmanagement.api.attendance.service.TrainingReportService;
import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.booking.repository.BookingRepository;
import com.gymmanagement.api.booking.repository.TrainingSessionRepository;
import com.gymmanagement.api.booking.service.TrainerReviewService;
import com.gymmanagement.api.booking.service.TrainingHistoryService;
import com.gymmanagement.api.shared.exception.GlobalExceptionHandler;
import com.gymmanagement.api.shared.security.JwtService;
import com.gymmanagement.api.shared.security.SecurityConfig;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.FilterType;
import org.springframework.context.annotation.Import;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.authentication;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

@WebMvcTest(
        controllers = {OperationsManagementController.class, OperationsController.class},
        excludeFilters = @ComponentScan.Filter(
                type = FilterType.ASSIGNABLE_TYPE,
                classes = com.gymmanagement.api.admin.member.MemberWebConfig.class))
@Import({SecurityConfig.class, AdminSecurityConfig.class, PortalAccountGuard.class, GlobalExceptionHandler.class})
class TrainingHistoryDateFilterTest {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final String EXPECTED_ERROR = "Ngày bắt đầu không được lớn hơn ngày kết thúc.";

    @Autowired MockMvc mvc;
    @MockitoBean GymApiMemberClient client;
    @MockitoBean CheckInService checkInService;
    @MockitoBean TrainingHistoryService trainingHistoryService;
    @MockitoBean TrainingReportService trainingReportService;
    @MockitoBean TrainerReviewService trainerReviewService;
    @MockitoBean AppUserRepository accounts;
    @MockitoBean JwtService jwt;
    @MockitoBean GymApiAuthenticationProvider provider;
    @MockitoBean AdminTokenRevocationHandler logout;

    private final UUID accountId = UUID.randomUUID();

    @Test
    void blocksInvertedDateRangeOnAdminTrainingHistoryPage() throws Exception {
        when(client.findTrainerOptions(any())).thenReturn(List.of());

        String html = mvc.perform(get("/admin/operations/training-history")
                        .with(authentication(portal("ADMIN")))
                        .param("fromDate", "2026-11-01")
                        .param("toDate", "2026-10-30"))
                .andExpect(status().isOk())
                .andExpect(view().name("operations/training-history"))
                .andExpect(model().attribute("fromDate", "2026-11-01"))
                .andExpect(model().attribute("toDate", "2026-10-30"))
                .andExpect(model().attribute("errorMessage", EXPECTED_ERROR))
                .andExpect(model().attributeDoesNotExist("history", "stats"))
                .andReturn().getResponse().getContentAsString();

        verify(client, never()).getTrainingHistory(any(), any(), any(), any(), any(), any());
        assertThat(html).contains(EXPECTED_ERROR);
        assertThat(html).contains("min=\"2026-11-01\"");
        assertThat(html).doesNotContain("Không tìm thấy buổi tập phù hợp với điều kiện tra cứu.");
    }

    @Test
    void allowsSameDayAndValidDateRangeOnAdminTrainingHistoryPage() throws Exception {
        when(client.findTrainerOptions(any())).thenReturn(List.of());
        when(client.getTrainingHistory(any(), any(), any(), any(), eq("2026-11-01"), eq("2026-11-01")))
                .thenReturn(new TrainingHistoryView(List.of(), new TrainingHistoryStatsView(0, 0, 0, 0)));

        mvc.perform(get("/admin/operations/training-history")
                        .with(authentication(portal("ADMIN")))
                        .param("fromDate", "2026-11-01")
                        .param("toDate", "2026-11-01"))
                .andExpect(status().isOk())
                .andExpect(view().name("operations/training-history"))
                .andExpect(model().attributeDoesNotExist("errorMessage"))
                .andExpect(model().attributeExists("history", "stats"));

        verify(client).getTrainingHistory(any(), any(), any(), any(), eq("2026-11-01"), eq("2026-11-01"));
    }

    @Test
    void blocksInvertedDateRangeOnTrainingHistoryRestApi() throws Exception {
        mvc.perform(get("/api/v1/operations/training-history")
                        .with(user(accountId.toString()).roles("ADMIN"))
                        .param("fromDate", "2026-11-01")
                        .param("toDate", "2026-10-30"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("BAD_REQUEST"))
                .andExpect(jsonPath("$.message").value(EXPECTED_ERROR));

        verify(trainingHistoryService, never()).findAll(any(), any(), any(), any(), any());
    }

    @Test
    @SuppressWarnings("unchecked")
    void serviceRejectsInvertedAndAdjacentInvertedDatesAndAllowsSameDay() {
        BookingRepository bookingRepo = mock(BookingRepository.class);
        TrainingSessionRepository sessionRepo = mock(TrainingSessionRepository.class);
        TrainingHistoryService service = new TrainingHistoryService(bookingRepo, sessionRepo);

        // 01/11/2026 -> 30/10/2026 (from > toExclusive)
        Instant fromNov1 = LocalDate.of(2026, 11, 1).atStartOfDay(VIETNAM).toInstant();
        Instant toOct30Exclusive = LocalDate.of(2026, 10, 30).plusDays(1).atStartOfDay(VIETNAM).toInstant();
        assertThatThrownBy(() -> service.findAll(null, null, null, fromNov1, toOct30Exclusive))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EXPECTED_ERROR);

        // 01/11/2026 -> 31/10/2026 (from == toExclusive due to plusDays(1))
        Instant toOct31Exclusive = LocalDate.of(2026, 10, 31).plusDays(1).atStartOfDay(VIETNAM).toInstant();
        assertThatThrownBy(() -> service.findAll(null, null, null, fromNov1, toOct31Exclusive))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage(EXPECTED_ERROR);

        verifyNoInteractions(bookingRepo, sessionRepo);

        // Same day 01/11/2026 -> 01/11/2026 (from < toExclusive) is valid
        when(bookingRepo.findAll(any(Specification.class), any(Sort.class))).thenReturn(List.of());
        Instant toNov1Exclusive = LocalDate.of(2026, 11, 1).plusDays(1).atStartOfDay(VIETNAM).toInstant();
        var response = service.findAll(null, null, null, fromNov1, toNov1Exclusive);
        assertThat(response.sessions()).isEmpty();
        assertThat(response.stats().total()).isZero();
    }

    private UsernamePasswordAuthenticationToken portal(String role) {
        var principal = new GymApiPrincipal(
                accountId.toString(), "Admin Test", "0900000001", "admin@pulsefit.vn", role, "token", "refresh");
        var account = new AppUser("0900000001", "admin@pulsefit.vn", "hash", UserRole.valueOf(role), false);
        when(accounts.findById(accountId)).thenReturn(Optional.of(account));
        return new UsernamePasswordAuthenticationToken(
                principal, null, List.of(new SimpleGrantedAuthority("ROLE_" + role)));
    }
}
