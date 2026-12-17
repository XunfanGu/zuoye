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
    <title>停诊待处理 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>停诊待处理</h1>
            <p>医生停诊后受影响的已挂号患者，可转诊到同科室其他号源或直接退号退费</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/doctors">返回医生列表</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head">
            <h2>待处理患者</h2>
            <span>共 ${fn:length(noticeList)} 条待通知 / 处理</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>通知编号</th>
                        <th>患者 / 联系电话</th>
                        <th>原医生 / 科室</th>
                        <th>原就诊时段</th>
                        <th>处理方式</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="n" items="${noticeList}">
                        <tr>
                            <td class="num">N${n.id}<br><span class="hint">R${n.regId}</span></td>
                            <td>
                                <div class="strong">${n.patientName}（${n.patientNo}）</div>
                                <div class="hint">
                                    <c:choose>
                                        <c:when test="${empty n.phone}">未登记手机号</c:when>
                                        <c:otherwise>
                                            <a href="tel:${n.phone}" title="点击拨打">${n.phoneMask}</a>
                                        </c:otherwise>
                                    </c:choose>
                                </div>
                            </td>
                            <td>${n.doctorName}<br><span class="hint">${n.deptName}</span></td>
                            <td>
                                <fmt:formatDate value="${n.workDate}" pattern="MM-dd"/> ${n.periodText}
                            </td>
                            <td>
                                <form action="${ctx}/admin/notice/transfer" method="post" class="inline-form"
                                      style="display:flex;gap:6px;flex-wrap:wrap;margin-bottom:8px"
                                      onsubmit="return confirm('确认将该患者转诊到所选号源？');">
                                    <input type="hidden" name="noticeId" value="${n.id}">
                                    <select name="scheduleId" required style="min-width:220px">
                                        <option value="">选择同科室可转诊号源</option>
                                        <c:forEach var="s" items="${transferSchedules}">
                                            <c:if test="${s.deptId == n.deptId && s.doctorId != n.doctorId}">
                                                <option value="${s.id}">
                                                    <fmt:formatDate value="${s.workDate}" pattern="MM-dd"/>
                                                    ${s.periodText} · ${s.doctorName}（余 ${s.remainNum}）
                                                </option>
                                            </c:if>
                                        </c:forEach>
                                    </select>
                                    <button class="btn btn-primary btn-sm" type="submit">转诊</button>
                                </form>
                                <form action="${ctx}/admin/notice/refund" method="post" class="inline-form"
                                      onsubmit="return confirm('确认对该患者执行停诊退号退费？将作废原票据并生成退费凭证。');">
                                    <input type="hidden" name="noticeId" value="${n.id}">
                                    <button class="btn btn-danger btn-sm" type="submit">停诊退号</button>
                                </form>
                                <div class="hint" style="margin-top:6px">${n.message}</div>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty noticeList}">
                        <tr><td colspan="5" class="empty">暂无停诊待处理患者</td></tr>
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
