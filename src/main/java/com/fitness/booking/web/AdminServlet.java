package com.fitness.booking.web;

import com.fitness.booking.entity.Role;
import com.fitness.booking.service.AppBootstrap;
import com.fitness.booking.service.BusinessException;
import com.fitness.booking.service.ClassService;
import com.fitness.booking.web.filter.AuthenticationFilter;
import jakarta.inject.Inject;
import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;

/**
 * Admin management console for classes, instructors, and rooms.
 */
@WebServlet("/app/admin")
public class AdminServlet extends HttpServlet {

    @Inject
    private ClassService classService;

    @Inject
    private AppBootstrap appBootstrap;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        CsrfSupport.ensureToken(session);
        ClassListServlet.moveFlashAttributes(session, req);

        req.setAttribute("classes", classService.findAll());
        req.setAttribute("instructors", classService.findAllInstructors());
        req.setAttribute("rooms", classService.findAllRooms());
        req.setAttribute("totalBookingsCreated", appBootstrap.getTotalBookingsCreated());
        req.setAttribute("totalWaitlistPromotions", appBootstrap.getTotalWaitlistPromotions());
        req.getRequestDispatcher("/WEB-INF/views/admin.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!CsrfSupport.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
            return;
        }

        HttpSession session = req.getSession(false);
        Role role = (Role) session.getAttribute(AuthenticationFilter.SESSION_USER_ROLE);
        String action = req.getParameter("action");

        try {
            if ("createClass".equals(action)) {
                String title = req.getParameter("title");
                String description = req.getParameter("description");
                Long instructorId = Long.parseLong(req.getParameter("instructorId"));
                Long roomId = Long.parseLong(req.getParameter("roomId"));
                LocalDateTime start = LocalDateTime.parse(req.getParameter("startTime"));
                LocalDateTime end = LocalDateTime.parse(req.getParameter("endTime"));
                int capacity = Integer.parseInt(req.getParameter("capacity"));
                classService.createClass(title, description, instructorId, roomId, start, end, capacity, role);
                session.setAttribute("flashSuccess", "Fitness class created.");
            } else if ("createInstructor".equals(action)) {
                String name = req.getParameter("name");
                String specialty = req.getParameter("specialty");
                String bio = req.getParameter("bio");
                classService.createInstructor(name, specialty, bio, role);
                session.setAttribute("flashSuccess", "Instructor added.");
            } else if ("createRoom".equals(action)) {
                String name = req.getParameter("name");
                int defaultCapacity = Integer.parseInt(req.getParameter("defaultCapacity"));
                classService.createRoom(name, defaultCapacity, role);
                session.setAttribute("flashSuccess", "Room added.");
            } else {
                session.setAttribute("flashError", "Unknown admin action.");
            }
        } catch (NumberFormatException | DateTimeParseException ex) {
            session.setAttribute("flashError", "Invalid numeric or date-time input.");
        } catch (BusinessException ex) {
            session.setAttribute("flashError", ex.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + "/app/admin");
    }
}
