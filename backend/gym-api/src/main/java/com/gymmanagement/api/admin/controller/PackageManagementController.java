package com.gymmanagement.api.admin.controller;

import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.MemberClientException;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;

@Controller
@RequestMapping("/{portal:admin|staff}/packages")
public class PackageManagementController {
    private static final Map<String, String> PACKAGE_STATUS_LABELS = Map.of(
            "ACTIVE", "Đang kinh doanh",
            "INACTIVE", "Ngừng kinh doanh");

    private final GymApiMemberClient memberClient;

    public PackageManagementController(GymApiMemberClient memberClient) {
        this.memberClient = memberClient;
    }

    @GetMapping
    public String list(
            @PathVariable String portal,
            @AuthenticationPrincipal GymApiPrincipal principal,
            Model model) {
        addShell(model, portal, principal);
        try {
            model.addAttribute("packages", memberClient.findPackages(principal));
        } catch (MemberClientException exception) {
            model.addAttribute("errorMessage", exception.getMessage());
        }
        return "packages/list";
    }

    private void addShell(Model model, String portal, GymApiPrincipal principal) {
        model.addAttribute("portal", portal);
        model.addAttribute("basePath", "/" + portal);
        model.addAttribute("isAdmin", "ADMIN".equals(principal.role()));
        model.addAttribute("roleName", "ADMIN".equals(principal.role()) ? "Quản trị viên" : "Nhân viên lễ tân");
        model.addAttribute("phone", principal.phone());
        model.addAttribute("fullName", principal.fullName());
        model.addAttribute("packageStatusLabels", PACKAGE_STATUS_LABELS);
    }
}
