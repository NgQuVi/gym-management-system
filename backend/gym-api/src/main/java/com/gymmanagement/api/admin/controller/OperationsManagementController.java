package com.gymmanagement.api.admin.controller;

import com.gymmanagement.api.admin.member.GymApiMemberClient;
import com.gymmanagement.api.admin.member.GymApiMemberClient.ManualCheckInPayload;
import com.gymmanagement.api.admin.member.GymApiMemberClient.OperationsDashboardView;
import com.gymmanagement.api.admin.member.GymApiMemberClient.TrainingHistoryView;
import com.gymmanagement.api.admin.member.MemberClientException;
import com.gymmanagement.api.admin.security.GymApiPrincipal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseBody;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/admin/operations")
public class OperationsManagementController {

    private static final DateTimeFormatter ISO = DateTimeFormatter.ISO_LOCAL_DATE;

    private static final List<String> GATE_OPTIONS = List.of(
            "Cổng chính (Turnstile A)",
            "Cổng phụ (Turnstile B)",
            "Cửa Zone C",
            "Cửa VIP / PT Zone",
            "Cửa Bể bơi & Sauna"
    );

    private final GymApiMemberClient client;

    public OperationsManagementController(GymApiMemberClient client) {
        this.client = client;
    }

    @GetMapping
    public String index(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String gate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query,
            @AuthenticationPrincipal GymApiPrincipal principal,
            Model model) {

        LocalDate today = LocalDate.now();
        LocalDate target = (date != null) ? date : today;
        String targetDateStr = ISO.format(target);

        addShell(model, principal);
        model.addAttribute("today", today);
        model.addAttribute("todayStr", ISO.format(today));
        model.addAttribute("currentDate", target);
        model.addAttribute("currentDateStr", targetDateStr);
        model.addAttribute("selectedGate", (gate != null) ? gate : "");
        model.addAttribute("selectedStatus", (status != null) ? status : "");
        model.addAttribute("query", (query != null) ? query : "");
        model.addAttribute("gateOptions", GATE_OPTIONS);

        try {
            OperationsDashboardView dashboard = client.getOperationsDashboard(
                    principal, targetDateStr, gate, status, query);
            model.addAttribute("dashboard", dashboard);
            model.addAttribute("stats", dashboard.stats());
            model.addAttribute("gateTraffic", dashboard.gateTraffic());
            model.addAttribute("hourlyTraffic", dashboard.hourlyTraffic());
            model.addAttribute("logs", dashboard.logs());
        } catch (MemberClientException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }

        return "operations/index";
    }

    @GetMapping("/live-data")
    @ResponseBody
    public OperationsDashboardView liveData(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            @RequestParam(required = false) String gate,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String query,
            @AuthenticationPrincipal GymApiPrincipal principal) {
        LocalDate target = (date != null) ? date : LocalDate.now();
        return client.getOperationsDashboard(principal, ISO.format(target), gate, status, query);
    }

    @GetMapping("/training-history")
    public String trainingHistory(
            @RequestParam(required = false) String query,
            @RequestParam(required = false) String trainerId,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fromDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate toDate,
            @AuthenticationPrincipal GymApiPrincipal principal,
            Model model) {
        addShell(model, principal);
        model.addAttribute("query", query == null ? "" : query);
        model.addAttribute("selectedTrainerId", trainerId == null ? "" : trainerId);
        model.addAttribute("selectedStatus", status == null ? "" : status);
        model.addAttribute("fromDate", fromDate == null ? "" : ISO.format(fromDate));
        model.addAttribute("toDate", toDate == null ? "" : ISO.format(toDate));
        try {
            model.addAttribute("trainers", client.findTrainers(principal));
            TrainingHistoryView history = client.getTrainingHistory(principal, query, trainerId, status,
                    fromDate == null ? null : ISO.format(fromDate),
                    toDate == null ? null : ISO.format(toDate));
            model.addAttribute("history", history);
            model.addAttribute("stats", history.stats());
        } catch (MemberClientException e) {
            model.addAttribute("errorMessage", e.getMessage());
        }
        return "operations/training-history";
    }

    @PostMapping("/check-out/{id}")
    public String checkOut(
            @PathVariable String id,
            @RequestParam(required = false) String redirectDate,
            @RequestParam(required = false) String redirectGate,
            @RequestParam(required = false) String redirectStatus,
            @RequestParam(required = false) String redirectQuery,
            @AuthenticationPrincipal GymApiPrincipal principal,
            RedirectAttributes redirectAttributes) {
        try {
            client.checkOutRecord(principal, id);
            redirectAttributes.addFlashAttribute("successMessage", "Đã ghi nhận check-out thành công cho hội viên.");
        } catch (MemberClientException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return buildRedirectUrl(redirectDate, redirectGate, redirectStatus, redirectQuery);
    }

    @PostMapping("/check-in")
    public String manualCheckIn(
            @RequestParam String memberIdentifier,
            @RequestParam(required = false) String gate,
            @RequestParam(required = false) String area,
            @RequestParam(required = false) String manualReason,
            @RequestParam(required = false) String redirectDate,
            @RequestParam(required = false) String redirectGate,
            @RequestParam(required = false) String redirectStatus,
            @RequestParam(required = false) String redirectQuery,
            @AuthenticationPrincipal GymApiPrincipal principal,
            RedirectAttributes redirectAttributes) {
        try {
            ManualCheckInPayload payload = new ManualCheckInPayload(
                    memberIdentifier, gate, area, manualReason);
            client.manualCheckIn(principal, payload);
            redirectAttributes.addFlashAttribute("successMessage", "Ghi nhận check-in thành công cho hội viên!");
        } catch (MemberClientException e) {
            redirectAttributes.addFlashAttribute("errorMessage", e.getMessage());
        }

        return buildRedirectUrl(redirectDate, redirectGate, redirectStatus, redirectQuery);
    }

    private String buildRedirectUrl(String date, String gate, String status, String query) {
        StringBuilder sb = new StringBuilder("redirect:/admin/operations");
        boolean hasParam = false;
        if (date != null && !date.isBlank()) {
            sb.append("?date=").append(date);
            hasParam = true;
        }
        if (gate != null && !gate.isBlank()) {
            sb.append(hasParam ? "&" : "?").append("gate=").append(gate);
            hasParam = true;
        }
        if (status != null && !status.isBlank()) {
            sb.append(hasParam ? "&" : "?").append("status=").append(status);
            hasParam = true;
        }
        if (query != null && !query.isBlank()) {
            sb.append(hasParam ? "&" : "?").append("query=").append(query);
        }
        return sb.toString();
    }

    private void addShell(Model model, GymApiPrincipal principal) {
        model.addAttribute("portal", "admin");
        model.addAttribute("basePath", "/admin");
        model.addAttribute("isAdmin", true);
        model.addAttribute("roleName", "Quản trị viên");
        model.addAttribute("phone", principal.phone());
        model.addAttribute("fullName", principal.fullName());
    }
}
