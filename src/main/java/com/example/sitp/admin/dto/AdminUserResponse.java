package com.example.sitp.admin.dto;

import com.example.sitp.user.model.User;

import java.time.LocalDateTime;

public record AdminUserResponse(
        Long id,
        String username,
        String email,
        String fullName,
        String role,
        String accountType,
        boolean enabled,
        String profilePictureUrl,
        LocalDateTime createdAt) {

    public static AdminUserResponse fromEntity(User user) {
        String fullName = ((user.getFirstName() == null ? "" : user.getFirstName()) + " "
                + (user.getLastName() == null ? "" : user.getLastName())).trim();
        return new AdminUserResponse(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                fullName,
                user.getRole().name(),
                user.getAccountType().name(),
                user.isEnabled(),
                user.getProfilePictureUrl(),
                user.getCreatedAt());
    }
}
