package com.fitness.booking.web;

import com.fitness.booking.entity.User;
import com.fitness.booking.service.AuthService;
import com.fitness.booking.service.BusinessException;
import com.fitness.booking.service.UserSession;
import com.fitness.booking.web.filter.AuthenticationFilter;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;

/**
 * Handles user login with session fixation protection and PRG redirect.
 */
@WebServlet("/login")
public class LoginServlet extends HttpServlet {

    @Inject
    private AuthService authService;

    @Inject
    private UserSession userSession;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(true);
        CsrfSupport.ensureToken(session);
        req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!CsrfSupport.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
            return;
        }

        String email = req.getParameter("email");
        String password = req.getParameter("password");

        try {
            User user = authService.authenticate(email, password);

            // Prevent session fixation: invalidate existing session and issue a fresh one
            HttpSession oldSession = req.getSession(false);
            if (oldSession != null) {
                oldSession.invalidate();
            }
            HttpSession newSession = req.getSession(true);
            newSession.setAttribute(AuthenticationFilter.SESSION_USER_ID, user.getId());
            newSession.setAttribute(AuthenticationFilter.SESSION_USER_ROLE, user.getRole());
            newSession.setAttribute("authUserName", user.getFullName());
            CsrfSupport.rotateToken(newSession);
            userSession.login(user);

            resp.sendRedirect(req.getContextPath() + "/app/classes");
        } catch (BusinessException ex) {
            req.setAttribute("error", ex.getMessage());
            req.setAttribute("email", email);
            CsrfSupport.ensureToken(req.getSession(true));
            req.getRequestDispatcher("/WEB-INF/views/login.jsp").forward(req, resp);
        }
    }
}
