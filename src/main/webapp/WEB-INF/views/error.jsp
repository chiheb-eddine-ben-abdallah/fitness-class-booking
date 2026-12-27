<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" isErrorPage="true" %>
<!DOCTYPE html>
<html lang="en">
<head>
    <meta charset="UTF-8">
    <title>Error - PulseFit Studio</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/assets/css/style.css">
</head>
<body>
<%@ include file="/WEB-INF/views/fragments/header.jspf" %>
<div class="container">
    <div class="card">
        <h1>Something went wrong</h1>
        <p>An unexpected error occurred while processing your request. Please try again later.</p>
        <a class="btn" href="${pageContext.request.contextPath}/app/classes">Back to Schedule</a>
    </div>
</div>
</body>
</html>
