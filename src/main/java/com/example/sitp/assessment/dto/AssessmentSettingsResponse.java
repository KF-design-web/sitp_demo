package com.example.sitp.assessment.dto;

import com.example.sitp.assessment.model.AssessmentSettings;
import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class AssessmentSettingsResponse {

    private final int quizWeightPercent;

    private final int examWeightPercent;

    private final int passGradePercent;

    private final int examPassPercent;

    private final int examQuestionCount;

    private final int examMaxAttempts;

    private final int examCooldownDays;

    private final int examTimeLimitMinutes;

    private final int certificateThresholdPercent;

    private final LocalDateTime updatedAt;

    private final String updatedByName;

    public static AssessmentSettingsResponse fromEntity(AssessmentSettings settings) {
        return AssessmentSettingsResponse.builder()
                .quizWeightPercent(settings.getQuizWeightPercent())
                .examWeightPercent(settings.getExamWeightPercent())
                .passGradePercent(settings.getPassGradePercent())
                .examPassPercent(settings.getExamPassPercent())
                .examQuestionCount(settings.getExamQuestionCount())
                .examMaxAttempts(settings.getExamMaxAttempts())
                .examCooldownDays(settings.getExamCooldownDays())
                .examTimeLimitMinutes(settings.getExamTimeLimitMinutes())
                .certificateThresholdPercent(settings.getCertificateThresholdPercent())
                .updatedAt(settings.getUpdatedAt())
                .updatedByName(settings.getUpdatedByName())
                .build();
    }
}
