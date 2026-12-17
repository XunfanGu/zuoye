<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="finance"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>财务统计 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>财务统计</h1>
            <p>按日汇总挂号费、诊疗结算与退费红冲流水</p>
        </div>
        <div class="actions">
            <form action="${ctx}/admin/finance" method="get" class="inline-form">
                <input type="date" name="date" value="${date}">
                <button class="btn btn-ghost" type="submit">查询</button>
            </form>
            <a class="btn btn-ghost" href="${ctx}/admin/refund-tasks">
                退款兜底任务<c:if test="${pendingTask > 0}">（${pendingTask}）</c:if>
            </a>
            <a class="btn btn-ghost" href="${ctx}/admin/recon">医保对账</a>
        </div>
    </div>

    <div class="stats">
        <div class="stat ok">
            <div class="stat-label">收入合计</div>
            <div class="stat-value"><fmt:formatNumber value="${summary.total}" pattern="0.00"/></div>
            <div class="stat-foot">${summary.recordCount} 笔流水</div>
        </div>
        <div class="stat">
            <div class="stat-label">现金收入</div>
            <div class="stat-value"><fmt:formatNumber value="${summary.cash}" pattern="0.00"/></div>
            <div class="stat-foot">挂号费 + 现金自付</div>
        </div>
        <div class="stat">
            <div class="stat-label">医保基金</div>
            <div class="stat-value"><fmt:formatNumber value="${summary.medical}" pattern="0.00"/></div>
            <div class="stat-foot">医保统筹支付</div>
        </div>
        <div class="stat">
            <div class="stat-label">个人账户</div>
            <div class="stat-value"><fmt:formatNumber value="${summary.account}" pattern="0.00"/></div>
            <div class="stat-foot">职工个人账户支付</div>
        </div>
        <div class="stat warn">
            <div class="stat-label">退费红冲</div>
            <div class="stat-value"><fmt:formatNumber value="${summary.refund}" pattern="0.00"/></div>
            <div class="stat-foot">负数流水合计</div>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <h2>流水明细</h2>
            <span>${date} · 共 ${fn:length(records)} 条</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>时间</th>
                        <th>挂号单</th>
                        <th>患者</th>
                        <th>科室 / 医生</th>
                        <th>支付方式</th>
                        <th>金额</th>
                        <th>摘要</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="r" items="${records}">
                        <tr class="${r.refund ? 'row-muted' : ''}">
                            <td><fmt:formatDate value="${r.createTime}" pattern="HH:mm:ss"/></td>
                            <td class="num">R${r.regId}</td>
                            <td class="strong">${r.patientName}</td>
                            <td>${r.deptName} · ${r.doctorName}</td>
                            <td>
                                <span class="badge ${r.payType == 'medical' ? 'badge-success' : (r.payType == 'account' ? 'badge-info' : 'badge-warning')}">
                                    ${r.payTypeText}
                                </span>
                            </td>
                            <td class="num">
                                <c:choose>
                                    <c:when test="${r.refund}">
                                        <span style="text-decoration:line-through">￥<fmt:formatNumber value="${-r.amount}" pattern="0.00"/></span>
                                    </c:when>
                                    <c:otherwise>￥<fmt:formatNumber value="${r.amount}" pattern="0.00"/></c:otherwise>
                                </c:choose>
                            </td>
                            <td>${r.remark}</td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty records}">
                        <tr><td colspan="7" class="empty">当日暂无财务流水</td></tr>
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
