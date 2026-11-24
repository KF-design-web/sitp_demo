package com.example.sitp.course.controller;

import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.course.dto.CourseReviewResponse;
import com.example.sitp.course.dto.RejectCourseRequest;
import com.example.sitp.course.service.CourseService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api/admin/courses")
@Tag(name = "Course review", description = "The publication queue: a course is invisible until this door approves it.")
public class CourseReviewController {

    private final CourseService courseService;

    public CourseReviewController(CourseService courseService) {
        this.courseService = courseService;
    }

    @Operation(summary = "Courses waiting for a signature")
    @GetMapping("/review")
    public List<CourseReviewResponse> pending() {
        requireReviewer();
        return courseService.pendingReview();
    }

    @Operation(summary = "Every course the reviewers have seen, pending or decided")
    @GetMapping("/history")
    public List<CourseReviewResponse> history() {
        requireReviewer();
        return courseService.reviewHistory();
    }

    @Operation(summary = "Approve a pending course")
    @PostMapping("/{id}/approve")
    public CourseReviewResponse approve(@PathVariable Long id) {
        return courseService.approveCourse(id, requireReviewer());
    }

    @Operation(summary = "Reject a pending course with a required reason")
    @PostMapping("/{id}/reject")
    public CourseReviewResponse reject(@PathVariable Long id,
                                       @Valid @ModelAttribute RejectCourseRequest request) {
        return courseService.rejectCourse(id, requireReviewer(), request.getReason().trim());
    }

    private Long requireReviewer() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean isReviewer = auth.getAuthorities().stream()
                .anyMatch(a -> a.getAuthority().equals("ROLE_BOSS")
                        || a.getAuthority().equals("ROLE_ADMIN_ASSISTANT"));
        if (!isReviewer) {
            throw new NoAccessGrantedException();
        }
        return (Long) auth.getPrincipal();
    }
}
