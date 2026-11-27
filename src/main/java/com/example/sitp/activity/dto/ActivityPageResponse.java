package com.example.sitp.activity.dto;

import java.time.LocalDateTime;
import java.util.List;

public record ActivityPageResponse(
        List<ActivityResponse> items,
        int page,
        int size,
        long total,
        int totalPages,
        LocalDateTime auditStartedAt,
        List<ActivityResponse> earlier) {
}
