package com.example.sitp.coding.controller;

import com.example.sitp.coding.dto.CodingDraftRequest;
import com.example.sitp.coding.dto.CodingDraftResponse;
import com.example.sitp.coding.dto.CodingExerciseRequest;
import com.example.sitp.coding.dto.CodingExerciseResponse;
import com.example.sitp.coding.service.CodingService;
import com.example.sitp.common.NoAccessGrantedException;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api")
@Tag(name = "Coding tools", description = "Formative code practice attached to an episode or a quiz.")
public class CodingController {

    private final CodingService codingService;

    public CodingController(CodingService codingService) {
        this.codingService = codingService;
    }

    @Operation(summary = "The owning trainer reads the episode coding tool")
    @GetMapping("/trainer/chapters/{chapterId}/coding-exercise")
    public CodingExerciseResponse trainerChapter(@PathVariable Long chapterId) {
        return codingService.trainerForChapter(chapterId, requireTrainerId());
    }

    @Operation(summary = "The owning trainer saves the episode coding tool")
    @PutMapping("/trainer/chapters/{chapterId}/coding-exercise")
    public CodingExerciseResponse saveChapter(@PathVariable Long chapterId,
                                              @ModelAttribute CodingExerciseRequest request) {
        return codingService.saveForChapter(chapterId, requireTrainerId(), request);
    }

    @Operation(summary = "The owning trainer removes the episode coding tool")
    @DeleteMapping("/trainer/chapters/{chapterId}/coding-exercise")
    public ResponseEntity<Void> deleteChapter(@PathVariable Long chapterId) {
        codingService.deleteForChapter(chapterId, requireTrainerId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "The owning trainer reads the quiz coding tool")
    @GetMapping("/trainer/chapters/{chapterId}/quiz/coding-exercise")
    public CodingExerciseResponse trainerQuiz(@PathVariable Long chapterId) {
        return codingService.trainerForQuiz(chapterId, requireTrainerId());
    }

    @Operation(summary = "The owning trainer saves the quiz coding tool")
    @PutMapping("/trainer/chapters/{chapterId}/quiz/coding-exercise")
    public CodingExerciseResponse saveQuiz(@PathVariable Long chapterId,
                                           @ModelAttribute CodingExerciseRequest request) {
        return codingService.saveForQuiz(chapterId, requireTrainerId(), request);
    }

    @Operation(summary = "The owning trainer removes the quiz coding tool")
    @DeleteMapping("/trainer/chapters/{chapterId}/quiz/coding-exercise")
    public ResponseEntity<Void> deleteQuiz(@PathVariable Long chapterId) {
        codingService.deleteForQuiz(chapterId, requireTrainerId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "The signed-in learner reads an episode coding tool")
    @GetMapping("/chapters/{chapterId}/coding-exercise")
    public CodingExerciseResponse learnerChapter(@PathVariable Long chapterId) {
        return codingService.learnerForChapter(chapterId, requireUserId());
    }

    @Operation(summary = "The signed-in learner reads a quiz coding tool")
    @GetMapping("/chapters/{chapterId}/quiz/coding-exercise")
    public CodingExerciseResponse learnerQuiz(@PathVariable Long chapterId) {
        return codingService.learnerForQuiz(chapterId, requireUserId());
    }

    @Operation(summary = "The signed-in learner reads their own saved code")
    @GetMapping("/coding-exercises/{exerciseId}/draft")
    public CodingDraftResponse draft(@PathVariable Long exerciseId) {
        return codingService.draft(exerciseId, requireUserId());
    }

    @Operation(summary = "The signed-in learner saves their own code")
    @PutMapping("/coding-exercises/{exerciseId}/draft")
    public CodingDraftResponse saveDraft(@PathVariable Long exerciseId,
                                         @ModelAttribute CodingDraftRequest request) {
        return codingService.saveDraft(exerciseId, requireUserId(), request);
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
