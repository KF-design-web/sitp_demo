package com.example.sitp.exam.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class ExamResponse {

    private final Long id;

    private final Long courseId;

    private final String title;

    private final int questionCount;

    private final int passPercent;

    private final int timeLimitMinutes;

    private final int maxAttempts;

    private final int cooldownDays;

    private final boolean randomise;

    private final int version;

    private final List<ExamQuestionResponse> questions;

    private final Long attemptCount;

    private final Long passCount;
}
