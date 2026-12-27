package com.fitness.booking.rest;

import com.fitness.booking.entity.Role;
import com.fitness.booking.entity.User;
import com.fitness.booking.rest.dto.ErrorDto;
import com.fitness.booking.service.AuthService;
import com.fitness.booking.service.BusinessException;
import com.fitness.booking.web.filter.AuthenticationFilter;
import jakarta.annotation.Priority;
import jakarta.inject.Inject;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.ws.rs.Priorities;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.container.ContainerRequestFilter;
import jakarta.ws.rs.core.Context;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.Provider;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Base64;

/**
 * Authenticates JAX-RS requests via active HTTP session cookie or HTTP Basic auth.
 * Public schedule listing ({@code GET /api/classes}) is permitted without credentials;
 * all booking, waitlist, cancellation, and roster endpoints require authentication.
 */
@Provider
@Priority(Priorities.AUTHENTICATION)
public class ApiAuthFilter implements ContainerRequestFilter {

    public static final String REQUEST_PRINCIPAL_PROP = "apiPrincipal";

    @Inject
    private AuthService authService;

    @Context
    private HttpServletRequest httpServletRequest;

    @Override
    public void filter(ContainerRequestContext requestContext) {
        String path = requestContext.getUriInfo().getPath();
        String method = requestContext.getMethod();

        if ("OPTIONS".equalsIgnoreCase(method)) {
            return;
        }

        ApiPrincipal principal = resolveFromSession();
        if (principal == null) {
            principal = resolveFromBasicAuth(requestContext.getHeaderString("Authorization"));
        }

        if (principal != null) {
            requestContext.setProperty(REQUEST_PRINCIPAL_PROP, principal);
            if (httpServletRequest != null) {
                httpServletRequest.setAttribute(REQUEST_PRINCIPAL_PROP, principal);
            }
            return;
        }

        // Allow unauthenticated GET /api/classes (schedule browsing)
        boolean isPublicScheduleGet = "GET".equalsIgnoreCase(method)
                && ("classes".equals(path) || "/classes".equals(path));
        if (isPublicScheduleGet) {
            return;
        }

        requestContext.abortWith(Response.status(Response.Status.UNAUTHORIZED)
                .type(MediaType.APPLICATION_JSON)
                .entity(new ErrorDto(401, "Unauthorized", "Authentication required.", Instant.now().toString()))
                .build());
    }

    private ApiPrincipal resolveFromSession() {
        if (httpServletRequest == null) {
            return null;
        }
        HttpSession session = httpServletRequest.getSession(false);
        if (session == null) {
            return null;
        }
        Object userIdObj = session.getAttribute(AuthenticationFilter.SESSION_USER_ID);
        Object roleObj = session.getAttribute(AuthenticationFilter.SESSION_USER_ROLE);
        if (userIdObj instanceof Long userId && roleObj instanceof Role role) {
            return new ApiPrincipal(userId, (String) session.getAttribute("authUserName"), role);
        }
        return null;
    }

    private ApiPrincipal resolveFromBasicAuth(String authHeader) {
        if (authHeader == null || !authHeader.startsWith("Basic ") || authService == null) {
            return null;
        }
        try {
            String base64 = authHeader.substring("Basic ".length()).trim();
            String decoded = new String(Base64.getDecoder().decode(base64), StandardCharsets.UTF_8);
            int idx = decoded.indexOf(':');
            if (idx <= 0) {
                return null;
            }
            String email = decoded.substring(0, idx);
            String password = decoded.substring(idx + 1);
            User user = authService.authenticate(email, password);
            return new ApiPrincipal(user.getId(), user.getEmail(), user.getRole());
        } catch (IllegalArgumentException | BusinessException ex) {
            return null;
        }
    }
}
