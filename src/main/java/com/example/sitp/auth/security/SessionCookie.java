package com.example.sitp.auth.security;

import org.springframework.http.ResponseCookie;

import java.time.Duration;

public final class SessionCookie {

    private static final Duration LIFETIME = Duration.ofDays(7);

    private SessionCookie() {
    }

    public static ResponseCookie of(String token) {
        return ResponseCookie.from(SessionAuthFilter.SESSION_COOKIE, token)
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(LIFETIME)
                .build();
    }

    public static ResponseCookie cleared() {
        return ResponseCookie.from(SessionAuthFilter.SESSION_COOKIE, "")
                .httpOnly(true)
                .secure(true)
                .path("/")
                .sameSite("Lax")
                .maxAge(0)
                .build();
    }
}
