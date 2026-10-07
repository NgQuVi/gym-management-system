package com.gymmanagement.api.booking.service;

import com.gymmanagement.api.booking.dto.TrainingHistoryDtos.TrainingHistoryResponse;
import com.gymmanagement.api.booking.dto.TrainingHistoryDtos.TrainingHistoryStats;
import com.gymmanagement.api.booking.dto.TrainingHistoryDtos.TrainingSessionHistoryItem;
import com.gymmanagement.api.booking.entity.Booking;
import com.gymmanagement.api.booking.entity.BookingStatus;
import com.gymmanagement.api.booking.repository.BookingRepository;
import com.gymmanagement.api.booking.repository.TrainingSessionRepository;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class TrainingHistoryService {
    private static final List<BookingStatus> ACTIVE_BOOKINGS = List.of(BookingStatus.PENDING, BookingStatus.CONFIRMED);
    private final BookingRepository bookingRepository;
    private final TrainingSessionRepository trainingSessionRepository;

    public TrainingHistoryService(
            BookingRepository bookingRepository,
            TrainingSessionRepository trainingSessionRepository) {
        this.bookingRepository = bookingRepository;
        this.trainingSessionRepository = trainingSessionRepository;
    }

    @Transactional(readOnly = true)
    public TrainingHistoryResponse findAll(
            String query, UUID trainerId, BookingStatus status, Instant from, Instant to) {
        String keyword = query == null ? "" : query.trim().toLowerCase(Locale.ROOT);
        List<Booking> bookings = bookingRepository.findAllByOrderByScheduledStartAtDesc().stream()
                .filter(booking -> trainerId == null || booking.getTrainer().getId().equals(trainerId))
                .filter(booking -> status == null || booking.getStatus() == status)
                .filter(booking -> from == null || !booking.getScheduledStartAt().isBefore(from))
                .filter(booking -> to == null || booking.getScheduledStartAt().isBefore(to))
                .filter(booking -> matches(booking, keyword))
                .toList();

        TrainingHistoryStats stats = new TrainingHistoryStats(
                bookings.size(),
                bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count(),
                bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count(),
                bookings.stream().filter(b -> isCancelledOrRejected(b.getStatus())).count());

        return new TrainingHistoryResponse(bookings.stream().map(this::toItem).toList(), stats);
    }

    private boolean matches(Booking booking, String keyword) {
        if (keyword.isBlank()) return true;
        return contains(booking.getMember().getFullName(), keyword)
                || contains(booking.getMember().getPhone(), keyword)
                || contains(booking.getTrainer().getAccount().getDisplayName(), keyword);
    }

    private boolean contains(String value, String keyword) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(keyword);
    }

    private TrainingSessionHistoryItem toItem(Booking booking) {
        var session = trainingSessionRepository.findByBookingId(booking.getId()).orElse(null);
        var member = booking.getMember();
        var trainer = booking.getTrainer();
        var subscription = booking.getSubscription();
        return new TrainingSessionHistoryItem(
                booking.getId().toString(), booking.getScheduledStartAt(), booking.getScheduledEndAt(),
                member.getId().toString(), member.getFullName(), member.getPhone(), member.getAvatarUrl(),
                trainer.getId().toString(), trainer.getAccount().getDisplayName(), trainer.getAvatarUrl(),
                subscription.getMembershipPackage().getName(), Math.max(0,
                        subscription.getRemainingPtSessions() - Math.toIntExact(
                                bookingRepository.countBySubscriptionIdAndStatusIn(subscription.getId(), ACTIVE_BOOKINGS))),
                booking.getStatus().name(), statusLabel(booking.getStatus()), statusCss(booking.getStatus()),
                booking.getConfirmedAt(), booking.getCompletedAt(), session == null ? null : session.getNote());
    }

    private boolean isCancelledOrRejected(BookingStatus status) {
        return status == BookingStatus.REJECTED || status == BookingStatus.CANCELLED
                || status == BookingStatus.CANCELLED_BY_MEMBER || status == BookingStatus.CANCELLED_BY_TRAINER
                || status == BookingStatus.EXPIRED;
    }

    private String statusLabel(BookingStatus status) {
        return switch (status) {
            case PENDING -> "Chờ PT xác nhận";
            case CONFIRMED -> "PT đã xác nhận";
            case COMPLETED -> "Đã hoàn thành";
            case REJECTED -> "PT từ chối";
            case CANCELLED_BY_MEMBER -> "Hội viên đã hủy";
            case CANCELLED_BY_TRAINER -> "PT đã hủy";
            case CANCELLED -> "Đã hủy";
            case EXPIRED -> "Đã hết hạn";
        };
    }

    private String statusCss(BookingStatus status) {
        return switch (status) {
            case CONFIRMED -> "status-active";
            case COMPLETED -> "status-completed";
            case PENDING -> "status-pending";
            default -> "status-inactive";
        };
    }
}
