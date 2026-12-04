package com.gymmanagement.api.chat;

import com.gymmanagement.api.chat.controller.AppGuideController;
import com.gymmanagement.api.chat.service.AppGuideService;
import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class AppGuideRateLimitTest {
    @Test
    void limitsGuestToTenMessagesPerMinute() {
        var guide = mock(AppGuideService.class);
        when(guide.answer(eq("Gói tập?"), eq("GUEST"), any()))
                .thenReturn(new AppGuideService.Reply("OK", List.of(), List.of(), "GROUNDED_ANSWER", false));
        var controller = new AppGuideController(guide);
        var request = mock(HttpServletRequest.class);
        when(request.getRemoteAddr()).thenReturn("192.0.2.1");
        var question = new AppGuideController.Question("Gói tập?", List.of());
        for (int i = 0; i < 10; i++) assertThat(controller.answer(question, null, request).answer()).isEqualTo("OK");
        assertThatThrownBy(() -> controller.answer(question, null, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
    }

    @Test
    void allowsThirtyMessagesPerMemberAndSeparatesIdentities() {
        var guide = mock(AppGuideService.class);
        when(guide.answer(eq("Lịch PT?"), eq("MEMBER"), any()))
                .thenReturn(new AppGuideService.Reply("OK", List.of(), List.of(), "FAQ_FALLBACK", false));
        var controller = new AppGuideController(guide);
        var request = mock(HttpServletRequest.class);
        var first = new UsernamePasswordAuthenticationToken("member-1", null,
                List.of(new SimpleGrantedAuthority("ROLE_MEMBER")));
        var second = new UsernamePasswordAuthenticationToken("member-2", null,
                List.of(new SimpleGrantedAuthority("ROLE_MEMBER")));
        var question = new AppGuideController.Question("Lịch PT?", List.of());
        for (int i = 0; i < 30; i++) controller.answer(question, first, request);
        assertThatThrownBy(() -> controller.answer(question, first, request))
                .isInstanceOf(ResponseStatusException.class)
                .satisfies(error -> assertThat(((ResponseStatusException) error).getStatusCode())
                        .isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        assertThat(controller.answer(question, second, request).answer()).isEqualTo("OK");
    }
}
