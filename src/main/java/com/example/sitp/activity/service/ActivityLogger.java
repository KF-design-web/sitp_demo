package com.example.sitp.activity.service;

import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;

public interface ActivityLogger {

    void record(ActivityAction action, ActivityTargetType targetType, Long targetId, String targetLabel, String detail);
    void recordAs(Long actorId, ActivityAction action, ActivityTargetType targetType, Long targetId, String targetLabel, String detail);
    Long currentUserId();
}
