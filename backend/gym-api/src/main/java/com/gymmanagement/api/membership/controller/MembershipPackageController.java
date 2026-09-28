package com.gymmanagement.api.membership.controller;

import com.gymmanagement.api.membership.dto.MembershipPackageResponse;
import com.gymmanagement.api.membership.service.MembershipPackageService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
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
    @PreAuthorize("hasAnyRole('ADMIN','RECEPTIONIST')")
    @SecurityRequirement(name = "bearerAuth")
    @Operation(summary = "Danh sách gói tập phòng gym")
    public List<MembershipPackageResponse> findAll() {
        return packageService.findAll();
    }
}
