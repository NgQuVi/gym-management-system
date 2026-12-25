package com.gymmanagement.api.booking.service;

import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.auth.repository.AppUserRepository;
import com.gymmanagement.api.booking.entity.Booking;
import com.gymmanagement.api.booking.entity.BookingStatus;
import com.gymmanagement.api.booking.repository.BookingRepository;
import com.gymmanagement.api.booking.repository.PTAvailabilityRepository;
import com.gymmanagement.api.booking.repository.ReviewRepository;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.repository.MemberRepository;
import com.gymmanagement.api.membership.repository.MemberSubscriptionRepository;
import com.gymmanagement.api.notification.service.NotificationService;
import com.gymmanagement.api.trainer.service.TrainerService;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class BookingCancellationRegressionTest {
    @Test
    void completedBookingReturnsBadRequestBeforeAnyCancellationSideEffect() {
        UUID accountId = UUID.randomUUID();
        UUID bookingId = UUID.randomUUID();
        BookingRepository bookings = mock(BookingRepository.class);
        Booking booking = mock(Booking.class);
        Member member = mock(Member.class);
        AppUser account = mock(AppUser.class);
        when(bookings.findLockedById(bookingId)).thenReturn(Optional.of(booking));
        when(booking.getMember()).thenReturn(member);
        when(member.getAccount()).thenReturn(account);
        when(account.getId()).thenReturn(accountId);
        when(booking.getStatus()).thenReturn(BookingStatus.COMPLETED);
        BookingService service = new BookingService(bookings, mock(PTAvailabilityRepository.class),
                mock(ReviewRepository.class), mock(MemberRepository.class),
                mock(MemberSubscriptionRepository.class), mock(AppUserRepository.class),
                mock(TrainerService.class), mock(NotificationService.class));

        assertThatThrownBy(() -> service.cancelByMember(accountId, bookingId, "Đổi lịch"))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("đã hoàn thành");
        verify(booking, never()).cancelByMember(any(), anyString(), any());
    }
}
