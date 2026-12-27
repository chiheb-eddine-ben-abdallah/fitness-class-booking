<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Class Roster - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <h1>Class Rosters</h1>

    <div class="card">
        <form method="get" action="${pageContext.request.contextPath}/app/roster" style="display:flex; gap:0.75rem; align-items:end; flex-wrap:wrap;">
            <div style="min-width: 280px;">
                <label for="classId">Select Class</label>
                <select id="classId" name="classId">
                    <c:forEach var="fc" items="${availableClasses}">
                        <option value="${fc.id}" <c:if test="${not empty roster && roster.fitnessClass().id == fc.id}">selected</c:if>>
                            <c:out value="${fc.title}" /> (<c:out value="${fc.startTime}" />)
                        </option>
                    </c:forEach>
                </select>
            </div>
            <button type="submit" class="btn">View Roster</button>
        </form>
    </div>

    <c:if test="${not empty roster}">
        <div class="card">
            <h2><c:out value="${roster.fitnessClass().title}" /></h2>
            <p class="muted">
                Instructor: <c:out value="${roster.fitnessClass().instructor.name}" /> |
                Room: <c:out value="${roster.fitnessClass().room.name}" /> |
                Capacity: <c:out value="${roster.confirmedBookings().size()}" /> / <c:out value="${roster.fitnessClass().capacity}" />
            </p>

            <h3>Confirmed Members</h3>
            <table>
                <thead>
                    <tr>
                        <th>Member</th>
                        <th>Email</th>
                        <th>Booked At</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="b" items="${roster.confirmedBookings()}">
                        <tr>
                            <td><c:out value="${b.member.fullName}" /></td>
                            <td><c:out value="${b.member.email}" /></td>
                            <td><c:out value="${b.bookedAt}" /></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty roster.confirmedBookings()}">
                        <tr><td colspan="3" class="muted">No confirmed bookings yet.</td></tr>
                    </c:if>
                </tbody>
            </table>

            <h3 style="margin-top: 1.5rem;">Waitlist Queue (FIFO)</h3>
            <table>
                <thead>
                    <tr>
                        <th>#</th>
                        <th>Member</th>
                        <th>Email</th>
                        <th>Joined At</th>
                    </tr>
                </thead>
                <tbody>
                    <c:forEach var="w" items="${roster.waitlistEntries()}" varStatus="loop">
                        <tr>
                            <td>#<c:out value="${loop.index + 1}" /></td>
                            <td><c:out value="${w.member.fullName}" /></td>
                            <td><c:out value="${w.member.email}" /></td>
                            <td><c:out value="${w.joinedAt}" /></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty roster.waitlistEntries()}">
                        <tr><td colspan="4" class="muted">Waitlist is empty.</td></tr>
                    </c:if>
                </tbody>
            </table>
        </div>
    </c:if>
</div>
</body>
</html>
