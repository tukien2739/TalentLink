package com.example.talentlink.controller;

import com.example.talentlink.service.AdminDashboardService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminDashboardController {

    private final AdminDashboardService dashboard;

    public AdminDashboardController(AdminDashboardService dashboard) {
        this.dashboard = dashboard;
    }

    @GetMapping("/admin")
    public String dashboard(Model model) {
        model.addAttribute("charts", dashboard.charts());
        return "admin/dashboard";
    }
}
