package com.example.sitp.user.service;

import com.example.sitp.user.dto.ChangePasswordRequest;
import com.example.sitp.user.dto.UpdateProfileRequest;
import com.example.sitp.user.dto.UserResponse;

public interface UserService {

    UserResponse updateProfile(Long userId, UpdateProfileRequest request);
    void changePassword(Long userId, ChangePasswordRequest request);
}
