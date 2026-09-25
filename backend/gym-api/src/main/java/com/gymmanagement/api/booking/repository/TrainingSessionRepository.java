package com.gymmanagement.api.booking.repository;

import com.gymmanagement.api.booking.domain.TrainingSession;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TrainingSessionRepository extends JpaRepository<TrainingSession, UUID> {
    Optional<TrainingSession> findByBookingId(UUID bookingId);
    List<TrainingSession> findByBookingMemberIdOrderByBookingScheduledStartAtDesc(UUID memberId);
    List<TrainingSession> findByBookingTrainerIdOrderByBookingScheduledStartAtDesc(UUID trainerId);
}
