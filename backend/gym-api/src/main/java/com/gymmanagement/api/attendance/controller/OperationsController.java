package com.gymmanagement.api.attendance.controller;

import com.gymmanagement.api.attendance.dto.OperationsDtos.LiveCheckInItem;
import com.gymmanagement.api.attendance.dto.OperationsDtos.ManualCheckInRequest;
import com.gymmanagement.api.attendance.dto.OperationsDtos.OperationsDashboardResponse;
import com.gymmanagement.api.attendance.service.CheckInService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.UUID;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/operations")
public class OperationsController {

    private final CheckInService checkInService;

    public OperationsController(CheckInService checkInService) {
        this.checkInService = checkInService;
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Giám sát vận hành - Check-in/Check-out toàn cơ sở thời gian thực")
    public OperationsDashboardResponse dashboard(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String gate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query) {
        return checkInService.getOperationsDashboard(date, gate, status, query);
    }

    @PostMapping("/check-out/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Admin check-out thủ công cho hội viên")
    public LiveCheckInItem checkOut(@PathVariable UUID id) {
        return checkInService.checkOut(id);
    }

    @PostMapping("/check-in")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Admin check-in thủ công tại cửa/khu vực")
    public LiveCheckInItem checkIn(
            @Valid @RequestBody ManualCheckInRequest request,
            Authentication authentication) {
        UUID accountId = null;
        try {
            accountId = UUID.fromString(authentication.getName());
        } catch (Exception ignored) {}
        return checkInService.manualCheckIn(request, accountId);
    }
}
