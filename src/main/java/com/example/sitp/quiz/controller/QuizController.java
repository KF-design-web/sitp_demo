package com.example.sitp.quiz.controller;

import com.example.sitp.common.NoAccessGrantedException;
import com.example.sitp.quiz.dto.QuizAttemptResponse;
import com.example.sitp.quiz.dto.QuizRequest;
import com.example.sitp.quiz.dto.QuizResponse;
import com.example.sitp.quiz.dto.QuizResultResponse;
import com.example.sitp.quiz.dto.QuizSubmissionRequest;
import com.example.sitp.quiz.service.QuizService;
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
@Tag(name = "Chapter quizzes", description = "One auto-graded quiz per episode; the pass mark is 70 percent.")
public class QuizController {

    private final QuizService quizService;

    public QuizController(QuizService quizService) {
        this.quizService = quizService;
    }

    @Operation(summary = "The owning trainer reads one episode's quiz with the correct choices")
    @GetMapping("/trainer/chapters/{chapterId}/quiz")
    public QuizResponse forTrainer(@PathVariable Long chapterId) {
        return quizService.forTrainer(chapterId, requireTrainerId());
    }

    @Operation(summary = "The owning trainer saves the whole quiz for one episode")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "The saved quiz with its correct choices."),
            @ApiResponse(responseCode = "400", description = "A question, choice or pass mark broke a rule."),
            @ApiResponse(responseCode = "404", description = "No episode carries this number.")
    })
    @PutMapping("/trainer/chapters/{chapterId}/quiz")
    public QuizResponse save(@PathVariable Long chapterId,
                             @ModelAttribute QuizRequest request) {
        return quizService.save(chapterId, requireTrainerId(), request);
    }

    @Operation(summary = "The owning trainer deletes one episode's quiz")
    @DeleteMapping("/trainer/chapters/{chapterId}/quiz")
    public ResponseEntity<Void> delete(@PathVariable Long chapterId) {
        quizService.delete(chapterId, requireTrainerId());
        return ResponseEntity.noContent().build();
    }

    @Operation(summary = "The signed-in learner reads one episode's quiz without the answers")
    @GetMapping("/chapters/{chapterId}/quiz")
    public QuizResponse forLearner(@PathVariable Long chapterId) {
        return quizService.forLearner(chapterId, requireUserId());
    }

    @Operation(summary = "The signed-in learner submits their answers and is graded at once")
    @PostMapping("/chapters/{chapterId}/quiz/submit")
    public QuizResultResponse submit(@PathVariable Long chapterId,
                                     @ModelAttribute QuizSubmissionRequest request) {
        return quizService.submit(chapterId, requireUserId(), request);
    }

    @Operation(summary = "The signed-in learner's own attempts on one episode's quiz")
    @GetMapping("/chapters/{chapterId}/quiz/attempts/mine")
    public List<QuizAttemptResponse> myAttempts(@PathVariable Long chapterId) {
        return quizService.myAttempts(chapterId, requireUserId());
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
