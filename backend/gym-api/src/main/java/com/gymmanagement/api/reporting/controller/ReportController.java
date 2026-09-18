package com.gymmanagement.api.reporting.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/reports")
public class ReportController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "reporting", "status", "available", "message", "Reporting module skeleton");
    }
}
