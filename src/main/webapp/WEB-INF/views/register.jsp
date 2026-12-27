<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Register - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <div class="card auth-card">
        <h1>Member Registration</h1>
        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}" /></div>
        </c:if>
        <form method="post" action="${pageContext.request.contextPath}/register">
            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
            <div class="form-group">
                <label for="fullName">Full Name</label>
                <input id="fullName" type="text" name="fullName" value="<c:out value='${fullName}'/>" required />
            </div>
            <div class="form-group">
                <label for="email">Email</label>
                <input id="email" type="email" name="email" value="<c:out value='${email}'/>" required />
            </div>
            <div class="form-group">
                <label for="password">Password (min 8 chars)</label>
                <input id="password" type="password" name="password" minlength="8" required />
            </div>
            <button type="submit" class="btn">Create Account</button>
        </form>
        <p class="muted" style="margin-top: 1rem;">
            Already registered? <a href="${pageContext.request.contextPath}/login">Sign in</a>
        </p>
    </div>
</div>
</body>
</html>
