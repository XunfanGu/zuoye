<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="users"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>新增账号 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>新增账号</h1>
            <p>初始密码可在账号列表重置</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/users">返回账号列表</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>账号信息</h2><span>医生账号请通过新增医生档案创建</span></div>
        <div class="card-body">
            <form action="${ctx}/admin/user/add" method="post" class="form-grid">
                <div class="field">
                    <label>姓名</label>
                    <input type="text" name="realName" maxlength="50" required>
                </div>
                <div class="field">
                    <label>角色</label>
                    <select name="role" id="userRole" required>
                        <option value="window">收费员</option>
                        <option value="admin">管理员</option>
                    </select>
                </div>
                <div class="field" id="adminUsernameField" style="display:none">
                    <label>管理员登录账号</label>
                    <input type="text" name="username" maxlength="50">
                </div>
                <div class="field" id="adminPasswordField" style="display:none">
                    <label>初始密码</label>
                    <input type="text" name="password" minlength="6" maxlength="50" value="123456">
                </div>
                <div class="full hint" id="accountHint"></div>
                <div class="full" style="display:flex;justify-content:flex-end;gap:10px">
                    <a class="btn btn-ghost" href="${ctx}/admin/users">取消</a>
                    <button class="btn btn-primary" type="submit">创建账号</button>
                </div>
            </form>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
<script>
(function () {
    var role = document.getElementById('userRole');
    function sync() {
        var value = role.value;
        document.getElementById('adminUsernameField').style.display = value === 'admin' ? '' : 'none';
        document.getElementById('adminPasswordField').style.display = value === 'admin' ? '' : 'none';
        var hint = document.getElementById('accountHint');
        if (value === 'window') {
            hint.textContent = '收费员账号自动生成：window + 三位随机数字，初始密码 123456';
        } else {
            hint.textContent = '管理员账号请手动填写登录账号，初始密码默认 123456';
        }
    }
    role.addEventListener('change', sync);
    sync();
})();
</script>
</body>
</html>
