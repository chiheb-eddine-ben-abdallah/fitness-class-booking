package com.fitness.booking.service;

import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.User;
import jakarta.enterprise.context.SessionScoped;
import java.io.Serializable;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Session-scoped bean holding the authenticated user's identity and CSRF token.
 */
@SessionScoped
public class UserSession implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final SecureRandom RANDOM = new SecureRandom();

    private Long userId;
    private String email;
    private String fullName;
    private Role role;
    private String csrfToken;

    public UserSession() {
        this.csrfToken = generateToken();
    }

    public void login(User user) {
        this.userId = user.getId();
        this.email = user.getEmail();
        this.fullName = user.getFullName();
        this.role = user.getRole();
        rotateCsrfToken();
    }

    public void clear() {
        this.userId = null;
        this.email = null;
        this.fullName = null;
        this.role = null;
        rotateCsrfToken();
    }

    public void rotateCsrfToken() {
        this.csrfToken = generateToken();
    }

    private static String generateToken() {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    public boolean isLoggedIn() {
        return userId != null && role != null;
    }

    public boolean hasRole(Role requiredRole) {
        return isLoggedIn() && role == requiredRole;
    }

    public Long getUserId() {
        return userId;
    }

    public String getEmail() {
        return email;
    }

    public String getFullName() {
        return fullName;
    }

    public Role getRole() {
        return role;
    }

    public String getCsrfToken() {
        return csrfToken;
    }
}
