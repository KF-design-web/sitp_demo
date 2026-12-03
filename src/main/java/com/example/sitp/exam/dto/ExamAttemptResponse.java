package com.example.sitp.exam.dto;

import com.example.sitp.exam.model.ExamAttemptStatus;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ExamAttemptResponse {

    private final Long id;

    private final int attemptNumber;

    private final int cycleNumber;

    private final ExamAttemptStatus status;

    private final Integer scorePercent;

    private final int passPercent;

    private final Boolean passed;

    private final Integer correctCount;

    private final int questionCount;

    private final LocalDateTime startedAt;

    private final LocalDateTime submittedAt;

    private final LocalDateTime expiresAt;

    private final boolean late;
}
