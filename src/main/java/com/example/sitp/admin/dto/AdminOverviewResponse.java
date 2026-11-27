package com.example.sitp.admin.dto;

import com.example.sitp.activity.dto.ActivityResponse;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

public record AdminOverviewResponse(
        LocalDateTime generatedAt,
        Money money,
        People people,
        Catalog catalog,
        Access access,
        Attention attention,
        List<TrainerActivity> trainers,
        List<ActivityResponse> recentActivity) {

    public record Money(
            BigDecimal collected,
            BigDecimal awaiting,
            long pendingCount,
            BigDecimal collectedLast30,
            List<MethodTotal> byMethod,
            List<DayPoint> last30Days) {
    }

    public record MethodTotal(String method, long count, BigDecimal amount) {
    }

    public record DayPoint(LocalDate date, BigDecimal collected, BigDecimal requested) {
    }

    public record People(
            long total,
            long enabled,
            long disabled,
            long newLast7,
            long newLast30,
            Map<String, Long> byRole,
            Map<String, Long> byAccountType) {
    }

    public record Catalog(
            long total,
            Map<String, Long> byStatus,
            long uncategorised,
            long trainersWithCourses,
            List<CategoryCount> categories) {
    }

    public record CategoryCount(Long id, String name, long courses) {
    }

    public record Access(
            long total,
            long active,
            long claimed,
            long revoked,
            long redeemedLast30) {
    }

    public record Attention(
            List<PendingReview> reviews,
            List<PendingPayment> payments,
            Integer oldestReviewDays,
            Integer oldestPaymentDays) {
    }

    public record PendingReview(
            Long id,
            String title,
            String trainerName,
            LocalDateTime submittedAt,
            Integer ageDays) {
    }

    public record PendingPayment(
            Long id,
            BigDecimal amount,
            String method,
            String buyerName,
            String courseTitle,
            LocalDateTime createdAt,
            Integer ageDays) {
    }

    public record TrainerActivity(
            Long trainerId,
            String name,
            long courses,
            long approved,
            long learners,
            BigDecimal revenue) {
    }
}
