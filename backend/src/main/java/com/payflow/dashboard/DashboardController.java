package com.payflow.dashboard;

import com.payflow.dashboard.dto.AdminDashboardResponse;
import com.payflow.dashboard.dto.EmployeeDashboardResponse;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {
    private final DashboardService dashboardService;

    public DashboardController(DashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/admin")
    public AdminDashboardResponse adminDashboard(@RequestParam @Min(2000) @Max(2100) int year,
                                                 @RequestParam @Min(1) @Max(12) int month) {
        return dashboardService.adminDashboard(year, month);
    }

    @GetMapping("/employee")
    public EmployeeDashboardResponse employeeDashboard(@AuthenticationPrincipal UserDetails principal) {
        return dashboardService.employeeDashboard(principal.getUsername());
    }
}
