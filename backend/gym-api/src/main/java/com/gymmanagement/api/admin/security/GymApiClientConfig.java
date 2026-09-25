package com.gymmanagement.api.admin.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

@Configuration
public class GymApiClientConfig {

    @Bean
    RestClient gymApiRestClient(@Value("${gym.api-base-url}") String apiBaseUrl) {
        return RestClient.builder().baseUrl(apiBaseUrl).build();
    }
}
