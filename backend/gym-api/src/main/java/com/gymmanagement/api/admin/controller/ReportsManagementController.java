package com.gymmanagement.api.admin.controller;

import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.GymApiMemberClient.MonthlyTrainingReportView;
import com.gymmanagement.api.admin.member.MemberClientException;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/admin/reports")
public class ReportsManagementController {
    private static final DateTimeFormatter MONTH_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM");

    private final GymApiMemberClient client;

    public ReportsManagementController(GymApiMemberClient client) {
        this.client = client;
    }

    @GetMapping("/training")
    public String trainingReport(@RequestParam(required = false) String month,
            @AuthenticationPrincipal GymApiPrincipal principal, Model model) {
        YearMonth selected = month == null || month.isBlank() ? YearMonth.now() : YearMonth.parse(month);
        model.addAttribute("portal", "admin");
        model.addAttribute("basePath", "/admin");
        model.addAttribute("isAdmin", true);
        model.addAttribute("roleName", "Quản trị viên");
        model.addAttribute("phone", principal.phone());
        model.addAttribute("fullName", principal.fullName());
        model.addAttribute("selectedMonth", MONTH_FORMAT.format(selected));
        try {
            MonthlyTrainingReportView report = client.getMonthlyTrainingReport(principal, MONTH_FORMAT.format(selected));
            model.addAttribute("report", report);
            model.addAttribute("monthLabel", report.monthStart().format(DateTimeFormatter.ofPattern("MM/yyyy")));
        } catch (MemberClientException | IllegalArgumentException exception) {
            model.addAttribute("errorMessage", exception instanceof MemberClientException
                    ? exception.getMessage() : "Tháng báo cáo không hợp lệ.");
        }
        return "reports/training";
    }
}
