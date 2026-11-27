package com.example.sitp.activity.controller;

import com.example.sitp.activity.dto.ActivityPageResponse;
import com.example.sitp.activity.service.ActivityLogService;
import com.example.sitp.common.NoAccessGrantedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/admin/activity")
@Tag(name = "Admin activity", description = "The Boss history board: what was done, by who, when and how.")
public class AdminActivityController {

    private final ActivityLogService activityLogService;

    public AdminActivityController(ActivityLogService activityLogService) {
        this.activityLogService = activityLogService;
    }

    @Operation(summary = "Recorded actions, newest first, with the pre-audit history alongside")
    @GetMapping
    public ActivityPageResponse page(
            @RequestParam(required = false) String actor,
            @RequestParam(required = false) String action,
            @RequestParam(required = false) String targetType,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        requireBoss();
        return activityLogService.page(actor, action, targetType, from, to, page, size);
    }

    private void requireBoss() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean isBoss = auth.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_BOSS"));
        if (!isBoss) {
            throw new NoAccessGrantedException();
        }
    }
}
