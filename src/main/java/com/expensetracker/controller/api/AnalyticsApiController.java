package com.expensetracker.controller.api;

import com.expensetracker.dto.DashboardCharts;
import com.expensetracker.dto.DashboardSummary;
import com.expensetracker.dto.ReportPeriod;
import com.expensetracker.dto.ReportResponse;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.DashboardService;
import com.expensetracker.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.Map;

/** Read-only endpoints for the dashboard, the reports and the current user. */
@RestController
@RequestMapping("/api")
public class AnalyticsApiController {

    private final DashboardService dashboardService;
    private final ReportService reportService;

    public AnalyticsApiController(DashboardService dashboardService, ReportService reportService) {
        this.dashboardService = dashboardService;
        this.reportService = reportService;
    }

    @GetMapping("/me")
    public Map<String, Object> me(@AuthenticationPrincipal UserPrincipal user) {
        return Map.of("id", user.getId(), "fullName", user.getFullName(), "email", user.getEmail());
    }

    @GetMapping("/dashboard/summary")
    public DashboardSummary summary(@AuthenticationPrincipal UserPrincipal user) {
        return dashboardService.getSummary(user.getId());
    }

    @GetMapping("/dashboard/charts")
    public DashboardCharts charts(@AuthenticationPrincipal UserPrincipal user) {
        return dashboardService.getCharts(user.getId());
    }

    @GetMapping("/reports")
    public ReportResponse report(@AuthenticationPrincipal UserPrincipal user,
                                 @RequestParam(defaultValue = "MONTHLY") ReportPeriod period,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                                 @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        return reportService.generate(user.getId(), period, from, to);
    }
}
