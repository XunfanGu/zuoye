<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="schedules"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>新建排班规则 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>新建排班规则</h1>
            <p>按星期自动生成医生未来号源，保存后立即执行一次</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/schedule/rules">返回规则列表</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>周期规则</h2><span>开始日期不得早于今天</span></div>
        <div class="card-body">
            <form action="${ctx}/admin/rule/add" method="post" class="form-grid">
                <div class="field">
                    <label>出诊医生</label>
                    <select name="doctorId" required>
                        <option value="">请选择在岗医生</option>
                        <c:forEach var="doctor" items="${doctorList}">
                            <option value="${doctor.id}">${doctor.name}（${doctor.deptName} · ${doctor.title}）</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>规则开始日期</label>
                    <input type="date" name="startDate" value="${today}" min="${today}" required>
                </div>
                <div class="field">
                    <label>规则结束日期</label>
                    <input type="date" name="endDate" value="${defaultEndDate}" min="${today}" required>
                </div>
                <div class="field">
                    <label>出诊时段</label>
                    <select name="period">
                        <option value="ALL">上午+下午</option>
                        <option value="AM">上午</option>
                        <option value="PM">下午</option>
                    </select>
                </div>
                <div class="field">
                    <label>限号数量</label>
                    <input type="number" name="totalNum" value="20" min="1" max="200" required>
                </div>
                <div class="field full">
                    <label>生效星期</label>
                    <div style="display:flex;gap:14px;flex-wrap:wrap;padding:6px 0">
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="1" checked> 周一
                        </label>
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="2" checked> 周二
                        </label>
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="3" checked> 周三
                        </label>
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="4" checked> 周四
                        </label>
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="5" checked> 周五
                        </label>
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="6"> 周六
                        </label>
                        <label style="display:inline-flex;align-items:center;gap:5px;font-size:13px">
                            <input type="checkbox" name="weekdays" value="7"> 周日
                        </label>
                    </div>
                    <div class="hint">生成时不会覆盖已有排班，重复日期与时段自动跳过；日期跨度不超过 366 天</div>
                </div>
                <div class="full" style="display:flex;justify-content:flex-end;gap:10px">
                    <a class="btn btn-ghost" href="${ctx}/admin/schedule/rules">取消</a>
                    <button class="btn btn-primary" type="submit">保存规则并自动生成排班</button>
                </div>
            </form>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
