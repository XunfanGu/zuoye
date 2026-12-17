<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="registers"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>退费凭证 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="receipt-wrap">
        <div class="alert alert-error no-print" style="text-align:center">
            原挂号凭条已作废，以下为退费凭证，请交患者留存
        </div>

        <div class="receipt">
            <div class="receipt-head">
                <h2>安康诊所</h2>
                <p>退费凭证 · REFUND RECEIPT</p>
            </div>
            <div class="receipt-title">退 费 凭 证</div>

            <div class="receipt-row"><span>原挂号单号</span><span>R${reg.id}</span></div>
            <div class="receipt-row"><span>门诊号</span><span>${reg.patientNo}</span></div>
            <div class="receipt-row"><span>病历号</span><span>${empty reg.medicalNo ? '-' : reg.medicalNo}</span></div>
            <div class="receipt-row"><span>患者姓名</span><span>${reg.patientName}</span></div>
            <div class="receipt-row"><span>身份证号</span><span>${reg.idCardMask}</span></div>
            <div class="receipt-row"><span>就诊科室</span><span>${reg.deptName}</span></div>
            <div class="receipt-row"><span>出诊医生</span><span>${reg.doctorName}</span></div>
            <div class="receipt-row">
                <span>就诊时段</span>
                <span><fmt:formatDate value="${reg.workDate}" pattern="yyyy-MM-dd"/> ${reg.periodText}</span>
            </div>

            <div class="receipt-dashed"></div>

            <div class="receipt-row"><span>退号原因</span><span>${empty reg.refundReason ? '-' : reg.refundReason}</span></div>
            <div class="receipt-row">
                <span>退费时间</span>
                <span>
                    <c:choose>
                        <c:when test="${not empty reg.refundTime}">
                            <fmt:formatDate value="${reg.refundTime}" pattern="yyyy-MM-dd HH:mm:ss"/>
                        </c:when>
                        <c:otherwise>-</c:otherwise>
                    </c:choose>
                </span>
            </div>
            <div class="receipt-row"><span>操作人</span><span>${empty reg.refundOperator ? '-' : reg.refundOperator}</span></div>
            <div class="receipt-row"><span>原票据状态</span>
                <span>${reg.receiptStatus == 0 ? '已作废' : '有效'}</span>
            </div>
            <div class="receipt-row receipt-total">
                <span>退还挂号费（现金）</span>
                <span>￥<fmt:formatNumber value="${fee}" pattern="0.00"/></span>
            </div>

            <div class="receipt-foot">
                退费已按原支付方式红冲，财务流水留存审计<br>
                本凭证可截图保存，或按 Ctrl + P 打印
            </div>
        </div>

        <div class="receipt-actions no-print">
            <a class="btn btn-primary" href="${ctx}/window/registers">返回挂号记录</a>
            <button class="btn btn-ghost" type="button" onclick="window.print()">打印退费凭证</button>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
