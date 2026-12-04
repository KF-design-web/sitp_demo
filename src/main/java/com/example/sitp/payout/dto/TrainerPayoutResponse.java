package com.example.sitp.payout.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Getter
@Builder
public class TrainerPayoutResponse {

    private final Long trainerId;
    private final String trainerName;
    private final String trainerEmail;
    private final BigDecimal sharePercent;
    private final long courses;
    private final long sales;
    private final BigDecimal grossAmount;
    private final BigDecimal trainerAmount;
    private final BigDecimal platformAmount;
    private final LocalDateTime lastPaymentAt;
    private final List<TrainerPayoutCourseResponse> rows;
}
