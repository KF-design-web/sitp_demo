package com.example.sitp.assessment.dto;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class AssessmentSettingsRequest {

    private Integer quizWeightPercent;

    private Integer examWeightPercent;

    private Integer passGradePercent;

    private Integer examPassPercent;

    private Integer examQuestionCount;

    private Integer examMaxAttempts;

    private Integer examCooldownDays;

    private Integer examTimeLimitMinutes;

    private Integer certificateThresholdPercent;
}
