package com.example.sitp.notification.dto;

import lombok.Builder;
import lombok.Getter;

import java.time.LocalDateTime;

@Getter
@Builder
public class NotificationResponse {

    private final Long id;

    private final String type;

    private final Long learnerId;

    private final String learnerName;

    private final Long courseId;

    private final String courseTitle;

    private final Long chapterId;

    private final String chapterTitle;

    private final Long quizAttemptId;

    private final Long examAttemptId;

    private final Integer scorePercent;

    private final LocalDateTime createdAt;

    private final LocalDateTime readAt;

    private final boolean read;
}
