package com.example.sitp.user.service.impl;

import com.example.sitp.user.service.UserService;
import com.example.sitp.access.repository.SessionRepository;
import com.example.sitp.activity.model.ActivityAction;
import com.example.sitp.activity.model.ActivityTargetType;
import com.example.sitp.activity.service.ActivityLogger;
import com.example.sitp.auth.exception.PasswordMismatchException;
import com.example.sitp.auth.exception.UsernameAlreadyExistsException;
import com.example.sitp.user.dto.ChangePasswordRequest;
import com.example.sitp.user.dto.UpdateProfileRequest;
import com.example.sitp.user.dto.UserResponse;
import com.example.sitp.user.exception.InvalidCurrentPasswordException;
import com.example.sitp.user.exception.PasswordUnchangedException;
import com.example.sitp.user.model.User;
import com.example.sitp.user.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class UserServiceImpl implements UserService {

    private final UserRepository userRepository;
    private final ActivityLogger activityLogger;
    private final PasswordEncoder passwordEncoder;
    private final SessionRepository sessionRepository;

    public UserServiceImpl(UserRepository userRepository, ActivityLogger activityLogger,
                       PasswordEncoder passwordEncoder, SessionRepository sessionRepository) {
        this.userRepository = userRepository;
        this.activityLogger = activityLogger;
        this.passwordEncoder = passwordEncoder;
        this.sessionRepository = sessionRepository;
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

    @Transactional
    public void changePassword(Long userId, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getNewPasswordConfirm())) {
            throw new PasswordMismatchException();
        }

        User user = userRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("User not found"));

        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new InvalidCurrentPasswordException();
        }

        if (passwordEncoder.matches(request.getNewPassword(), user.getPasswordHash())) {
            throw new PasswordUnchangedException();
        }

        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        userRepository.save(user);
        sessionRepository.invalidateByUserId(userId);
        activityLogger.recordAs(userId, ActivityAction.USER_PASSWORD_CHANGED,
                ActivityTargetType.USER, user.getId(), user.getUsername(), "Password changed");
    }
}
