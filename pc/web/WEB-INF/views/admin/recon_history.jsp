<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="recon"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>对账记录 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>对账记录</h1>
            <p>归档的医保对账结果，按对账日期倒序展示</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/recon">返回对账台</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>历史对账</h2><span>共 ${fn:length(history)} 条</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>对账日期</th>
                        <th>交易笔数</th>
                        <th>交易金额</th>
                        <th>基金支付</th>
                        <th>状态</th>
                        <th>操作人</th>
                        <th>对账时间</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="r" items="${history}">
                        <tr>
                            <td><fmt:formatDate value="${r.reconDate}" pattern="yyyy-MM-dd"/></td>
                            <td class="num">${r.tradeCount}</td>
                            <td class="num">￥<fmt:formatNumber value="${r.tradeAmount}" pattern="0.00"/></td>
                            <td class="num">￥<fmt:formatNumber value="${r.fundAmount}" pattern="0.00"/></td>
                            <td><span class="badge ${r.status == '平' ? 'badge-success' : 'badge-warning'}">${r.status}</span></td>
                            <td>${r.operatorName}</td>
                            <td><fmt:formatDate value="${r.createTime}" pattern="MM-dd HH:mm:ss"/></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty history}">
                        <tr><td colspan="7" class="empty">暂无对账记录</td></tr>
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
