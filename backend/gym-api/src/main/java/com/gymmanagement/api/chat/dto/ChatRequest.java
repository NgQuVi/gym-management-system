package com.gymmanagement.api.chat.dto;

import jakarta.validation.constraints.NotBlank;

public record ChatRequest(
        @NotBlank(message = "Message must not be empty")
        String message
) {}
