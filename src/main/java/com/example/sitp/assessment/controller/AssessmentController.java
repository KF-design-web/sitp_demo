package com.example.sitp.assessment.controller;

import com.example.sitp.assessment.dto.CourseResultResponse;
import com.example.sitp.assessment.dto.CourseResultsResponse;
import com.example.sitp.assessment.service.AssessmentResultService;
import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.service.CourseService;
import com.example.sitp.progress.repository.EnrollmentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
public class AssessmentController {

    private final AssessmentResultService resultService;
    private final EnrollmentRepository enrollmentRepository;
    private final CourseService courseService;

    public AssessmentController(AssessmentResultService resultService,
                                EnrollmentRepository enrollmentRepository,
                                CourseService courseService) {
        this.resultService = resultService;
        this.enrollmentRepository = enrollmentRepository;
        this.courseService = courseService;
    }

    @GetMapping("/api/courses/{courseId}/results/mine")
    public CourseResultResponse myResult(@PathVariable Long courseId) {
        Long userId = currentUserId();
        if (enrollmentRepository.findByUserIdAndCourseId(userId, courseId).isEmpty()) {
            throw new NoAccessGrantedException();
        }
        return resultService.result(userId, courseId);
    }

    @GetMapping("/api/trainer/courses/{courseId}/results")
    public CourseResultsResponse trainerResults(@PathVariable Long courseId) {
        Long userId = currentUserId();
        courseService.getCourseForTrainer(courseId, userId);
        return resultService.courseResults(courseId);
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userId;
    }
}
