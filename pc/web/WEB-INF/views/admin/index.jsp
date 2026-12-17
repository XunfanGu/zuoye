<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="adminHome"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>管理首页 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>管理首页</h1>
            <p>${sessionScope.loginUser.realName}，今日运营概览与待办事项</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/finance">财务统计</a>
            <a class="btn btn-ghost" href="${ctx}/admin/recon">医保对账</a>
            <a class="btn btn-primary" href="${ctx}/admin/schedules">排班管理</a>
        </div>
    </div>

    <div class="stats">
        <div class="stat">
            <div class="stat-label">今日挂号</div>
            <div class="stat-value">${stats.total}</div>
            <div class="stat-foot">候诊 ${stats.waiting} · 接诊 ${stats.visited}</div>
        </div>
        <div class="stat ok">
            <div class="stat-label">今日收入</div>
            <div class="stat-value"><fmt:formatNumber value="${finance.total}" pattern="0.00"/></div>
            <div class="stat-foot">含挂号费与诊疗结算</div>
        </div>
        <div class="stat warn">
            <div class="stat-label">待结算</div>
            <div class="stat-value">${pendingSettle}</div>
            <div class="stat-foot">已接诊未收费</div>
        </div>
        <div class="stat">
            <div class="stat-label">今日医保基金</div>
            <div class="stat-value"><fmt:formatNumber value="${finance.medical}" pattern="0.00"/></div>
            <div class="stat-foot">医保统筹支付合计</div>
        </div>
    </div>

    <div class="grid grid-2">
        <div class="card" style="margin-top:0">
            <div class="card-head"><h2>待办事项</h2><span>需管理员处理</span></div>
            <div class="card-body">
                <div class="receipt-row">
                    <span>停诊待处理患者</span>
                    <span>
                        <c:choose>
                            <c:when test="${pendingNotice > 0}">
                                <a class="badge badge-warning" href="${ctx}/admin/notices">${pendingNotice} 条待处理</a>
                            </c:when>
                            <c:otherwise><span class="badge badge-muted">无</span></c:otherwise>
                        </c:choose>
                    </span>
                </div>
                <div class="receipt-row">
                    <span>退款兜底任务</span>
                    <span>
                        <c:choose>
                            <c:when test="${pendingTask > 0}">
                                <a class="badge badge-warning" href="${ctx}/admin/refund-tasks">${pendingTask} 条待处理</a>
                            </c:when>
                            <c:otherwise><span class="badge badge-muted">无</span></c:otherwise>
                        </c:choose>
                    </span>
                </div>
                <div class="receipt-row">
                    <span>今日医保对账</span>
                    <span><span class="badge ${recon.status == '平' ? 'badge-success' : 'badge-warning'}">${recon.status}</span></span>
                </div>
                <div class="receipt-dashed"></div>
                <div class="receipt-row"><span>今日现金收入</span><span>￥<fmt:formatNumber value="${finance.cash}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>个人账户支付</span><span>￥<fmt:formatNumber value="${finance.account}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>退费红冲</span><span>￥<fmt:formatNumber value="${finance.refund}" pattern="0.00"/></span></div>
                <div class="hint" style="margin-top:12px">资金类明细请到财务统计页查看</div>
            </div>
        </div>

        <div class="card" style="margin-top:0">
            <div class="card-head">
                <h2>近期排班</h2>
                <a class="btn btn-ghost btn-sm" href="${ctx}/admin/schedules">全部排班</a>
            </div>
            <div class="card-body" style="padding:0">
                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>日期</th>
                            <th>时段</th>
                            <th>医生</th>
                            <th>剩余 / 总号</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="s" items="${scheduleList}" end="5">
                            <tr>
                                <td class="num"><fmt:formatDate value="${s.workDate}" pattern="MM-dd"/></td>
                                <td>${s.periodText}</td>
                                <td class="strong">${s.doctorName} <span class="hint">${s.deptName}</span></td>
                                <td class="num">${s.remainNum} / ${s.totalNum}</td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty scheduleList}">
                            <tr><td colspan="4" class="empty">暂无排班</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>基础数据入口</h2><span>按模块进入维护</span></div>
        <div class="card-body">
            <div class="grid grid-3">
                <a class="entry-card" href="${ctx}/admin/depts">
                    <div class="entry-icon">01</div>
                    <h3>科室管理</h3>
                    <p>科室层级与位置</p>
                </a>
                <a class="entry-card" href="${ctx}/admin/doctors">
                    <div class="entry-icon">02</div>
                    <h3>医生管理</h3>
                    <p>档案、出诊状态</p>
                </a>
                <a class="entry-card" href="${ctx}/admin/schedules">
                    <div class="entry-icon">03</div>
                    <h3>排班管理</h3>
                    <p>单次排班与周期规则</p>
                </a>
                <a class="entry-card" href="${ctx}/admin/diseases">
                    <div class="entry-icon">04</div>
                    <h3>病种目录</h3>
                    <p>诊疗费与医保对照</p>
                </a>
                <a class="entry-card" href="${ctx}/admin/users">
                    <div class="entry-icon">05</div>
                    <h3>账号管理</h3>
                    <p>收费员与管理员</p>
                </a>
                <a class="entry-card" href="${ctx}/admin/finance">
                    <div class="entry-icon">06</div>
                    <h3>财务统计</h3>
                    <p>流水与退款兜底</p>
                </a>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
