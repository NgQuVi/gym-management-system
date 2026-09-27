package com.gymmanagement.api.admin.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.security.core.Authentication;
import org.springframework.security.web.authentication.logout.LogoutHandler;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

/**
 * Khi admin/staff đăng xuất khỏi web panel, handler này gọi REST API
 * để revoke refresh token lưu phía server, đảm bảo token không thể
 * sử dụng lại sau khi đăng xuất.
 */
@Component
public class AdminTokenRevocationHandler implements LogoutHandler {
    private static final Logger log = LoggerFactory.getLogger(AdminTokenRevocationHandler.class);

    private final RestClient restClient;

    public AdminTokenRevocationHandler(RestClient gymApiRestClient) {
        this.restClient = gymApiRestClient;
    }

    @Override
    public void logout(HttpServletRequest request,
                       HttpServletResponse response,
                       Authentication authentication) {
        if (authentication == null
                || !(authentication.getPrincipal() instanceof GymApiPrincipal principal)) {
            return;
        }
        try {
            restClient.post()
                    .uri("/api/v1/auth/logout")
                    .header(HttpHeaders.AUTHORIZATION, "Bearer " + principal.accessToken())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("refreshToken", principal.refreshToken()))
                    .retrieve()
                    .toBodilessEntity();
            log.debug("Revoked refresh token for admin user {}", principal.phone());
        } catch (RestClientException exception) {
            // Best-effort: nếu API lỗi, vẫn cho phép logout web bình thường
            log.warn("Failed to revoke refresh token for admin user {}: {}",
                    principal.phone(), exception.getMessage());
        }
    }
}
