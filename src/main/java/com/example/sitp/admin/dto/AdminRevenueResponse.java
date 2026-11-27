package com.example.sitp.admin.dto;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record AdminRevenueResponse(
        LocalDateTime generatedAt,
        String period,
        String granularity,
        LocalDate from,
        LocalDate to,
        BigDecimal collected,
        BigDecimal requested,
        long collectedCount,
        long requestedCount,
        List<Point> points,
        List<Option> courses,
        List<Option> trainers,
        List<Option> learners) {

    public record Point(LocalDate date, BigDecimal collected, BigDecimal requested) {
    }

    public record Option(Long id, String name) {
    }
}
