package com.gymmanagement.api.member.controller;

import com.gymmanagement.api.member.dto.CreateMemberRequest;
import com.gymmanagement.api.member.dto.MemberResponse;
import com.gymmanagement.api.member.dto.UpdateAccountLockRequest;
import com.gymmanagement.api.member.dto.UpdateMemberRequest;
import com.gymmanagement.api.member.dto.UpdateMemberStatusRequest;
import com.gymmanagement.api.member.domain.AccountStatus;
import com.gymmanagement.api.member.domain.MembershipStatus;
import com.gymmanagement.api.member.service.MemberService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/members")
public class MemberController {
    private final MemberService memberService;

    public MemberController(MemberService memberService) {
        this.memberService = memberService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Danh sách hội viên")
    public Page<MemberResponse> findAll(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) AccountStatus accountStatus,
            @RequestParam(required = false) MembershipStatus membershipStatus,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        return memberService.findAll(
                query,
                accountStatus,
                membershipStatus,
                PageRequest.of(Math.max(page, 0), safeSize, Sort.by(Sort.Direction.DESC, "createdAt")));
    }

    @GetMapping("/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Chi tiết hội viên")
    public MemberResponse findById(@PathVariable UUID memberId) {
        return memberService.findById(memberId);
    }

    @PostMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Tạo hội viên và tài khoản MEMBER")
    public ResponseEntity<MemberResponse> create(@Valid @RequestBody CreateMemberRequest request) {
        MemberResponse member = memberService.createMember(request);
        return ResponseEntity.created(URI.create("/api/v1/members/" + member.id())).body(member);
    }

    @PutMapping("/{memberId}")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Cập nhật hồ sơ hội viên")
    public MemberResponse update(
            @PathVariable UUID memberId, @Valid @RequestBody UpdateMemberRequest request) {
        return memberService.updateMember(memberId, request);
    }

    @PatchMapping("/{memberId}/active-status")
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Chuyển trạng thái hoạt động của hội viên")
    public MemberResponse updateActiveStatus(
            @PathVariable UUID memberId, @Valid @RequestBody UpdateMemberStatusRequest request) {
        return memberService.updateActiveStatus(memberId, request.active());
    }

    @PatchMapping("/{memberId}/lock-status")
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Khóa hoặc mở khóa tài khoản hội viên")
    public MemberResponse updateLockStatus(
            @PathVariable UUID memberId, @Valid @RequestBody UpdateAccountLockRequest request) {
        return memberService.updateLockStatus(memberId, request.locked());
    }
}
