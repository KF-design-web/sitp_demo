package com.example.sitp.payout.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
public class UpdateTrainerShareRequest {

    @NotNull(message = "Share percent is required.")
    @DecimalMin(value = "0.00", message = "Share percent must be between 0 and 100.")
    @DecimalMax(value = "100.00", message = "Share percent must be between 0 and 100.")
    private BigDecimal percent;
}
