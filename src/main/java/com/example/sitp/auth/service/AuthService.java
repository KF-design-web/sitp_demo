package com.example.sitp.auth.service;

import com.example.sitp.auth.dto.AuthResponse;
import com.example.sitp.auth.dto.LoginRequest;
import com.example.sitp.auth.dto.RegisterRequest;
import com.example.sitp.user.dto.UserResponse;
import com.example.sitp.user.model.User;
import java.util.Optional;

public interface AuthService {

    record Registration(UserResponse user, boolean verificationMailSent) {
    }

    UserResponse register(RegisterRequest request);
    Registration registerWithOutcome(RegisterRequest request);
    AuthResponse login(LoginRequest request);
    AuthResponse openSession(User user);
    void logout(String token);
    Optional<User> resolveSessionUser(String token);
}
