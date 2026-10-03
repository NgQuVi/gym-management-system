package com.gymmanagement.api.admin.controller;

import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.GymApiMemberClient.ScheduleView;
import com.gymmanagement.api.admin.member.MemberClientException;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;

@Controller
@RequestMapping("/{portal:admin|staff}/schedule")
public class ScheduleManagementController {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private final GymApiMemberClient client;

    public ScheduleManagementController(GymApiMemberClient client) {
        this.client = client;
    }

    @GetMapping
    public String schedule(
            @PathVariable String portal,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(defaultValue = "week") String view,
            @RequestParam(required = false) String trainerId,
            @RequestParam(required = false) String status,
            @AuthenticationPrincipal GymApiPrincipal principal,
            Model model) {

        LocalDate today = LocalDate.now();
        LocalDate target = date != null ? date : today;

        addShell(model, portal, principal);
        model.addAttribute("view", view);
        model.addAttribute("today", today);
        model.addAttribute("currentDate", target);
        model.addAttribute("currentDateStr", ISO.format(target));
        model.addAttribute("selectedTrainerId", trainerId != null ? trainerId : "");
        model.addAttribute("selectedStatus", status != null ? status : "");

        // Navigation dates
        LocalDate weekStart = target.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        model.addAttribute("prevWeek", ISO.format(weekStart.minusWeeks(1)));
        model.addAttribute("nextWeek", ISO.format(weekStart.plusWeeks(1)));
        model.addAttribute("prevDay",  ISO.format(target.minusDays(1)));
        model.addAttribute("nextDay",  ISO.format(target.plusDays(1)));
        model.addAttribute("todayStr", ISO.format(today));

        try {
            model.addAttribute("trainers", client.findTrainers(principal));
            ScheduleView schedule = "day".equals(view)
                    ? client.dailySchedule(principal, ISO.format(target), trainerId, status)
                    : client.weeklySchedule(principal, ISO.format(target), trainerId, status);
            model.addAttribute("schedule", schedule);
        } catch (MemberClientException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }

        return "schedule/index";
    }

    private void addShell(Model model, String portal, GymApiPrincipal principal) {
        model.addAttribute("portal", portal);
        model.addAttribute("basePath", "/" + portal);
        model.addAttribute("isAdmin", "ADMIN".equals(principal.role()));
        model.addAttribute("roleName", "ADMIN".equals(principal.role()) ? "Quản trị viên" : "Nhân viên lễ tân");
        model.addAttribute("phone", principal.phone());
        model.addAttribute("fullName", principal.fullName());
    }
}
