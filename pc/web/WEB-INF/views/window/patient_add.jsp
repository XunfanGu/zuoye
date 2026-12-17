<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="patient"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>患者建档 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>患者建档</h1>
            <p>保存后自动生成 P0001 格式就诊号；身份证号由数据库唯一约束防重</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/window/patients">患者档案列表</a>
            <a class="btn btn-ghost" href="${ctx}/window/patient/manage">档案维护</a>
            <a class="btn btn-primary" href="${ctx}/window/register">去挂号</a>
        </div>
    </div>

    <c:if test="${not empty msg}">
        <div class="alert ${msgType == 'success' ? 'alert-success' : 'alert-error'}">${msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>新建患者档案</h2><span>窗口端专属功能</span></div>
        <div class="card-body">
            <form action="${ctx}/patient/add" method="post" class="form-grid">
                <div class="field">
                    <label>患者姓名<span class="req">*</span></label>
                    <input type="text" name="name" value="${param.name}" maxlength="30" placeholder="请输入真实姓名" required>
                </div>
                <div class="field full">
                    <label class="radio-card" style="display:inline-flex;align-items:center;gap:8px;width:auto">
                        <input type="checkbox" name="noIdCard" value="1" id="noIdCard"
                               ${param.noIdCard == '1' ? 'checked' : ''}>
                        <span>无证件建档（新生儿 / 无身份证件患者）</span>
                    </label>
                    <div class="hint">勾选后可不填身份证号，系统自动生成临时编号，并保留后续补录证件入口</div>
                </div>
                <div class="field">
                    <label>身份证号<span class="req" id="idCardReq">*</span></label>
                    <input type="text" name="idCard" id="idCardInput" value="${param.idCard}"
                           maxlength="18" placeholder="15 位或 18 位身份证号">
                    <div class="hint">请核对证件号码，建档后将用于挂号与医保身份核验</div>
                </div>
                <div class="field">
                    <label>手机号</label>
                    <input type="text" name="phone" value="${param.phone}" maxlength="11" placeholder="选填">
                </div>
                <div class="field">
                    <label>性别<span class="req">*</span></label>
                    <div class="radio-group">
                        <label class="radio-card">
                            <input type="radio" name="gender" value="男" ${param.gender == '男' ? 'checked' : ''}>
                            <span>男</span>
                        </label>
                        <label class="radio-card">
                            <input type="radio" name="gender" value="女" ${param.gender == '女' ? 'checked' : ''}>
                            <span>女</span>
                        </label>
                    </div>
                </div>
                <div class="full" style="display:flex;justify-content:flex-end">
                    <button class="btn btn-primary" type="submit">保存并生成就诊号</button>
                </div>
            </form>
        </div>
    </div>
</div>
<script>
    (function () {
        var noIdCard = document.getElementById('noIdCard');
        var input = document.getElementById('idCardInput');
        var req = document.getElementById('idCardReq');
        if (!noIdCard || !input) {
            return;
        }
        function sync() {
            if (noIdCard.checked) {
                input.value = '';
                input.disabled = true;
                input.required = false;
                if (req) { req.style.display = 'none'; }
            } else {
                input.disabled = false;
                input.required = true;
                if (req) { req.style.display = ''; }
            }
        }
        noIdCard.addEventListener('change', sync);
        sync();
    })();
</script>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
