package com.gymmanagement.api.trainer.controller;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.never;

import com.gymmanagement.api.trainer.service.TrainerService;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import java.util.List;

class TrainerControllerAvailabilityTest {
    @Test
    void publicAvailabilityDefaultsToTheNextSevenDays() {
        TrainerService service = mock(TrainerService.class);
        TrainerController controller = new TrainerController(service);
        UUID trainerId = UUID.randomUUID();

        controller.publicAvailability(trainerId, null, null);

        ArgumentCaptor<Instant> from = ArgumentCaptor.forClass(Instant.class);
        ArgumentCaptor<Instant> to = ArgumentCaptor.forClass(Instant.class);
        verify(service).findPublicAvailability(eq(trainerId), from.capture(), to.capture());
        assertThat(Duration.between(from.getValue(), to.getValue())).isEqualTo(Duration.ofDays(7));
    }

    @Test
    void memberSeesOnlyActiveTrainersWhileAdminCanManageAll() {
        TrainerService service = mock(TrainerService.class);
        TrainerController controller = new TrainerController(service);
        var member = new UsernamePasswordAuthenticationToken("member", null,
                List.of(new SimpleGrantedAuthority("ROLE_MEMBER")));
        var admin = new UsernamePasswordAuthenticationToken("admin", null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN")));

        controller.findAll(member);
        verify(service).findActive();
        verify(service, never()).findAll();

        controller.findAll(admin);
        verify(service).findAll();
    }
}
