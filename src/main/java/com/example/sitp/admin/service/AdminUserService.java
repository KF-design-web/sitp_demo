package com.example.sitp.admin.service;

import com.example.sitp.admin.dto.AdminCreateUserRequest;
import com.example.sitp.admin.dto.AdminUserResponse;

public interface AdminUserService {

    AdminUserResponse create(AdminCreateUserRequest request);
    AdminUserResponse setEnabled(Long userId, boolean enabled);
    void delete(Long userId);
}
