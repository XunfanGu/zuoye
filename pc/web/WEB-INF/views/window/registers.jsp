<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="registers"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>今日挂号记录 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>今日挂号记录</h1>
            <p>退号请在挂号详情页办理；已叫号或已接诊记录不可退号</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/window/register">去挂号</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head">
            <h2>挂号列表</h2>
            <span>共 ${fn:length(list)} 条</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>挂号单号</th>
                        <th>患者</th>
                        <th>科室 / 医生</th>
                        <th>时段</th>
                        <th>挂号费</th>
                        <th>结算方式</th>
                        <th>渠道</th>
                        <th>状态</th>
                        <th>挂号时间</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="item" items="${list}">
                        <tr class="${item.status == 3 ? 'row-muted' : ''}">
                            <td class="num">R${item.id}</td>
                            <td>
                                <div class="strong">${item.patientName}</div>
                                <div class="hint">${item.patientNo}</div>
                            </td>
                            <td>${item.deptName} · ${item.doctorName}</td>
                            <td>${item.periodText}</td>
                            <td class="num">￥<fmt:formatNumber value="${item.regFee}" pattern="0.00"/></td>
                            <td>${item.settleTypeText}</td>
                            <td>${item.channelText}</td>
                            <td>
                                <span class="badge ${item.statusClass}">${item.statusText}</span>
                                <c:if test="${item.overQuota}">
                                    <span class="badge badge-warning">强制加号</span>
                                </c:if>
                            </td>
                            <td><fmt:formatDate value="${item.createTime}" pattern="HH:mm:ss"/></td>
                            <td>
                                <div style="display:flex;gap:6px">
                                    <a class="btn btn-ghost btn-sm"
                                       href="${ctx}/window/register/detail?regId=${item.id}">详情</a>
                                    <c:if test="${item.status == 3}">
                                        <a class="btn btn-ghost btn-sm"
                                           href="${ctx}/receipt?regId=${item.id}&type=refund">退费凭证</a>
                                    </c:if>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty list}">
                        <tr><td colspan="10" class="empty">今日暂无挂号记录</td></tr>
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
