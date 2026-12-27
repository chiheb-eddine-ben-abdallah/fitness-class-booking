<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>403 Forbidden - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <div class="card">
        <h1>403 - Access Denied</h1>
        <p>You do not have permission to access this resource.</p>
        <a class="btn" href="${pageContext.request.contextPath}/app/classes">Back to Schedule</a>
    </div>
</div>
</body>
</html>
