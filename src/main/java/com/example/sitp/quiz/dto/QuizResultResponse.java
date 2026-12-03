package com.example.sitp.quiz.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class QuizResultResponse {

    private final Long attemptId;

    private final int scorePercent;

    private final int passPercent;

    private final boolean passed;

    private final boolean graded;

    private final int correctCount;

    private final int questionCount;

    private final LocalDateTime submittedAt;

    private final List<QuizQuestionResult> questions;
}
