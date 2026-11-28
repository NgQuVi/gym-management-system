package com.gymmanagement.api.booking.service;

import com.gymmanagement.api.booking.dto.ScheduleDtos.DayColumn;
import com.gymmanagement.api.booking.dto.ScheduleDtos.ScheduleDetailResponse;
import com.gymmanagement.api.booking.dto.ScheduleDtos.ScheduleResponse;
import com.gymmanagement.api.booking.dto.ScheduleDtos.SlotEntry;
import com.gymmanagement.api.booking.dto.ScheduleDtos.TrainerRow;
import com.gymmanagement.api.booking.entity.Booking;
import com.gymmanagement.api.booking.entity.BookingStatus;
import com.gymmanagement.api.booking.repository.BookingRepository;
import com.gymmanagement.api.shared.exception.ResourceNotFoundException;
import java.text.Normalizer;
import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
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
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleService {

    private static final ZoneId VIETNAM = ZoneId.of("Asia/Ho_Chi_Minh");
    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("dd/MM", Locale.forLanguageTag("vi-VN"));

    private final BookingRepository bookingRepository;

    public ScheduleService(BookingRepository bookingRepository) {
        this.bookingRepository = bookingRepository;
    }

    public ScheduleResponse weeklySchedule(LocalDate anyDayInWeek, String trainerId, String status) {
        return weeklySchedule(anyDayInWeek, null, trainerId, status);
    }

    /**
     * Returns a weekly schedule starting at the Monday of the given date's week.
     * Supports optional keyword (PT name or employeeCode), trainerId and status filtering.
     */
    @Transactional(readOnly = true)
    public ScheduleResponse weeklySchedule(
            LocalDate anyDayInWeek, String keyword, String trainerId, String status) {
        LocalDate weekStart = anyDayInWeek.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        LocalDate weekEnd   = weekStart.plusDays(6);

        Instant from = weekStart.atStartOfDay(VIETNAM).toInstant();
        Instant to   = weekEnd.plusDays(1).atStartOfDay(VIETNAM).toInstant();

        List<Booking> bookings = filterBookings(
                bookingRepository.findByScheduledStartAtBetweenOrderByScheduledStartAtAsc(from, to),
                keyword, trainerId, status);

        LocalDate today = LocalDate.now(VIETNAM);
        List<LocalDate> days = weekStart.datesUntil(weekEnd.plusDays(1)).toList();

        List<DayColumn> columns = new ArrayList<>();
        for (LocalDate day : days) {
            Instant dayStart = day.atStartOfDay(VIETNAM).toInstant();
            Instant dayEnd   = day.plusDays(1).atStartOfDay(VIETNAM).toInstant();

            List<Booking> dayBookings = bookings.stream()
                    .filter(b -> !b.getScheduledStartAt().isBefore(dayStart)
                              && b.getScheduledStartAt().isBefore(dayEnd))
                    .toList();

            String dayLabel  = day.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.forLanguageTag("vi-VN"));
            String dateLabel = DATE_FMT.format(day);

            columns.add(new DayColumn(day, capitalize(dayLabel), dateLabel, day.equals(today), groupByTrainer(dayBookings)));
        }

        return buildResponse(weekStart, weekEnd, days, columns, bookings);
    }

    public ScheduleResponse dailySchedule(LocalDate date, String trainerId, String status) {
        return dailySchedule(date, null, trainerId, status);
    }

    /**
     * Daily schedule – one specific date with optional keyword, trainerId and status filtering.
     */
    @Transactional(readOnly = true)
    public ScheduleResponse dailySchedule(
            LocalDate date, String keyword, String trainerId, String status) {
        Instant from = date.atStartOfDay(VIETNAM).toInstant();
        Instant to   = date.plusDays(1).atStartOfDay(VIETNAM).toInstant();

        List<Booking> bookings = filterBookings(
                bookingRepository.findByScheduledStartAtBetweenOrderByScheduledStartAtAsc(from, to),
                keyword, trainerId, status);

        LocalDate today = LocalDate.now(VIETNAM);
        String dayLabel  = date.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("vi-VN"));
        String dateLabel = DATE_FMT.format(date);
        DayColumn col = new DayColumn(date, capitalize(dayLabel), dateLabel, date.equals(today), groupByTrainer(bookings));

        return buildResponse(date, date, List.of(date), List.of(col), bookings);
    }

    /**
     * Filters PT schedule across an arbitrary date range [fromDate, toDate] (AD-04 Step 3).
     * Only generates DayColumns for dates that actually contain matching bookings.
     */
    @Transactional(readOnly = true)
    public ScheduleResponse rangeSchedule(
            LocalDate fromDate, LocalDate toDate, String keyword, String trainerId, String status) {
        if (fromDate == null && toDate == null) {
            return weeklySchedule(LocalDate.now(VIETNAM), keyword, trainerId, status);
        }
        if (fromDate != null && toDate != null && fromDate.isAfter(toDate)) {
            throw new IllegalArgumentException("Ngày bắt đầu không được lớn hơn ngày kết thúc");
        }

        List<Booking> rawBookings;
        if (fromDate != null && toDate != null) {
            Instant from = fromDate.atStartOfDay(VIETNAM).toInstant();
            Instant to   = toDate.plusDays(1).atStartOfDay(VIETNAM).toInstant();
            rawBookings = bookingRepository.findByScheduledStartAtBetweenOrderByScheduledStartAtAsc(from, to);
        } else if (fromDate != null) {
            Instant from = fromDate.atStartOfDay(VIETNAM).toInstant();
            rawBookings = bookingRepository.findByScheduledStartAtGreaterThanEqualOrderByScheduledStartAtAsc(from);
        } else {
            Instant to = toDate.plusDays(1).atStartOfDay(VIETNAM).toInstant();
            rawBookings = bookingRepository.findByScheduledStartAtLessThanOrderByScheduledStartAtAsc(to);
        }

        List<Booking> bookings = filterBookings(rawBookings, keyword, trainerId, status);

        Map<LocalDate, List<Booking>> byDate = new LinkedHashMap<>();
        for (Booking b : bookings) {
            LocalDate d = b.getScheduledStartAt().atZone(VIETNAM).toLocalDate();
            byDate.computeIfAbsent(d, k -> new ArrayList<>()).add(b);
        }

        LocalDate today = LocalDate.now(VIETNAM);
        List<LocalDate> activeDays = new ArrayList<>(byDate.keySet());
        List<DayColumn> columns = activeDays.stream().map(day -> {
            String dayLabel = day.getDayOfWeek().getDisplayName(TextStyle.FULL, Locale.forLanguageTag("vi-VN"));
            return new DayColumn(
                    day, capitalize(dayLabel), DATE_FMT.format(day), day.equals(today),
                    groupByTrainer(byDate.get(day)));
        }).toList();

        LocalDate effectiveStart = fromDate != null ? fromDate
                : (!activeDays.isEmpty() ? activeDays.get(0) : toDate);
        LocalDate effectiveEnd = toDate != null ? toDate
                : (!activeDays.isEmpty() ? activeDays.get(activeDays.size() - 1) : fromDate);

        return buildResponse(effectiveStart, effectiveEnd, activeDays, columns, bookings);
    }

    /**
     * Returns full read-only details of a single PT booking (AD-04 section 3).
     */
    @Transactional(readOnly = true)
    public ScheduleDetailResponse getBookingDetail(UUID bookingId) {
        Booking b = bookingRepository.findWithDetailsById(bookingId)
                .orElseThrow(() -> new ResourceNotFoundException("Không tìm thấy lịch PT"));

        var member  = b.getMember();
        var trainer = b.getTrainer();
        var startZoned = b.getScheduledStartAt().atZone(VIETNAM);
        var endZoned   = b.getScheduledEndAt().atZone(VIETNAM);

        boolean isRejected = b.getStatus() == BookingStatus.REJECTED && b.getCancelledAt() == null;
        Instant cancelOrRejectInstant = b.getCancelledAt() != null ? b.getCancelledAt() : b.getRejectedAt();
        String cancelOrRejectReason   = (b.getCancelReason() != null && !b.getCancelReason().isBlank())
                ? b.getCancelReason()
                : b.getRejectionReason();

        return new ScheduleDetailResponse(
                b.getId().toString(),
                formatBookingCode(b.getId()),
                member.getId().toString(),
                member.getFullName(),
                member.getMemberCode(),
                member.getPhone(),
                member.getAvatarUrl(),
                trainer.getId().toString(),
                trainer.getAccount().getDisplayName(),
                trainer.getEmployeeCode(),
                trainer.getAccount().getPhone(),
                trainer.getAvatarUrl(),
                startZoned.toLocalDate(),
                startZoned.toLocalTime(),
                endZoned.toLocalTime(),
                b.getStatus().name(),
                statusLabel(b.getStatus()),
                statusCss(b.getStatus()),
                toLocalDateTime(b.getCreatedAt()),
                toLocalDateTime(b.getConfirmedAt()),
                toLocalDateTime(cancelOrRejectInstant),
                (cancelOrRejectReason != null && !cancelOrRejectReason.isBlank()) ? cancelOrRejectReason : null,
                isRejected
        );
    }

    // ─── helpers ────────────────────────────────────────────────────────────

    private List<Booking> filterBookings(
            List<Booking> bookings, String keyword, String trainerId, String status) {
        String normalizedKeyword = normalizeForSearch(keyword);
        return bookings.stream()
                .filter(b -> trainerId == null || trainerId.isBlank()
                        || b.getTrainer().getId().toString().equalsIgnoreCase(trainerId.trim()))
                .filter(b -> status == null || status.isBlank()
                        || b.getStatus().name().equalsIgnoreCase(status.trim()))
                .filter(b -> normalizedKeyword.isEmpty() || matchesTrainer(b, normalizedKeyword))
                .toList();
    }

    private boolean matchesTrainer(Booking b, String normalizedKeyword) {
        String trainerName = normalizeForSearch(b.getTrainer().getAccount().getDisplayName());
        String trainerCode = normalizeForSearch(b.getTrainer().getEmployeeCode());
        return trainerName.contains(normalizedKeyword) || trainerCode.contains(normalizedKeyword);
    }

    private String normalizeForSearch(String input) {
        if (input == null || input.isBlank()) return "";
        String decomposed = Normalizer.normalize(input.trim(), Normalizer.Form.NFD);
        return decomposed.replaceAll("\\p{M}+", "")
                .replace('đ', 'd')
                .replace('Đ', 'D')
                .toLowerCase(Locale.ROOT);
    }

    private List<TrainerRow> groupByTrainer(List<Booking> bookings) {
        Map<String, List<Booking>> byTrainer = new LinkedHashMap<>();
        for (Booking b : bookings) {
            byTrainer.computeIfAbsent(b.getTrainer().getId().toString(), k -> new ArrayList<>()).add(b);
        }
        return byTrainer.values().stream().map(group -> {
            var trainer = group.get(0).getTrainer();
            List<SlotEntry> slots = group.stream().map(b -> toSlot(b, VIETNAM)).toList();
            return new TrainerRow(
                    trainer.getId().toString(),
                    trainer.getAccount().getDisplayName(),
                    trainer.getAvatarUrl(),
                    slots);
        }).toList();
    }

    private ScheduleResponse buildResponse(
            LocalDate start, LocalDate end, List<LocalDate> days,
            List<DayColumn> columns, List<Booking> bookings) {
        int total     = bookings.size();
        int confirmed = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.CONFIRMED).count();
        int pending   = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.PENDING).count();
        int completed = (int) bookings.stream().filter(b -> b.getStatus() == BookingStatus.COMPLETED).count();
        return new ScheduleResponse(start, end, days, columns, total, confirmed, pending, completed);
    }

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

    private LocalDateTime toLocalDateTime(Instant instant) {
        return instant == null ? null : instant.atZone(VIETNAM).toLocalDateTime();
    }

    private String formatBookingCode(UUID id) {
        return "PTB-" + id.toString().substring(0, 8).toUpperCase(Locale.ROOT);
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
