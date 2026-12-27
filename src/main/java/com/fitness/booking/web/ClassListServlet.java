package com.fitness.booking.web;

import com.fitness.booking.entity.Booking;
import com.fitness.booking.entity.BookingStatus;
import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.service.BookingService;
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
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Displays the class schedule with availability and member booking/waitlist status.
 */
@WebServlet("/app/classes")
public class ClassListServlet extends HttpServlet {

    @Inject
    private ClassService classService;

    @Inject
    private BookingService bookingService;

    public static class ClassRowView {
        private final FitnessClass fitnessClass;
        private final long confirmedCount;
        private final long waitlistCount;
        private final Long myBookingId;
        private final int myWaitlistPosition;

        public ClassRowView(FitnessClass fitnessClass, long confirmedCount, long waitlistCount,
                            Long myBookingId, int myWaitlistPosition) {
            this.fitnessClass = fitnessClass;
            this.confirmedCount = confirmedCount;
            this.waitlistCount = waitlistCount;
            this.myBookingId = myBookingId;
            this.myWaitlistPosition = myWaitlistPosition;
        }

        public FitnessClass getFitnessClass() {
            return fitnessClass;
        }

        public long getConfirmedCount() {
            return confirmedCount;
        }

        public long getWaitlistCount() {
            return waitlistCount;
        }

        public long getSpotsRemaining() {
            return Math.max(0, fitnessClass.getCapacity() - confirmedCount);
        }

        public boolean isFull() {
            return confirmedCount >= fitnessClass.getCapacity();
        }

        public Long getMyBookingId() {
            return myBookingId;
        }

        public int getMyWaitlistPosition() {
            return myWaitlistPosition;
        }
    }

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Long userId = (Long) session.getAttribute(AuthenticationFilter.SESSION_USER_ID);
        CsrfSupport.ensureToken(session);
        moveFlashAttributes(session, req);

        LocalDate selectedDate = null;
        String dateParam = req.getParameter("date");
        if (dateParam != null && !dateParam.isBlank()) {
            try {
                selectedDate = LocalDate.parse(dateParam.trim());
                req.setAttribute("selectedDate", selectedDate.toString());
            } catch (DateTimeParseException ex) {
                req.setAttribute("flashError", "Invalid date format. Expected YYYY-MM-DD.");
            }
        }

        List<FitnessClass> classes = classService.findByDate(selectedDate);
        Map<Long, Long> confirmedBookingByClass = new HashMap<>();
        for (Booking b : bookingService.getMemberBookings(userId)) {
            if (b.getStatus() == BookingStatus.CONFIRMED) {
                confirmedBookingByClass.put(b.getFitnessClass().getId(), b.getId());
            }
        }

        List<ClassRowView> rows = new ArrayList<>(classes.size());
        for (FitnessClass fc : classes) {
            long confirmedCount = classService.getConfirmedCount(fc.getId());
            long waitlistCount = classService.getWaitlistCount(fc.getId());
            Long myBookingId = confirmedBookingByClass.get(fc.getId());
            int myWaitlistPos = bookingService.getWaitlistPosition(fc.getId(), userId);
            rows.add(new ClassRowView(fc, confirmedCount, waitlistCount, myBookingId, myWaitlistPos));
        }

        req.setAttribute("classRows", rows);
        req.getRequestDispatcher("/WEB-INF/views/classes.jsp").forward(req, resp);
    }

    static void moveFlashAttributes(HttpSession session, HttpServletRequest req) {
        Object ok = session.getAttribute("flashSuccess");
        if (ok != null) {
            req.setAttribute("flashSuccess", ok);
            session.removeAttribute("flashSuccess");
        }
        Object err = session.getAttribute("flashError");
        if (err != null) {
            req.setAttribute("flashError", err);
            session.removeAttribute("flashError");
        }
    }
}
