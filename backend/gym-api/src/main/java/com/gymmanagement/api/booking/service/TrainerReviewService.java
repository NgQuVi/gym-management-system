package com.gymmanagement.api.booking.service;

import com.gymmanagement.api.booking.dto.TrainerReviewDtos.TrainerReviewItem;
import com.gymmanagement.api.booking.dto.TrainerReviewDtos.TrainerReviewResponse;
import com.gymmanagement.api.booking.dto.TrainerReviewDtos.TrainerReviewStats;
import com.gymmanagement.api.booking.entity.Review;
import com.gymmanagement.api.booking.repository.ReviewRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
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
        String keyword = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Review> reviews = reviewRepository.findAllByOrderByCreatedAtDesc().stream()
                .filter(review -> trainerId == null || review.getBooking().getTrainer().getId().equals(trainerId))
                .filter(review -> rating == null || review.getRatingStars() == rating)
                .filter(review -> matches(review, keyword))
                .toList();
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

    private boolean matches(Review review, String keyword) {
        if (keyword.isBlank()) return true;
        var booking = review.getBooking();
        return contains(booking.getMember().getFullName(), keyword)
                || contains(booking.getMember().getPhone(), keyword)
                || contains(booking.getTrainer().getAccount().getDisplayName(), keyword)
                || contains(review.getComment(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private TrainerReviewItem toItem(Review review) {
        var booking = review.getBooking();
        return new TrainerReviewItem(review.getId().toString(), booking.getTrainer().getId().toString(),
                booking.getTrainer().getAccount().getDisplayName(), booking.getTrainer().getAvatarUrl(),
                booking.getMember().getFullName(), booking.getMember().getPhone(), review.getRatingStars(),
                review.getComment(), review.getCreatedAt());
    }
}
