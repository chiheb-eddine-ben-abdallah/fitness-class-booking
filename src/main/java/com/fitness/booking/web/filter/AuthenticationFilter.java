package com.fitness.booking.web.filter;

import com.fitness.booking.entity.Role;
import com.fitness.booking.service.UserSession;
import jakarta.inject.Inject;
import jakarta.servlet.Filter;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletRequest;
import jakarta.servlet.ServletResponse;
import jakarta.servlet.annotation.WebFilter;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Enforces session-based authentication and role authorization on {@code /app/*} routes.
 */
@WebFilter(urlPatterns = {"/app/*"})
public class AuthenticationFilter implements Filter {

    public static final String SESSION_USER_ID = "authUserId";
    public static final String SESSION_USER_ROLE = "authUserRole";

    @Inject
    private UserSession userSession;

    @Override
    public void doFilter(ServletRequest request, ServletResponse response, FilterChain chain)
            throws IOException, ServletException {
        HttpServletRequest httpReq = (HttpServletRequest) request;
        HttpServletResponse httpResp = (HttpServletResponse) response;

        HttpSession session = httpReq.getSession(false);
        if (session == null) {
            httpResp.sendRedirect(httpReq.getContextPath() + "/login");
            return;
        }

        Role role = null;
        if (userSession != null && userSession.isLoggedIn()) {
            role = userSession.getRole();
        } else if (session.getAttribute(SESSION_USER_ID) != null
                && session.getAttribute(SESSION_USER_ROLE) instanceof Role sessionRole) {
            role = sessionRole;
        }

        if (role == null) {
            httpResp.sendRedirect(httpReq.getContextPath() + "/login");
            return;
        }

        String path = httpReq.getRequestURI().substring(httpReq.getContextPath().length());
        if (path.startsWith("/app/admin") && role != Role.ADMIN) {
            httpResp.sendError(HttpServletResponse.SC_FORBIDDEN, "Administrator access required.");
            return;
        }
        if (path.startsWith("/app/roster") && role != Role.ADMIN && role != Role.INSTRUCTOR) {
            httpResp.sendError(HttpServletResponse.SC_FORBIDDEN, "Instructor or Administrator access required.");
            return;
        }

        chain.doFilter(request, response);
    }
}
