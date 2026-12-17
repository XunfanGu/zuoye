<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="depts"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>科室管理 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>科室管理</h1>
            <p>维护门诊科室，科室是医生、排班与病种目录的基础</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/admin/depts/new">新增科室</a>
            <a class="btn btn-ghost" href="${ctx}/admin/doctors">医生管理</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>科室列表</h2><span>共 ${fn:length(deptList)} 个</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>编号</th>
                        <th>科室名称（层级）</th>
                        <th>上级科室</th>
                        <th>位置</th>
                        <th>在岗医生</th>
                        <th>状态</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="d" items="${deptList}">
                        <tr class="${d.status == 1 ? '' : 'row-muted'}">
                            <td class="num">${d.id}</td>
                            <td class="strong" style="padding-left:${d.level * 18 + 12}px">
                                ${d.level > 0 ? '└ ' : ''}${d.name}
                            </td>
                            <td>${empty d.parentName ? '-' : d.parentName}</td>
                            <td>${empty d.location ? '-' : d.location}</td>
                            <td class="num">${d.doctorCount}</td>
                            <td><span class="badge ${d.status == 1 ? 'badge-success' : 'badge-muted'}">${d.statusText}</span></td>
                            <td>
                                <div style="display:flex;gap:6px">
                                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/doctors">查看医生</a>
                                    <form action="${ctx}/admin/dept/toggle" method="post" class="inline-form"
                                          onsubmit="return confirm('确认${d.status == 1 ? '停用' : '启用'}科室【${d.name}】？');">
                                        <input type="hidden" name="id" value="${d.id}">
                                        <button class="btn ${d.status == 1 ? 'btn-ghost' : 'btn-primary'} btn-sm" type="submit">
                                            ${d.status == 1 ? '停用' : '启用'}
                                        </button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty deptList}">
                        <tr><td colspan="7" class="empty">暂无科室</td></tr>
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
