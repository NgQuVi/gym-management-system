package com.gymmanagement.api.booking.controller;

import com.gymmanagement.api.booking.dto.BookingDtos.*;
import com.gymmanagement.api.booking.entity.BookingStatus;
import com.gymmanagement.api.booking.service.BookingService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/bookings")
public class BookingController {
    private final BookingService service;
    public BookingController(BookingService service) { this.service = service; }

    @PostMapping
    @PreAuthorize("hasRole('MEMBER')")
    public BookingResponse create(Authentication auth, @Valid @RequestBody CreateBookingRequest request) {
        return service.create(accountId(auth), request.availabilityId());
    }

    @GetMapping("/me")
    @PreAuthorize("hasRole('MEMBER')")
    public List<BookingResponse> mine(Authentication auth) { return service.findMine(accountId(auth)); }

    @GetMapping("/trainer")
    @PreAuthorize("hasRole('TRAINER')")
    public List<BookingResponse> trainerBookings(Authentication auth,
            @RequestParam(required = false) BookingStatus status) {
        return service.findTrainerBookings(accountId(auth), status);
    }

    @PatchMapping("/{bookingId}/confirm")
    @PreAuthorize("hasRole('TRAINER')")
    public BookingResponse confirm(Authentication auth, @PathVariable UUID bookingId) {
        return service.confirm(accountId(auth), bookingId);
    }

    @PatchMapping("/{bookingId}/reject")
    @PreAuthorize("hasRole('TRAINER')")
    public BookingResponse reject(Authentication auth, @PathVariable UUID bookingId,
            @Valid @RequestBody ReasonRequest request) {
        return service.reject(accountId(auth), bookingId, request.reason());
    }

    @PatchMapping("/{bookingId}/cancel")
    @PreAuthorize("hasRole('MEMBER')")
    public BookingResponse cancelByMember(Authentication auth, @PathVariable UUID bookingId,
            @Valid @RequestBody ReasonRequest request) {
        return service.cancelByMember(accountId(auth), bookingId, request.reason());
    }

    @PatchMapping("/{bookingId}/trainer-cancel")
    @PreAuthorize("hasRole('TRAINER')")
    public BookingResponse cancelByTrainer(Authentication auth, @PathVariable UUID bookingId,
            @Valid @RequestBody ReasonRequest request) {
        return service.cancelByTrainer(accountId(auth), bookingId, request.reason());
    }

    @PatchMapping("/{bookingId}/complete")
    @PreAuthorize("hasRole('TRAINER')")
    public BookingResponse complete(Authentication auth, @PathVariable UUID bookingId) {
        return service.complete(accountId(auth), bookingId);
    }

    @PostMapping("/{bookingId}/review")
    @PreAuthorize("hasRole('MEMBER')")
    public BookingResponse review(Authentication auth, @PathVariable UUID bookingId,
            @Valid @RequestBody ReviewRequest request) {
        return service.createReview(accountId(auth), bookingId, request);
    }

    @PutMapping("/{bookingId}/review")
    @PreAuthorize("hasRole('MEMBER')")
    public BookingResponse updateReview(Authentication auth, @PathVariable UUID bookingId,
            @Valid @RequestBody ReviewRequest request) {
        return service.updateReview(accountId(auth), bookingId, request);
    }

    private UUID accountId(Authentication authentication) { return UUID.fromString(authentication.getName()); }
}
