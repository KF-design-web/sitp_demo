package com.example.sitp.user.service;

import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.auth.exception.UsernameAlreadyExistsException;
import com.example.sitp.user.dto.UpdateProfileRequest;
import com.example.sitp.user.dto.UserResponse;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserService {

    private final UserRepository userRepository;
    private final ActivityLogger activityLogger;

    public UserService(UserRepository userRepository, ActivityLogger activityLogger) {
        this.userRepository = userRepository;
        this.activityLogger = activityLogger;
    }

    @Transactional
    public UserResponse updateProfile(Long userId, UpdateProfileRequest request) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        String newUsername = request.getUsername().trim().toLowerCase();
        if (!newUsername.equals(user.getUsername()) && userRepository.existsByUsername(newUsername)) {
            throw new UsernameAlreadyExistsException();
        }

        user.setUsername(newUsername);
        if (request.getProfilePictureUrl() != null && !request.getProfilePictureUrl().isBlank()) {
            user.setProfilePictureUrl(request.getProfilePictureUrl().trim());
        } else {
            user.setProfilePictureUrl(null);
        }
        user.setBio(request.getBio());

        User saved = userRepository.save(user);
        activityLogger.recordAs(userId, ActivityAction.USER_PROFILE_UPDATED,
                ActivityTargetType.USER, saved.getId(), saved.getUsername(), "Profile updated");
        return UserResponse.fromEntity(saved);
    }
}
