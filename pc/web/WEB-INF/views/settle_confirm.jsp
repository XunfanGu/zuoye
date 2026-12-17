<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="settlements"/>
<jsp:useBean id="now" class="java.util.Date"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>确认结算 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>确认结算</h1>
            <p>核对参保与费用信息后提交，提交即写入结算单与财务流水</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/settle?regId=${reg.id}">返回结算概览</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="grid grid-2">
        <div class="card">
            <div class="card-head"><h2>结算信息</h2><span>R${reg.id}</span></div>
            <div class="card-body">
                <div class="receipt-row"><span>患者姓名</span><span class="strong">${reg.patientName}</span></div>
                <div class="receipt-row"><span>就诊号</span><span>${reg.patientNo}</span></div>
                <div class="receipt-row"><span>就诊科室</span><span>${reg.deptName}</span></div>
                <div class="receipt-row"><span>出诊医生</span><span>${reg.doctorName}</span></div>
                <div class="receipt-row"><span>登记病种</span><span>${reg.diseaseName}</span></div>
                <c:if test="${not empty reg.diagnosis}">
                    <div class="receipt-row"><span>诊断与医嘱</span><span>${reg.diagnosis}</span></div>
                </c:if>
                <div class="receipt-row"><span>诊疗费用</span><span>￥<fmt:formatNumber value="${reg.treatFee}" pattern="0.00"/></span></div>
                <c:if test="${reg.settleType == 'medical'}">
                    <div class="receipt-row"><span>医保比例</span><span><fmt:formatNumber value="${reg.insuranceRatio * 100}" maxFractionDigits="0"/>%</span></div>
                </c:if>
                <div class="receipt-row"><span>挂号费（已收）</span><span>￥<fmt:formatNumber value="${reg.regFee}" pattern="0.00"/></span></div>
                <div class="receipt-dashed"></div>
                <c:if test="${not empty trade}">
                    <div class="receipt-row"><span>参保类型</span><span>${trade.personTypeText}</span></div>
                    <div class="receipt-row"><span>参保地</span><span>${trade.region}</span></div>
                    <div class="receipt-row"><span>预结算流水</span><span class="num">${trade.preSettleNo}</span></div>
                    <div class="receipt-row">
                        <span>预结算有效期</span>
                        <span><fmt:formatDate value="${trade.expireTime}" pattern="HH:mm:ss"/></span>
                    </div>
                </c:if>
            </div>
        </div>

        <div class="card">
            <div class="card-head">
                <h2>${reg.settleType == 'medical' ? '医保预结算结果' : '自费应收金额'}</h2>
                <span>${reg.settleType == 'medical' ? '以医保平台返回为准' : '现金'}</span>
            </div>
            <div class="card-body">
                <c:choose>
                    <c:when test="${reg.settleType == 'medical'}">
                        <c:choose>
                            <c:when test="${not empty trade && trade.preSettled && trade.expireTime.time > now.time}">
                                <div class="money-grid">
                                    <div class="money-box">
                                        <div class="label">医疗总费用</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.totalFee}" pattern="0.00"/></div>
                                    </div>
                                    <div class="money-box">
                                        <div class="label">起付线</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.deductible}" pattern="0.00"/></div>
                                    </div>
                                    <div class="money-box accent">
                                        <div class="label">医保基金支付</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.fundPay}" pattern="0.00"/></div>
                                    </div>
                                    <div class="money-box">
                                        <div class="label">个人账户</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.accountPay}" pattern="0.00"/></div>
                                    </div>
                                    <div class="money-box">
                                        <div class="label">现金自付</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.cashPay}" pattern="0.00"/></div>
                                    </div>
                                </div>
                                <form action="${ctx}/settle/pay" method="post">
                                    <input type="hidden" name="regId" value="${reg.id}">
                                    <button class="btn btn-primary btn-lg btn-block" style="margin-top:18px" type="submit">
                                        确认医保结算
                                    </button>
                                    <div class="hint" style="text-align:center;margin-top:8px">
                                        金额以医保平台预结算结果为准，确认后写入结算单与财务流水
                                    </div>
                                </form>
                            </c:when>
                            <c:otherwise>
                                <div class="alert alert-error">预结算已过期或尚未完成，请返回结算概览重新发起。</div>
                                <a class="btn btn-primary btn-block" href="${ctx}/settle?regId=${reg.id}">返回重新预结算</a>
                            </c:otherwise>
                        </c:choose>
                    </c:when>
                    <c:otherwise>
                        <div class="money-grid">
                            <div class="money-box accent">
                                <div class="label">本次向患者收取现金</div>
                                <div class="value">￥<fmt:formatNumber value="${previewSelf}" pattern="0.00"/></div>
                            </div>
                        </div>
                        <div class="receipt-row" style="margin-top:14px">
                            <span>诊疗费（${reg.diseaseName}）</span>
                            <span>￥<fmt:formatNumber value="${reg.treatFee}" pattern="0.00"/></span>
                        </div>
                        <form action="${ctx}/settle/pay" method="post">
                            <input type="hidden" name="regId" value="${reg.id}">
                            <button class="btn btn-primary btn-lg btn-block" style="margin-top:18px" type="submit">
                                确认自费结算
                            </button>
                            <div class="hint" style="text-align:center;margin-top:8px">
                                结算后不可撤销，将写入结算单与财务流水
                            </div>
                        </form>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>

    <c:if test="${not empty trade}">
        <div class="card">
            <div class="card-head">
                <h2>医保费用明细</h2>
                <span>${trade.preSettleNo}</span>
            </div>
            <div class="card-body" style="padding:0">
                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>医保项目</th>
                            <th>编码</th>
                            <th>类别</th>
                            <th>单价</th>
                            <th>数量</th>
                            <th>金额</th>
                            <th>基金支付</th>
                            <th>个人自付</th>
                        </tr>
                        </thead>
                        <tbody>
                        <c:forEach var="d" items="${details}">
                            <tr>
                                <td class="strong">${d.itemName}</td>
                                <td class="num">${d.itemCode}</td>
                                <td><span class="badge ${d.category == '甲' ? 'badge-success' : 'badge-warning'}">${d.category}类</span></td>
                                <td class="num">￥<fmt:formatNumber value="${d.unitPrice}" pattern="0.00"/></td>
                                <td>${d.quantity}</td>
                                <td class="num">￥<fmt:formatNumber value="${d.totalAmount}" pattern="0.00"/></td>
                                <td class="num">￥<fmt:formatNumber value="${d.fundPay}" pattern="0.00"/></td>
                                <td class="num">￥<fmt:formatNumber value="${d.selfPay}" pattern="0.00"/></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty details}">
                            <tr><td colspan="8" class="empty">暂无医保费用明细</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </c:if>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
