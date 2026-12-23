package com.expensetracker.controller.web;

import com.expensetracker.dto.ReportPeriod;
import com.expensetracker.exception.BusinessRuleException;
import com.expensetracker.security.UserPrincipal;
import com.expensetracker.service.ReportService;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.time.LocalDate;

@Controller
public class ReportController {

    private final ReportService reportService;

    public ReportController(ReportService reportService) {
        this.reportService = reportService;
    }

    @GetMapping("/reports")
    public String reports(@AuthenticationPrincipal UserPrincipal user,
                          @RequestParam(defaultValue = "MONTHLY") ReportPeriod period,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
                          @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
                          Model model) {
        model.addAttribute("periods", ReportPeriod.values());
        model.addAttribute("period", period);
        try {
            model.addAttribute("report", reportService.generate(user.getId(), period, from, to));
        } catch (BusinessRuleException ex) {
            model.addAttribute("reportError", ex.getMessage());
            model.addAttribute("report", reportService.generate(user.getId(), period, null, null));
        }
        return "reports/index";
    }
}
