package com.revibe.security;

import com.revibe.exception.ForbiddenException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;

/** The ONLY place that decides who the current user is: the Spring Security context, never the request body. */
public final class SecurityUtils {

    private SecurityUtils() {
    }

    public static UserPrincipal currentUserOrNull() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal p) {
            return p;
        }
        return null;
    }

    public static UserPrincipal requireUser() {
        UserPrincipal user = currentUserOrNull();
        if (user == null) {
            throw new ForbiddenException("Please log in to continue.");
        }
        return user;
    }
}
