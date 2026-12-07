package com.example.sitp.notification.service;

import com.example.sitp.notification.model.NotificationType;

public interface NotificationWriter {

    void write(NotificationType type, Long recipientId, Long learnerId, Long courseId, Long chapterId, Long quizAttemptId, Long examAttemptId, Integer scorePercent);
}
