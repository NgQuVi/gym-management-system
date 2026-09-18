package com.gymmanagement.api.member.dto;

import com.gymmanagement.api.auth.domain.UserRole;
import com.gymmanagement.api.member.domain.Member;
import java.time.Instant;
import java.util.UUID;

public record MemberResponse(
        UUID id,
        UUID accountId,
        String fullName,
        String phone,
        String email,
        UserRole role,
        boolean active,
        boolean mustChangePassword,
        Instant createdAt) {

    public static MemberResponse from(Member member) {
        return new MemberResponse(
                member.getId(),
                member.getAccount().getId(),
                member.getFullName(),
                member.getPhone(),
                member.getEmail(),
                member.getAccount().getRole(),
                member.isActive() && member.getAccount().isEnabled(),
                member.getAccount().isMustChangePassword(),
                member.getCreatedAt());
    }
}
