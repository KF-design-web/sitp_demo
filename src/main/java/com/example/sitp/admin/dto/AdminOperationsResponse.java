package com.example.sitp.admin.dto;

import com.example.sitp.activity.dto.ActivityResponse;

import java.time.LocalDateTime;
import java.util.List;

public record AdminOperationsResponse(
        LocalDateTime generatedAt,
        long pendingReviews,
        long pendingPayments,
        long activeCodes,
        long totalCourses,
        AdminOverviewResponse.Attention attention,
        List<ActivityResponse> recentActivity) {
}
