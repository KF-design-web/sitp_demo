package com.example.sitp.payout.dto;

import lombok.Builder;
import lombok.Getter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Builder
public class AdminTrainerPayoutResponse {

    private final Long trainerId;
    private final String trainerName;
    private final String trainerEmail;
    private final long courses;
    private final long sales;
    private final BigDecimal grossAmount;
    private final BigDecimal sharePercent;
    private final BigDecimal trainerAmount;
    private final BigDecimal platformAmount;
    private final LocalDateTime lastPaymentAt;
}
