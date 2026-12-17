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
    <title>排班周期规则 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>排班周期规则</h1>
            <p>按星期自动生成医生未来号源，重复日期与时段自动跳过</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/admin/schedule/rules/new">新建规则</a>
            <form action="${ctx}/admin/rule/generate-all" method="post" class="inline-form"
                  onsubmit="return confirm('将执行全部启用规则并补齐未来排班，确认继续？');">
                <button class="btn btn-ghost" type="submit">执行全部启用规则</button>
            </form>
            <a class="btn btn-ghost" href="${ctx}/admin/schedules">返回排班列表</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>规则列表</h2><span>共 ${fn:length(ruleList)} 条</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>医生 / 科室</th>
                        <th>星期</th>
                        <th>时段</th>
                        <th>日期范围</th>
                        <th>限号</th>
                        <th>状态</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="rule" items="${ruleList}">
                        <tr class="${rule.status == 1 ? '' : 'row-muted'}">
                            <td>
                                <div class="strong">${rule.doctorName}</div>
                                <div class="hint">${rule.deptName}</div>
                            </td>
                            <td>${rule.weekdayText}</td>
                            <td>${rule.periodText}</td>
                            <td class="num">
                                <fmt:formatDate value="${rule.startDate}" pattern="MM-dd"/>
                                ~
                                <fmt:formatDate value="${rule.endDate}" pattern="MM-dd"/>
                            </td>
                            <td class="num">${rule.totalNum}</td>
                            <td>
                                <span class="badge ${rule.status == 1 ? 'badge-success' : 'badge-muted'}">
                                    ${rule.statusText}
                                </span>
                            </td>
                            <td>
                                <div style="display:flex;gap:6px;flex-wrap:wrap">
                                    <form action="${ctx}/admin/rule/generate" method="post" class="inline-form">
                                        <input type="hidden" name="id" value="${rule.id}">
                                        <button class="btn btn-ghost btn-sm" type="submit">生成号源</button>
                                    </form>
                                    <form action="${ctx}/admin/rule/toggle" method="post" class="inline-form"
                                          onsubmit="return confirm('确认${rule.status == 1 ? '停用' : '启用'}该周期规则？');">
                                        <input type="hidden" name="id" value="${rule.id}">
                                        <button class="btn btn-ghost btn-sm" type="submit">
                                            ${rule.status == 1 ? '停用' : '启用'}
                                        </button>
                                    </form>
                                    <form action="${ctx}/admin/rule/delete" method="post" class="inline-form"
                                          onsubmit="return confirm('删除规则不会删除已生成的排班，确认删除？');">
                                        <input type="hidden" name="id" value="${rule.id}">
                                        <button class="btn btn-danger btn-sm" type="submit">删除</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty ruleList}">
                        <tr><td colspan="7" class="empty">暂无周期规则</td></tr>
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
