package com.example.sitp.assessment.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class CertificateResultRow {

    private final Long id;

    private final String serial;

    private final LocalDateTime issuedAt;

    private final boolean issuedByOverride;

    private final String overrideReason;

    private final Double finalGradePercent;

    private final Double examPercent;

    private final Double quizAveragePercent;

    private final Integer requirementPercent;
}
