package com.fitness.booking.web;

import com.fitness.booking.entity.Role;
import com.fitness.booking.service.BookingService;
import com.fitness.booking.service.BusinessException;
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
 * Handles member booking, waitlist joining, and cancellation via PRG.
 */
@WebServlet("/app/bookings")
public class BookingServlet extends HttpServlet {

    @Inject
    private BookingService bookingService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Long userId = (Long) session.getAttribute(AuthenticationFilter.SESSION_USER_ID);
        CsrfSupport.ensureToken(session);
        ClassListServlet.moveFlashAttributes(session, req);

        req.setAttribute("bookings", bookingService.getMemberBookings(userId));
        req.setAttribute("waitlistPositions", bookingService.getMemberWaitlistPositions(userId));
        req.getRequestDispatcher("/WEB-INF/views/my-bookings.jsp").forward(req, resp);
    }

    @Override
    protected void doPost(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        if (!CsrfSupport.isValid(req)) {
            resp.sendError(HttpServletResponse.SC_FORBIDDEN, "Invalid or missing CSRF token.");
            return;
        }

        HttpSession session = req.getSession(false);
        Long userId = (Long) session.getAttribute(AuthenticationFilter.SESSION_USER_ID);
        Role role = (Role) session.getAttribute(AuthenticationFilter.SESSION_USER_ROLE);

        String action = req.getParameter("action");
        String redirectTo = req.getParameter("redirectTo");
        String targetPath = "/app/bookings".equals(redirectTo) ? "/app/bookings" : "/app/classes";

        try {
            if ("book".equals(action)) {
                Long classId = parseLong(req.getParameter("classId"), "classId");
                bookingService.bookClass(classId, userId);
                session.setAttribute("flashSuccess", "Spot booked! See you in class.");
            } else if ("waitlist".equals(action)) {
                Long classId = parseLong(req.getParameter("classId"), "classId");
                bookingService.joinWaitlist(classId, userId);
                int pos = bookingService.getWaitlistPosition(classId, userId);
                session.setAttribute("flashSuccess", "Added to waitlist at position #" + pos + ".");
            } else if ("cancel".equals(action)) {
                Long bookingId = parseLong(req.getParameter("bookingId"), "bookingId");
                BookingService.CancellationResult result = bookingService.cancelBooking(bookingId, userId, role);
                if (result.promotedBooking().isPresent()) {
                    session.setAttribute("flashSuccess",
                            "Booking cancelled. Next waitlisted member was automatically promoted.");
                } else {
                    session.setAttribute("flashSuccess", "Booking cancelled.");
                }
            } else {
                session.setAttribute("flashError", "Unsupported booking action.");
            }
        } catch (BusinessException ex) {
            session.setAttribute("flashError", ex.getMessage());
        }

        resp.sendRedirect(req.getContextPath() + targetPath);
    }

    private Long parseLong(String value, String fieldName) {
        try {
            return Long.parseLong(value);
        } catch (NumberFormatException ex) {
            throw BusinessException.validation("Invalid " + fieldName + ".");
        }
    }
}
