package com.gymmanagement.api.admin.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.security.authentication.AuthenticationProvider;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

@Component
public class GymApiAuthenticationProvider implements AuthenticationProvider {
    private static final String ADMIN = "ADMIN";
    private static final String RECEPTIONIST = "RECEPTIONIST";

    private final RestClient restClient;
    private final ObjectMapper objectMapper;
    private final com.gymmanagement.api.shared.security.JwtService jwtService;

    public GymApiAuthenticationProvider(RestClient gymApiRestClient, ObjectMapper objectMapper,
            com.gymmanagement.api.shared.security.JwtService jwtService) {
        this.restClient = gymApiRestClient;
        this.objectMapper = objectMapper;
        this.jwtService = jwtService;
    }

    @Override
    public Authentication authenticate(Authentication authentication) throws AuthenticationException {
        String phone = authentication.getName() == null ? "" : authentication.getName().trim();
        String password = authentication.getCredentials() == null ? "" : authentication.getCredentials().toString();

        ApiLoginResponse response;
        try {
            response = restClient.post()
                    .uri("/api/v1/auth/login")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(new ApiLoginRequest(phone, password))
                    .retrieve()
                    .body(ApiLoginResponse.class);
        } catch (RestClientResponseException exception) {
            throw translateApiError(exception);
        } catch (RestClientException exception) {
            throw new AuthenticationServiceException(
                    "Không thể kết nối hệ thống xác thực. Vui lòng thử lại sau.", exception);
        }

        if (response == null || response.user() == null) {
            throw new AuthenticationServiceException("Hệ thống xác thực trả về dữ liệu không hợp lệ.");
        }
        if (!ADMIN.equals(response.user().role()) && !RECEPTIONIST.equals(response.user().role())) {
            throw new BadCredentialsException("Tài khoản không có quyền truy cập hệ thống quản trị.");
        }

        GymApiPrincipal principal = new GymApiPrincipal(
                response.user().id(),
                response.user().fullName(),
                response.user().phone(),
                response.user().email(),
                response.user().role(),
                response.accessToken(),
                response.refreshToken());
        principal.setCredentialVersion(jwtService.getCredentialVersion(
                jwtService.parseAndValidate(response.accessToken(), com.gymmanagement.api.shared.security.JwtService.ACCESS_TOKEN)));
        return new UsernamePasswordAuthenticationToken(
                principal,
                null,
                List.of(new SimpleGrantedAuthority("ROLE_" + response.user().role())));
    }

    @Override
    public boolean supports(Class<?> authentication) {
        return UsernamePasswordAuthenticationToken.class.isAssignableFrom(authentication);
    }

    private AuthenticationException translateApiError(RestClientResponseException exception) {
        HttpStatusCode status = exception.getStatusCode();
        if (status.value() == 400 || status.value() == 401 || status.value() == 403) {
            String message = readApiMessage(exception);
            return new BadCredentialsException(
                    message.isBlank() ? "Số điện thoại hoặc mật khẩu không đúng." : message, exception);
        }
        return new AuthenticationServiceException(
                "Hệ thống xác thực đang tạm thời gián đoạn. Vui lòng thử lại sau.", exception);
    }

    private String readApiMessage(RestClientResponseException exception) {
        try {
            return objectMapper.readTree(exception.getResponseBodyAsByteArray()).path("message").asText("");
        } catch (Exception ignored) {
            return "";
        }
    }

    private record ApiLoginRequest(String phone, String password) {
    }

    private record ApiLoginResponse(String accessToken, String refreshToken, ApiUser user) {
    }

    private record ApiUser(String id, String fullName, String phone, String email, String role) {
    }
}
