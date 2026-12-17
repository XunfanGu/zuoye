<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<c:set var="activeMenu" value="diseases"/>
<c:set var="ratioPercent" value="${editDisease.insuranceRatio * 100}"/>
<c:set var="selfPercent" value="${editDisease.miSelfRatio * 100}"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>${empty editDisease ? '新增病种' : '编辑病种'} · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="admin">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>${empty editDisease ? '新增病种' : '编辑病种'}</h1>
            <p>${empty editDisease ? '同步维护医保目录对照' : '修改后仅影响后续接诊'}</p>
        </div>
        <div class="actions">
            <a class="btn btn-ghost" href="${ctx}/admin/diseases">返回病种列表</a>
        </div>
    </div>

    <div class="card">
        <div class="card-head">
            <h2>病种与医保对照</h2>
            <span>${empty editDisease ? '医保编码需与平台目录一致' : '已有病种不允许变更所属科室'}</span>
        </div>
        <div class="card-body">
            <form action="${ctx}/admin/disease/${empty editDisease ? 'add' : 'update'}" method="post" class="form-grid">
                <c:if test="${not empty editDisease}">
                    <input type="hidden" name="id" value="${editDisease.id}">
                </c:if>
                <div class="field">
                    <label>病种名称</label>
                    <input type="text" name="name" maxlength="80" required
                           value="${editDisease.name}">
                </div>
                <div class="field">
                    <label>所属科室</label>
                    <select name="deptId" ${empty editDisease ? 'required' : 'disabled'}>
                        <c:forEach var="d" items="${deptList}">
                            <option value="${d.id}" ${editDisease.deptId == d.id ? 'selected' : ''}>${d.name}</option>
                        </c:forEach>
                    </select>
                </div>
                <div class="field">
                    <label>诊疗费（元）</label>
                    <input type="number" name="treatFee" min="0" step="0.01" required
                           value="${editDisease.treatFee}">
                </div>
                <div class="field">
                    <label>医保比例（%）</label>
                    <input type="number" name="insuranceRatio" min="0" max="100" step="0.01" required
                           value="${ratioPercent}">
                </div>
                <div class="field">
                    <label>医保项目编码</label>
                    <input type="text" name="itemCode" maxlength="30" required
                           value="${editDisease.miItemCode}" placeholder="例如 ZL1006">
                </div>
                <div class="field">
                    <label>医保项目名称</label>
                    <input type="text" name="itemName" maxlength="80"
                           value="${editDisease.miItemName}" placeholder="默认同病种名称">
                </div>
                <div class="field">
                    <label>目录类别</label>
                    <select name="category">
                        <option value="甲" ${editDisease.miCategory == '甲' ? 'selected' : ''}>甲类</option>
                        <option value="乙" ${editDisease.miCategory == '乙' ? 'selected' : ''}>乙类</option>
                    </select>
                </div>
                <div class="field">
                    <label>乙类先行自付（%）</label>
                    <input type="number" name="selfRatio" min="0" max="100" step="0.01"
                           value="${selfPercent}">
                    <div class="hint">甲类填 0；乙类按当地政策填写</div>
                </div>
                <div class="field full">
                    <label>病种说明</label>
                    <input type="text" name="description" maxlength="200" value="${editDisease.description}"
                           placeholder="例如：门诊常见病，医保统筹报销比例">
                </div>
                <div class="full" style="display:flex;justify-content:flex-end;gap:10px">
                    <a class="btn btn-ghost" href="${ctx}/admin/diseases">取消</a>
                    <button class="btn btn-primary" type="submit">${empty editDisease ? '创建病种' : '保存修改'}</button>
                </div>
            </form>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
