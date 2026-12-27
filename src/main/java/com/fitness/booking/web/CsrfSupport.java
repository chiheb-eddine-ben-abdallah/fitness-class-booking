package com.fitness.booking.web;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Utility for generating and validating session-bound CSRF tokens on HTML forms.
 */
public final class CsrfSupport {

    public static final String SESSION_CSRF_TOKEN = "csrfToken";
    public static final String FORM_PARAM_CSRF = "csrfToken";
    private static final SecureRandom RANDOM = new SecureRandom();

    private CsrfSupport() {
    }

    public static String ensureToken(HttpSession session) {
        Object existing = session.getAttribute(SESSION_CSRF_TOKEN);
        if (existing instanceof String token && !token.isBlank()) {
            return token;
        }
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_CSRF_TOKEN, token);
        return token;
    }

    public static String rotateToken(HttpSession session) {
        byte[] bytes = new byte[32];
        RANDOM.nextBytes(bytes);
        String token = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        session.setAttribute(SESSION_CSRF_TOKEN, token);
        return token;
    }

    public static boolean isValid(HttpServletRequest req) {
        HttpSession session = req.getSession(false);
        if (session == null) {
            return false;
        }
        Object expectedObj = session.getAttribute(SESSION_CSRF_TOKEN);
        String actual = req.getParameter(FORM_PARAM_CSRF);
        if (!(expectedObj instanceof String expected) || actual == null) {
            return false;
        }
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8));
    }
}
