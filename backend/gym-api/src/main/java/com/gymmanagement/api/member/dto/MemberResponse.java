package com.gymmanagement.api.member.dto;

import com.gymmanagement.api.auth.entity.UserRole;
import com.gymmanagement.api.member.entity.AccountStatus;
import com.gymmanagement.api.member.entity.Gender;
import com.gymmanagement.api.member.entity.Member;
import com.gymmanagement.api.member.entity.MembershipStatus;
import java.time.Instant;
import java.time.LocalDate;
import java.util.UUID;

public record MemberResponse(
        UUID id,
        UUID accountId,
        String fullName,
        String phone,
        String email,
        LocalDate birthDate,
        Gender gender,
        String citizenId,
        String address,
        String avatarUrl,
        UserRole role,
        AccountStatus accountStatus,
        MembershipStatus membershipStatus,
        LocalDate membershipEndDate,
        boolean mustChangePassword,
        Instant createdAt,
        Instant updatedAt) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getId(),
                member.getAccount().getId(),
                member.getFullName(),
                member.getPhone(),
                member.getEmail(),
                member.getBirthDate(),
                member.getGender(),
                member.getCitizenId(),
                member.getAddress(),
                member.getAvatarUrl(),
                member.getAccount().getRole(),
                accountStatus(member),
                membershipStatus(member.getMembershipEndDate()),
                member.getMembershipEndDate(),
                member.getAccount().isMustChangePassword(),
                member.getCreatedAt(),
                member.getUpdatedAt());
    }

    private static AccountStatus accountStatus(Member member) {
        if (member.getAccount().isLocked()) {
            return AccountStatus.LOCKED;
        }
        return member.isActive() && member.getAccount().isEnabled()
                ? AccountStatus.ACTIVE
                : AccountStatus.INACTIVE;
    }

    private static MembershipStatus membershipStatus(LocalDate endDate) {
        if (endDate == null) {
            return MembershipStatus.NO_PACKAGE;
        }
        LocalDate today = LocalDate.now();
        if (endDate.isBefore(today)) {
            return MembershipStatus.EXPIRED;
        }
        if (!endDate.isAfter(today.plusDays(7))) {
            return MembershipStatus.EXPIRING_SOON;
        }
        return MembershipStatus.ACTIVE;
    }
}
