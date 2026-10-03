package com.gymmanagement.api.admin.controller;

import com.gymmanagement.api.admin.security.GymApiPrincipal;
import com.gymmanagement.api.membership.dto.HoldRequestResponse;
import com.gymmanagement.api.membership.service.AdminHoldRequestService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/hold-requests")
public class HoldRequestManagementController {

    private final AdminHoldRequestService service;

    public HoldRequestManagementController(AdminHoldRequestService service) {
        this.service = service;
    }

    @GetMapping
    public String list(@AuthenticationPrincipal GymApiPrincipal principal,
                       @RequestParam(defaultValue = "0") int page,
                       Model model) {
        addShell(model, principal);
        
        Pageable pageable = PageRequest.of(page, 10, Sort.by("submittedAt").ascending());
        Page<HoldRequestResponse> requestPage = service.getPendingRequests(pageable);
        
        model.addAttribute("requestPage", requestPage);
        return "hold-requests/list";
    }

    private void addShell(Model model, GymApiPrincipal principal) {
        boolean isAdmin = "ADMIN".equals(principal.role());
        model.addAttribute("active", "hold-requests");
        model.addAttribute("phone", principal.phone());
        model.addAttribute("fullName", principal.fullName());
        model.addAttribute("roleName", "Quản trị viên");
        model.addAttribute("isAdmin", isAdmin);
        model.addAttribute("basePath", isAdmin ? "/admin" : "/staff");
    }
}
