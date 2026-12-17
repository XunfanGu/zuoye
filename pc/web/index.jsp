<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>安康诊所 · 双通道挂号系统</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="landing">
<div class="landing-inner">
    <h1>安康诊所 · 双通道挂号系统</h1>
    <p class="sub">人工窗口与自助终端双通道服务 · 挂号、就诊、结算全流程管理</p>
    <div class="entry-grid">
        <a class="entry-card" href="<%= ctx %>/window/login.jsp">
            <div class="entry-icon">01</div>
            <h3>人工窗口端</h3>
            <p>收费员登录 · 患者建档 · 挂号收费 · 退号退费</p>
        </a>
        <a class="entry-card" href="<%= ctx %>/kiosk/index.jsp">
            <div class="entry-icon">02</div>
            <h3>自助终端机</h3>
            <p>身份证查询 · 自助挂号 · 凭条打印<br>终端机建议按 F11 全屏显示</p>
        </a>
    </div>
    <div class="landing-foot">门诊时间 08:00–17:30 ｜ 咨询电话 010-8888 6666</div>
</div>
</body>
</html>
