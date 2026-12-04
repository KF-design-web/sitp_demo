package com.example.sitp.payout.controller;

import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.payout.dto.AdminTrainerPayoutResponse;
import com.example.sitp.payout.dto.TrainerPayoutResponse;
import com.example.sitp.payout.dto.UpdateTrainerShareRequest;
import com.example.sitp.payout.service.TrainerPayoutService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Trainer payouts",
        description = "Trainer revenue share from approved payments, and the Boss-only share setting.")
public class TrainerPayoutController {

    private final TrainerPayoutService payoutService;

    public TrainerPayoutController(TrainerPayoutService payoutService) {
        this.payoutService = payoutService;
    }

    @Operation(summary = "The trainer's own approved sales and revenue share.")
    @GetMapping("/trainer/payouts")
    public TrainerPayoutResponse trainerPayouts() {
        return payoutService.forTrainer(requireTrainerId());
    }

    @Operation(summary = "Every trainer with their revenue share and approved sales (Boss only).")
    @GetMapping("/admin/trainer-payouts")
    public List<AdminTrainerPayoutResponse> adminRows() {
        requireBoss();
        return payoutService.adminRows();
    }

    @Operation(summary = "Set a trainer's revenue share percentage (Boss only).")
    @PutMapping("/admin/trainer-payouts/{trainerId}")
    public AdminTrainerPayoutResponse updateShare(
            @PathVariable Long trainerId,
            @Valid @ModelAttribute UpdateTrainerShareRequest request) {
        requireBoss();
        return payoutService.updateShare(trainerId, request.getPercent());
    }

    private Long requireTrainerId() {
        return requireRole("ROLE_TRAINER");
    }

    private void requireBoss() {
        requireRole("ROLE_BOSS");
    }

    private Long requireRole(String role) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long id)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean allowed = auth.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(role));
        if (!allowed) {
            throw new NoAccessGrantedException();
        }
        return (Long) auth.getPrincipal();
    }
}
