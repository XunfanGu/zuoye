<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="depts"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>新增科室 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>新增科室</h1>
            <p>科室创建后可在医生管理中指派医生</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/depts">返回科室列表</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>科室信息</h2><span>基础字典</span></div>
        <div class="card-body">
            <form action="${ctx}/admin/dept/add" method="post" class="form-grid">
                <div class="field">
                    <label>科室名称</label>
                    <input type="text" name="name" maxlength="50" placeholder="例如：中医科" required>
                </div>
                <div class="field">
                    <label>上级科室（可选）</label>
                    <select name="parentId">
                        <option value="0">无（顶级科室）</option>
                        <c:forEach var="p" items="${deptList}">
                            <option value="${p.id}">${p.level > 0 ? '└ ' : ''}${p.name}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>位置</label>
                    <input type="text" name="location" maxlength="100" placeholder="例如：门诊楼 2 层东侧">
                </div>
                <div class="full" style="display:flex;justify-content:flex-end;gap:10px">
                    <a class="btn btn-ghost" href="${ctx}/admin/depts">取消</a>
                    <button class="btn btn-primary" type="submit">创建科室</button>
                </div>
            </form>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
