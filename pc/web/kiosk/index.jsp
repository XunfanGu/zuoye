<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<%
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>自助挂号终端 · 安康诊所</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="kiosk-page" data-ctx="<%= ctx %>">
<div class="kiosk-top">
    <div class="kiosk-logo">
        <div class="mark">＋</div>
        <div>
            <h1>安康诊所自助挂号终端</h1>
            <p>SELF-SERVICE REGISTRATION</p>
        </div>
    </div>
    <div class="kiosk-clock">
        当前时间
        <b id="kioskClock">--:--:--</b>
    </div>
</div>

<div class="kiosk-main">
    <div class="kiosk-panel">
        <div class="kiosk-steps">
            <div class="kiosk-step active"><i>1</i>身份验证</div>
            <div class="kiosk-step"><i>2</i>选择号源</div>
            <div class="kiosk-step"><i>3</i>完成挂号</div>
        </div>

        <c:if test="${not empty param.msg}">
            <div id="kioskAlert" class="kiosk-alert ${param.type == 'success' ? 'ok' : ''}"
                 data-msg="${fn:escapeXml(param.msg)}">${fn:escapeXml(param.msg)}</div>
        </c:if>

        <h2>请刷身份证、医保卡或出示电子凭证</h2>
        <p class="k-sub">系统将自动读取您的建档信息与当日可挂号源</p>

        <form action="<%= ctx %>/kiosk/query" method="post">
            <div class="kiosk-input-row">
                <input class="kiosk-input" type="text" name="credential" maxlength="64"
                       placeholder="身份证号 / 医保卡号 / 电子凭证码" autocomplete="off" required autofocus>
                <button class="kiosk-btn kiosk-btn-primary" type="submit">查 询</button>
            </div>
        </form>

        <div class="kiosk-tip">
            <b>温馨提示</b><br>
            首次使用请填写手机号完成建档，已建档患者可直接挂号（自助机不支持退号）<br>
            演示医保卡号：YB000001 ～ YB000011，电子凭证码：EV + 身份证号
        </div>
    </div>
</div>

<div class="kiosk-back">
    <a href="<%= ctx %>/window/login.jsp">医护人员入口</a> ·
    <a href="<%= ctx %>/">系统首页</a>
</div>
<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
