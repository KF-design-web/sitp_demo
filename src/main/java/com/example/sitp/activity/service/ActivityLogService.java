package com.example.sitp.activity.service;

import com.example.sitp.activity.dto.ActivityPageResponse;
import com.example.sitp.activity.dto.ActivityResponse;
import java.time.LocalDate;
import java.util.List;

public interface ActivityLogService {

    List<ActivityResponse> recent(int limit);
    ActivityPageResponse page(String actor, String action, String targetType, LocalDate from, LocalDate to, int page, int size);
    List<ActivityResponse> earlier();
}
