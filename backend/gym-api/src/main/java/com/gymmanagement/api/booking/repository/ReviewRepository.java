package com.gymmanagement.api.booking.repository;

import com.gymmanagement.api.booking.domain.Review;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Optional<Review> findByBookingId(UUID bookingId);
    List<Review> findByBookingTrainerIdOrderByCreatedAtDesc(UUID trainerId);
}
