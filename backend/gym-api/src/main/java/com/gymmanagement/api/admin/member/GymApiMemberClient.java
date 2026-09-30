package com.gymmanagement.api.admin.member;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDate;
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
        String uri = UriComponentsBuilder.fromPath("/api/v1/members")
                .queryParamIfPresent("query", optional(query))
                .queryParamIfPresent("accountStatus", optional(accountStatus))
                .queryParamIfPresent("membershipStatus", optional(membershipStatus))
                .queryParam("page", Math.max(page, 0))
                .queryParam("size", 15)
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

    private <T> T authorized(GymApiPrincipal principal, Function<String, T> request) {
        try {
            return request.apply(principal.accessToken());
        } catch (RestClientResponseException exception) {
            if (exception.getStatusCode().value() == 401 && refresh(principal)) {
                return request.apply(principal.accessToken());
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
}
