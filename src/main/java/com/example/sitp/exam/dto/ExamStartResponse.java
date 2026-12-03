package com.example.sitp.exam.dto;

import com.example.sitp.quiz.model.QuestionType;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class ExamStartResponse {

    private final Long attemptId;

    private final Long examId;

    private final String title;

    private final int attemptNumber;

    private final int cycleNumber;

    private final int passPercent;

    private final int timeLimitMinutes;

    private final LocalDateTime startedAt;

    private final LocalDateTime expiresAt;

    private final LocalDateTime serverNow;

    private final int attemptsLeft;

    private final List<ExamStartQuestionResponse> questions;

    @Getter
    @Builder
    public static class ExamStartQuestionResponse {
        private final Long id;
        private final String prompt;
        private final QuestionType type;
        private final int position;
        private final List<Long> selectedOptionIds;
        private final List<ExamStartOptionResponse> options;
    }

    @Getter
    @Builder
    public static class ExamStartOptionResponse {
        private final Long id;
        private final String text;
        private final int position;
    }
}
