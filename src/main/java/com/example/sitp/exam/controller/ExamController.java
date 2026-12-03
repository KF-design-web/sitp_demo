package com.example.sitp.exam.controller;

import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.exam.dto.ExamAttemptResponse;
import com.example.sitp.exam.dto.ExamRequest;
import com.example.sitp.exam.dto.ExamResponse;
import com.example.sitp.exam.dto.ExamResultResponse;
import com.example.sitp.exam.dto.ExamStartResponse;
import com.example.sitp.exam.dto.ExamSubmissionRequest;
import com.example.sitp.exam.dto.ExamSummaryResponse;
import com.example.sitp.exam.service.ExamService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Final exams", description = "One course-level final exam, drawn from a trainer-authored bank.")
public class ExamController {

    private final ExamService examService;

    public ExamController(ExamService examService) {
        this.examService = examService;
    }

    @Operation(summary = "The owning trainer reads the final exam bank with the correct choices")
    @GetMapping("/trainer/courses/{courseId}/exam")
    public ExamResponse forTrainer(@PathVariable Long courseId) {
        return examService.forTrainer(courseId, requireTrainerId());
    }

    @Operation(summary = "The owning trainer saves the whole final exam bank")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The saved bank with its correct choices."),
            @ApiResponse(responseCode = "400", description = "A question, choice or setting broke a rule."),
            @ApiResponse(responseCode = "404", description = "No course carries this number.")
    })
    @PutMapping("/trainer/courses/{courseId}/exam")
    public ExamResponse save(@PathVariable Long courseId,
                             @ModelAttribute ExamRequest request) {
        return examService.save(courseId, requireTrainerId(), request);
    }

    @Operation(summary = "The owning trainer deletes the final exam bank")
    @DeleteMapping("/trainer/courses/{courseId}/exam")
    public ResponseEntity<Void> delete(@PathVariable Long courseId) {
        examService.delete(courseId, requireTrainerId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "The signed-in learner reads the final exam metadata")
    @GetMapping("/courses/{courseId}/exam")
    public ExamSummaryResponse forLearner(@PathVariable Long courseId) {
        return examService.forLearner(courseId, requireUserId());
    }

    @Operation(summary = "The signed-in learner starts or resumes a final exam attempt")
    @PostMapping("/courses/{courseId}/exam/attempts")
    public ExamStartResponse start(@PathVariable Long courseId) {
        return examService.start(courseId, requireUserId());
    }

    @Operation(summary = "Autosave the learner's answers on an open exam attempt")
    @PostMapping("/exam-attempts/{attemptId}/autosave")
    public ResponseEntity<Void> autosave(@PathVariable Long attemptId,
                                         @ModelAttribute ExamSubmissionRequest request) {
        examService.autosave(attemptId, requireUserId(), request);
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "Submit and grade an exam attempt")
    @PostMapping("/exam-attempts/{attemptId}/submit")
    public ExamResultResponse submit(@PathVariable Long attemptId,
                                     @ModelAttribute ExamSubmissionRequest request) {
        return examService.submit(attemptId, requireUserId(), request);
    }

    @Operation(summary = "The signed-in learner's own attempts on one final exam")
    @GetMapping("/courses/{courseId}/exam/attempts/mine")
    public List<ExamAttemptResponse> myAttempts(@PathVariable Long courseId) {
        return examService.myAttempts(courseId, requireUserId());
    }

    private Long requireUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        return userId;
    }

    private Long requireTrainerId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long userId)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated.");
        }
        boolean isTrainer = authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_TRAINER"));
        if (!isTrainer) {
            throw new NoAccessGrantedException();
        }
        return userId;
    }
}
