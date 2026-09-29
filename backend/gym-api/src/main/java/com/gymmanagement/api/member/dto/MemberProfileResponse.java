package com.gymmanagement.api.member.dto;

import com.gymmanagement.api.member.domain.Gender;
import com.gymmanagement.api.member.domain.MemberProfile;
import java.time.LocalDate;
import java.util.UUID;

public record MemberProfileResponse(
        UUID id,
        String phone,
        String email,
        String fullName,
        Gender gender,
        LocalDate birthDate,
        String address,
        String avatarUrl,
        String memberCode,
        LocalDate joinDate,
        Double height,
        Double weight,
        Double bmi
) {
    public static MemberProfileResponse from(MemberProfile profile) {
        return new MemberProfileResponse(
                profile.getId(),
                profile.getUser().getPhone(),
                profile.getUser().getEmail(),
                profile.getFullName(),
                profile.getGender(),
                profile.getBirthDate(),
                profile.getAddress(),
                profile.getAvatarUrl(),
                "MEM-" + profile.getId().toString().substring(0, 8).toUpperCase(),
                profile.getCreatedAt() != null ? java.time.LocalDate.ofInstant(profile.getCreatedAt(), java.time.ZoneId.systemDefault()) : null,
                profile.getHeight(),
                profile.getWeight(),
                profile.getBmi()
        );
    }
}
