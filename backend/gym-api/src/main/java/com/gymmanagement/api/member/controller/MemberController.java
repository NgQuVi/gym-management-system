package com.gymmanagement.api.member.controller;

import com.gymmanagement.api.member.dto.MemberProfileResponse;
import com.gymmanagement.api.member.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members")
public class MemberController {
    
    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping("/me")
    @PreAuthorize("hasAnyRole('MEMBER')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Lấy thông tin hồ sơ cá nhân hội viên")
    public MemberProfileResponse getMyProfile(Authentication authentication) {
        return memberService.getMyProfile(UUID.fromString(authentication.getName()));
    }
}
