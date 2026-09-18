package com.gymmanagement.api.trainer.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/trainers")
public class TrainerController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "trainer", "status", "available", "message", "Trainer module skeleton");
    }
}
