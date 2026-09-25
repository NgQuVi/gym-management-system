package com.gymmanagement.api.booking.repository;

import com.gymmanagement.api.booking.domain.AvailabilityStatus;
import com.gymmanagement.api.booking.domain.PTAvailability;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PTAvailabilityRepository extends JpaRepository<PTAvailability, UUID> {
    List<PTAvailability> findByTrainerIdAndStatusAndStartAtBetweenOrderByStartAtAsc(
            UUID trainerId, AvailabilityStatus status, Instant from, Instant to);
}
