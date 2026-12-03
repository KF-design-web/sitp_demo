package com.example.sitp.exam.dto;

import com.example.sitp.exam.model.ExamAttemptStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class ExamResultResponse {

    private final Long attemptId;

    private final int attemptNumber;

    private final int cycleNumber;

    private final ExamAttemptStatus status;

    private final int scorePercent;

    private final int passPercent;

    private final boolean passed;

    private final int correctCount;

    private final int questionCount;

    private final LocalDateTime submittedAt;

    private final boolean late;

    private final int attemptsLeft;

    private final LocalDateTime cooldownEndsAt;

    private final List<ExamQuestionResult> questions;
}
