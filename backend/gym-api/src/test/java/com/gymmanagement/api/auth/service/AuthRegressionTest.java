package com.gymmanagement.api.auth.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.gymmanagement.api.auth.dto.LoginRequest;
import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.auth.repository.RefreshTokenRepository;
import com.gymmanagement.api.auth.service.email.EmailService;
import com.gymmanagement.api.shared.security.JwtService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class AuthRegressionTest {
    private final AppUserRepository users = mock(AppUserRepository.class);
    private final RefreshTokenRepository refreshTokens = mock(RefreshTokenRepository.class);
    private final PasswordEncoder passwords = mock(PasswordEncoder.class);
    private final JwtService jwt = new JwtService(
            "test-secret-long-enough-for-hmac-sha256-123456789", 60000, 120000);
    private final AuthService auth = new AuthService(users, refreshTokens, passwords, jwt,
            mock(TemporaryPasswordGenerator.class), mock(EmailService.class));

    @Test
    void refreshTokensIssuedInTheSameSecondAreDistinct() {
        AppUser trainer = account(UserRole.TRAINER);
        String first = jwt.generateRefreshToken(trainer);
        String second = jwt.generateRefreshToken(trainer);

        assertThat(first).isNotEqualTo(second);
        assertThat(jwt.parseAndValidate(first, JwtService.REFRESH_TOKEN).getId())
                .isNotEqualTo(jwt.parseAndValidate(second, JwtService.REFRESH_TOKEN).getId());
    }

    @Test
    void trainerAppRejectsMemberBeforeIssuingTokens() {
        AppUser member = account(UserRole.MEMBER);
        when(users.findByPhone(member.getPhone())).thenReturn(Optional.of(member));
        when(passwords.matches("correct-password", member.getPasswordHash())).thenReturn(true);

        assertThatThrownBy(() -> auth.login(new LoginRequest(member.getPhone(), "correct-password"), "TRAINER"))
                .isInstanceOf(AccessDeniedException.class);
        verifyNoInteractions(refreshTokens);
    }

    @Test
    void WrongPasswordIsAuthenticationFailureRegardlessOfItsFormat() {
        AppUser trainer = account(UserRole.TRAINER);
        when(users.findByPhone(trainer.getPhone())).thenReturn(Optional.of(trainer));

        assertThatThrownBy(() -> auth.login(new LoginRequest(trainer.getPhone(), "bad"), "TRAINER"))
                .isInstanceOf(AuthenticationFailedException.class);
    }

    private AppUser account(UserRole role) {
        AppUser user = new AppUser("0901234567", "test@example.com", "encoded", role, false);
        ReflectionTestUtils.setField(user, "id", UUID.randomUUID());
        return user;
    }
}
