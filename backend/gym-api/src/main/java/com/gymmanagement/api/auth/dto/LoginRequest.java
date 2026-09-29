package com.gymmanagement.api.auth.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record LoginRequest(
        @NotBlank(message = "Số điện thoại không được để trống")
        @Pattern(regexp = "^[a-zA-Z0-9+_]{3,20}$", message = "Tài khoản không hợp lệ")
        String phone,
        @NotBlank(message = "Mật khẩu không được để trống") String password) {
}
