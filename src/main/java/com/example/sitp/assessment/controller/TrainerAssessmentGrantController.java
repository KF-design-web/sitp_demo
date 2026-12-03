package com.example.sitp.assessment.controller;

import com.example.sitp.assessment.dto.AssessmentGrantRequest;
import com.example.sitp.assessment.dto.AssessmentGrantResponse;
import com.example.sitp.assessment.service.AssessmentGrantService;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/trainer/assessment-grants")
public class TrainerAssessmentGrantController {

    private final AssessmentGrantService grantService;

    public TrainerAssessmentGrantController(AssessmentGrantService grantService) {
        this.grantService = grantService;
    }

    @PostMapping
    public AssessmentGrantResponse grant(@ModelAttribute AssessmentGrantRequest request) {
        return grantService.grantAsTrainer(currentUserId(), request);
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userId;
    }
}
