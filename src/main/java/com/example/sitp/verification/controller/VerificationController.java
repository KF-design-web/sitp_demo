package com.example.sitp.verification.controller;

import com.example.sitp.auth.service.AuthService;
import com.example.sitp.auth.security.SessionCookie;
import com.example.sitp.user.model.User;
import com.example.sitp.verification.VerificationService;
import com.example.sitp.verification.dto.ForgotPasswordRequest;
import com.example.sitp.verification.dto.ResendVerificationRequest;
import com.example.sitp.verification.dto.ResetPasswordRequest;
import com.example.sitp.verification.dto.VerifyEmailRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/verification")
public class VerificationController {

    private final VerificationService verificationService;
    private final AuthService authService;

    public VerificationController(VerificationService verificationService, AuthService authService) {
        this.verificationService = verificationService;
        this.authService = authService;
    }

    @PostMapping(value = "/verify-email", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> verifyEmail(@Valid @ModelAttribute VerifyEmailRequest request) {
        User user = verificationService.verifyEmail(request.getUsername(), request.getCode());
        String token = authService.openSession(user).getToken();
        return ResponseEntity.status(HttpStatus.NO_CONTENT)
                .header(HttpHeaders.SET_COOKIE, SessionCookie.of(token).toString())
                .build();
    }

    @PostMapping(value = "/resend-verification", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> resendVerification(@Valid @ModelAttribute ResendVerificationRequest request) {
        verificationService.resendEmailVerification(request.getUsername());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping(value = "/forgot-password", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> forgotPassword(@Valid @ModelAttribute ForgotPasswordRequest request) {
        verificationService.issuePasswordReset(request.getEmail());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }

    @PostMapping(value = "/reset-password", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<Void> resetPassword(@Valid @ModelAttribute ResetPasswordRequest request) {
        verificationService.resetPassword(request.getUsername(), request.getCode(),
                request.getNewPassword(), request.getNewPasswordConfirm());
        return ResponseEntity.status(HttpStatus.NO_CONTENT).build();
    }
}
