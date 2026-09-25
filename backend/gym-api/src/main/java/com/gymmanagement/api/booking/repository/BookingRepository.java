package com.gymmanagement.api.booking.repository;

import com.gymmanagement.api.booking.entity.Booking;
import com.gymmanagement.api.booking.entity.BookingStatus;
import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface BookingRepository extends JpaRepository<Booking, UUID> {
    List<Booking> findByMemberIdOrderByScheduledStartAtDesc(UUID memberId);
    List<Booking> findByTrainerIdOrderByScheduledStartAtDesc(UUID trainerId);
    List<Booking> findByTrainerIdAndStatusOrderByScheduledStartAtAsc(UUID trainerId, BookingStatus status);

    boolean existsByTrainerIdAndStatusInAndScheduledStartAtLessThanAndScheduledEndAtGreaterThan(
            UUID trainerId,
            Collection<BookingStatus> statuses,
            Instant requestedEnd,
            Instant requestedStart);

    boolean existsByMemberIdAndStatusInAndScheduledStartAtLessThanAndScheduledEndAtGreaterThan(
            UUID memberId,
            Collection<BookingStatus> statuses,
            Instant requestedEnd,
            Instant requestedStart);
}
