package com.example.sitp.exam.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class ExamSummaryResponse {

    private final Long id;

    private final Long courseId;

    private final String title;

    private final int questionCount;

    private final int passPercent;

    private final int timeLimitMinutes;

    private final int maxAttempts;

    private final int cooldownDays;

    private final boolean randomise;

    private final long bankSize;

    private final boolean bankReady;

    private final int attemptsUsed;

    private final int attemptsLeft;

    private final boolean extraAttemptGranted;

    private final LocalDateTime cooldownEndsAt;

    private final boolean passed;
}
