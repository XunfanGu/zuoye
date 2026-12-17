<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="registers"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>挂号凭条 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="receipt-wrap">
        <c:choose>
            <c:when test="${reg.receiptStatus == 0}">
                <div class="alert alert-error no-print" style="text-align:center">
                    该挂号凭条已作废（患者已退号），请通过退费凭证查询退费信息
                </div>
            </c:when>
            <c:otherwise>
                <div class="alert alert-success no-print" style="text-align:center">
                    挂号成功！请引导患者前往 <b>${reg.deptName}</b> 候诊
                </div>
            </c:otherwise>
        </c:choose>

        <div class="receipt">
            <c:if test="${reg.receiptStatus == 0}">
                <div class="receipt-title" style="color:#b3261e">票 据 已 作 废</div>
            </c:if>
            <div class="receipt-head">
                <h2>安康诊所</h2>
                <p>挂号凭条 · REGISTRATION RECEIPT</p>
            </div>
            <div class="receipt-title">挂 号 单</div>

            <div class="receipt-row"><span>挂号单号</span><span>R${reg.id}</span></div>
            <div class="receipt-row"><span>门诊号</span><span>${reg.patientNo}</span></div>
            <div class="receipt-row"><span>病历号</span><span>${empty reg.medicalNo ? '-' : reg.medicalNo}</span></div>
            <div class="receipt-row"><span>患者姓名</span><span>${reg.patientName}</span></div>
            <div class="receipt-row"><span>身份证号</span><span>${reg.idCardMask}</span></div>
            <div class="receipt-row"><span>就诊科室</span><span>${reg.deptName}</span></div>
            <div class="receipt-row"><span>出诊医生</span><span>${reg.doctorName}（${reg.doctorTitle}）</span></div>
            <div class="receipt-row">
                <span>就诊时段</span>
                <span><fmt:formatDate value="${reg.workDate}" pattern="yyyy-MM-dd"/> ${reg.periodText}</span>
            </div>
            <div class="receipt-row"><span>挂号渠道</span><span>${reg.channelText}</span></div>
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
                请凭此凭条前往 ${reg.deptName} 候诊<br>
                本凭条可截图保存，或按 Ctrl + P 打印
            </div>
        </div>

        <div class="receipt-actions no-print">
            <a class="btn btn-primary" href="${ctx}/window/register">继续挂号</a>
            <button class="btn btn-ghost" type="button" onclick="window.print()">打印凭条</button>
            <a class="btn btn-ghost" href="${ctx}/window/registers">挂号记录</a>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
