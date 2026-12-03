package com.example.sitp.assessment.controller;

import com.example.sitp.assessment.dto.AssessmentGrantRequest;
import com.example.sitp.assessment.dto.AssessmentGrantResponse;
import com.example.sitp.assessment.dto.AssessmentSettingsRequest;
import com.example.sitp.assessment.dto.AssessmentSettingsResponse;
import com.example.sitp.assessment.dto.CourseResultsResponse;
import com.example.sitp.assessment.dto.LearnerResultsResponse;
import com.example.sitp.assessment.service.AssessmentGrantService;
import com.example.sitp.assessment.service.AssessmentResultService;
import com.example.sitp.assessment.service.AssessmentSettingsService;
import com.example.sitp.common.NoAccessGrantedException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/admin")
public class AdminAssessmentController {

    private final AssessmentSettingsService settingsService;
    private final AssessmentResultService resultService;
    private final AssessmentGrantService grantService;

    public AdminAssessmentController(AssessmentSettingsService settingsService,
                                     AssessmentResultService resultService,
                                     AssessmentGrantService grantService) {
        this.settingsService = settingsService;
        this.resultService = resultService;
        this.grantService = grantService;
    }

    @GetMapping("/assessment-settings")
    public AssessmentSettingsResponse settings() {
        requireBoss();
        return settingsService.settings();
    }

    @PutMapping("/assessment-settings")
    public AssessmentSettingsResponse saveSettings(@ModelAttribute AssessmentSettingsRequest request) {
        requireBoss();
        return settingsService.save(request, currentUserId());
    }

    @GetMapping("/performance/learners/{learnerId}/results")
    public LearnerResultsResponse learnerResults(@PathVariable Long learnerId) {
        requireBoss();
        return resultService.learnerResults(learnerId);
    }

    @GetMapping("/performance/courses/{courseId}/results")
    public CourseResultsResponse courseResults(@PathVariable Long courseId) {
        requireBoss();
        return resultService.courseResults(courseId);
    }

    @PostMapping("/assessment-grants")
    public AssessmentGrantResponse grant(@ModelAttribute AssessmentGrantRequest request) {
        requireBoss();
        return grantService.grantAsAdmin(currentUserId(), request);
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userId;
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
