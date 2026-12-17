<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="doctors"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>新增医生 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>新增医生</h1>
            <p>创建医生档案并同步开通医生登录账号</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/doctors">返回医生列表</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>医生档案</h2><span>必填项请准确填写</span></div>
        <div class="card-body">
            <form action="${ctx}/admin/doctor/add" method="post" class="form-grid">
                <div class="field">
                    <label>医生姓名</label>
                    <input type="text" name="name" maxlength="50" required>
                </div>
                <div class="field">
                    <label>所属科室</label>
                    <select name="deptId" required>
                        <option value="">请选择科室</option>
                        <c:forEach var="d" items="${deptList}">
                            <option value="${d.id}">${d.name}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>职称</label>
                    <input type="text" name="title" maxlength="50" placeholder="例如：主治医师">
                </div>
                <div class="field">
                    <label>挂号费（元）</label>
                    <input type="number" name="regFee" value="10.00" min="0" step="0.01" required>
                </div>
                <div class="full hint">创建医生档案后将同步创建登录账号：姓名拼音首字母 + 123456，初始密码 123456</div>
                <div class="full" style="display:flex;justify-content:flex-end;gap:10px">
                    <a class="btn btn-ghost" href="${ctx}/admin/doctors">取消</a>
                    <button class="btn btn-primary" type="submit">创建医生档案</button>
                </div>
            </form>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
