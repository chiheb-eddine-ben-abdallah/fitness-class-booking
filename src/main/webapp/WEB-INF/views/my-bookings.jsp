<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>My Bookings - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <h1>My Bookings &amp; Waitlist</h1>

    <c:if test="${not empty flashSuccess}">
        <div class="alert alert-success"><c:out value="${flashSuccess}" /></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="alert alert-error"><c:out value="${flashError}" /></div>
    </c:if>

    <div class="card">
        <h2>Bookings</h2>
        <table>
            <thead>
                <tr>
                    <th>Class</th>
                    <th>Instructor</th>
                    <th>Room</th>
                    <th>Start</th>
                    <th>Status</th>
                    <th>Action</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="b" items="${bookings}">
                    <tr>
                        <td><c:out value="${b.fitnessClass.title}" /></td>
                        <td><c:out value="${b.fitnessClass.instructor.name}" /></td>
                        <td><c:out value="${b.fitnessClass.room.name}" /></td>
                        <td><c:out value="${b.fitnessClass.startTime}" /></td>
                        <td>
                            <c:choose>
                                <c:when test="${b.status == 'CONFIRMED'}">
                                    <span class="badge badge-open">CONFIRMED</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-full">CANCELLED</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:if test="${b.status == 'CONFIRMED'}">
                                <form class="inline-form" method="post" action="${pageContext.request.contextPath}/app/bookings">
                                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                                    <input type="hidden" name="action" value="cancel" />
                                    <input type="hidden" name="bookingId" value="${b.id}" />
                                    <input type="hidden" name="redirectTo" value="/app/bookings" />
                                    <button type="submit" class="btn btn-danger">Cancel Booking</button>
                                </form>
                            </c:if>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty bookings}">
                    <tr><td colspan="6" class="muted">You have no bookings yet.</td></tr>
                </c:if>
            </tbody>
        </table>
    </div>

    <div class="card">
        <h2>Active Waitlist Positions</h2>
        <table>
            <thead>
                <tr>
                    <th>Class</th>
                    <th>Start</th>
                    <th>Joined At</th>
                    <th>Queue Position</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="w" items="${waitlistPositions}">
                    <tr>
                        <td><c:out value="${w.entry().fitnessClass.title}" /></td>
                        <td><c:out value="${w.entry().fitnessClass.startTime}" /></td>
                        <td><c:out value="${w.entry().joinedAt}" /></td>
                        <td><span class="badge badge-waitlist">#<c:out value="${w.position()}" /></span></td>
                    </tr>
                </c:forEach>
                <c:if test="${empty waitlistPositions}">
                    <tr><td colspan="4" class="muted">You are not on any waitlists.</td></tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
