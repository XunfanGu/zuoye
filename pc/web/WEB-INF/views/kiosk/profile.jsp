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
    <title>完善就诊信息 · 自助挂号终端</title>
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
        <div class="kiosk-steps" style="margin-bottom:26px">
            <div class="kiosk-step active"><i>1</i>身份验证</div>
            <div class="kiosk-step active"><i>2</i>完善信息</div>
            <div class="kiosk-step"><i>3</i>选择号源</div>
        </div>

        <h2>请补充手机号码</h2>
        <p class="k-sub">系统已识别您的身份信息，首次就诊需登记手机号后建立门诊档案</p>

        <c:if test="${not empty error}">
            <div class="kiosk-alert" style="margin:16px 0">${error}</div>
        </c:if>

        <div class="kiosk-patient">
            <div>
                <div class="p-name">${draft.name}</div>
                <div class="p-meta">身份证 ${draft.idCardMask} ｜ 性别 ${draft.gender}</div>
                <div class="p-meta" style="margin-top:4px">
                    参保状态：
                    <c:choose>
                        <c:when test="${not empty insurance}">已参保 · ${insurance.personTypeText} · ${insurance.region}</c:when>
                        <c:otherwise>未查询到参保信息</c:otherwise>
                    </c:choose>
                </div>
            </div>
            <div class="p-tag">待完善</div>
        </div>

        <form action="<%= ctx %>/kiosk/enroll" method="post">
            <input type="hidden" name="idCard" value="${idCard}">
            <div class="kiosk-section-title">手机号码（用于就诊通知与结算核对）</div>
            <div class="kiosk-input-row" style="margin-top:12px">
                <input class="kiosk-input" type="tel" name="phone" maxlength="11" required
                       pattern="1[3-9][0-9]{9}" placeholder="请输入 11 位手机号码" autofocus>
                <button class="kiosk-btn kiosk-btn-primary" type="submit">建档并选号</button>
            </div>
        </form>

        <div class="kiosk-actions" style="justify-content:flex-start;margin-top:24px">
            <a class="kiosk-btn" style="display:flex;align-items:center;justify-content:center;text-decoration:none"
               href="<%= ctx %>/kiosk/index.jsp">返回重新查询</a>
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
