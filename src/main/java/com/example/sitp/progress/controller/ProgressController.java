package com.example.sitp.progress.controller;

import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.progress.dto.ChapterProgressResponse;
import com.example.sitp.progress.dto.CourseProgressResponse;
import com.example.sitp.progress.dto.ProgressUpdateRequest;
import com.example.sitp.progress.service.ProgressService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProgressController {

    private final ProgressService progressService;

    public ProgressController(ProgressService progressService) {
        this.progressService = progressService;
    }

    @PutMapping("/chapters/{chapterId}/progress")
    @Operation(summary = "Save where the signed-in learner stopped on one episode.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "The saved progress for that episode."))
    public ChapterProgressResponse save(@PathVariable Long chapterId,
                                       @ModelAttribute ProgressUpdateRequest request) {
        return progressService.save(requireUserId(), chapterId, request);
    }

    @GetMapping("/courses/{courseId}/progress")
    @Operation(summary = "Read the signed-in learner's progress through one course.")
    @ApiResponses(@ApiResponse(responseCode = "200", description = "Per-episode progress, the percentage and the resume episode."))
    public CourseProgressResponse course(@PathVariable Long courseId) {
        return progressService.courseProgress(requireUserId(), courseId);
    }

    private Long requireUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new NoAccessGrantedException();
        }
        return userId;
    }
}
