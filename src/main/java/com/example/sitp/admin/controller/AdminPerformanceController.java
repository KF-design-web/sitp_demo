package com.example.sitp.admin.controller;

import com.example.sitp.admin.dto.AdminPerformanceResponse;
import com.example.sitp.admin.service.AdminPerformanceService;
import com.example.sitp.common.NoAccessGrantedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/performance")
@Tag(name = "Admin performance", description = "The Boss sees each learner's progress and each trainer's live rating.")
public class AdminPerformanceController {

    private final AdminPerformanceService performanceService;

    public AdminPerformanceController(AdminPerformanceService performanceService) {
        this.performanceService = performanceService;
    }

    @Operation(summary = "Learner progress and trainer ratings for the Boss")
    @GetMapping
    public AdminPerformanceResponse performance() {
        requireBoss();
        return performanceService.performance();
    }

    private void requireBoss() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean boss = auth.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_BOSS"));
        if (!boss) {
            throw new NoAccessGrantedException();
        }
    }
}
