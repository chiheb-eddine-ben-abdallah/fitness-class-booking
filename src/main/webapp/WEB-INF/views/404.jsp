<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>404 Not Found - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <div class="card">
        <h1>404 - Page Not Found</h1>
        <p>The page you requested could not be found.</p>
        <a class="btn" href="${pageContext.request.contextPath}/app/classes">Back to Schedule</a>
    </div>
</div>
</body>
</html>
