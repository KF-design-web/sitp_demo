package com.example.sitp.quiz.dto;

import com.example.sitp.quiz.model.QuizAttempt;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class QuizAttemptResponse {

    private final Long id;

    private final int scorePercent;

    private final boolean passed;

    private final boolean graded;

    private final boolean superseded;

    private final int correctCount;

    private final int questionCount;

    private final LocalDateTime submittedAt;

    public static QuizAttemptResponse from(QuizAttempt attempt) {
        return QuizAttemptResponse.builder()
                .id(attempt.getId())
                .scorePercent(attempt.getScorePercent())
                .passed(attempt.isPassed())
                .graded(attempt.isGraded())
                .superseded(attempt.getSupersededAt() != null)
                .correctCount(attempt.getCorrectCount())
                .questionCount(attempt.getQuestionCount())
                .submittedAt(attempt.getSubmittedAt())
                .build();
    }
}
