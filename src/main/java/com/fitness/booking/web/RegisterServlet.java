package com.fitness.booking.web;

import com.fitness.booking.service.AuthService;
import com.fitness.booking.service.BusinessException;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;

/**
 * Handles member self-registration with field validation and PRG.
 */
@WebServlet("/register")
public class RegisterServlet extends HttpServlet {

    @Inject
    private AuthService authService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        CsrfSupport.ensureToken(req.getSession(true));
        req.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!CsrfSupport.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
            return;
        }

        String fullName = req.getParameter("fullName");
        String email = req.getParameter("email");
        String password = req.getParameter("password");

        try {
            authService.registerMember(email, password, fullName);
            resp.sendRedirect(req.getContextPath() + "/login?registered=true");
        } catch (BusinessException ex) {
            req.setAttribute("error", ex.getMessage());
            req.setAttribute("fullName", fullName);
            req.setAttribute("email", email);
            CsrfSupport.ensureToken(req.getSession(true));
            req.getRequestDispatcher("/WEB-INF/views/register.jsp").forward(req, resp);
        }
    }
}
