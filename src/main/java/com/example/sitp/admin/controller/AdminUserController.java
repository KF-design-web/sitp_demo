package com.example.sitp.admin.controller;

import com.example.sitp.admin.dto.AdminCreateUserRequest;
import com.example.sitp.admin.dto.AdminUserPageResponse;
import com.example.sitp.admin.dto.AdminUserResponse;
import com.example.sitp.admin.service.AdminDashboardService;
import com.example.sitp.admin.service.AdminUserService;
import com.example.sitp.common.NoAccessGrantedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin/users")
@Tag(name = "Admin users", description = "The account directory, plus the Boss-only create, enable/disable and delete doors.")
public class AdminUserController {

    private final AdminDashboardService dashboardService;
    private final AdminUserService userService;

    public AdminUserController(AdminDashboardService dashboardService,
                               AdminUserService userService) {
        this.dashboardService = dashboardService;
        this.userService = userService;
    }

    @Operation(summary = "Search and filter the account directory")
    @GetMapping
    public AdminUserPageResponse list(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) String role,
            @RequestParam(required = false) String accountType,
            @RequestParam(required = false) Boolean enabled,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size) {
        requireAdmin();
        return dashboardService.users(search, role, accountType, enabled, page, size);
    }

    @Operation(summary = "Create an account directly (Boss only)")
    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public AdminUserResponse create(@Valid @ModelAttribute AdminCreateUserRequest request) {
        requireBoss();
        return userService.create(request);
    }

    @Operation(summary = "Enable or disable an account (Boss only)")
    @PostMapping("/{id}/status")
    public AdminUserResponse setEnabled(@PathVariable Long id,
                                        @RequestParam boolean enabled) {
        requireBoss();
        return userService.setEnabled(id, enabled);
    }

    @Operation(summary = "Delete an account with no history (Boss only)")
    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        requireBoss();
        userService.delete(id);
    }

    private void requireAdmin() {
        requireRole("ROLE_BOSS", "ROLE_ADMIN_ASSISTANT");
    }


    private void requireBoss() {
        requireRole("ROLE_BOSS");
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
