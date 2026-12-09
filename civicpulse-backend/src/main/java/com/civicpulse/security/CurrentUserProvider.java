package com.civicpulse.security;

import com.civicpulse.common.exception.AuthenticationRequiredException;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

/** Injectable accessor for the authenticated caller (easy to mock in unit tests). */
@Component
public class CurrentUserProvider {

    public AuthenticatedUser require() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication != null && authentication.getPrincipal() instanceof AuthenticatedUser user) {
            return user;
        }
        throw new AuthenticationRequiredException("Authentication is required");
    }
}
