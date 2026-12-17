<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="users"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>账号管理 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>账号管理</h1>
            <p>收费员账号自动生成，管理员账号手动填写；医生账号在新增医生档案时自动创建</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/admin/users/new">新增账号</a>
            <a class="btn btn-ghost" href="${ctx}/admin/doctors">医生管理</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>账号列表</h2><span>共 ${fn:length(userList)} 个</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>账号</th>
                        <th>姓名</th>
                        <th>角色</th>
                        <th>关联医生</th>
                        <th>状态</th>
                        <th>重置密码</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="u" items="${userList}">
                        <tr class="${u.status == 1 ? '' : 'row-muted'}">
                            <td class="num">${u.username}</td>
                            <td class="strong">${u.realName}</td>
                            <td>
                                <span class="badge ${u.role == 'admin' ? 'badge-info' : (u.role == 'window' ? 'badge-warning' : 'badge-success')}">
                                    ${u.roleText}
                                </span>
                            </td>
                            <td>${empty u.doctorName ? '-' : u.doctorName}</td>
                            <td><span class="badge ${u.status == 1 ? 'badge-success' : 'badge-muted'}">${u.statusText}</span></td>
                            <td>
                                <form action="${ctx}/admin/user/reset" method="post" class="inline-form"
                                      data-perm="admin.user"
                                      onsubmit="return confirm('确认重置该账号密码？');">
                                    <input type="hidden" name="id" value="${u.id}">
                                    <input type="text" name="password" value="123456" minlength="6" style="width:96px">
                                    <button class="btn btn-ghost btn-sm" type="submit">重置</button>
                                </form>
                            </td>
                            <td>
                                <form action="${ctx}/admin/user/toggle" method="post"
                                      data-perm="admin.user"
                                      onsubmit="return confirm('确认${u.status == 1 ? '停用' : '启用'}该账号？');">
                                    <input type="hidden" name="id" value="${u.id}">
                                    <button class="btn btn-ghost btn-sm" type="submit">${u.status == 1 ? '停用' : '启用'}</button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty userList}">
                        <tr><td colspan="7" class="empty">暂无账号</td></tr>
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
