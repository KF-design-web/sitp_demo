package com.example.sitp.activity.dto;

import com.example.sitp.activity.model.ActivityLog;

import java.time.LocalDateTime;

public record ActivityResponse(
        Long id,
        Long actorId,
        String actorName,
        String actorRole,
        String action,
        String targetType,
        Long targetId,
        String targetLabel,
        String detail,
        LocalDateTime createdAt,
        String source) {

    public static ActivityResponse recorded(ActivityLog log) {
        return new ActivityResponse(
                log.getId(),
                log.getActorId(),
                log.getActorName(),
                log.getActorRole(),
                log.getAction(),
                log.getTargetType(),
                log.getTargetId(),
                log.getTargetLabel(),
                log.getDetail(),
                log.getCreatedAt(),
                "RECORDED");
    }

    public static ActivityResponse earlier(String action,
                                           Long actorId,
                                           String actorName,
                                           String actorRole,
                                           String targetType,
                                           Long targetId,
                                           String targetLabel,
                                           String detail,
                                           LocalDateTime createdAt) {
        return new ActivityResponse(null, actorId, actorName, actorRole, action, targetType,
                targetId, targetLabel, detail, createdAt, "EARLIER");
    }
}
