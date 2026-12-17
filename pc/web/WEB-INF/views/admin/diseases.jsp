<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="diseases"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>病种目录 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>病种目录</h1>
            <p>维护病种、诊疗费与医保目录对照，医生接诊选择病种后可直接医保结算</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/admin/diseases/new">新增病种</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head"><h2>病种列表</h2><span>共 ${fn:length(diseaseList)} 条</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>病种</th>
                        <th>科室</th>
                        <th>诊疗费</th>
                        <th>医保比例</th>
                        <th>医保编码</th>
                        <th>类别 / 先行自付</th>
                        <th>状态</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="d" items="${diseaseList}">
                        <tr class="${d.status == 1 ? '' : 'row-muted'}">
                            <td class="strong">${d.name}</td>
                            <td>${d.deptName}</td>
                            <td class="num">￥<fmt:formatNumber value="${d.treatFee}" pattern="0.00"/></td>
                            <td class="num">${d.ratioText}</td>
                            <td class="num">${empty d.miItemCode ? '未对照' : d.miItemCode}</td>
                            <td>
                                <c:choose>
                                    <c:when test="${empty d.miCategory}"><span class="badge badge-muted">未对照</span></c:when>
                                    <c:otherwise>
                                        <span class="badge ${d.miCategory == '甲' ? 'badge-success' : 'badge-warning'}">${d.miCategory}类</span>
                                        <span class="hint"><fmt:formatNumber value="${d.miSelfRatio * 100}" maxFractionDigits="0"/>%</span>
                                    </c:otherwise>
                                </c:choose>
                            </td>
                            <td><span class="badge ${d.status == 1 ? 'badge-success' : 'badge-muted'}">${d.status == 1 ? '启用' : '停用'}</span></td>
                            <td>
                                <div style="display:flex;gap:6px">
                                    <a class="btn btn-ghost btn-sm" href="${ctx}/admin/diseases/edit?id=${d.id}">编辑</a>
                                    <form action="${ctx}/admin/disease/toggle" method="post"
                                          onsubmit="return confirm('确认${d.status == 1 ? '停用' : '启用'}该病种？');">
                                        <input type="hidden" name="id" value="${d.id}">
                                        <button class="btn btn-ghost btn-sm" type="submit">${d.status == 1 ? '停用' : '启用'}</button>
                                    </form>
                                </div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty diseaseList}">
                        <tr><td colspan="8" class="empty">暂无病种目录</td></tr>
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
