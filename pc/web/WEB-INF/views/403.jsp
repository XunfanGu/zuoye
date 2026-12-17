<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>访问受限 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page">
<div class="role-403">
    <div class="icon">403</div>
    <h2>访问受限</h2>
    <p>${empty msg ? '当前账号无权访问该页面' : msg}</p>
    <div class="actions" style="justify-content:center">
        <a class="btn btn-primary" href="${pageContext.request.contextPath}/window/login.jsp">返回登录页</a>
        <a class="btn btn-ghost" href="${pageContext.request.contextPath}/">系统首页</a>
    </div>
</div>
</body>
</html>
