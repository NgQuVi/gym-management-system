package com.gymmanagement.api.membership.controller;

import com.gymmanagement.api.membership.dto.MembershipPackageRequest;
import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import com.gymmanagement.api.membership.service.MembershipPackageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/packages")
public class MembershipPackageController {
    private final MembershipPackageService packageService;

    public MembershipPackageController(MembershipPackageService packageService) {
        this.packageService = packageService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST','MEMBER')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Danh sách gói tập phòng gym")
    public List<MembershipPackageResponse> findAll() {
        return packageService.findAll();
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Tạo mới gói tập")
    public MembershipPackageResponse create(@Valid @RequestBody MembershipPackageRequest request, Authentication authentication) {
        return packageService.create(request, UUID.fromString(authentication.getName()));
    }
}
