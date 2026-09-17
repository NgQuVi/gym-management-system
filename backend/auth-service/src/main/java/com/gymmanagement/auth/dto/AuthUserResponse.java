package com.gymmanagement.auth.dto;

import com.gymmanagement.auth.domain.AppUser;
import com.gymmanagement.auth.domain.UserRole;
import java.util.UUID;

public record AuthUserResponse(UUID id, String phone, String email, UserRole role) {
    public static AuthUserResponse from(AppUser user) {
        return new AuthUserResponse(user.getId(), user.getPhone(), user.getEmail(), user.getRole());
    }
}
