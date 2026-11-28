package com.gymmanagement.api.admin.member;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import com.gymmanagement.api.staff.dto.ReceptionistDtos.*;
import com.gymmanagement.api.auth.dto.ChangePasswordRequest;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;
import java.util.function.Function;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;
import org.springframework.web.util.UriComponentsBuilder;

@Service
public class GymApiMemberClient {
    private final RestClient restClient;
    private final ObjectMapper objectMapper;

    public GymApiMemberClient(RestClient gymApiRestClient, ObjectMapper objectMapper) {
        this.restClient = gymApiRestClient;
        this.objectMapper = objectMapper;
    }

    public MemberPage findAll(
            GymApiPrincipal principal,
            String query,
            String accountStatus,
            String membershipStatus,
            int page) {
        return findAll(principal, query, accountStatus, membershipStatus, page, 15);
    }

    public MemberPage findAll(
            GymApiPrincipal principal,
            String query,
            String accountStatus,
            String membershipStatus,
            int page,
            int size) {
        String uri = UriComponentsBuilder.fromPath("/api/v1/members")
                .queryParamIfPresent("query", optional(query))
                .queryParamIfPresent("accountStatus", optional(accountStatus))
                .queryParamIfPresent("membershipStatus", optional(membershipStatus))
                .queryParam("page", Math.max(page, 0))
                .queryParam("size", Math.min(Math.max(size, 1), 100))
                .build()
                .toUriString();
        return authorized(principal, token -> restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(MemberPage.class));
    }

    public MemberView findById(GymApiPrincipal principal, String memberId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/members/{memberId}", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(MemberView.class));
    }

    public MemberView create(GymApiPrincipal principal, MemberPayload payload) {
        return authorized(principal, token -> restClient.post()
                .uri("/api/v1/members")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(MemberView.class));
    }

    public MemberView update(GymApiPrincipal principal, String memberId, MemberPayload payload) {
        return authorized(principal, token -> restClient.put()
                .uri("/api/v1/members/{memberId}", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(MemberView.class));
    }

    public MemberView updateActiveStatus(GymApiPrincipal principal, String memberId, boolean active) {
        return authorized(principal, token -> restClient.patch()
                .uri("/api/v1/members/{memberId}/active-status", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ActiveStatusPayload(active))
                .retrieve()
                .body(MemberView.class));
    }

    public List<SubscriptionView> findSubscriptions(GymApiPrincipal principal, String memberId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/members/{memberId}/subscriptions", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    public SubscriptionView createSubscription(GymApiPrincipal principal, String memberId, CreateSubscriptionPayload payload) {
        return authorized(principal, token -> restClient.post()
                .uri("/api/v1/members/{memberId}/subscriptions", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(SubscriptionView.class));
    }

    public void endHoldEarly(GymApiPrincipal principal, String memberId) {
        authorized(principal, token -> restClient.post()
                .uri("/api/v1/members/{memberId}/hold/end-early", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .toBodilessEntity());
    }

    public List<CheckInView> findCheckIns(GymApiPrincipal principal, String memberId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/members/{memberId}/check-ins", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    public List<MeasurementView> findMeasurements(GymApiPrincipal principal, String memberId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/members/{memberId}/measurements", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    public List<PackageView> findPackages(GymApiPrincipal principal) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/packages")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    public PackageView createPackage(GymApiPrincipal principal, PackagePayload payload) {
        return authorized(principal, token -> restClient.post()
                .uri("/api/v1/packages")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(PackageView.class));
    }

    public MemberView updateLockedStatus(GymApiPrincipal principal, String memberId, boolean locked) {
        return authorized(principal, token -> restClient.patch()
                .uri("/api/v1/members/{memberId}/lock-status", memberId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new LockStatusPayload(locked))
                .retrieve()
                .body(MemberView.class));
    }

    public List<MemberView> findByPhone(GymApiPrincipal principal, String phone) {
        String uri = UriComponentsBuilder.fromPath("/api/v1/members/phone-search")
                .queryParam("phone", phone)
                .build().encode().toUriString();
        return authorized(principal, token -> restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    public PackageView findPackage(GymApiPrincipal principal, String packageId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/packages/{packageId}", packageId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(PackageView.class));
    }

    public PackageView updatePackage(GymApiPrincipal principal, String packageId, PackagePayload payload) {
        return authorized(principal, token -> restClient.put()
                .uri("/api/v1/packages/{packageId}", packageId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(PackageView.class));
    }

    public PackageView updatePackageStatus(
            GymApiPrincipal principal, String packageId, PackageStatusPayload payload) {
        return authorized(principal, token -> restClient.patch()
                .uri("/api/v1/packages/{packageId}/status", packageId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(PackageView.class));
    }

    public List<TrainerView> findTrainers(GymApiPrincipal principal) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/trainers")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(new ParameterizedTypeReference<>() {}));
    }

    public TrainerView findTrainer(GymApiPrincipal principal, String trainerId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/trainers/{trainerId}", trainerId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(TrainerView.class));
    }

    public TrainerView createTrainer(GymApiPrincipal principal, TrainerPayload payload) {
        return authorized(principal, token -> restClient.post()
                .uri("/api/v1/trainers")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(TrainerView.class));
    }

    public TrainerView updateTrainer(GymApiPrincipal principal, String trainerId, TrainerPayload payload) {
        return authorized(principal, token -> restClient.put()
                .uri("/api/v1/trainers/{trainerId}", trainerId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(TrainerView.class));
    }

    public TrainerView updateTrainerActiveStatus(GymApiPrincipal principal, String trainerId, boolean active) {
        return authorized(principal, token -> restClient.patch()
                .uri("/api/v1/trainers/{trainerId}/active-status", trainerId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(new ActiveStatusPayload(active))
                .retrieve()
                .body(TrainerView.class));
    }

    public ScheduleView weeklySchedule(GymApiPrincipal principal, String date, String trainerId, String status) {
        return weeklySchedule(principal, date, null, trainerId, status);
    }

    public ScheduleView weeklySchedule(
            GymApiPrincipal principal, String date, String keyword, String trainerId, String status) {
        return authorized(principal, token -> restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/schedule/weekly")
                        .queryParamIfPresent("date", optional(date))
                        .queryParamIfPresent("keyword", optional(keyword))
                        .queryParamIfPresent("trainerId", optional(trainerId))
                        .queryParamIfPresent("status", optional(status))
                        .build())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(ScheduleView.class));
    }

    public ScheduleView dailySchedule(GymApiPrincipal principal, String date, String trainerId, String status) {
        return dailySchedule(principal, date, null, trainerId, status);
    }

    public ScheduleView dailySchedule(
            GymApiPrincipal principal, String date, String keyword, String trainerId, String status) {
        return authorized(principal, token -> restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/schedule/daily")
                        .queryParamIfPresent("date", optional(date))
                        .queryParamIfPresent("keyword", optional(keyword))
                        .queryParamIfPresent("trainerId", optional(trainerId))
                        .queryParamIfPresent("status", optional(status))
                        .build())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(ScheduleView.class));
    }

    public ScheduleView rangeSchedule(
            GymApiPrincipal principal, String fromDate, String toDate,
            String keyword, String trainerId, String status) {
        return authorized(principal, token -> restClient.get()
                .uri(uriBuilder -> uriBuilder
                        .path("/api/v1/schedule/range")
                        .queryParamIfPresent("fromDate", optional(fromDate))
                        .queryParamIfPresent("toDate", optional(toDate))
                        .queryParamIfPresent("keyword", optional(keyword))
                        .queryParamIfPresent("trainerId", optional(trainerId))
                        .queryParamIfPresent("status", optional(status))
                        .build())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(ScheduleView.class));
    }

    public ScheduleDetailView getScheduleDetail(GymApiPrincipal principal, String bookingId) {
        return authorized(principal, token -> restClient.get()
                .uri("/api/v1/schedule/{bookingId}", bookingId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(ScheduleDetailView.class));
    }

    public OperationsDashboardView getOperationsDashboard(
            GymApiPrincipal principal,
            String date,
            String gate,
            String status,
            String query) {
        var builder = UriComponentsBuilder.fromPath("/api/v1/operations/dashboard");
        if (date != null && !date.isBlank()) builder.queryParam("date", date);
        if (gate != null && !gate.isBlank()) builder.queryParam("gate", gate);
        if (status != null && !status.isBlank()) builder.queryParam("status", status);
        if (query != null && !query.isBlank()) builder.queryParam("query", query);
        String uri = builder.toUriString();
        return authorized(principal, token -> restClient.get()
                .uri(uri)
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(OperationsDashboardView.class));
    }

    public TrainingHistoryView getTrainingHistory(
            GymApiPrincipal principal,
            String query,
            String trainerId,
            String status,
            String fromDate,
            String toDate) {
        var builder = UriComponentsBuilder.fromPath("/api/v1/operations/training-history");
        if (query != null && !query.isBlank()) builder.queryParam("query", query);
        if (trainerId != null && !trainerId.isBlank()) builder.queryParam("trainerId", trainerId);
        if (status != null && !status.isBlank()) builder.queryParam("status", status);
        if (fromDate != null && !fromDate.isBlank()) builder.queryParam("fromDate", fromDate);
        if (toDate != null && !toDate.isBlank()) builder.queryParam("toDate", toDate);
        return authorized(principal, token -> restClient.get()
                .uri(builder.toUriString())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(TrainingHistoryView.class));
    }

    public MonthlyTrainingReportView getMonthlyTrainingReport(GymApiPrincipal principal, String month) {
        var builder = UriComponentsBuilder.fromPath("/api/v1/operations/training-report");
        if (month != null && !month.isBlank()) builder.queryParam("month", month);
        return authorized(principal, token -> restClient.get()
                .uri(builder.toUriString())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(MonthlyTrainingReportView.class));
    }

    public RevenueReportView getRevenueReport(
            GymApiPrincipal principal, String fromDate, String toDate, String packageId) {
        var builder = UriComponentsBuilder.fromPath("/api/v1/reports/revenue");
        if (fromDate != null && !fromDate.isBlank()) builder.queryParam("fromDate", fromDate);
        if (toDate != null && !toDate.isBlank()) builder.queryParam("toDate", toDate);
        if (packageId != null && !packageId.isBlank()) builder.queryParam("packageId", packageId);
        return authorized(principal, token -> restClient.get()
                .uri(builder.toUriString())
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .retrieve()
                .body(RevenueReportView.class));
    }

    public TrainerReviewListView getTrainerReviews(GymApiPrincipal principal, String query, String trainerId, String rating) {
        var builder = UriComponentsBuilder.fromPath("/api/v1/operations/trainer-reviews");
        if (query != null && !query.isBlank()) builder.queryParam("query", query);
        if (trainerId != null && !trainerId.isBlank()) builder.queryParam("trainerId", trainerId);
        if (rating != null && !rating.isBlank()) builder.queryParam("rating", rating);
        return authorized(principal, token -> restClient.get().uri(builder.toUriString())
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).retrieve().body(TrainerReviewListView.class));
    }

    public TrainerReviewView getTrainerReview(GymApiPrincipal principal, String reviewId) {
        return authorized(principal, token -> restClient.get().uri("/api/v1/operations/trainer-reviews/{id}", reviewId)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).retrieve().body(TrainerReviewView.class));
    }

    public LiveCheckInView manualCheckIn(GymApiPrincipal principal, ManualCheckInPayload payload) {
        return authorized(principal, token -> restClient.post()
                .uri("/api/v1/operations/check-in")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(LiveCheckInView.class));
    }

    public AccessScanView scanAccessQr(
            GymApiPrincipal principal,
            AccessScanPayload payload) {
        return authorized(principal, token -> restClient.post()
                .uri("/api/v1/turnstile/scan")
                .header(HttpHeaders.AUTHORIZATION, bearer(token))
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(AccessScanView.class));
    }

    public ReceptionistPage findReceptionists(GymApiPrincipal principal, String query, String status, String shift, int page) {
        String uri = UriComponentsBuilder.fromPath("/api/v1/receptionists")
                .queryParamIfPresent("query", optional(query)).queryParamIfPresent("accountStatus", optional(status))
                .queryParamIfPresent("shift", optional(shift)).queryParam("page", page).queryParam("size", 15)
                .build().encode().toUriString();
        return authorized(principal, token -> restClient.get().uri(uri)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).retrieve().body(ReceptionistPage.class));
    }

    public ReceptionistResponse findReceptionist(GymApiPrincipal principal, String id) {
        return authorized(principal, token -> restClient.get().uri("/api/v1/receptionists/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).retrieve().body(ReceptionistResponse.class));
    }

    public AccountOperationResponse createReceptionist(GymApiPrincipal principal, ProfileRequest payload) {
        return authorized(principal, token -> restClient.post().uri("/api/v1/receptionists")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .body(payload).retrieve().body(AccountOperationResponse.class));
    }

    public ReceptionistResponse updateReceptionist(GymApiPrincipal principal, String id, ProfileRequest payload) {
        return authorized(principal, token -> restClient.put().uri("/api/v1/receptionists/{id}", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .body(payload).retrieve().body(ReceptionistResponse.class));
    }

    public ReceptionistResponse updateReceptionistStatus(GymApiPrincipal principal, String id, boolean active) {
        return authorized(principal, token -> restClient.patch().uri("/api/v1/receptionists/{id}/active-status", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .body(new StatusRequest(active)).retrieve().body(ReceptionistResponse.class));
    }

    public AccountOperationResponse resetReceptionistPassword(GymApiPrincipal principal, String id) {
        return authorized(principal, token -> restClient.post().uri("/api/v1/receptionists/{id}/reset-password", id)
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).retrieve().body(AccountOperationResponse.class));
    }

    public void changePassword(GymApiPrincipal principal, ChangePasswordRequest payload) {
        authorized(principal, token -> restClient.post().uri("/api/v1/auth/change-password")
                .header(HttpHeaders.AUTHORIZATION, bearer(token)).contentType(MediaType.APPLICATION_JSON)
                .body(payload).retrieve().toBodilessEntity());
    }

    private <T> T authorized(GymApiPrincipal principal, Function<String, T> request) {
        try {
            return request.apply(principal.accessToken());
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 401 && refresh(principal)) {
                try {
                    return request.apply(principal.accessToken());
                } catch (RestClientResponseException retryException) {
                    throw apiException(retryException);
                } catch (RestClientException retryException) {
                    throw new MemberClientException("Không thể kết nối máy chủ. Vui lòng thử lại.", retryException);
                }
            }
            throw apiException(exception);
        } catch (RestClientException exception) {
            throw new MemberClientException("Không thể kết nối máy chủ. Vui lòng thử lại.", exception);
        }
    }

    private boolean refresh(GymApiPrincipal principal) {
        try {
            TokenResponse response = restClient.post()
                    .uri("/api/v1/auth/refresh")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new RefreshPayload(principal.refreshToken()))
                    .retrieve()
                    .body(TokenResponse.class);
            if (response == null || response.accessToken() == null || response.refreshToken() == null) {
                return false;
            }
            principal.updateTokens(response.accessToken(), response.refreshToken());
            return true;
        } catch (RestClientException exception) {
            return false;
        }
    }

    private MemberClientException apiException(RestClientResponseException exception) {
        try {
            String message = objectMapper.readTree(exception.getResponseBodyAsByteArray())
                    .path("message").asText("");
            if (!message.isBlank()) {
                return new MemberClientException(message, exception);
            }
        } catch (Exception ignored) {
        }
        return new MemberClientException("Không thể xử lý yêu cầu.", exception);
    }

    private java.util.Optional<String> optional(String value) {
        return value == null || value.isBlank()
                ? java.util.Optional.empty()
                : java.util.Optional.of(value.trim());
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }

    public record MemberPage(
            List<MemberView> content,
            int number,
            int totalPages,
            long totalElements,
            boolean first,
            boolean last) {
    }

    public record MemberView(
            String id,
            String accountId,
            String fullName,
            String phone,
            String email,
            LocalDate birthDate,
            String gender,
            String citizenId,
            String address,
            String avatarUrl,
            String notes,
            String role,
            String accountStatus,
            String currentPackageName,
            String currentPackageStatus,
            String membershipStatus,
            LocalDate membershipEndDate,
            boolean mustChangePassword,
            Instant createdAt,
            Instant updatedAt) {
    }

    public record MemberPayload(
            String fullName,
            String phone,
            String email,
            LocalDate birthDate,
            String gender,
            String citizenId,
            String address,
            String avatarUrl,
            String notes) {
    }

    private record ActiveStatusPayload(boolean active) {
    }

    private record LockStatusPayload(boolean locked) {
    }

    private record RefreshPayload(String refreshToken) {
    }

    private record TokenResponse(String accessToken, String refreshToken) {
    }

    public record SubscriptionView(
            String id,
            String packageName,
            int durationDays,
            LocalDate startDate,
            LocalDate endDate,
            int remainingPtSessions,
            int frozenDaysTotal,
            String status,
            Instant purchasedAt) {
    }

    public record CheckInView(
            String id,
            Instant checkInTime,
            Instant checkOutTime,
            String method,
            String manualReason,
            String packageName) {
    }

    public record MeasurementView(
            String id,
            Instant measuredAt,
            BigDecimal weightKg,
            BigDecimal bodyFatPercent,
            BigDecimal muscleMassKg,
            BigDecimal bodyWaterPercent,
            BigDecimal proteinPercent,
            String note,
            String trainerName) {
    }

    public record PackageView(
            String id,
            String packageCode,
            String name,
            String description,
            int durationDays,
            BigDecimal price,
            int ptSessionsIncluded,
            String status,
            Instant createdAt) {
    }

    public record TrainerView(
            String id,
            String fullName,
            String phone,
            String email,
            String employeeCode,
            LocalDate hireDate,
            String specialization,
            int experienceYears,
            String certificate,
            String biography,
            String avatarUrl,
            double averageRating,
            long reviewCount,
            boolean active) {
    }

    public record TrainerPayload(
            String fullName,
            String phone,
            String email,
            String employeeCode,
            LocalDate hireDate,
            String specialization,
            int experienceYears,
            String certificate,
            String biography,
            String avatarUrl) {
    }

    public record PackagePayload(
            String packageCode,
            String name,
            String description,
            Integer durationDays,
            BigDecimal price,
            Integer ptSessionsIncluded) {
    }

    public record PackageStatusPayload(String status) {
    }

    public record CreateSubscriptionPayload(
            String packageId,
            LocalDate startDate) {
    }

    public record SlotEntry(
            String bookingId,
            String memberId,
            String memberName,
            String memberPhone,
            String memberAvatarUrl,
            String trainerName,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            String statusLabel,
            String statusCss) {
    }

    public record TrainerRow(
            String trainerId,
            String trainerName,
            String trainerAvatarUrl,
            List<SlotEntry> slots) {
    }

    public record DayColumn(
            LocalDate date,
            String dayLabel,
            String dateLabel,
            boolean isToday,
            List<TrainerRow> trainerRows) {
    }

    public record ScheduleView(
            LocalDate weekStart,
            LocalDate weekEnd,
            List<LocalDate> days,
            List<DayColumn> columns,
            int totalBookings,
            int totalConfirmed,
            int totalPending,
            int totalCompleted) {
    }

    public record ScheduleDetailView(
            String bookingId,
            String bookingCode,
            String memberId,
            String memberName,
            String memberCode,
            String memberPhone,
            String memberAvatarUrl,
            String trainerId,
            String trainerName,
            String trainerCode,
            String trainerPhone,
            String trainerAvatarUrl,
            LocalDate trainingDate,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            String statusLabel,
            String statusCss,
            LocalDateTime bookedAt,
            LocalDateTime confirmedAt,
            LocalDateTime cancelledAt,
            String cancelReason,
            boolean rejectedInsteadOfCancelled) {
    }

    public record OperationalStatsView(
            long currentlyInGym,
            long todayCheckIns,
            long todayCheckOuts,
            int capacityLimit,
            int occupancyPercent,
            String occupancyStatus,
            String occupancyStatusCss,
            String peakHourRange,
            long peakHourCount) {
    }

    public record GateTrafficView(
            String gateName,
            String areaName,
            long currentInside,
            long todayTotal,
            int percentage) {
    }

    public record HourlyTrafficView(
            String timeSlot,
            long checkIns,
            long checkOuts) {
    }

    public record LiveCheckInView(
            String id,
            String memberId,
            String personRole,
            String memberCode,
            String memberName,
            String memberPhone,
            String memberAvatarUrl,
            String packageName,
            String gate,
            String area,
            Instant checkInTime,
            Instant checkOutTime,
            String durationText,
            String method,
            boolean isInside,
            String statusLabel,
            String statusCss,
            String manualReason,
            String performedByName) {
    }

    public record AccessScanPayload(String token, String gate) {
    }

    public record AccessScanView(
            boolean success,
            String message,
            String personName,
            String personRole,
            boolean isCheckOut,
            boolean accessGranted) {
    }

    public record OperationsDashboardView(
            LocalDate date,
            OperationalStatsView stats,
            List<GateTrafficView> gateTraffic,
            List<HourlyTrafficView> hourlyTraffic,
            List<LiveCheckInView> logs,
            Instant timestamp) {
    }

    public record TrainingSessionHistoryView(
            String bookingId,
            Instant scheduledStartAt,
            Instant scheduledEndAt,
            String memberId,
            String memberName,
            String memberPhone,
            String memberAvatarUrl,
            String trainerId,
            String trainerName,
            String trainerAvatarUrl,
            String packageName,
            int remainingPtSessions,
            String status,
            String statusLabel,
            String statusCss,
            Instant confirmedAt,
            Instant completedAt,
            String note) {
    }

    public record TrainingHistoryStatsView(
            long total,
            long confirmed,
            long completed,
            long cancelledOrRejected) {
    }

    public record TrainingHistoryView(
            List<TrainingSessionHistoryView> sessions,
            TrainingHistoryStatsView stats) {
    }

    public record DailyTrainingFrequencyView(LocalDate date, String label, long checkIns) {}

    public record HourlyTrainingFrequencyView(String timeSlot, long checkIns, int percentage) {}

    public record MonthlyTrainingReportView(
            LocalDate monthStart,
            long totalCheckIns,
            long activeMembers,
            double averageVisitsPerMember,
            String peakHourRange,
            long peakHourCheckIns,
            List<DailyTrainingFrequencyView> dailyFrequency,
            List<HourlyTrainingFrequencyView> hourlyFrequency) {}

    public record DailyRevenueView(
            LocalDate date,
            String label,
            BigDecimal revenue,
            long transactionCount,
            int percentage) {}

    public record PackageRevenueView(
            String packageId,
            String packageName,
            BigDecimal revenue,
            long transactionCount,
            int percentage) {}

    public record RevenueReportView(
            LocalDate fromDate,
            LocalDate toDate,
            BigDecimal totalRevenue,
            long totalTransactions,
            BigDecimal averageTransaction,
            String bestSellingPackage,
            BigDecimal bestSellingPackageRevenue,
            List<DailyRevenueView> dailyRevenue,
            List<PackageRevenueView> packageRevenue) {}

    public record TrainerReviewView(String id, String trainerId, String trainerName, String trainerAvatarUrl,
            String memberName, String memberPhone, int ratingStars, String comment, Instant createdAt) {}
    public record TrainerReviewStatsView(long totalReviews, double averageRating, long fiveStarReviews,
            long reviewsWithComment) {}
    public record TrainerReviewListView(List<TrainerReviewView> reviews, TrainerReviewStatsView stats) {}

    public record ManualCheckInPayload(
            String memberIdentifier,
            String gate,
            String area,
            String manualReason) {
    }
}
