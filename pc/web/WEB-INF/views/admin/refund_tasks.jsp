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
    <title>退款兜底任务 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>退款兜底任务</h1>
            <p>挂号或退费事务异常时自动登记，人工核实并完成退款后在此标记</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/finance">返回财务统计</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head">
            <h2>待处理任务</h2>
            <span>共 ${fn:length(pendingTasks)} 条</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>任务编号</th>
                        <th>类型</th>
                        <th>关联挂号单</th>
                        <th>金额</th>
                        <th>异常原因</th>
                        <th>登记时间</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="t" items="${pendingTasks}">
                        <tr>
                            <td class="num">T${t.id}</td>
                            <td><span class="badge badge-warning">${t.taskTypeText}</span></td>
                            <td class="num"><c:choose><c:when test="${empty t.regId}">-</c:when><c:otherwise>R${t.regId}</c:otherwise></c:choose></td>
                            <td class="num">￥<fmt:formatNumber value="${t.amount}" pattern="0.00"/></td>
                            <td>${empty t.reason ? '-' : t.reason}</td>
                            <td><fmt:formatDate value="${t.createTime}" pattern="MM-dd HH:mm"/></td>
                            <td>
                                <form action="${ctx}/admin/refund-task/process" method="post" class="inline-form"
                                      onsubmit="return confirm('确认该退款兜底任务已人工核实并处理完成？');">
                                    <input type="hidden" name="id" value="${t.id}">
                                    <button class="btn btn-primary btn-sm" type="submit">标记已处理</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty pendingTasks}">
                        <tr><td colspan="7" class="empty">暂无退款兜底任务</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
            <div class="hint" style="padding:12px 20px">
                请核对支付渠道后人工完成退款，再标记处理完成。
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
