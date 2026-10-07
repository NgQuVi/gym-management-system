package com.gymmanagement.api.chat.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "chatbot.llm")
public record OpenAiProperties(String apiKey, String model, String baseUrl) {
}
