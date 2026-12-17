<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="doctor"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>医生工作台 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="doctor">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>医生工作台</h1>
            <p>${doctor.name}（${doctor.title}）· ${doctor.deptName} ｜ 今日候诊 ${waitingCount} 人，按挂号顺序叫号就诊</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/doctor/records">今日就诊记录（${fn:length(recordList)}）</a>
            <a class="btn btn-ghost" href="${ctx}/doctor/index">刷新队列</a>
            <c:choose>
                <c:when test="${not empty current}">
                    <a class="btn btn-primary" href="${ctx}/doctor/consult?regId=${current.id}">进入接诊台</a>
                </c:when>
                <c:when test="${waitingCount > 0}">
                    <form action="${ctx}/doctor/call" method="post">
                        <button class="btn btn-primary" type="submit">叫下一位患者</button>
                    </form>
                </c:when>
                <c:otherwise>
                    <button class="btn btn-primary" type="button" disabled>暂无候诊患者</button>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="stats">
        <div class="stat warn">
            <div class="stat-label">候诊人数</div>
            <div class="stat-value">${waitingCount}</div>
            <div class="stat-foot">按挂号时间排队</div>
        </div>
        <div class="stat">
            <div class="stat-label">就诊中</div>
            <div class="stat-value">${calledCount}</div>
            <div class="stat-foot">已完成叫号</div>
        </div>
        <div class="stat ok">
            <div class="stat-label">今日已接诊</div>
            <div class="stat-value">${visitedCount}</div>
            <div class="stat-foot">已登记病种与诊断</div>
        </div>
        <div class="stat">
            <div class="stat-label">待结算</div>
            <div class="stat-value">${pendingSettle}</div>
            <div class="stat-foot">已接诊、未结算</div>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <h2>当前就诊</h2>
            <span>${empty current ? '等待叫号' : 'IN CONSULTATION'}</span>
        </div>
        <div class="card-body">
            <c:choose>
                <c:when test="${empty current}">
                    <div class="empty">
                        <div class="icon">—</div>
                        暂无就诊中患者，请从候诊队列叫号
                    </div>
                    <c:if test="${waitingCount > 0}">
                        <form action="${ctx}/doctor/call" method="post" style="text-align:center;margin-top:16px">
                            <button class="btn btn-primary" type="submit">叫下一位患者</button>
                        </form>
                    </c:if>
                </c:when>
                <c:otherwise>
                    <div class="patient-card">
                        <div class="patient-avatar">${fn:substring(current.patientName, 0, 1)}</div>
                        <div style="flex:1">
                            <div class="p-name">${current.patientName} <span class="badge badge-info">${current.patientNo}</span></div>
                            <div class="p-meta">
                                挂号单 R${current.id} ｜ 电话 ${current.phoneMask}
                                ｜ ${current.periodText} ｜ 挂号 <fmt:formatDate value="${current.createTime}" pattern="HH:mm"/>
                                ｜ 叫号 <fmt:formatDate value="${current.callTime}" pattern="HH:mm"/>
                            </div>
                        </div>
                        <div class="p-tag">就诊中</div>
                    </div>
                    <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:16px">
                        <form action="${ctx}/doctor/cancel" method="post"
                              onsubmit="return confirm('取消叫号后患者将回到候诊队列，确认取消？');">
                            <input type="hidden" name="regId" value="${current.id}">
                            <button class="btn btn-ghost" type="submit">取消叫号</button>
                        </form>
                        <a class="btn btn-primary" href="${ctx}/doctor/consult?regId=${current.id}">进入接诊台</a>
                    </div>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <h2>候诊队列</h2>
            <span>按挂号时间排序 · ${waitingCount} 人</span>
        </div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead>
                    <tr>
                        <th>序号</th>
                        <th>患者</th>
                        <th>挂号单号</th>
                        <th>时段</th>
                        <th>渠道</th>
                        <th>挂号时间</th>
                        <th>状态</th>
                        <th>操作</th>
                    </tr>
                    </thead>
                    <tbody>
                    <c:forEach var="item" items="${waitingList}" varStatus="st">
                        <tr class="${st.index == 0 ? 'row-next' : ''}">
                            <td class="queue-index">${st.index + 1}</td>
                            <td>
                                <span class="strong">${item.patientName}</span>
                                <span class="hint">${item.patientNo}</span>
                            </td>
                            <td class="num">R${item.id}</td>
                            <td>${item.periodText}</td>
                            <td>${item.channelText}</td>
                            <td><fmt:formatDate value="${item.createTime}" pattern="HH:mm:ss"/></td>
                            <td><span class="badge ${item.statusClass}">${item.statusText}</span></td>
                            <td>
                                <form action="${ctx}/doctor/call" method="post" class="inline-form">
                                    <input type="hidden" name="regId" value="${item.id}">
                                    <c:choose>
                                        <c:when test="${empty current}">
                                            <button class="btn btn-primary btn-sm" type="submit">叫号</button>
                                        </c:when>
                                        <c:otherwise>
                                            <button class="btn btn-sm" type="button" disabled title="请先完成当前患者接诊">叫号</button>
                                        </c:otherwise>
                                    </c:choose>
                                </form>
                            </td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty waitingList}">
                        <tr><td colspan="8" class="empty">暂无候诊患者</td></tr>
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
