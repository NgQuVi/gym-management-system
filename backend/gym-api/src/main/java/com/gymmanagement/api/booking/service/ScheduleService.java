package com.gymmanagement.api.booking.service;

import com.gymmanagement.api.booking.dto.ScheduleDtos.DayColumn;
import com.gymmanagement.api.booking.dto.ScheduleDtos.ScheduleResponse;
import com.gymmanagement.api.booking.dto.ScheduleDtos.SlotEntry;
import com.gymmanagement.api.booking.dto.ScheduleDtos.TrainerRow;
import com.gymmanagement.api.booking.entity.Booking;
import com.gymmanagement.api.booking.entity.BookingStatus;
import com.gymmanagement.api.booking.repository.BookingRepository;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.time.format.TextStyle;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleService {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd/MM", Locale.forLanguageTag("vi-VN"));

    private final BookingRepository bookingRepository;

    public ScheduleService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    /**
     * Returns a weekly schedule starting at the Monday of the given date's week.
     * Supports optional trainerId and status filtering.
     */
    @Transactional(readOnly = true)
    public ScheduleResponse weeklySchedule(LocalDate anyDayInWeek, String trainerId, String status) {
        LocalDate weekStart = anyDayInWeek.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd   = weekStart.plusDays(6);

        Instant from = weekStart.atStartOfDay(VIETNAM).toInstant();
        Instant to   = weekEnd.plusDays(1).atStartOfDay(VIETNAM).toInstant();

        List<Booking> bookings = bookingRepository
                .findByScheduledStartAtBetweenOrderByScheduledStartAtAsc(from, to);

        if (trainerId != null && !trainerId.isBlank()) {
            bookings = bookings.stream()
                    .filter(b -> b.getTrainer().getId().toString().equalsIgnoreCase(trainerId.trim()))
                    .toList();
        }
        if (status != null && !status.isBlank()) {
            bookings = bookings.stream()
                    .filter(b -> b.getStatus().name().equalsIgnoreCase(status.trim()))
                    .toList();
        }

        LocalDate today = LocalDate.now(VIETNAM);
        List<LocalDate> days = weekStart.datesUntil(weekEnd.plusDays(1)).toList();

        // Build columns
        List<DayColumn> columns = new ArrayList<>();
        for (LocalDate day : days) {
            Instant dayStart = day.atStartOfDay(VIETNAM).toInstant();
            Instant dayEnd   = day.plusDays(1).atStartOfDay(VIETNAM).toInstant();

            List<Booking> dayBookings = bookings.stream()
                    .filter(b -> !b.getScheduledStartAt().isBefore(dayStart)
                              && b.getScheduledStartAt().isBefore(dayEnd))
                    .toList();

            // Group by trainer, preserving first-appearance order
            Map<String, List<Booking>> byTrainer = new LinkedHashMap<>();
            for (Booking b : dayBookings) {
                String tid = b.getTrainer().getId().toString();
                byTrainer.computeIfAbsent(tid, k -> new ArrayList<>()).add(b);
            }

            List<TrainerRow> trainerRows = byTrainer.entrySet().stream()
                    .map(entry -> {
                        var trainer = entry.getValue().get(0).getTrainer();
                        List<SlotEntry> slots = entry.getValue().stream()
                                .map(b -> toSlot(b, VIETNAM))
                                .toList();
                        return new TrainerRow(
                                trainer.getId().toString(),
                                trainer.getAccount().getDisplayName(),
                                trainer.getAvatarUrl(),
                                slots
                        );
                    }).toList();

            String dayLabel  = day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("vi-VN"));
            String dateLabel = DATE_FMT.format(day);

            columns.add(new DayColumn(day, capitalize(dayLabel), dateLabel, day.equals(today), trainerRows));
        }

        // Stats
        int total     = bookings.size();
        int confirmed = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count();
        int pending   = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        int completed = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();

        return new ScheduleResponse(weekStart, weekEnd, days, columns, total, confirmed, pending, completed);
    }

    /**
     * Daily schedule – one specific date with optional trainerId and status filtering.
     */
    @Transactional(readOnly = true)
    public ScheduleResponse dailySchedule(LocalDate date, String trainerId, String status) {
        Instant from = date.atStartOfDay(VIETNAM).toInstant();
        Instant to   = date.plusDays(1).atStartOfDay(VIETNAM).toInstant();

        List<Booking> bookings = bookingRepository
                .findByScheduledStartAtBetweenOrderByScheduledStartAtAsc(from, to);

        if (trainerId != null && !trainerId.isBlank()) {
            bookings = bookings.stream()
                    .filter(b -> b.getTrainer().getId().toString().equalsIgnoreCase(trainerId.trim()))
                    .toList();
        }
        if (status != null && !status.isBlank()) {
            bookings = bookings.stream()
                    .filter(b -> b.getStatus().name().equalsIgnoreCase(status.trim()))
                    .toList();
        }

        LocalDate today = LocalDate.now(VIETNAM);

        Map<String, List<Booking>> byTrainer = new LinkedHashMap<>();
        for (Booking b : bookings) {
            String tid = b.getTrainer().getId().toString();
            byTrainer.computeIfAbsent(tid, k -> new ArrayList<>()).add(b);
        }

        List<TrainerRow> trainerRows = byTrainer.entrySet().stream()
                .map(entry -> {
                    var trainer = entry.getValue().get(0).getTrainer();
                    List<SlotEntry> slots = entry.getValue().stream()
                            .map(b -> toSlot(b, VIETNAM))
                            .toList();
                    return new TrainerRow(
                            trainer.getId().toString(),
                            trainer.getAccount().getDisplayName(),
                            trainer.getAvatarUrl(),
                            slots
                    );
                }).toList();

        String dayLabel  = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("vi-VN"));
        String dateLabel = DATE_FMT.format(date);
        DayColumn col = new DayColumn(date, capitalize(dayLabel), dateLabel, date.equals(today), trainerRows);

        int total     = bookings.size();
        int confirmed = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count();
        int pending   = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        int completed = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();

        return new ScheduleResponse(date, date, List.of(date), List.of(col), total, confirmed, pending, completed);
    }

    // ─── helpers ────────────────────────────────────────────────────────────

    private SlotEntry toSlot(Booking b, ZoneId zone) {
        LocalTime start = b.getScheduledStartAt().atZone(zone).toLocalTime();
        LocalTime end   = b.getScheduledEndAt().atZone(zone).toLocalTime();
        var member  = b.getMember();
        return new SlotEntry(
                b.getId().toString(),
                member.getId().toString(),
                member.getFullName(),
                member.getPhone(),
                member.getAvatarUrl(),
                b.getTrainer().getAccount().getDisplayName(),
                start, end,
                b.getStatus().name(),
                statusLabel(b.getStatus()),
                statusCss(b.getStatus())
        );
    }

    private String statusLabel(BookingStatus s) {
        return switch (s) {
            case PENDING             -> "Chờ xác nhận";
            case CONFIRMED           -> "Đã xác nhận";
            case COMPLETED           -> "Hoàn thành";
            case REJECTED            -> "Đã từ chối";
            case CANCELLED_BY_MEMBER -> "HV hủy";
            case CANCELLED_BY_TRAINER-> "PT hủy";
            case CANCELLED           -> "Đã hủy";
            case EXPIRED             -> "Hết hạn";
        };
    }

    private String statusCss(BookingStatus s) {
        return switch (s) {
            case CONFIRMED           -> "status-active";
            case PENDING             -> "status-pending";
            case COMPLETED           -> "status-completed";
            default                  -> "status-inactive";
        };
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return s;
        return Character.toUpperCase(s.charAt(0)) + s.substring(1);
    }
}
