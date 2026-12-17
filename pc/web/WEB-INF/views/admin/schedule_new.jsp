<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="schedules"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>新建排班 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>新建排班</h1>
            <p>为单个医生创建某天某时段的号源，创建后立即生成号源池</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/schedules">返回排班列表</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>单次排班</h2><span>同一医生同一天同一时段只能排一次</span></div>
        <div class="card-body">
            <form action="${ctx}/admin/schedule/add" method="post" class="form-grid">
                <div class="field">
                    <label>出诊医生</label>
                    <select name="doctorId" required>
                        <option value="">请选择医生</option>
                        <c:forEach var="doctor" items="${doctorList}">
                            <option value="${doctor.id}">${doctor.name}（${doctor.deptName} · ${doctor.title}）</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>出诊日期</label>
                    <input type="date" name="workDate" id="workDate" required>
                </div>
                <div class="field">
                    <label>出诊时段</label>
                    <select name="period">
                        <option value="AM">上午</option>
                        <option value="PM">下午</option>
                    </select>
                </div>
                <div class="field">
                    <label>限号数量</label>
                    <input type="number" name="totalNum" value="20" min="1" max="200" required>
                    <div class="hint">限号上限 200，后续可在列表页加号</div>
                </div>
                <div class="full" style="display:flex;justify-content:flex-end;gap:10px">
                    <a class="btn btn-ghost" href="${ctx}/admin/schedules">取消</a>
                    <button class="btn btn-primary" type="submit">创建排班并生成号源</button>
                </div>
            </form>
        </div>
    </div>
</div>
<script>
    (function () {
        var input = document.getElementById('workDate');
        if (input && !input.value) {
            var now = new Date();
            var month = ('0' + (now.getMonth() + 1)).slice(-2);
            var day = ('0' + now.getDate()).slice(-2);
            input.value = now.getFullYear() + '-' + month + '-' + day;
        }
    })();
</script>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
