package com.expensetracker.controller.web;

import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.DashboardService;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DashboardController {

    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    /** Cards are rendered on the server; the charts load their data from /api/dashboard/charts. */
    @GetMapping("/dashboard")
    public String dashboard(@AuthenticationPrincipal UserPrincipal user, Model model) {
        model.addAttribute("summary", dashboardService.getSummary(user.getId()));
        return "dashboard";
    }
}
