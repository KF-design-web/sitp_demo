package com.example.sitp.assessment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ExamAttemptRow {

    private final Long id;

    private final int attemptNumber;

    private final int cycleNumber;

    private final String status;

    private final int scorePercent;

    private final boolean passed;

    private final boolean late;

    private final LocalDateTime startedAt;

    private final LocalDateTime submittedAt;
}
