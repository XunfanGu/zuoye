<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="registers"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>挂号详情 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>挂号详情 <span class="badge badge-info">R${item.id}</span></h1>
            <p>核对挂号信息，需要退号时在此办理</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/window/registers">返回挂号记录</a>
            <a class="btn btn-ghost" href="${ctx}/receipt?regId=${item.id}">查看票据</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="grid grid-2">
        <div class="card">
            <div class="card-head"><h2>患者与就诊信息</h2><span>挂号单 R${item.id}</span></div>
            <div class="card-body">
                <div class="receipt-row"><span>挂号单号</span><span class="num">R${item.id}</span></div>
                <div class="receipt-row"><span>就诊号</span><span>${item.patientNo}</span></div>
                <div class="receipt-row"><span>病历号</span><span class="num">${empty item.medicalNo ? '-' : item.medicalNo}</span></div>
                <div class="receipt-row"><span>患者姓名</span><span class="strong">${item.patientName}</span></div>
                <div class="receipt-row"><span>联系电话</span><span>${item.phoneMask}</span></div>
                <div class="receipt-row"><span>就诊科室</span><span>${item.deptName}</span></div>
                <div class="receipt-row"><span>出诊医生</span><span>${item.doctorName}（${item.doctorTitle}）</span></div>
                <div class="receipt-row">
                    <span>就诊时段</span>
                    <span><fmt:formatDate value="${item.workDate}" pattern="yyyy-MM-dd"/> ${item.periodText}</span>
                </div>
                <div class="receipt-dashed"></div>
                <div class="receipt-row"><span>挂号费</span><span>￥<fmt:formatNumber value="${item.regFee}" pattern="0.00"/></span></div>
                <div class="receipt-row"><span>结算方式</span><span>${item.settleTypeText}</span></div>
                <div class="receipt-row"><span>挂号渠道</span><span>${item.channelText}</span></div>
                <div class="receipt-row">
                    <span>挂号时间</span>
                    <span><fmt:formatDate value="${item.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
                </div>
            </div>
        </div>

        <div class="card">
            <div class="card-head">
                <h2>办理状态</h2>
                <span><span class="badge ${item.statusClass}">${item.statusText}</span></span>
            </div>
            <div class="card-body">
                <c:choose>
                    <c:when test="${item.status == 1}">
                        <div class="alert alert-info">该挂号单仍在候诊，如需退号请在下方填写原因后提交。</div>
                        <form action="${ctx}/register/return" method="post" data-perm="register.refund"
                              onsubmit="return confirm('确认退号？将返还号源、作废原票据并生成退费凭证。');">
                            <input type="hidden" name="regId" value="${item.id}">
                            <div class="field" style="margin-bottom:14px">
                                <label>退号原因</label>
                                <select name="reason" required>
                                    <option value="">请选择退号原因</option>
                                    <option value="患者主动退号">患者主动退号</option>
                                    <option value="医生停诊">医生停诊</option>
                                    <option value="重复挂号">重复挂号</option>
                                    <option value="信息录入错误">信息录入错误</option>
                                    <option value="其他原因">其他原因</option>
                                </select>
                            </div>
                            <button class="btn btn-danger btn-block" type="submit">退号退费</button>
                            <div class="hint" style="margin-top:8px">
                                退号后号源自动释放，按原路生成退费凭证与财务红冲流水
                            </div>
                        </form>
                    </c:when>
                    <c:when test="${item.status == 4}">
                        <div class="alert alert-info">患者已叫号就诊中，不能退号。如需退号请先由医生取消叫号。</div>
                    </c:when>
                    <c:when test="${item.status == 2}">
                        <div class="alert alert-info">患者已接诊，不能退号，请前往诊疗结算台办理收费。</div>
                        <a class="btn btn-primary btn-block" href="${ctx}/settle?regId=${item.id}">前往结算</a>
                    </c:when>
                    <c:otherwise>
                        <div class="alert alert-error">
                            该挂号单已退号
                            <c:if test="${not empty item.refundReason}">，原因：${item.refundReason}</c:if>
                        </div>
                        <div class="receipt-row">
                            <span>退号时间</span>
                            <span><fmt:formatDate value="${item.refundTime}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
                        </div>
                        <div class="receipt-row"><span>操作人</span><span>${empty item.refundOperator ? '-' : item.refundOperator}</span></div>
                        <a class="btn btn-ghost btn-block" style="margin-top:16px"
                           href="${ctx}/receipt?regId=${item.id}&type=refund">查看退费凭证</a>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
