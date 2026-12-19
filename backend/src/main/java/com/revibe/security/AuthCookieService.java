package com.revibe.security;

import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseCookie;
import org.springframework.stereotype.Component;

/** Builds the HttpOnly cookie that carries the JWT. JavaScript can never read this cookie. */
@Component
public class AuthCookieService {

    private final String cookieName;
    private final boolean secure;

    public AuthCookieService(@Value("${app.cookie.name}") String cookieName,
                             @Value("${app.cookie.secure}") boolean secure) {
        this.cookieName = cookieName;
        this.secure = secure;
    }

    public String getCookieName() {
        return cookieName;
    }

    public ResponseCookie create(String token, Duration maxAge) {
        return ResponseCookie.from(cookieName, token)
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(maxAge)
                .build();
    }

    public ResponseCookie clear() {
        return ResponseCookie.from(cookieName, "")
                .httpOnly(true)
                .secure(secure)
                .sameSite("Lax")
                .path("/")
                .maxAge(0)
                .build();
    }
}
