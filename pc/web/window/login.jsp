<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>工作台登录 · 安康诊所</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="login-page">
<div class="login-shell">
    <div class="login-brand">
        <div>
            <div class="logo">
                <span class="logo-mark">＋</span>
                <span>安康诊所</span>
            </div>
            <h2>双通道挂号系统<br>工作台统一登录</h2>
            <p>收费员、医生与管理员共用此登录入口，登录后按角色进入对应工作台。<br>自助终端无需登录，可直接办理身份证查询与自助挂号。</p>
            <ul>
                <li>挂号、收费、退号全流程留痕可查</li>
                <li>号源实时同步，同一号源不会重复占用</li>
                <li>医保结算与财务流水逐笔对应</li>
            </ul>
        </div>
        <div class="copyright">© 2026 安康诊所 · 门诊信息管理系统</div>
    </div>
    <div class="login-form">
        <h1>登录工作台</h1>
        <p class="sub">请使用系统分配的账号登录，不同角色进入不同工作台</p>

        <c:if test="${not empty error}">
            <div class="alert alert-error">${error}</div>
        </c:if>
        <c:if test="${not empty param.msg}">
            <div class="alert ${param.type == 'error' ? 'alert-error' : 'alert-info'}">${param.msg}</div>
        </c:if>

        <form id="loginForm" action="<%= ctx %>/login" method="post" autocomplete="off">
            <div class="field">
                <label>登录账号</label>
                <input type="text" name="username" value="${not empty lastUsername ? lastUsername : param.username}"
                       placeholder="请输入账号" required>
            </div>
            <div class="field">
                <label>登录密码</label>
                <input type="password" name="password" placeholder="请输入密码" required>
            </div>
            <button class="btn btn-primary btn-lg btn-block" type="submit">登录系统</button>
        </form>

        <div class="login-extra">
            自助终端机入口：<a href="<%= ctx %>/kiosk/index.jsp">前往自助机</a>
            <br>账号或密码问题请联系信息科（内线 8012）
        </div>
    </div>
</div>
<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
