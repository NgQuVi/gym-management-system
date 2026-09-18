package com.gymmanagement.api.notification.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/notifications")
public class NotificationController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "notification", "status", "available", "message", "Notification module skeleton");
    }
}
