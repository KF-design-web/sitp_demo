package com.example.sitp.auth.controller;

import com.example.sitp.auth.captcha.RecaptchaService;
import com.example.sitp.auth.dto.AuthResponse;
import com.example.sitp.auth.dto.LoginRequest;
import com.example.sitp.auth.dto.RegisterRequest;
import com.example.sitp.auth.security.SessionAuthFilter;
import com.example.sitp.auth.security.SessionCookie;
import com.example.sitp.auth.service.AuthService;
import com.example.sitp.user.dto.UserResponse;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    static final String VERIFICATION_MAIL_HEADER = "X-Verification-Mail";

    private final AuthService authService;
    private final RecaptchaService recaptchaService;

    public AuthController(AuthService authService, RecaptchaService recaptchaService) {

        this.authService = authService;
        this.recaptchaService = recaptchaService;
    }

    @PostMapping(value = "/register", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<UserResponse> register(@Valid @ModelAttribute RegisterRequest request) {
        AuthService.Registration registration = authService.registerWithOutcome(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .header(VERIFICATION_MAIL_HEADER, registration.verificationMailSent() ? "sent" : "failed")
                .body(registration.user());
    }

    @PostMapping(value = "/login", consumes = MediaType.APPLICATION_FORM_URLENCODED_VALUE)
    public ResponseEntity<AuthResponse> login(@Valid @ModelAttribute LoginRequest request) {
        AuthResponse auth = authService.login(request);
        return ResponseEntity.ok()
                .header(HttpHeaders.SET_COOKIE, SessionCookie.of(auth.getToken()).toString())
                .body(auth);
    }

    @GetMapping(value = "/captcha-config", produces = MediaType.APPLICATION_JSON_VALUE)
    public ResponseEntity<Map<String, String>> captchaConfig() {
        return ResponseEntity.ok(Map.of("siteKey", recaptchaService.siteKey()));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> me(HttpServletRequest request) {
        UserResponse me = authService.resolveSessionUser(extractToken(request))
                .map(UserResponse::fromEntity)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Not authenticated."));
        return ResponseEntity.ok(me);
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(HttpServletRequest request) {
        String token = extractToken(request);
        authService.logout(token);

        return ResponseEntity.noContent()
                .header(HttpHeaders.SET_COOKIE, SessionCookie.cleared().toString())
                .build();
    }

    private static String extractToken(HttpServletRequest request) {
        if (request.getCookies() == null) {
            return null;
        }
        for (jakarta.servlet.http.Cookie cookie : request.getCookies()) {
            if (SessionAuthFilter.SESSION_COOKIE.equals(cookie.getName())) {
                return cookie.getValue();
            }
        }
        return null;
    }
}
