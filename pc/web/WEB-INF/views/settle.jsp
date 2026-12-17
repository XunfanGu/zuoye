<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="settlements"/>
<jsp:useBean id="now" class="java.util.Date"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${reg.settleType == 'medical' ? '医保结算' : '诊疗结算'} · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>
                <c:choose>
                    <c:when test="${reg.settleType == 'medical'}">医保结算 <span class="badge badge-info">医保联网</span></c:when>
                    <c:otherwise>诊疗结算</c:otherwise>
                </c:choose>
            </h1>
            <p>${reg.settleType == 'medical' ? '参保核验、费用预结算与结算由医保平台完成，金额以平台返回为准' : '核对费用后完成自费结算'}</p>
        </div>
        <div class="actions">
            <c:choose>
                <c:when test="${sessionScope.loginUser.role == 'doctor'}">
                    <a class="btn btn-ghost" href="${ctx}/doctor/index">返回医生工作台</a>
                </c:when>
                <c:otherwise>
                    <a class="btn btn-ghost" href="${ctx}/window/settlements">返回结算台</a>
                </c:otherwise>
            </c:choose>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <c:if test="${reg.status == 2 && reg.settleType == 'medical'}">
        <div class="steps">
            <div class="step ${not empty trade ? 'done' : 'active'}"><span>01</span>参保核验</div>
            <div class="step ${not empty trade ? (not empty settlement ? 'done' : 'active') : ''}"><span>02</span>医保预结算</div>
            <div class="step ${not empty settlement ? 'done' : ''}"><span>03</span>确认结算</div>
        </div>
    </c:if>

    <div class="grid grid-2">
        <div class="card">
            <div class="card-head"><h2>患者与就诊信息</h2><span>R${reg.id}</span></div>
            <div class="card-body">
                <div class="receipt-row"><span>挂号单号</span><span>R${reg.id}</span></div>
                <div class="receipt-row"><span>就诊号</span><span>${reg.patientNo}</span></div>
                <div class="receipt-row"><span>患者姓名</span><span>${reg.patientName}</span></div>
                <div class="receipt-row"><span>联系电话</span><span>${reg.phoneMask}</span></div>
                <div class="receipt-row"><span>就诊科室</span><span>${reg.deptName}</span></div>
                <div class="receipt-row"><span>出诊医生</span><span>${reg.doctorName}（${reg.doctorTitle}）</span></div>
                <div class="receipt-row">
                    <span>就诊时段</span>
                    <span><fmt:formatDate value="${reg.workDate}" pattern="yyyy-MM-dd"/> ${reg.periodText}</span>
                </div>
                <div class="receipt-dashed"></div>
                <div class="receipt-row"><span>登记病种</span><span>${empty reg.diseaseName ? '未登记' : reg.diseaseName}</span></div>
                <c:if test="${not empty reg.diagnosis}">
                    <div class="receipt-row"><span>诊断与医嘱</span><span>${reg.diagnosis}</span></div>
                </c:if>
                <div class="receipt-row">
                    <span>诊疗费用</span>
                    <span>
                        <c:choose>
                            <c:when test="${not empty reg.treatFee}">￥<fmt:formatNumber value="${reg.treatFee}" pattern="0.00"/></c:when>
                            <c:otherwise>-</c:otherwise>
                        </c:choose>
                    </span>
                </div>
                <div class="receipt-row"><span>挂号费（已收）</span><span>￥<fmt:formatNumber value="${reg.regFee}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>结算方式（医生指定）</span><span>${reg.settleTypeText}</span></div>
                <div class="hint" style="margin-top:12px">本次结算仅针对诊疗费用，挂号费已在挂号时收取。</div>
            </div>
        </div>

        <div class="card">
            <div class="card-head">
                <h2>结算办理</h2>
                <span>
                    <c:choose>
                        <c:when test="${empty settlement}">待结算</c:when>
                        <c:when test="${settlement.refundStatus == 1}">已退费</c:when>
                        <c:otherwise>已结算</c:otherwise>
                    </c:choose>
                </span>
            </div>
            <div class="card-body">
                <c:choose>
                    <c:when test="${not empty settlement}">
                        <c:choose>
                            <c:when test="${settlement.refundStatus == 1}">
                                <div class="alert alert-error">该结算单已完成医保退费冲正，费用已冲销。</div>
                            </c:when>
                            <c:otherwise>
                                <div class="alert alert-success">该挂号单已完成结算</div>
                            </c:otherwise>
                        </c:choose>
                        <div class="money-grid">
                            <div class="money-box accent">
                                <div class="label">${settlement.payType == 'medical' ? '医保基金支付' : '现金支付'}</div>
                                <div class="value">￥<fmt:formatNumber value="${settlement.payType == 'medical' ? settlement.insuranceAmount : settlement.cashPay}" pattern="0.00"/></div>
                            </div>
                            <div class="money-box">
                                <div class="label">个人负担合计</div>
                                <div class="value">￥<fmt:formatNumber value="${settlement.selfAmount}" pattern="0.00"/></div>
                            </div>
                        </div>
                        <a class="btn btn-primary btn-block" style="margin-top:18px"
                           href="${ctx}/settle/result?regId=${reg.id}">查看结算单</a>
                        <div class="hint" style="text-align:center;margin-top:8px">
                            结算单明细、打印与医保退费冲正请在结算单页面办理
                        </div>
                    </c:when>

                    <c:when test="${reg.status != 2}">
                        <div class="alert alert-error">该挂号单尚未完成接诊，医生登记病种后才能结算。</div>
                        <a class="btn btn-ghost btn-block" href="${ctx}/window/settlements">返回结算台</a>
                    </c:when>

                    <c:when test="${reg.settleType == 'medical'}">
                        <c:choose>
                            <c:when test="${not empty trade && trade.preSettled && trade.expireTime.time > now.time}">
                                <div class="alert alert-success">
                                    参保人核验通过，医保预结算已完成，请核对费用后确认结算
                                </div>
                                <div class="hint">
                                    ${trade.personTypeText} · ${trade.region} ｜ 预结算流水 ${trade.preSettleNo}
                                    ｜ 有效至 <fmt:formatDate value="${trade.expireTime}" pattern="HH:mm:ss"/>
                                </div>
                                <div class="money-grid" style="margin-top:14px">
                                    <div class="money-box">
                                        <div class="label">医疗总费用</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.totalFee}" pattern="0.00"/></div>
                                    </div>
                                    <div class="money-box accent">
                                        <div class="label">医保基金支付</div>
                                        <div class="value">￥<fmt:formatNumber value="${trade.fundPay}" pattern="0.00"/></div>
                                    </div>
                                </div>
                                <a class="btn btn-primary btn-lg btn-block" style="margin-top:18px"
                                   href="${ctx}/settle/confirm?regId=${reg.id}">核对费用并确认结算</a>
                            </c:when>

                            <c:otherwise>
                                <div class="alert alert-info">
                                    医保结算需先核验参保人并完成预结算，基金支付与个人账户由医保平台计算。
                                </div>
                                <div class="hint" style="line-height:2">
                                    医保结算规则：起付线、基金支付比例与个人账户支付由模拟医保平台
                                    按参保地政策计算，最终金额以平台返回的预结算结果为准。
                                </div>
                                <form action="${ctx}/settle/pre" method="post">
                                    <input type="hidden" name="regId" value="${reg.id}">
                                    <button class="btn btn-primary btn-lg btn-block" style="margin-top:18px" type="submit">
                                        医保预结算（核验参保人）
                                    </button>
                                    <div class="hint" style="text-align:center;margin-top:8px">
                                        预结算有效 10 分钟，过期需重新发起
                                    </div>
                                </form>
                            </c:otherwise>
                        </c:choose>
                    </c:when>

                    <c:otherwise>
                        <div class="alert alert-info">
                            结算方式（接诊医生指定）：<b>${reg.settleTypeText}</b>
                        </div>
                        <div class="money-grid">
                            <div class="money-box accent">
                                <div class="label">本次向患者收取现金</div>
                                <div class="value">￥<fmt:formatNumber value="${previewSelf}" pattern="0.00"/></div>
                            </div>
                        </div>
                        <a class="btn btn-primary btn-lg btn-block" style="margin-top:18px"
                           href="${ctx}/settle/confirm?regId=${reg.id}">核对费用并结算</a>
                        <div class="hint" style="text-align:center;margin-top:8px">
                            确认页会再次展示应收金额，确认后写入结算单与财务流水
                        </div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
