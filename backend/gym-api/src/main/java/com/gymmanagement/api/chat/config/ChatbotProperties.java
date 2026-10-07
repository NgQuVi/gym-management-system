package com.gymmanagement.api.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "chatbot.gym")
public record ChatbotProperties(
        String name,
        String address,
        String phone,
        String openingHours) {
}
