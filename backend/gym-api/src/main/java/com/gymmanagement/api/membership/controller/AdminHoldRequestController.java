package com.gymmanagement.api.membership.controller;

import com.gymmanagement.api.admin.security.GymApiPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.gymmanagement.api.membership.dto.HoldRequestResponse;
import com.gymmanagement.api.membership.dto.RejectHoldRequestRequest;
import com.gymmanagement.api.membership.service.AdminHoldRequestService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/v1/admin/hold-requests")
@PreAuthorize("hasRole('ADMIN')")
public class AdminHoldRequestController {

    private final AdminHoldRequestService service;

    public AdminHoldRequestController(AdminHoldRequestService service) {
        this.service = service;
    }

    @GetMapping("/pending")
    public ResponseEntity<Page<HoldRequestResponse>> getPendingRequests(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("submittedAt").ascending());
        return ResponseEntity.ok(service.getPendingRequests(pageable));
    }

    @PutMapping("/{id}/approve")
    public ResponseEntity<Void> approveHoldRequest(
            @PathVariable UUID id,
            @AuthenticationPrincipal GymApiPrincipal principal) {
        service.approveRequest(id, UUID.fromString(principal.id()));
        return ResponseEntity.ok().build();
    }

    @PutMapping("/{id}/reject")
    public ResponseEntity<Void> rejectHoldRequest(
            @PathVariable UUID id,
            @Valid @RequestBody RejectHoldRequestRequest request,
            @AuthenticationPrincipal GymApiPrincipal principal) {
        service.rejectRequest(id, request, UUID.fromString(principal.id()));
        return ResponseEntity.ok().build();
    }
}
