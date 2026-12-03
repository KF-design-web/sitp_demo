package com.example.sitp.notification.dto;

import lombok.Builder;
import lombok.Getter;

import java.util.List;

@Getter
@Builder
public class NotificationPageResponse {

    private final List<NotificationResponse> items;

    private final int page;

    private final int size;

    private final long total;

    private final int totalPages;

    private final long unreadCount;
}
