<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="register"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>窗口挂号 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>窗口挂号</h1>
            <p>先查询患者档案，再选择科室、医生与号源；挂号费按现金收取，结算方式由接诊医生确定</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/window/patient">患者建档</a>
            <a class="btn btn-ghost" href="${ctx}/window/registers">挂号记录</a>
        </div>
    </div>

    <c:if test="${not empty param.msg}">
        <div class="alert ${param.type == 'success' ? 'alert-success' : 'alert-error'}">${param.msg}</div>
    </c:if>

    <div class="grid grid-2">
        <div class="card">
            <div class="card-head"><h2>挂号办理</h2><span>号源实时扣减</span></div>
            <div class="card-body">
                <div class="field" style="margin-bottom:16px">
                    <label>患者查询</label>
                    <div style="display:flex;gap:10px">
                        <input type="text" id="patientKeyword" placeholder="输入就诊号（如 P0001）或身份证号"
                               style="flex:1">
                        <button type="button" class="btn btn-primary" id="searchPatientBtn">查询患者</button>
                    </div>
                    <div class="hint">支持按就诊号或身份证号查询，证件号需与建档信息一致</div>
                </div>

                <div id="patientBox" style="margin-bottom:18px">
                    <div class="empty">
                        <div class="icon">?</div>请先查询患者档案
                    </div>
                </div>

                <form action="${ctx}/register/create" method="post">
                    <input type="hidden" id="patientId" name="patientId" value="">
                    <div class="form-grid">
                        <div class="field">
                            <label>就诊科室</label>
                            <select id="deptSelect" name="deptId">
                                <c:forEach var="dept" items="${deptList}">
                                    <option value="${dept.id}">${dept.name}</option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="field">
                            <label>出诊医生</label>
                            <select id="doctorSelect" name="doctorId">
                                <option value="">请选择医生</option>
                            </select>
                        </div>
                        <div class="field full">
                            <label>就诊日期</label>
                            <input type="date" id="visitDate" name="visitDate"
                                   value="${selectedDate}" min="${today}">
                            <div class="hint">可选择今日及以后有排班的日期，号源按日期实时查询</div>
                        </div>
                        <div class="field full">
                            <label>号源时段</label>
                            <select id="scheduleSelect" name="scheduleId">
                                <option value="">请先选择医生</option>
                            </select>
                            <div class="hint">号源余量来自 schedule 表，多端同步</div>
                        </div>
                        <div class="field full" data-perm="window.overQuota">
                            <label class="radio-card" style="display:inline-flex;align-items:center;gap:8px;width:auto">
                                <input type="checkbox" id="overQuota" name="overQuota" value="1">
                                <span>强制加号（超挂）</span>
                            </label>
                            <input type="text" name="overReason" maxlength="100"
                                   placeholder="强制加号原因（可选，默认：窗口强制加号）"
                                   style="margin-top:8px">
                            <div class="hint">仅收费员可用；号源已满时仍可挂号，操作写入授权留痕</div>
                        </div>
                    </div>

                    <div class="card" style="margin-top:18px;box-shadow:none;background:#f7f7f3">
                        <div class="card-body" style="padding:16px 20px">
                            <div class="receipt-row"><span>号别费用</span><span id="feeTotal">￥0.00</span></div>
                            <div class="receipt-row receipt-total"><span>实收（现金）</span><span id="feeSelf">￥0.00</span></div>
                            <div class="hint" style="margin-top:10px">挂号费现场收取；诊疗费用及医保报销由接诊医生接诊时确定</div>
                        </div>
                    </div>

                    <div style="margin-top:18px">
                        <button class="btn btn-primary btn-lg btn-block" type="submit" id="submitReg" disabled>
                            确认挂号并收费
                        </button>
                        <div class="hint" style="text-align:center;margin-top:8px">查询到患者档案后方可提交挂号</div>
                    </div>
                </form>
            </div>
        </div>

        <div class="card">
            <div class="card-head"><h2>可挂号源</h2><span id="dayScheduleDate">${selectedDate}</span></div>
            <div class="card-body" style="padding:0">
                <div class="table-wrap">
                    <table class="table">
                        <thead>
                        <tr>
                            <th>科室</th>
                            <th>医生</th>
                            <th>时段</th>
                            <th>余号 / 总号</th>
                            <th>号别费</th>
                        </tr>
                        </thead>
                        <tbody id="dayScheduleBody">
                        <c:forEach var="s" items="${scheduleList}">
                            <tr>
                                <td>${s.deptName}</td>
                                <td class="strong">${s.doctorName}</td>
                                <td>${s.periodText}</td>
                                <td class="num">${s.remainNum} / ${s.totalNum}</td>
                                <td class="num">￥<fmt:formatNumber value="${s.regFee}" pattern="0.00"/></td>
                            </tr>
                        </c:forEach>
                        <c:if test="${empty scheduleList}">
                            <tr><td colspan="5" class="empty">该日期暂无可挂号源，请更换日期或联系管理员排班</td></tr>
                        </c:if>
                        </tbody>
                    </table>
                </div>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
