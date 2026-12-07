package com.example.sitp.notification.service;

import com.example.sitp.notification.model.NotificationType;

public interface NotificationPublisher {

    void publish(NotificationType type, Long learnerId, Long courseId, Long chapterId, Long quizAttemptId, Long examAttemptId, Integer scorePercent);
}
