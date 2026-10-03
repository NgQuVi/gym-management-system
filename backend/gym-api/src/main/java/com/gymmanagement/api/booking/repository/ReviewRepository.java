package com.gymmanagement.api.booking.repository;

import com.gymmanagement.api.booking.entity.Review;
import java.util.List;
import java.util.Collection;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;

public interface ReviewRepository extends JpaRepository<Review, UUID> {
    Optional<Review> findByBookingId(UUID bookingId);
    List<Review> findByBookingIdIn(Collection<UUID> bookingIds);
    List<Review> findByBookingTrainerIdOrderByCreatedAtDesc(UUID trainerId);

    @EntityGraph(attributePaths = {"booking", "booking.member", "booking.trainer", "booking.trainer.account"})
    List<Review> findAllByOrderByCreatedAtDesc();

    @EntityGraph(attributePaths = {"booking", "booking.member", "booking.trainer", "booking.trainer.account"})
    Optional<Review> findDetailById(UUID id);
}
