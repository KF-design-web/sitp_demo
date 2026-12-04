package com.example.sitp.payout.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class TrainerPayoutCourseResponse {

    private final Long courseId;
    private final String courseTitle;
    private final long sales;
    private final BigDecimal grossAmount;
    private final BigDecimal sharePercent;
    private final BigDecimal trainerAmount;
    private final BigDecimal platformAmount;
    private final LocalDateTime lastPaymentAt;
}
