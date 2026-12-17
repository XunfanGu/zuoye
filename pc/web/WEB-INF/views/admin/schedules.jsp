<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="schedules"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>排班管理 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>排班管理</h1>
            <p>今日及未来排班号源，未产生挂号的排班可取消</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/admin/schedules/new">新建排班</a>
            <a class="btn btn-ghost" href="${ctx}/admin/schedule/rules">周期规则</a>
            <a class="btn btn-ghost" href="${ctx}/admin/doctors">医生管理</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>今日及未来排班</h2><span>共 ${fn:length(scheduleList)} 条</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>日期</th>
                        <th>时段</th>
                        <th>科室</th>
                        <th>医生</th>
                        <th>已用 / 总号</th>
                        <th>剩余</th>
                        <th>状态</th>
                        <th>加号 / 取消</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="s" items="${scheduleList}">
                        <tr>
                            <td class="num"><fmt:formatDate value="${s.workDate}" pattern="yyyy-MM-dd"/></td>
                            <td>${s.periodText}</td>
                            <td>${s.deptName}</td>
                            <td class="strong">${s.doctorName}</td>
                            <td class="num">${s.totalNum - s.remainNum} / ${s.totalNum}</td>
                            <td class="num">${s.remainNum}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${s.remainNum == 0}"><span class="badge badge-danger">号满</span></c:when>
                                    <c:when test="${s.remainNum <= 3}"><span class="badge badge-warning">紧张</span></c:when>
                                    <c:otherwise><span class="badge badge-success">可挂号</span></c:otherwise>
                                </c:choose>
                            </td>
                            <td>
                                <div style="display:flex;gap:6px;align-items:center">
                                    <form action="${ctx}/admin/schedule/quota" method="post" class="inline-form">
                                        <input type="hidden" name="id" value="${s.id}">
                                        <input type="number" name="addNum" value="5" min="1" max="100" style="width:64px">
                                        <button class="btn btn-ghost btn-sm" type="submit">加号</button>
                                    </form>
                                    <form action="${ctx}/admin/schedule/cancel" method="post"
                                          onsubmit="return confirm('仅未产生挂号的排班可取消，确认取消？');">
                                        <input type="hidden" name="id" value="${s.id}">
                                        <button class="btn btn-ghost btn-sm" type="submit">取消</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty scheduleList}">
                        <tr><td colspan="8" class="empty">暂无排班数据</td></tr>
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
