package com.example.sitp.notification.service;

import com.example.sitp.notification.dto.NotificationPageResponse;

public interface NotificationService {

    NotificationPageResponse list(Long recipientId, boolean unread, int page, int size);
    long unreadCount(Long recipientId);
    void markRead(Long notificationId, Long recipientId);
    void markAllRead(Long recipientId);
}
