package com.gymmanagement.api.auth.service;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.dto.AuthUserResponse;
import com.gymmanagement.api.auth.dto.ChangePasswordRequest;
import com.gymmanagement.api.auth.dto.LoginRequest;
import com.gymmanagement.api.auth.dto.LoginResponse;
import com.gymmanagement.api.auth.dto.RefreshTokenRequest;
import com.gymmanagement.api.auth.dto.RefreshTokenResponse;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.shared.security.InvalidTokenException;
import com.gymmanagement.api.shared.security.JwtService;
import io.jsonwebtoken.JwtException;
import java.util.UUID;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {
    private final AppUserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;

    public AuthService(AppUserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
    }

    @Transactional(readOnly = true)
    public LoginResponse login(LoginRequest request) {
        AppUser user = userRepository.findByPhone(request.phone().trim())
                .orElseThrow(() -> new AuthenticationFailedException("Số điện thoại hoặc mật khẩu không đúng"));
        if (!user.isEnabled()) {
            throw new AuthenticationFailedException("Tài khoản đã ngừng hoạt động");
        }
        if (user.isLocked()) {
            throw new AuthenticationFailedException("Tài khoản đã bị khóa");
        }
        if (!passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new AuthenticationFailedException("Số điện thoại hoặc mật khẩu không đúng");
        }
        return new LoginResponse(
                jwtService.generateAccessToken(user),
                jwtService.generateRefreshToken(user),
                "Bearer",
                jwtService.getAccessExpirationSeconds(),
                user.isMustChangePassword(),
                AuthUserResponse.from(user));
    }

    @Transactional(readOnly = true)
    public RefreshTokenResponse refresh(RefreshTokenRequest request) {
        try {
            var claims = jwtService.parseAndValidate(request.refreshToken(), JwtService.REFRESH_TOKEN);
            AppUser user = userRepository.findById(jwtService.getUserId(claims))
                    .filter(account -> account.isEnabled() && !account.isLocked())
                    .orElseThrow(() -> new InvalidTokenException("Tài khoản không tồn tại hoặc đã bị khóa"));
            return new RefreshTokenResponse(
                    jwtService.generateAccessToken(user),
                    jwtService.generateRefreshToken(user),
                    "Bearer",
                    jwtService.getAccessExpirationSeconds());
        } catch (JwtException | InvalidTokenException exception) {
            throw new AuthenticationFailedException("Refresh token không hợp lệ hoặc đã hết hạn");
        }
    }

    @Transactional
    public void changePassword(UUID userId, ChangePasswordRequest request) {
        AppUser user = findEnabledUser(userId);
        if (!user.isMustChangePassword()) {
            if (request.currentPassword() == null
                    || request.currentPassword().isBlank()
                    || !passwordEncoder.matches(request.currentPassword(), user.getPasswordHash())) {
                throw new IllegalArgumentException("Mật khẩu hiện tại không đúng");
            }
        }
        if (!request.newPassword().equals(request.confirmPassword())) {
            throw new IllegalArgumentException("Xác nhận mật khẩu không khớp");
        }
        user.setPasswordHash(passwordEncoder.encode(request.newPassword()));
        user.setMustChangePassword(false);
    }

    @Transactional(readOnly = true)
    public AuthUserResponse me(UUID userId) {
        return AuthUserResponse.from(findEnabledUser(userId));
    }

    private AppUser findEnabledUser(UUID userId) {
        return userRepository.findById(userId)
                .filter(account -> account.isEnabled() && !account.isLocked())
                .orElseThrow(() -> new AuthenticationFailedException("Tài khoản không tồn tại hoặc đã bị khóa"));
    }
}
