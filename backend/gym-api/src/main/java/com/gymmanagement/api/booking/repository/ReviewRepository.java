package com.gymmanagement.api.booking.repository;

import com.gymmanagement.api.booking.entity.Review;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Optional<Review> findByBookingId(UUID bookingId);
    List<Review> findByBookingIdIn(Collection<UUID> bookingIds);
    List<Review> findByBookingTrainerIdOrderByCreatedAtDesc(UUID trainerId);
}
