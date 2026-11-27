package com.example.sitp.course.controller;

import com.example.sitp.course.dto.PublicStatsResponse;
import com.example.sitp.course.model.CourseStatus;
import com.example.sitp.course.repository.CourseRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/public")
@Tag(name = "Public stats", description = "Live counts for the landing page - never invented numbers.")
public class PublicStatsController {

    private final CourseRepository courseRepository;

    public PublicStatsController(CourseRepository courseRepository) {
        this.courseRepository = courseRepository;
    }

    @Operation(summary = "Approved courses and instructors with at least one approved course")
    @ApiResponse(responseCode = "200", description = "The two counts, read from the live database.")
    @GetMapping("/stats")
    public PublicStatsResponse stats() {
        return PublicStatsResponse.of(
                courseRepository.countByStatus(CourseStatus.APPROVED),
                courseRepository.countDistinctTrainersByStatus(CourseStatus.APPROVED));
    }
}
