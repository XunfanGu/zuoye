<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>挂号成功 · 自助挂号终端</title>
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
    <div class="kiosk-receipt-wrap">
        <div class="kiosk-alert ok" style="margin-bottom:18px">挂号成功，请凭凭条前往 ${reg.deptName} 候诊</div>

        <div class="receipt">
            <div class="receipt-head">
                <h2>安康诊所</h2>
                <p>自助挂号凭条 · SELF-SERVICE RECEIPT</p>
            </div>
            <div class="receipt-title">挂 号 单</div>

            <div class="receipt-row"><span>挂号单号</span><span>R${reg.id}</span></div>
            <div class="receipt-row"><span>门诊号</span><span>${reg.patientNo}</span></div>
            <div class="receipt-row"><span>病历号</span><span>${empty reg.medicalNo ? '-' : reg.medicalNo}</span></div>
            <div class="receipt-row"><span>患者姓名</span><span>${reg.patientName}</span></div>
            <div class="receipt-row"><span>就诊科室</span><span>${reg.deptName}</span></div>
            <div class="receipt-row"><span>出诊医生</span><span>${reg.doctorName}（${reg.doctorTitle}）</span></div>
            <div class="receipt-row">
                <span>就诊时段</span>
                <span><fmt:formatDate value="${reg.workDate}" pattern="yyyy-MM-dd"/> ${reg.periodText}</span>
            </div>
            <div class="receipt-row">
                <span>挂号时间</span>
                <span><fmt:formatDate value="${reg.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
            </div>

            <div class="receipt-dashed"></div>

            <div class="receipt-row"><span>挂号费（现金）</span><span>￥<fmt:formatNumber value="${fee}" pattern="0.00"/></span></div>
            <div class="receipt-row receipt-total">
                <span>实收金额</span>
                <span>￥<fmt:formatNumber value="${fee}" pattern="0.00"/></span>
            </div>
            <div class="hint" style="text-align:center;margin-top:10px">
                挂号费现场收取；诊疗费用及医保报销由接诊医生确定后结算
            </div>

            <div class="receipt-foot">
                请前往 <b>${reg.deptName}</b> 分诊台候诊<br>
                拍照或截图保存凭条，按 Ctrl + P 可打印
            </div>
        </div>

        <div class="kiosk-receipt-actions no-print">
            <a class="kiosk-btn" style="display:flex;align-items:center;justify-content:center;text-decoration:none"
               href="<%= ctx %>/kiosk/index.jsp">完成并返回</a>
            <button class="kiosk-btn kiosk-btn-primary" type="button" onclick="window.print()">打印凭条</button>
        </div>
    </div>
</div>

<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
