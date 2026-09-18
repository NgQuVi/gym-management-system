package com.gymmanagement.admin.security;

import org.springframework.security.core.AuthenticatedPrincipal;

public record GymApiPrincipal(
        String id,
        String phone,
        String email,
        String role) implements AuthenticatedPrincipal {

    @Override
    public String getName() {
        return phone;
    }
}
