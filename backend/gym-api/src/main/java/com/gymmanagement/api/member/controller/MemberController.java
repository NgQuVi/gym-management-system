package com.gymmanagement.api.member.controller;

import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members")
public class MemberController {
    @GetMapping
    public Map<String, String> index() {
        return Map.of("module", "member", "status", "available", "message", "Member module skeleton");
    }
}
