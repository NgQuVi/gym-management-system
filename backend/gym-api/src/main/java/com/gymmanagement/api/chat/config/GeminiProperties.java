package com.gymmanagement.api.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "chatbot.gemini")
public record GeminiProperties(String apiKey, String model, String baseUrl) {
}
