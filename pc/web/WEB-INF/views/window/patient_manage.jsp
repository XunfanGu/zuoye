<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fn" uri="jakarta.tags.functions" %>
<c:set var="activeMenu" value="patient"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>患者档案维护 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>患者档案维护</h1>
            <p>重复档案合并、多卡证绑定与联系方式变更留痕</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/window/patients">患者档案列表</a>
            <a class="btn btn-ghost" href="${ctx}/window/patient">新建档案</a>
        </div>
    </div>

    <c:if test="${not empty msg}">
        <div class="alert ${msgType == 'success' ? 'alert-success' : 'alert-error'}">${msg}</div>
    </c:if>

    <div class="grid grid-2">
        <div class="card">
            <div class="card-head"><h2>重复档案合并</h2><span>保留目标档案</span></div>
            <div class="card-body">
                <form action="${ctx}/patient/merge" method="post">
                    <div class="field" style="margin-bottom:14px">
                        <label>源档案（被合并）</label>
                        <input type="text" name="sourceNo" placeholder="门诊号或病历号，如 P0012" required>
                    </div>
                    <div class="field" style="margin-bottom:16px">
                        <label>目标档案（保留）</label>
                        <input type="text" name="targetNo" placeholder="门诊号或病历号，如 P0001" required>
                    </div>
                    <button class="btn btn-danger btn-block" type="submit"
                            onclick="return confirm('合并后源档案的挂号记录与卡证将迁移到目标档案，确认继续？');">
                        合并重复档案
                    </button>
                    <div class="hint" style="margin-top:8px">源档案保留归档标记，历史挂号记录不删除</div>
                </form>
            </div>
        </div>

        <div class="card">
            <div class="card-head"><h2>多卡证绑定</h2><span>同一患者多介质</span></div>
            <div class="card-body">
                <form action="${ctx}/patient/bind" method="post">
                    <div class="field" style="margin-bottom:14px">
                        <label>患者门诊号 / 病历号</label>
                        <input type="text" name="patientNo" placeholder="如 P0001 或 M000001" required>
                    </div>
                    <div class="field" style="margin-bottom:14px">
                        <label>卡证类型</label>
                        <select name="cardType">
                            <option value="idcard">身份证</option>
                            <option value="medical">医保卡</option>
                            <option value="voucher">电子凭证</option>
                        </select>
                    </div>
                    <div class="field" style="margin-bottom:16px">
                        <label>卡号 / 凭证码</label>
                        <input type="text" name="cardNo" maxlength="64" placeholder="如 YB000001" required>
                    </div>
                    <button class="btn btn-primary btn-block" type="submit">绑定卡证</button>
                </form>
            </div>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>联系方式变更</h2><span>变更自动留痕</span></div>
        <div class="card-body">
            <form action="${ctx}/patient/update-phone" method="post" class="form-grid">
                <div class="field">
                    <label>患者门诊号 / 病历号</label>
                    <input type="text" name="patientNo" placeholder="如 P0001" required>
                </div>
                <div class="field">
                    <label>新手机号</label>
                    <input type="text" name="phone" maxlength="11" placeholder="11 位手机号，可清空">
                </div>
                <div class="full" style="display:flex;justify-content:flex-end">
                    <button class="btn btn-primary" type="submit">更新并留痕</button>
                </div>
            </form>
        </div>
    </div>

    <div class="card">
        <div class="card-head"><h2>信息修改留痕</h2><span>最近 ${fn:length(recentChangeList)} 条</span></div>
        <div class="card-body" style="padding:0">
            <div class="table-wrap">
                <table class="table">
                    <thead><tr><th>患者</th><th>字段</th><th>变更</th><th>操作人</th></tr></thead>
                    <tbody>
                    <c:forEach var="log" items="${recentChangeList}">
                        <tr>
                            <td class="strong">${log.patientName}</td>
                            <td>${log.fieldName == 'phone' ? '手机号' : log.fieldName}</td>
                            <td class="num">${empty log.oldValue ? '-' : log.oldValue} → ${empty log.newValue ? '-' : log.newValue}</td>
                            <td>${empty log.operator ? '-' : log.operator}</td>
                        </tr>
                    </c:forEach>
                    <c:if test="${empty recentChangeList}">
                        <tr><td colspan="4" class="empty">暂无变更记录</td></tr>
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
