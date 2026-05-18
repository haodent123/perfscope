package com.perfscope.server.security;

import org.springframework.security.core.context.SecurityContextHolder;

public class UserContext {

    public static UserPrincipal currentUser() {
        var auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof UserPrincipal) {
            return (UserPrincipal) auth.getPrincipal();
        }
        return null;
    }

    public static Long currentUserId() {
        UserPrincipal user = currentUser();
        return user != null ? user.getUserId() : null;
    }

    public static String currentUsername() {
        UserPrincipal user = currentUser();
        return user != null ? user.getUsername() : null;
    }

    public static String currentRole() {
        UserPrincipal user = currentUser();
        return user != null ? user.getRole() : null;
    }
}
