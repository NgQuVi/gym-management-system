package com.gymmanagement.api.booking.service;

import com.gymmanagement.api.booking.dto.TrainerReviewDtos.TrainerReviewItem;
import com.gymmanagement.api.booking.dto.TrainerReviewDtos.TrainerReviewResponse;
import com.gymmanagement.api.booking.dto.TrainerReviewDtos.TrainerReviewStats;
import com.gymmanagement.api.booking.entity.Review;
import com.gymmanagement.api.booking.repository.ReviewRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrainerReviewService {
    private final ReviewRepository reviewRepository;

    public TrainerReviewService(ReviewRepository reviewRepository) {
        this.reviewRepository = reviewRepository;
    }

    @Transactional(readOnly = true)
    public TrainerReviewResponse findAll(String query, UUID trainerId, Integer rating) {
        List<Review> reviews = reviewRepository.findAll(
                buildSpecification(query, trainerId, rating),
                Sort.by(Sort.Direction.DESC, "createdAt"));
        double average = reviews.isEmpty() ? 0 : reviews.stream().mapToInt(Review::getRatingStars).average().orElse(0);
        TrainerReviewStats stats = new TrainerReviewStats(reviews.size(), Math.round(average * 10.0) / 10.0,
                reviews.stream().filter(review -> review.getRatingStars() == 5).count(),
                reviews.stream().filter(review -> review.getComment() != null && !review.getComment().isBlank()).count());
        return new TrainerReviewResponse(reviews.stream().map(this::toItem).toList(), stats);
    }

    @Transactional(readOnly = true)
    public TrainerReviewItem findById(UUID reviewId) {
        return toItem(reviewRepository.findDetailById(reviewId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy đánh giá")));
    }

    private Specification<Review> buildSpecification(String query, UUID trainerId, Integer rating) {
        return (root, cq, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            var booking = root.join("booking", JoinType.INNER);
            if (trainerId != null) {
                predicates.add(cb.equal(booking.get("trainer").get("id"), trainerId));
            }
            if (rating != null) {
                predicates.add(cb.equal(root.get("ratingStars"), rating));
            }
            if (query != null && !query.isBlank()) {
                String escaped = query.trim().toLowerCase(Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
                String pattern = "%" + escaped + "%";
                var member = booking.join("member", JoinType.LEFT);
                var trainerAccount = booking.join("trainer", JoinType.LEFT).join("account", JoinType.LEFT);
                predicates.add(cb.or(
                        cb.like(cb.lower(member.get("fullName")), pattern, '\\'),
                        cb.like(cb.lower(member.get("phone")), pattern, '\\'),
                        cb.like(cb.lower(trainerAccount.get("displayName")), pattern, '\\'),
                        cb.like(cb.lower(root.get("comment")), pattern, '\\')));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    private TrainerReviewItem toItem(Review review) {
        var booking = review.getBooking();
        return new TrainerReviewItem(review.getId().toString(), booking.getTrainer().getId().toString(),
                booking.getTrainer().getAccount().getDisplayName(), booking.getTrainer().getAvatarUrl(),
                booking.getMember().getFullName(), booking.getMember().getPhone(), review.getRatingStars(),
                review.getComment(), review.getCreatedAt());
    }
}
