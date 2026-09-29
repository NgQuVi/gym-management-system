package com.gymmanagement.api.membership.entity;

import com.gymmanagement.api.shared.entity.BaseEntity;
import com.gymmanagement.api.staff.entity.Admin;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;

@Entity
@Table(name = "hold_requests")
public class HoldRequest extends BaseEntity {
    public static final int MAX_HOLD_MONTHS = 3;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "subscription_id", nullable = false)
    private MemberSubscription subscription;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "processed_by")
    private Admin processedBy;

    @Column(name = "submitted_at", nullable = false)
    private Instant submittedAt;

    @Column(name = "requested_start_date", nullable = false)
    private LocalDate requestedStartDate;

    @Column(name = "requested_end_date", nullable = false)
    private LocalDate requestedEndDate;

    @Column(nullable = false, columnDefinition = "TEXT")
    private String reason;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private HoldRequestStatus status;

    @Column(name = "processed_at")
    private Instant processedAt;

    @Column(name = "admin_note", columnDefinition = "TEXT")
    private String adminNote;

    @Column(name = "rejection_reason", columnDefinition = "TEXT")
    private String rejectionReason;

    protected HoldRequest() {
    }

    public HoldRequest(
            MemberSubscription subscription,
            LocalDate requestedStartDate,
            LocalDate requestedEndDate,
            String reason) {
        if (requestedEndDate.isBefore(requestedStartDate)) {
            throw new IllegalArgumentException("Hold end date must not be before start date");
        }
        if (requestedEndDate.isAfter(requestedStartDate.plusMonths(MAX_HOLD_MONTHS))) {
            throw new IllegalArgumentException("A membership hold cannot exceed three months");
        }
        this.subscription = subscription;
        this.submittedAt = Instant.now();
        this.requestedStartDate = requestedStartDate;
        this.requestedEndDate = requestedEndDate;
        this.reason = reason;
        this.status = HoldRequestStatus.PENDING;
    }

    public MemberSubscription getSubscription() { return subscription; }
    public Admin getProcessedBy() { return processedBy; }
    public Instant getSubmittedAt() { return submittedAt; }
    public LocalDate getRequestedStartDate() { return requestedStartDate; }
    public LocalDate getRequestedEndDate() { return requestedEndDate; }
    public String getReason() { return reason; }
    public HoldRequestStatus getStatus() { return status; }
    public Instant getProcessedAt() { return processedAt; }
    public String getAdminNote() { return adminNote; }
    public String getRejectionReason() { return rejectionReason; }

    public void approve(Admin admin, String note, Instant instant) {
        if (status != HoldRequestStatus.PENDING) {
            throw new IllegalStateException("Only a pending hold request can be approved");
        }
        processedBy = admin;
        adminNote = note;
        processedAt = instant;
        status = HoldRequestStatus.APPROVED;
        subscription.applyApprovedHold(
                java.time.temporal.ChronoUnit.DAYS.between(requestedStartDate, requestedEndDate) + 1);
    }

    public void reject(Admin admin, String rejectionReason, Instant instant) {
        if (status != HoldRequestStatus.PENDING) {
            throw new IllegalStateException("Only a pending hold request can be rejected");
        }
        processedBy = admin;
        this.rejectionReason = rejectionReason;
        processedAt = instant;
        status = HoldRequestStatus.REJECTED;
    }
}
