package com.fitness.booking.web;

import com.fitness.booking.entity.FitnessClass;
import com.fitness.booking.entity.Role;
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
import java.util.List;

/**
 * Displays class rosters for administrators and assigned instructors.
 */
@WebServlet("/app/roster")
public class RosterServlet extends HttpServlet {

    @Inject
    private ClassService classService;

    @Override
    protected void doGet(HttpServletRequest req, HttpServletResponse resp)
            throws ServletException, IOException {
        HttpSession session = req.getSession(false);
        Long userId = (Long) session.getAttribute(AuthenticationFilter.SESSION_USER_ID);
        Role role = (Role) session.getAttribute(AuthenticationFilter.SESSION_USER_ROLE);
        CsrfSupport.ensureToken(session);

        try {
            List<FitnessClass> availableClasses = classService.findClassesForRoster(userId, role);
            req.setAttribute("availableClasses", availableClasses);

            String classIdParam = req.getParameter("classId");
            Long selectedClassId = null;
            if (classIdParam != null && !classIdParam.isBlank()) {
                selectedClassId = Long.parseLong(classIdParam);
            } else if (!availableClasses.isEmpty()) {
                selectedClassId = availableClasses.get(0).getId();
            }

            if (selectedClassId != null) {
                req.setAttribute("roster", classService.getRoster(selectedClassId, userId, role));
            }
            req.getRequestDispatcher("/WEB-INF/views/roster.jsp").forward(req, resp);
        } catch (NumberFormatException ex) {
            resp.sendError(HttpServletResponse.SC_BAD_REQUEST, "Invalid classId.");
        } catch (BusinessException ex) {
            resp.sendError(ex.getErrorType().getStatusCode(), ex.getMessage());
        }
    }
}
