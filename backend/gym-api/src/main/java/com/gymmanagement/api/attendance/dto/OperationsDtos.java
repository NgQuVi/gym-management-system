package com.gymmanagement.api.attendance.dto;

import com.gymmanagement.api.attendance.entity.CheckInMethod;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

public final class OperationsDtos {
    private OperationsDtos() {}

    public record OperationalStatsResponse(
            long currentlyInGym,
            long todayCheckIns,
            long todayCheckOuts,
            int capacityLimit,
            int occupancyPercent,
            String occupancyStatus,
            String occupancyStatusCss,
            String peakHourRange,
            long peakHourCount
    ) {}

    public record GateTrafficItem(
            String gateName,
            String areaName,
            long currentInside,
            long todayTotal,
            int percentage
    ) {}

    public record HourlyTrafficItem(
            String timeSlot,
            long checkIns,
            long checkOuts
    ) {}

    public record LiveCheckInItem(
            UUID id,
            UUID memberId,
            String memberCode,
            String memberName,
            String memberPhone,
            String memberAvatarUrl,
            String packageName,
            String gate,
            String area,
            Instant checkInTime,
            Instant checkOutTime,
            String durationText,
            CheckInMethod method,
            boolean isInside,
            String statusLabel,
            String statusCss,
            String manualReason,
            String performedByName
    ) {}

    public record OperationsDashboardResponse(
            LocalDate date,
            OperationalStatsResponse stats,
            List<GateTrafficItem> gateTraffic,
            List<HourlyTrafficItem> hourlyTraffic,
            List<LiveCheckInItem> logs,
            Instant timestamp
    ) {}

    public record ManualCheckInRequest(
            @NotBlank(message = "Số điện thoại hoặc mã hội viên không được để trống")
            String memberIdentifier,

            String gate,
            String area,
            String manualReason
    ) {}
}
