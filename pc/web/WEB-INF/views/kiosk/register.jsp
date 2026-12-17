<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%
    String ctx = request.getContextPath();
%>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>选择号源 · 自助挂号终端</title>
    <link rel="stylesheet" href="<%= ctx %>/css/style.css">
</head>
<body class="kiosk-page" data-ctx="<%= ctx %>" data-realtime="kiosk">
<div class="kiosk-top">
    <div class="kiosk-logo">
        <div class="mark">＋</div>
        <div>
            <h1>安康诊所自助挂号终端</h1>
            <p>SELF-SERVICE REGISTRATION</p>
        </div>
    </div>
    <div class="kiosk-clock">
        当前时间
        <b id="kioskClock">--:--:--</b>
    </div>
</div>

<div class="kiosk-main">
    <div class="kiosk-register-panel">
        <div class="kiosk-steps" style="margin-bottom:26px">
            <div class="kiosk-step active"><i>1</i>身份验证</div>
            <div class="kiosk-step active"><i>2</i>选择号源</div>
            <div class="kiosk-step"><i>3</i>完成挂号</div>
        </div>

        <div class="kiosk-patient">
            <div>
                <div class="p-name">${patient.name}</div>
                <div class="p-meta">门诊号 ${patient.patientNo} ｜ 病历号 ${empty patient.medicalNo ? '-' : patient.medicalNo} ｜ 身份证 ${patient.idCardMask} ｜ 手机 ${patient.phoneMask}</div>
                <div class="p-meta" style="margin-top:4px">
                    参保状态：
                    <c:choose>
                        <c:when test="${not empty insurance}">已参保 · ${insurance.personTypeText} · ${insurance.region}</c:when>
                        <c:otherwise>未查询到参保信息</c:otherwise>
                    </c:choose>
                </div>
            </div>
            <div class="p-tag">${autoCreated ? '档案已自动建立' : '已完成身份识别'}</div>
        </div>

        <form id="kioskRegForm" action="<%= ctx %>/kiosk/register" method="post">
            <div class="kiosk-section-title">按科室、医生、时间段依次选择号源</div>

            <c:choose>
                <c:when test="${empty deptList}">
                    <div class="kiosk-alert" style="margin:18px 0">暂无可挂号科室，请前往人工窗口咨询</div>
                </c:when>
                <c:otherwise>
                    <div class="kiosk-select-row">
                        <div class="kiosk-field">
                            <label>就诊日期</label>
                            <input type="date" id="visitDate" class="kiosk-select"
                                   value="${today}" min="${today}">
                        </div>
                        <div class="kiosk-field">
                            <label>就诊科室</label>
                            <select id="deptSelect" class="kiosk-select">
                                <c:forEach var="dept" items="${deptList}">
                                    <option value="${dept.id}">${dept.name}</option>
                                </c:forEach>
                            </select>
                        </div>
                        <div class="kiosk-field">
                            <label>出诊医生</label>
                            <select id="doctorSelect" class="kiosk-select">
                                <option value="">请选择医生</option>
                            </select>
                        </div>
                        <div class="kiosk-field">
                            <label>时间段</label>
                            <select id="scheduleSelect" name="scheduleId" class="kiosk-select">
                                <option value="">请先选择医生</option>
                            </select>
                        </div>
                    </div>
                    <div class="kiosk-hint">先选择就诊日期，再按科室、医生选择时间段；括号内为剩余号数，号源已满的时段不可选择</div>
                </c:otherwise>
            </c:choose>

            <div class="kiosk-bottom" style="justify-content:flex-end">
                <div class="kiosk-summary">
                    <div>号别费用 <b id="feeTotal">￥0.00</b></div>
                    <div class="ins">实收现金 <span id="feeSelf">￥0.00</span> ｜ 诊疗结算方式由接诊医生确定</div>
                </div>
            </div>

            <div class="kiosk-actions">
                <a class="kiosk-btn" style="display:flex;align-items:center;justify-content:center;text-decoration:none"
                   href="<%= ctx %>/kiosk/index.jsp">返回重新查询</a>
                <button class="kiosk-btn kiosk-btn-primary" type="submit">确认挂号</button>
            </div>
        </form>
    </div>
</div>

<div class="kiosk-back">
    <a href="<%= ctx %>/window/login.jsp">医护人员入口</a> ·
    <a href="<%= ctx %>/">系统首页</a>
</div>
<script src="<%= ctx %>/js/app.js"></script>
</body>
</html>
