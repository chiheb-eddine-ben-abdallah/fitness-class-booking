<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Login - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <div class="card auth-card">
        <h1>Sign In</h1>
        <c:if test="${param.registered == 'true'}">
            <div class="alert alert-success">Registration successful. Please sign in.</div>
        </c:if>
        <c:if test="${param.loggedOut == 'true'}">
            <div class="alert alert-success">You have been logged out.</div>
        </c:if>
        <c:if test="${not empty error}">
            <div class="alert alert-error"><c:out value="${error}" /></div>
        </c:if>

        <form method="post" action="${pageContext.request.contextPath}/login">
            <input type="hidden" name="csrfToken" value="${sessionScope.csrfToken}" />
            <div class="form-group">
                <label for="email">Email</label>
                <input id="email" type="email" name="email" value="<c:out value='${email}'/>" required />
            </div>
            <div class="form-group">
                <label for="password">Password</label>
                <input id="password" type="password" name="password" required />
            </div>
            <button type="submit" class="btn">Sign In</button>
        </form>
        <p class="muted" style="margin-top: 1rem;">
            New member? <a href="${pageContext.request.contextPath}/register">Create an account</a>
        </p>
    </div>
</div>
</body>
</html>
