package com.example.sitp.notification.service.impl;

import com.example.sitp.notification.service.NotificationService;
import com.example.sitp.notification.dto.NotificationPageResponse;
import com.example.sitp.notification.dto.NotificationResponse;
import com.example.sitp.notification.model.Notification;
import com.example.sitp.notification.repository.NotificationRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationServiceImpl implements NotificationService {

    private final NotificationRepository notificationRepository;

    public NotificationServiceImpl(NotificationRepository notificationRepository) {
        this.notificationRepository = notificationRepository;
    }

    @Transactional(readOnly = true)
    public NotificationPageResponse list(Long recipientId, boolean unread, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);
        PageRequest pageable = PageRequest.of(safePage, safeSize);
        Page<Notification> result = unread
                ? notificationRepository.findByRecipientIdAndReadAtIsNullOrderByCreatedAtDescIdDesc(
                        recipientId, pageable)
                : notificationRepository.findByRecipientIdOrderByCreatedAtDescIdDesc(
                        recipientId, pageable);
        List<NotificationResponse> items = result.getContent().stream()
                .map(NotificationServiceImpl::toResponse)
                .toList();
        return NotificationPageResponse.builder()
                .items(items)
                .page(result.getNumber())
                .size(result.getSize())
                .total(result.getTotalElements())
                .totalPages(result.getTotalPages())
                .unreadCount(notificationRepository.countByRecipientIdAndReadAtIsNull(recipientId))
                .build();
    }

    @Transactional(readOnly = true)
    public long unreadCount(Long recipientId) {
        return notificationRepository.countByRecipientIdAndReadAtIsNull(recipientId);
    }

    @Transactional
    public void markRead(Long notificationId, Long recipientId) {
        Notification notification = notificationRepository
                .findByIdAndRecipientId(notificationId, recipientId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND,
                        "Notification not found."));
        if (notification.getReadAt() == null) {
            notification.setReadAt(LocalDateTime.now());
            notificationRepository.save(notification);
        }
    }

    @Transactional
    public void markAllRead(Long recipientId) {
        notificationRepository.markAllRead(recipientId, LocalDateTime.now());
    }

    private static NotificationResponse toResponse(Notification notification) {
        return NotificationResponse.builder()
                .id(notification.getId())
                .type(notification.getType().name())
                .learnerId(notification.getLearner().getId())
                .learnerName(displayName(notification.getLearner().getFirstName(),
                        notification.getLearner().getLastName(),
                        notification.getLearner().getUsername()))
                .courseId(notification.getCourse().getId())
                .courseTitle(notification.getCourse().getTitle())
                .chapterId(notification.getChapter() == null
                        ? null
                        : notification.getChapter().getId())
                .chapterTitle(notification.getChapter() == null
                        ? null
                        : notification.getChapter().getTitle())
                .quizAttemptId(notification.getQuizAttempt() == null
                        ? null
                        : notification.getQuizAttempt().getId())
                .examAttemptId(notification.getExamAttempt() == null
                        ? null
                        : notification.getExamAttempt().getId())
                .scorePercent(notification.getScorePercent())
                .createdAt(notification.getCreatedAt())
                .readAt(notification.getReadAt())
                .read(notification.getReadAt() != null)
                .build();
    }

    private static String displayName(String firstName, String lastName, String username) {
        String joined = ((firstName == null ? "" : firstName) + " "
                + (lastName == null ? "" : lastName)).trim();
        return joined.isEmpty() ? username : joined;
    }
}
