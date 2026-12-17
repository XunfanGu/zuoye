<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="recon"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>医保对账 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>医保对账</h1>
            <p>比对医保平台交易流水与本地结算单，发现差异及时处理</p>
        </div>
        <div class="actions">
            <form action="${ctx}/admin/recon" method="get" class="inline-form">
                <input type="date" name="date" value="${date}">
                <button class="btn btn-ghost" type="submit">查询</button>
            </form>
            <a class="btn btn-ghost" href="${ctx}/admin/recon/history">对账记录</a>
            <form action="${ctx}/admin/recon" method="post" data-perm="admin.recon"
                  onsubmit="return confirm('确认对 ${date} 的医保交易执行对账并归档？');">
                <input type="hidden" name="date" value="${date}">
                <button class="btn btn-primary" type="submit">执行对账</button>
            </form>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="card">
        <div class="card-head">
            <h2>对账结果</h2>
            <span>
                ${date}
                <span class="badge ${recon.balanced ? 'badge-success' : 'badge-warning'}">${recon.status}</span>
            </span>
        </div>
        <div class="card-body">
            <div class="money-grid">
                <div class="money-box">
                    <div class="label">平台交易金额（${recon.tradeCount} 笔）</div>
                    <div class="value">￥<fmt:formatNumber value="${recon.tradeAmount}" pattern="0.00"/></div>
                </div>
                <div class="money-box">
                    <div class="label">本地结算金额（${recon.settlementCount} 笔）</div>
                    <div class="value">￥<fmt:formatNumber value="${recon.settlementFund + recon.settlementSelf}" pattern="0.00"/></div>
                </div>
                <div class="money-box ${recon.balanced ? 'accent' : 'diff-bad'}">
                    <div class="label">差额（平台 - 本地）</div>
                    <div class="value">￥<fmt:formatNumber value="${recon.tradeAmount - recon.settlementFund - recon.settlementSelf}" pattern="0.00"/></div>
                </div>
            </div>
            <div class="hint" style="margin-top:14px">${recon.message}</div>
        </div>
    </div>

    <div class="grid grid-2">
        <div class="card" style="margin-top:0">
            <div class="card-head"><h2>医保平台侧</h2><span>基金与个人分担</span></div>
            <div class="card-body">
                <div class="receipt-row"><span>医保基金支付</span><span>￥<fmt:formatNumber value="${recon.fundAmount}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>个人账户支付</span><span>￥<fmt:formatNumber value="${recon.accountAmount}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>现金自付</span><span>￥<fmt:formatNumber value="${recon.cashAmount}" pattern="0.00"/></span></div>
                <div class="receipt-dashed"></div>
                <div class="receipt-row receipt-total">
                    <span>交易合计</span>
                    <span>￥<fmt:formatNumber value="${recon.tradeAmount}" pattern="0.00"/></span>
                </div>
            </div>
        </div>

        <div class="card" style="margin-top:0">
            <div class="card-head"><h2>本地结算侧</h2><span>结算单汇总</span></div>
            <div class="card-body">
                <div class="receipt-row"><span>医保基金支付</span><span>￥<fmt:formatNumber value="${recon.settlementFund}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>个人负担合计</span><span>￥<fmt:formatNumber value="${recon.settlementSelf}" pattern="0.00"/></span></div>
                <div class="receipt-dashed"></div>
                <div class="receipt-row receipt-total">
                    <span>结算合计</span>
                    <span>￥<fmt:formatNumber value="${recon.settlementFund + recon.settlementSelf}" pattern="0.00"/></span>
                </div>
                <div class="hint" style="margin-top:12px">仅统计未退费的医保结算单，退费冲正不计入对账</div>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
