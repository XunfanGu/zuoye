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
    <title>接诊台 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="doctor">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>接诊台</h1>
            <p>${reg.patientName} · ${reg.patientNo} · 挂号单 R${reg.id} ｜ ${reg.deptName} · ${reg.doctorName}（${reg.doctorTitle}）</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/doctor/index">返回工作台</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="grid grid-2">
        <div class="card" style="margin-top:0">
            <div class="card-head"><h2>患者与挂号信息</h2><span>R${reg.id}</span></div>
            <div class="card-body">
                <div class="patient-card" style="margin-bottom:18px">
                    <div class="patient-avatar">${fn:substring(reg.patientName, 0, 1)}</div>
                    <div style="flex:1">
                        <div class="p-name">${reg.patientName} <span class="badge badge-info">${reg.patientNo}</span></div>
                        <div class="p-meta">电话 ${reg.phoneMask} ｜ ${reg.periodText} ｜ ${reg.channelText}</div>
                    </div>
                    <div class="p-tag">${reg.statusText}</div>
                </div>
                <div class="receipt-row"><span>挂号单号</span><span>R${reg.id}</span></div>
                <div class="receipt-row"><span>就诊号</span><span>${reg.patientNo}</span></div>
                <div class="receipt-row"><span>身份证号</span><span>${reg.idCardMask}</span></div>
                <div class="receipt-row"><span>就诊科室</span><span>${reg.deptName}</span></div>
                <div class="receipt-row"><span>出诊医生</span><span>${reg.doctorName}（${reg.doctorTitle}）</span></div>
                <div class="receipt-row">
                    <span>就诊时段</span>
                    <span><fmt:formatDate value="${reg.workDate}" pattern="yyyy-MM-dd"/> ${reg.periodText}</span>
                </div>
                <div class="receipt-row">
                    <span>挂号时间</span>
                    <span><fmt:formatDate value="${reg.createTime}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
                </div>
                <div class="receipt-row">
                    <span>挂号费（已收现金）</span>
                    <span>￥<fmt:formatNumber value="${reg.regFee}" pattern="0.00"/></span>
                </div>
                <c:if test="${not empty reg.callTime}">
                    <div class="receipt-row">
                        <span>叫号时间</span>
                        <span><fmt:formatDate value="${reg.callTime}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
                    </div>
                </c:if>
                <c:if test="${not empty reg.visitTime}">
                    <div class="receipt-row">
                        <span>接诊时间</span>
                        <span><fmt:formatDate value="${reg.visitTime}" pattern="yyyy-MM-dd HH:mm:ss"/></span>
                    </div>
                </c:if>
            </div>
        </div>

        <div class="card" style="margin-top:0">
            <div class="card-head">
                <h2>接诊处理</h2>
                <span>${reg.status == 4 ? 'IN CONSULTATION' : (reg.status == 2 ? 'COMPLETED' : '—')}</span>
            </div>
            <div class="card-body">
                <c:choose>
                    <c:when test="${reg.status == 4}">
                        <form action="${ctx}/doctor/visit" method="post">
                            <input type="hidden" name="regId" value="${reg.id}">
                            <div class="field">
                                <label>诊断病种 <span class="req">*</span></label>
                                <select name="diseaseId" required>
                                    <option value="">请选择病种</option>
                                    <c:forEach var="d" items="${diseaseList}">
                                        <option value="${d.id}">${d.name}</option>
                                    </c:forEach>
                                </select>
                                <div class="hint">病种将记入本次接诊记录，费用结算由收费处办理</div>
                            </div>

                            <div class="field" style="margin-top:18px">
                                <label>结算方式 <span class="req">*</span></label>
                                <div class="radio-group">
                                    <label class="radio-card">
                                        <input type="radio" name="settleType" value="medical" checked>
                                        <span>医保结算</span>
                                        <small>按病种比例报销</small>
                                    </label>
                                    <label class="radio-card">
                                        <input type="radio" name="settleType" value="cash">
                                        <span>自费结算</span>
                                        <small>个人全额自付</small>
                                    </label>
                                </div>
                                <div class="hint">结算方式由接诊医生根据患者参保情况指定，收费处按此办理</div>
                            </div>

                            <div class="field" style="margin-top:18px">
                                <label>诊断与医嘱</label>
                                <textarea name="diagnosis" rows="4" maxlength="200"
                                          placeholder="记录主要症状、诊断结论与用药建议，例如：咽痛低热两天，考虑病毒性上呼吸道感染，多饮水休息。"></textarea>
                            </div>

                            <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:22px">
                                <button class="btn btn-ghost" type="submit" formaction="${ctx}/doctor/cancel"
                                        formnovalidate onclick="return confirm('取消叫号后患者将回到候诊队列，确认取消？');">
                                    取消叫号
                                </button>
                                <button class="btn btn-primary btn-lg" type="submit">完成接诊</button>
                            </div>
                        </form>
                    </c:when>

                    <c:when test="${reg.status == 2}">
                        <div class="alert alert-success">接诊已完成，请引导患者前往收费处结算</div>
                        <div class="receipt-row"><span>诊断病种</span><span>${reg.diseaseName}</span></div>
                        <div class="receipt-row">
                            <span>结算方式（医生指定）</span>
                            <span>${reg.settleTypeText}</span>
                        </div>
                        <div class="receipt-dashed"></div>
                        <div class="receipt-row">
                            <span>诊断与医嘱</span>
                            <span><c:out value="${empty reg.diagnosis ? '未填写' : reg.diagnosis}"/></span>
                        </div>
                        <div class="receipt-row">
                            <span>结算状态</span>
                            <span><span class="badge ${reg.settleStatusClass}">${reg.settleStatusText}</span></span>
                        </div>
                        <div style="display:flex;gap:10px;justify-content:flex-end;margin-top:22px">
                            <a class="btn btn-ghost" href="${ctx}/doctor/index">返回工作台</a>
                            <c:choose>
                                <c:when test="${not empty settlement}">
                                    <a class="btn btn-primary" href="${ctx}/settle?regId=${reg.id}">查看结算单</a>
                                </c:when>
                                <c:otherwise>
                                    <a class="btn btn-primary" href="${ctx}/settle?regId=${reg.id}">前往结算</a>
                                </c:otherwise>
                            </c:choose>
                        </div>
                    </c:when>

                    <c:when test="${reg.status == 1}">
                        <div class="alert alert-info">该患者尚未叫号，请先在候诊队列叫号后再进入接诊。</div>
                        <form action="${ctx}/doctor/call" method="post" style="text-align:right">
                            <input type="hidden" name="regId" value="${reg.id}">
                            <button class="btn btn-primary" type="submit">立即叫号</button>
                        </form>
                    </c:when>

                    <c:otherwise>
                        <div class="alert alert-error">该挂号单已退号，不能接诊。</div>
                    </c:otherwise>
                </c:choose>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
