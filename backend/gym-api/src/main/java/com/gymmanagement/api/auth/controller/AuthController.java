package com.gymmanagement.api.auth.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/auth")
public class AuthController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "auth", "status", "available", "message", "Auth module skeleton");
    }
}
