package com.example.sitp.rating.controller;

import com.example.sitp.rating.dto.CourseRatingResponse;
import com.example.sitp.rating.dto.RateCourseRequest;
import com.example.sitp.rating.service.CourseRatingService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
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

@RestController
@RequestMapping("/api/courses")
@Tag(name = "Course ratings", description = "Learners rate the courses they can open; the trainer rating is the average of their courses.")
public class CourseRatingController {

    private final CourseRatingService ratingService;

    public CourseRatingController(CourseRatingService ratingService) {
        this.ratingService = ratingService;
    }

    @Operation(summary = "The course average and the caller's own rating")
    @GetMapping("/{id}/rating")
    public CourseRatingResponse get(@PathVariable Long id) {
        return ratingService.get(currentUserId(), id);
    }

    @Operation(summary = "Create or update the caller's 1-5 star rating for a course")
    @PostMapping("/{id}/rating")
    public CourseRatingResponse rate(@PathVariable Long id,
                                     @ModelAttribute RateCourseRequest request) {
        return ratingService.rate(currentUserId(), id, request);
    }

    private Long currentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userId;
    }
}
