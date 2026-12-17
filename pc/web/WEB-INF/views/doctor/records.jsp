<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="doctor"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>今日就诊记录 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="doctor">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>今日就诊记录</h1>
            <p>${doctor.name}（${doctor.title}）· ${doctor.deptName} ｜ 已接诊与已退号记录</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/doctor/index">返回工作台</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head">
            <h2>就诊记录</h2>
            <span>共 ${fn:length(recordList)} 条</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>挂号单号</th>
                        <th>患者</th>
                        <th>病种</th>
                        <th>诊断与医嘱</th>
                        <th>状态</th>
                        <th>结算状态</th>
                        <th>接诊时间</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="item" items="${recordList}">
                        <tr class="${item.status == 3 ? 'row-muted' : ''}">
                            <td class="num">R${item.id}</td>
                            <td>
                                <span class="strong">${item.patientName}</span>
                                <span class="hint">${item.patientNo}</span>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty item.diseaseName}">
                                        <span class="strong">${item.diseaseName}</span>
                                    </c:when>
                                    <c:otherwise><span class="hint">—</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty item.diagnosis}">
                                        <span class="diagnosis" title="${item.diagnosis}">${item.diagnosis}</span>
                                    </c:when>
                                    <c:otherwise><span class="hint">未填写</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="badge ${item.statusClass}">${item.statusText}</span></td>
                            <td>
                                <c:choose>
                                    <c:when test="${item.status == 2}">
                                        <span class="badge ${item.settleStatusClass}">${item.settleStatusText}</span>
                                    </c:when>
                                    <c:otherwise><span class="hint">—</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${not empty item.visitTime}">
                                        <fmt:formatDate value="${item.visitTime}" pattern="HH:mm:ss"/>
                                    </c:when>
                                    <c:otherwise>—</c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <c:choose>
                                    <c:when test="${item.status == 2 && item.settleStatus == 0}">
                                        <a class="btn btn-primary btn-sm" href="${ctx}/settle?regId=${item.id}">前往结算</a>
                                    </c:when>
                                    <c:when test="${item.status == 2}">
                                        <a class="btn btn-ghost btn-sm" href="${ctx}/settle/result?regId=${item.id}">查看结算单</a>
                                    </c:when>
                                    <c:otherwise>
                                        <span class="badge badge-muted">已退号</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty recordList}">
                        <tr><td colspan="8" class="empty">今日暂无就诊记录</td></tr>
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
