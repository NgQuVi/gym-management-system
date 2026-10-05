package com.gymmanagement.api.membership.entity;

import com.gymmanagement.api.auth.entity.AppUser;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.shared.entity.BaseEntity;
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
@Table(name = "member_subscriptions")
public class MemberSubscription extends BaseEntity {
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "member_id", nullable = false)
    private Member member;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "package_id", nullable = false)
    private MembershipPackage membershipPackage;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "created_by", nullable = false)
    private AppUser createdBy;

    @Column(name = "purchased_at", nullable = false)
    private Instant purchasedAt;

    @Column(name = "start_date", nullable = false)
    private LocalDate startDate;

    @Column(name = "end_date", nullable = false)
    private LocalDate endDate;

    @Column(name = "remaining_pt_sessions", nullable = false)
    private int remainingPtSessions;

    @Column(name = "frozen_days_total", nullable = false)
    private int frozenDaysTotal;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private SubscriptionStatus status;

    protected MemberSubscription() {
    }

    public MemberSubscription(
            Member member,
            MembershipPackage membershipPackage,
            AppUser createdBy,
            LocalDate startDate,
            LocalDate endDate) {
        this(member, membershipPackage, createdBy, startDate, endDate, SubscriptionStatus.ACTIVE);
    }

    public MemberSubscription(
            Member member,
            MembershipPackage membershipPackage,
            AppUser createdBy,
            LocalDate startDate,
            LocalDate endDate,
            SubscriptionStatus initialStatus) {
        this.member = member;
        this.membershipPackage = membershipPackage;
        this.createdBy = createdBy;
        this.purchasedAt = Instant.now();
        this.startDate = startDate;
        this.endDate = endDate;
        this.remainingPtSessions = membershipPackage.getPtSessionsIncluded();
        this.frozenDaysTotal = 0;
        this.status = initialStatus;
    }

    public Member getMember() { return member; }
    public MembershipPackage getMembershipPackage() { return membershipPackage; }
    public AppUser getCreatedBy() { return createdBy; }
    public Instant getPurchasedAt() { return purchasedAt; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public int getRemainingPtSessions() { return remainingPtSessions; }
    public int getFrozenDaysTotal() { return frozenDaysTotal; }
    public SubscriptionStatus getStatus() { return status; }

    public void setStatus(SubscriptionStatus status) { this.status = status; }

    public void consumePtSession() {
        if (remainingPtSessions <= 0) {
            throw new IllegalStateException("No remaining PT sessions");
        }
        remainingPtSessions--;
    }

    public void applyApprovedHold(LocalDate requestedStartDate, LocalDate requestedEndDate) {
        LocalDate nextDayOfFreezeStart = requestedStartDate.plusDays(1);
        long remainingDays = java.time.temporal.ChronoUnit.DAYS.between(nextDayOfFreezeStart, this.endDate);
        
        LocalDate newStartAfterFreeze = requestedEndDate.plusDays(1);
        this.endDate = newStartAfterFreeze.plusDays(remainingDays);
        
        long holdDays = java.time.temporal.ChronoUnit.DAYS.between(requestedStartDate, requestedEndDate);
        this.frozenDaysTotal = Math.addExact(this.frozenDaysTotal, Math.toIntExact(holdDays));
        this.status = SubscriptionStatus.ON_HOLD;
    }

    public void cancel() {
        if (this.status == SubscriptionStatus.CANCELLED || this.status == SubscriptionStatus.EXPIRED) {
            throw new IllegalStateException("Cannot cancel a subscription that is already cancelled or expired");
        }
        this.status = SubscriptionStatus.CANCELLED;
        this.endDate = LocalDate.now();
    }
}
