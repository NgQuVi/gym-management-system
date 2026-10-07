package com.gymmanagement.api.chat.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ChatRequest(
        @NotBlank(message = "Tin nhắn không được để trống")
        @Size(max = 500, message = "Tin nhắn tối đa 500 ký tự")
        String message) {
}
