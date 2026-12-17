<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="doctors"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>医生管理 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>医生管理</h1>
            <p>维护医生档案与出诊状态，医生账号在“账号管理”中开通</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/admin/doctors/new">新增医生</a>
            <a class="btn btn-ghost" href="${ctx}/admin/notices">
                停诊待处理<c:if test="${pendingNotice > 0}">（${pendingNotice}）</c:if>
            </a>
            <a class="btn btn-ghost" href="${ctx}/admin/depts">科室管理</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>医生列表</h2><span>共 ${fn:length(doctorList)} 人</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>编号</th>
                        <th>姓名</th>
                        <th>科室</th>
                        <th>职称</th>
                        <th>挂号费</th>
                        <th>状态</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="doc" items="${doctorList}">
                        <tr class="${doc.status == 1 ? '' : 'row-muted'}">
                            <td class="num">${doc.id}</td>
                            <td class="strong">${doc.name}</td>
                            <td>${doc.deptName}</td>
                            <td>${empty doc.title ? '-' : doc.title}</td>
                            <td class="num">￥<fmt:formatNumber value="${doc.regFee}" pattern="0.00"/></td>
                            <td><span class="badge ${doc.status == 1 ? 'badge-success' : 'badge-muted'}">${doc.statusText}</span></td>
                            <td>
                                <form action="${ctx}/admin/doctor/toggle" method="post" class="inline-form"
                                      onsubmit="return confirm('确认${doc.status == 1 ? '停诊' : '恢复在岗'}该医生？');">
                                    <input type="hidden" name="id" value="${doc.id}">
                                    <button class="btn ${doc.status == 1 ? 'btn-ghost' : 'btn-primary'} btn-sm" type="submit">
                                        ${doc.status == 1 ? '停诊' : '恢复在岗'}
                                    </button>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty doctorList}">
                        <tr><td colspan="7" class="empty">暂无医生档案</td></tr>
                    </c:if>
                    </tbody>
                </table>
            </div>
            <div class="hint" style="padding:12px 20px">
                停诊会自动生成已挂号患者的待通知记录，转诊与退号请到“停诊待处理”页面办理。
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
