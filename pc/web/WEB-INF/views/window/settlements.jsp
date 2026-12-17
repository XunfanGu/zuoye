<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="settlements"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>诊疗结算台 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>诊疗结算台</h1>
            <p>已接诊患者按接诊医生指定的结算方式在此办理医保报销或自费收费</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/window/registers">挂号记录</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="stats">
        <div class="stat">
            <div class="stat-label">待结算患者</div>
            <div class="stat-value">${fn:length(list)}</div>
            <div class="stat-foot">已接诊未收费</div>
        </div>
        <div class="stat">
            <div class="stat-label">医保结算</div>
            <div class="stat-value">${medicalCount}</div>
            <div class="stat-foot">需核验参保人</div>
        </div>
        <div class="stat warn">
            <div class="stat-label">自费结算</div>
            <div class="stat-value">${cashCount}</div>
            <div class="stat-foot">直接收取现金</div>
        </div>
        <div class="stat ok">
            <div class="stat-label">诊疗费合计</div>
            <div class="stat-value"><fmt:formatNumber value="${feeTotal}" pattern="0.00"/></div>
            <div class="stat-foot">单位：元，不含挂号费</div>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <h2>待结算患者</h2>
            <span>共 ${fn:length(list)} 条 · 医保患者需先预结算</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>挂号单号</th>
                        <th>就诊号</th>
                        <th>患者</th>
                        <th>科室 / 医生</th>
                        <th>病种</th>
                        <th>诊疗费</th>
                        <th>医保比例</th>
                        <th>结算方式</th>
                        <th>接诊时间</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="item" items="${list}">
                        <tr>
                            <td class="num">R${item.id}</td>
                            <td><span class="badge badge-info">${item.patientNo}</span></td>
                            <td class="strong">${item.patientName}</td>
                            <td>${item.deptName} · ${item.doctorName}</td>
                            <td>${item.diseaseName}</td>
                            <td class="num">￥<fmt:formatNumber value="${item.treatFee}" pattern="0.00"/></td>
                            <td class="num">
                                <c:choose>
                                    <c:when test="${item.settleType == 'medical'}">
                                        <fmt:formatNumber value="${item.insuranceRatio * 100}" maxFractionDigits="0"/>%
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="badge ${item.settleType == 'medical' ? 'badge-success' : (empty item.settleType ? 'badge-muted' : 'badge-info')}">${item.settleTypeText}</span></td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty item.visitTime}">
                                        <fmt:formatDate value="${item.visitTime}" pattern="HH:mm:ss"/>
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <a class="btn ${item.settleType == 'medical' ? 'btn-primary' : 'btn-ghost'} btn-sm"
                                   href="${ctx}/settle?regId=${item.id}">
                                    ${item.settleType == 'medical' ? '医保结算' : '自费结算'}
                                </a>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty list}">
                        <tr><td colspan="10" class="empty">暂无待结算记录，医生接诊登记病种后将出现在这里</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
