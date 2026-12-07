package com.example.sitp.activity.service.impl;

import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityLog;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.repository.ActivityLogRepository;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Service
public class ActivityLoggerImpl implements ActivityLogger {

    private final ActivityLogRepository activityLogRepository;
    private final UserRepository userRepository;

    public ActivityLoggerImpl(ActivityLogRepository activityLogRepository,
                          UserRepository userRepository) {
        this.activityLogRepository = activityLogRepository;
        this.userRepository = userRepository;
    }

    public void record(ActivityAction action,
                       ActivityTargetType targetType,
                       Long targetId,
                       String targetLabel,
                       String detail) {
        recordAs(currentUserId(), action, targetType, targetId, targetLabel, detail);
    }

    public void recordAs(Long actorId,
                         ActivityAction action,
                         ActivityTargetType targetType,
                         Long targetId,
                         String targetLabel,
                         String detail) {
        if (actorId == null) {
            return;
        }
        User actor = userRepository.findById(actorId).orElse(null);
        if (actor == null) {
            return;
        }

        activityLogRepository.save(ActivityLog.builder()
                .actorId(actor.getId())
                .actorName(displayName(actor))
                .actorRole(actor.getRole().name())
                .action(action.name())
                .targetType(targetType == null ? null : targetType.name())
                .targetId(targetId)
                .targetLabel(trim(targetLabel, 300))
                .detail(trim(detail, 1000))
                .createdAt(LocalDateTime.now())
                .build());
    }

    public Long currentUserId() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof Long id)) {
            return null;
        }
        return id;
    }

    private String displayName(User user) {
        String name = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return name.isEmpty() ? user.getUsername() : name;
    }

    private String trim(String value, int max) {
        if (value == null) {
            return null;
        }
        String clean = value.trim();
        return clean.length() <= max ? clean : clean.substring(0, max);
    }
}
