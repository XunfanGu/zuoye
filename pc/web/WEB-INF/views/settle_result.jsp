<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="settlements"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>结算单 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>结算单 <span class="badge ${settlement.refundStatus == 1 ? 'badge-muted' : 'badge-success'}">${settlement.refundStatus == 1 ? '已退费' : '已结算'}</span></h1>
            <p>${settlement.payType == 'medical' ? '医保结算单，金额以医保平台返回为准' : '自费结算单'}</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/settle?regId=${reg.id}">返回结算概览</a>
            <c:choose>
                <c:when test="${sessionScope.loginUser.role == 'doctor'}">
                    <a class="btn btn-ghost" href="${ctx}/doctor/index">返回医生工作台</a>
                </c:when>
                <c:otherwise>
                    <a class="btn btn-ghost" href="${ctx}/window/settlements">返回结算台</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <c:if test="${settlement.refundStatus == 1}">
        <div class="alert alert-error">该结算单已完成医保退费冲正，费用已冲销。</div>
    </c:if>

    <div class="money-grid">
        <c:if test="${settlement.payType == 'medical'}">
            <div class="money-box accent">
                <div class="label">医保基金支付</div>
                <div class="value">￥<fmt:formatNumber value="${settlement.insuranceAmount}" pattern="0.00"/></div>
            </div>
            <div class="money-box">
                <div class="label">个人账户支付</div>
                <div class="value">￥<fmt:formatNumber value="${settlement.accountPay}" pattern="0.00"/></div>
            </div>
        </c:if>
        <div class="money-box ${settlement.payType == 'medical' ? '' : 'accent'}">
            <div class="label">现金自付</div>
            <div class="value">￥<fmt:formatNumber value="${settlement.cashPay}" pattern="0.00"/></div>
        </div>
        <div class="money-box">
            <div class="label">个人负担合计</div>
            <div class="value">￥<fmt:formatNumber value="${settlement.selfAmount}" pattern="0.00"/></div>
        </div>
    </div>

    <div class="receipt" style="margin:0 auto">
        <div class="receipt-head">
            <h2>结算单</h2>
            <p>MEDICAL SETTLEMENT</p>
        </div>
        <div class="receipt-row"><span>患者</span><span>${reg.patientName}</span></div>
        <div class="receipt-row"><span>病种</span><span>${settlement.diseaseName}</span></div>
        <c:if test="${not empty reg.diagnosis}">
            <div class="receipt-row"><span>诊断</span><span>${reg.diagnosis}</span></div>
        </c:if>
        <div class="receipt-row"><span>诊疗费</span><span>￥<fmt:formatNumber value="${settlement.treatFee}" pattern="0.00"/></span></div>
        <div class="receipt-row"><span>医保比例</span><span>${settlement.ratioText}</span></div>
        <c:if test="${not empty settlement.tradeNo}">
            <div class="receipt-row"><span>医保结算单号</span><span class="num">${settlement.tradeNo}</span></div>
        </c:if>
        <div class="receipt-dashed"></div>
        <div class="receipt-row receipt-total">
            <span>结算方式</span>
            <span>${settlement.payTypeText}</span>
        </div>
        <div class="receipt-foot">
            操作人：${settlement.operatorName}<br>
            <fmt:formatDate value="${settlement.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/>
            <c:if test="${settlement.refundStatus == 1}">
                <br>退费时间：<fmt:formatDate value="${settlement.refundTime}" pattern="yyyy-MM-dd HH:mm:ss"/>
            </c:if>
        </div>
    </div>

    <c:if test="${settlement.refundStatus == 0 && settlement.payType == 'medical'}">
        <form action="${ctx}/settle/refund" method="post" style="margin-top:16px"
              data-perm="settle.refund"
              onsubmit="return confirm('医保退费将向医保平台发起冲正，并冲销基金/账户/现金，确认退费？');">
            <input type="hidden" name="regId" value="${reg.id}">
            <button class="btn btn-danger btn-block" type="submit">医保退费冲正</button>
        </form>
    </c:if>
    <button class="btn btn-ghost btn-block" style="margin-top:16px" type="button"
            onclick="window.print()">打印结算单</button>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
