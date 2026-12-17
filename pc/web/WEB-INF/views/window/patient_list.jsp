<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="patients"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>患者档案 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>患者档案</h1>
            <p>最近建档患者，可用于核对门诊号与病历号</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/window/patient">新建档案</a>
            <a class="btn btn-ghost" href="${ctx}/window/patient/manage">档案维护</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>最近建档</h2><span>最新 ${fn:length(recentList)} 条</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>门诊号</th>
                        <th>病历号</th>
                        <th>姓名</th>
                        <th>身份证（脱敏）</th>
                        <th>手机（脱敏）</th>
                        <th>类型</th>
                        <th>建档时间</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="p" items="${recentList}">
                        <tr>
                            <td><span class="badge badge-info">${p.patientNo}</span></td>
                            <td class="num">${empty p.medicalNo ? '-' : p.medicalNo}</td>
                            <td class="strong">${p.name}</td>
                            <td class="num">${p.idCardMask}</td>
                            <td>${p.phoneMask}</td>
                            <td>
                                <span class="badge ${p.tempArchive ? 'badge-warning' : 'badge-muted'}">
                                    ${p.tempArchive ? '无证件临时档案' : '正常'}
                                </span>
                            </td>
                            <td><fmt:formatDate value="${p.createTime}" pattern="MM-dd HH:mm"/></td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty recentList}">
                        <tr><td colspan="7" class="empty">暂无建档记录</td></tr>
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
