<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Admin Console - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <h1>Admin Console</h1>
    <p class="muted">
        Total Bookings Processed: <strong><c:out value="${totalBookingsCreated}" /></strong> |
        Waitlist Promotions: <strong><c:out value="${totalWaitlistPromotions}" /></strong>
    </p>

    <c:if test="${not empty flashSuccess}">
        <div class="alert alert-success"><c:out value="${flashSuccess}" /></div>
    </c:if>
    <c:if test="${not empty flashError}">
        <div class="alert alert-error"><c:out value="${flashError}" /></div>
    </c:if>

    <div class="grid-2">
        <div class="card">
            <h2>Schedule New Class</h2>
            <form method="post" action="${pageContext.request.contextPath}/app/admin">
                <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                <input type="hidden" name="action" value="createClass" />
                <div class="form-group">
                    <label for="title">Title</label>
                    <input id="title" type="text" name="title" required />
                </div>
                <div class="form-group">
                    <label for="description">Description</label>
                    <textarea id="description" name="description" rows="2"></textarea>
                </div>
                <div class="form-group">
                    <label for="instructorId">Instructor</label>
                    <select id="instructorId" name="instructorId" required>
                        <c:forEach var="inst" items="${instructors}">
                            <option value="${inst.id}"><c:out value="${inst.name}" /> (<c:out value="${inst.specialty}" />)</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label for="roomId">Room</label>
                    <select id="roomId" name="roomId" required>
                        <c:forEach var="r" items="${rooms}">
                            <option value="${r.id}"><c:out value="${r.name}" /> (cap: <c:out value="${r.defaultCapacity}" />)</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="form-group">
                    <label for="startTime">Start Time</label>
                    <input id="startTime" type="datetime-local" name="startTime" required />
                </div>
                <div class="form-group">
                    <label for="endTime">End Time</label>
                    <input id="endTime" type="datetime-local" name="endTime" required />
                </div>
                <div class="form-group">
                    <label for="capacity">Capacity</label>
                    <input id="capacity" type="number" name="capacity" min="1" value="15" required />
                </div>
                <button type="submit" class="btn">Create Class</button>
            </form>
        </div>

        <div>
            <div class="card">
                <h2>Add Instructor</h2>
                <form method="post" action="${pageContext.request.contextPath}/app/admin">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                    <input type="hidden" name="action" value="createInstructor" />
                    <div class="form-group">
                        <label for="instName">Name</label>
                        <input id="instName" type="text" name="name" required />
                    </div>
                    <div class="form-group">
                        <label for="specialty">Specialty</label>
                        <input id="specialty" type="text" name="specialty" required />
                    </div>
                    <div class="form-group">
                        <label for="bio">Bio</label>
                        <textarea id="bio" name="bio" rows="2"></textarea>
                    </div>
                    <button type="submit" class="btn">Add Instructor</button>
                </form>
            </div>

            <div class="card">
                <h2>Add Room</h2>
                <form method="post" action="${pageContext.request.contextPath}/app/admin">
                    <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
                    <input type="hidden" name="action" value="createRoom" />
                    <div class="form-group">
                        <label for="roomName">Room Name</label>
                        <input id="roomName" type="text" name="name" required />
                    </div>
                    <div class="form-group">
                        <label for="defaultCapacity">Default Capacity</label>
                        <input id="defaultCapacity" type="number" name="defaultCapacity" min="1" value="15" required />
                    </div>
                    <button type="submit" class="btn">Add Room</button>
                </form>
            </div>
        </div>
    </div>
</div>
</body>
</html>
