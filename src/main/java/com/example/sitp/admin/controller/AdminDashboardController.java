package com.example.sitp.admin.controller;

import com.example.sitp.admin.dto.AdminOperationsResponse;
import com.example.sitp.admin.dto.AdminOverviewResponse;
import com.example.sitp.admin.dto.AdminRevenueResponse;
import com.example.sitp.admin.service.AdminDashboardService;
import com.example.sitp.common.NoAccessGrantedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/dashboard")
@Tag(name = "Admin dashboard", description = "Live numbers for the Boss, and the operational view for the assistant.")
public class AdminDashboardController {

    private final AdminDashboardService dashboardService;

    public AdminDashboardController(AdminDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @Operation(summary = "The Boss command centre: revenue, people, catalog, access, attention, trainers, recent activity")
    @GetMapping("/overview")
    public AdminOverviewResponse overview() {
        requireRole("ROLE_BOSS");
        return dashboardService.overview();
    }

    @Operation(summary = "Revenue series for the Boss chart, filtered by period, course, trainer or learner")
    @GetMapping("/revenue")
    public AdminRevenueResponse revenue(
            @RequestParam(defaultValue = "30d") String period,
            @RequestParam(required = false) Long courseId,
            @RequestParam(required = false) Long trainerId,
            @RequestParam(required = false) Long learnerId) {
        requireRole("ROLE_BOSS");
        return dashboardService.revenue(period, courseId, trainerId, learnerId);
    }

    @Operation(summary = "The assistant operations view: pending queues and live counts")
    @GetMapping("/operations")
    public AdminOperationsResponse operations() {
        requireAdmin();
        return dashboardService.operations();
    }

    private void requireAdmin() {
        requireRole("ROLE_BOSS", "ROLE_ADMIN_ASSISTANT");
    }

    private void requireRole(String... roles) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean allowed = auth.getAuthorities().stream()
                .anyMatch(authority -> {
                    for (String role : roles) {
                        if (authority.getAuthority().equals(role)) {
                            return true;
                        }
                    }
                    return false;
                });
        if (!allowed) {
            throw new NoAccessGrantedException();
        }
    }
}
