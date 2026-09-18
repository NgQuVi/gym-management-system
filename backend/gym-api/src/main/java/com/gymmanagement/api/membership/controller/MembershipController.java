package com.gymmanagement.api.membership.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/memberships")
public class MembershipController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "membership", "status", "available", "message", "Membership module skeleton");
    }
}
