package com.gymmanagement.api.booking.dto;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

/**
 * DTOs for the admin PT schedule view.
 */
public final class ScheduleDtos {
    private ScheduleDtos() {}

    /**
     * One slot on the schedule board – one booking entry per cell.
     */
    public record SlotEntry(
            String bookingId,
            String memberId,
            String memberName,
            String memberPhone,
            String memberAvatarUrl,
            String trainerName,
            LocalTime startTime,
            LocalTime endTime,
            String status,
            String statusLabel,
            String statusCss
    ) {}

    /**
     * A row in the per-trainer grouping (one trainer, list of bookings for the day/week).
     */
    public record TrainerRow(
            String trainerId,
            String trainerName,
            String trainerAvatarUrl,
            List<SlotEntry> slots
    ) {}

    /**
     * A single day column with all trainer rows.
     */
    public record DayColumn(
            LocalDate date,
            String dayLabel,
            String dateLabel,
            boolean isToday,
            List<TrainerRow> trainerRows
    ) {}

    /**
     * Top-level response for the schedule page.
     */
    public record ScheduleResponse(
            LocalDate weekStart,
            LocalDate weekEnd,
            List<LocalDate> days,
            List<DayColumn> columns,
            int totalBookings,
            int totalConfirmed,
            int totalPending,
            int totalCompleted
    ) {}
}
