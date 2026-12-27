<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Class Schedule - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <h1>Class Schedule</h1>

    <c:if test="${not empty flashSuccess}">
        <div class="alert alert-success"><c:out value="${flashSuccess}" /></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="alert alert-error"><c:out value="${flashError}" /></div>
    </c:if>

    <div class="card">
        <form method="get" action="${pageContext.request.contextPath}/app/classes" style="display:flex; gap:0.75rem; align-items:end; flex-wrap:wrap;">
            <div>
                <label for="date">Filter by Date</label>
                <input id="date" type="date" name="date" value="<c:out value='${selectedDate}'/>" />
            </div>
            <button type="submit" class="btn">Filter</button>
            <a class="btn btn-secondary" href="${pageContext.request.contextPath}/app/classes">Show All</a>
        </form>
    </div>

    <div class="card">
        <table>
            <thead>
                <tr>
                    <th>Class</th>
                    <th>Instructor</th>
                    <th>Room</th>
                    <th>Start</th>
                    <th>Capacity</th>
                    <th>Status</th>
                    <th>Action</th>
                </tr>
            </thead>
            <tbody>
                <c:forEach var="row" items="${classRows}">
                    <tr>
                        <td>
                            <strong><c:out value="${row.fitnessClass.title}" /></strong>
                            <div class="muted"><c:out value="${row.fitnessClass.description}" /></div>
                        </td>
                        <td><c:out value="${row.fitnessClass.instructor.name}" /></td>
                        <td><c:out value="${row.fitnessClass.room.name}" /></td>
                        <td><c:out value="${row.fitnessClass.startTime}" /></td>
                        <td>
                            <c:out value="${row.confirmedCount}" /> / <c:out value="${row.fitnessClass.capacity}" />
                            <c:if test="${row.waitlistCount > 0}">
                                <div class="muted"><c:out value="${row.waitlistCount}" /> waitlisted</div>
                            </c:if>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty row.myBookingId}">
                                    <span class="badge badge-open">Booked</span>
                                </c:when>
                                <c:when test="${row.myWaitlistPosition > 0}">
                                    <span class="badge badge-waitlist">Waitlist #<c:out value="${row.myWaitlistPosition}" /></span>
                                </c:when>
                                <c:when test="${row.full}">
                                    <span class="badge badge-full">Full</span>
                                </c:when>
                                <c:otherwise>
                                    <span class="badge badge-open"><c:out value="${row.spotsRemaining}" /> left</span>
                                </c:otherwise>
                            </c:choose>
                        </td>
                        <td>
                            <c:choose>
                                <c:when test="${not empty row.myBookingId}">
                                    <form class="inline-form" method="post" action="${pageContext.request.contextPath}/app/bookings">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                                        <input type="hidden" name="action" value="cancel" />
                                        <input type="hidden" name="bookingId" value="${row.myBookingId}" />
                                        <input type="hidden" name="redirectTo" value="/app/classes" />
                                        <button type="submit" class="btn btn-danger">Cancel</button>
                                    </form>
                                </c:when>
                                <c:when test="${row.myWaitlistPosition > 0}">
                                    <span class="muted">Waiting</span>
                                </c:when>
                                <c:when test="${row.full}">
                                    <form class="inline-form" method="post" action="${pageContext.request.contextPath}/app/bookings">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                                        <input type="hidden" name="action" value="waitlist" />
                                        <input type="hidden" name="classId" value="${row.fitnessClass.id}" />
                                        <input type="hidden" name="redirectTo" value="/app/classes" />
                                        <button type="submit" class="btn btn-warning">Join Waitlist</button>
                                    </form>
                                </c:when>
                                <c:otherwise>
                                    <form class="inline-form" method="post" action="${pageContext.request.contextPath}/app/bookings">
                                        <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                                        <input type="hidden" name="action" value="book" />
                                        <input type="hidden" name="classId" value="${row.fitnessClass.id}" />
                                        <input type="hidden" name="redirectTo" value="/app/classes" />
                                        <button type="submit" class="btn">Book Spot</button>
                                    </form>
                                </c:otherwise>
                            </c:choose>
                        </td>
                    </tr>
                </c:forEach>
                <c:if test="${empty classRows}">
                    <tr>
                        <td colspan="7" class="muted">No classes scheduled for the selected filter.</td>
                    </tr>
                </c:if>
            </tbody>
        </table>
    </div>
</div>
</body>
</html>
