package com.example.sitp.admin.service;

import com.example.sitp.admin.dto.AdminOperationsResponse;
import com.example.sitp.admin.dto.AdminOverviewResponse;
import com.example.sitp.admin.dto.AdminRevenueResponse;
import com.example.sitp.admin.dto.AdminUserPageResponse;

public interface AdminDashboardService {

    AdminOverviewResponse overview();
    AdminRevenueResponse revenue(String period, Long courseId, Long trainerId, Long learnerId);
    AdminOperationsResponse operations();
    AdminUserPageResponse users(String search, String role, String accountType, Boolean enabled, int page, int size);
}
