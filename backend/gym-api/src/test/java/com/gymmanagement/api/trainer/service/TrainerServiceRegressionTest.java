package com.gymmanagement.api.trainer.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.auth.service.TemporaryPasswordGenerator;
import com.gymmanagement.api.auth.service.email.EmailService;
import com.gymmanagement.api.booking.repository.BookingRepository;
import com.gymmanagement.api.booking.repository.PTAvailabilityRepository;
import com.gymmanagement.api.booking.repository.ReviewRepository;
import com.gymmanagement.api.trainer.dto.TrainerDtos.RecurringAvailabilityRequest;
import com.gymmanagement.api.trainer.entity.Trainer;
import com.gymmanagement.api.trainer.repository.TrainerRepository;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

class TrainerServiceRegressionTest {
    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private final TrainerRepository trainers = mock(TrainerRepository.class);
    private final PTAvailabilityRepository slots = mock(PTAvailabilityRepository.class);
    private final ReviewRepository reviews = mock(ReviewRepository.class);
    private final TrainerService service = new TrainerService(trainers, slots,
            mock(BookingRepository.class), reviews, mock(AppUserRepository.class),
            mock(PasswordEncoder.class), mock(TemporaryPasswordGenerator.class), mock(EmailService.class));

    @Test
    void memberListExcludesInactiveAndLockedTrainers() {
        Trainer active = trainer("0900000001");
        Trainer inactive = trainer("0900000002");
        inactive.getAccount().setEnabled(false);
        Trainer locked = trainer("0900000003");
        locked.getAccount().setLocked(true);
        when(trainers.findAll()).thenReturn(List.of(active, inactive, locked));
        when(reviews.summarizeByTrainerIds(anyCollection())).thenReturn(List.of());

        assertThat(service.findActive()).extracting(response -> response.phone())
                .containsExactly("0900000001");
        assertThat(service.findAll()).hasSize(3);
    }

    @Test
    void duplicateSlotRejectsWholeRequestWithoutSavingAnything() {
        Trainer trainer = trainer("0900000001");
        when(trainers.findByAccountId(trainer.getAccount().getId())).thenReturn(Optional.of(trainer));
        when(slots.existsByTrainerIdAndStartAtLessThanAndEndAtGreaterThan(
                eq(trainer.getId()), any(), any())).thenReturn(true);
        LocalDate tomorrow = LocalDate.now(VIETNAM).plusDays(1);
        var request = new RecurringAvailabilityRequest(tomorrow, tomorrow,
                List.of(tomorrow.getDayOfWeek()), LocalTime.of(9, 0), LocalTime.of(10, 0));

        assertThatThrownBy(() -> service.createRecurring(trainer.getAccount().getId(), request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Khung giờ đã tồn tại");
        verify(slots, never()).save(any());
    }

    @Test
    void pastSlotIsRejectedInsteadOfReturningAnEmptySuccess() {
        Trainer trainer = trainer("0900000001");
        when(trainers.findByAccountId(trainer.getAccount().getId())).thenReturn(Optional.of(trainer));
        LocalDate yesterday = LocalDate.now(VIETNAM).minusDays(1);
        var request = new RecurringAvailabilityRequest(yesterday, yesterday,
                List.of(yesterday.getDayOfWeek()), LocalTime.of(9, 0), LocalTime.of(10, 0));

        assertThatThrownBy(() -> service.createRecurring(trainer.getAccount().getId(), request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("quá khứ");
        verify(slots, never()).save(any());
    }

    private Trainer trainer(String phone) {
        AppUser account = new AppUser(phone, phone + "@test.local", "encoded", UserRole.TRAINER, false);
        account.setDisplayName(phone);
        ReflectionTestUtils.setField(account, "id", UUID.randomUUID());
        Trainer trainer = new Trainer(account, "PT-" + phone, LocalDate.now(VIETNAM),
                "Gym", 3, "NASM", "Bio");
        ReflectionTestUtils.setField(trainer, "id", UUID.randomUUID());
        return trainer;
    }
}
