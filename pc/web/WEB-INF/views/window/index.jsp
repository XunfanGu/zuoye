<%@ page contentType="text/html; charset=UTF-8" pageEncoding="UTF-8" %>
<%@ taglib prefix="c" uri="jakarta.tags.core" %>
<%@ taglib prefix="fmt" uri="jakarta.tags.fmt" %>
<c:set var="activeMenu" value="home"/>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
    <meta charset="UTF-8">
    <meta name="viewport" content="width=device-width, initial-scale=1.0">
    <title>窗口工作台 · 安康诊所</title>
    <link rel="stylesheet" href="${pageContext.request.contextPath}/css/style.css">
</head>
<body class="page" data-ctx="${pageContext.request.contextPath}" data-realtime="window">
<%@ include file="/WEB-INF/jspf/header.jspf" %>
<div class="container">
    <div class="page-head">
        <div>
            <h1>窗口工作台</h1>
            <p>今日共 ${stats.total} 笔挂号，数据实时读取数据库，窗口与自助机同步</p>
        </div>
        <div class="actions">
            <a class="btn btn-primary" href="${ctx}/window/register">开始挂号</a>
            <a class="btn btn-ghost" href="${ctx}/window/patient">患者建档</a>
            <a class="btn btn-ghost" href="${ctx}/window/settlements">收费结算</a>
        </div>
    </div>

    <div class="stats">
        <div class="stat">
            <div class="stat-label">今日挂号总量</div>
            <div class="stat-value">${stats.total}</div>
            <div class="stat-foot">含人工窗口与自助机</div>
        </div>
        <div class="stat warn">
            <div class="stat-label">待诊人数</div>
            <div class="stat-value">${stats.waiting}</div>
            <div class="stat-foot">等待医生叫号</div>
        </div>
        <div class="stat ok">
            <div class="stat-label">已接诊</div>
            <div class="stat-value">${stats.visited}</div>
            <div class="stat-foot">医生已完成接诊</div>
        </div>
        <div class="stat red">
            <div class="stat-label">今日收入（元）</div>
            <div class="stat-value"><fmt:formatNumber value="${stats.income}" pattern="0.00"/></div>
            <div class="stat-foot">已扣除退费红冲金额</div>
        </div>
    </div>

    <div class="grid grid-2">
        <div class="card">
            <div class="card-head"><h2>窗口业务办理</h2><span>收费员 / 管理员</span></div>
            <div class="card-body">
                <div class="grid grid-3">
                    <a class="entry-card" href="${ctx}/window/patient">
                        <div class="entry-icon">01</div>
                        <h3>患者建档</h3>
                        <p>生成 P0001 就诊号</p>
                    </a>
                    <a class="entry-card" href="${ctx}/window/register">
                        <div class="entry-icon">02</div>
                        <h3>窗口挂号</h3>
                        <p>科室医生号源联动</p>
                    </a>
                    <a class="entry-card" href="${ctx}/window/registers">
                        <div class="entry-icon">03</div>
                        <h3>挂号记录 / 退号</h3>
                        <p>详情页办理退号退费</p>
                    </a>
                </div>
            </div>
        </div>

        <div class="card">
            <div class="card-head"><h2>业务提示</h2><span>日常操作规范</span></div>
            <div class="card-body">
                <div class="alert alert-info" style="margin-bottom:14px">
                    号源实时扣减，同一号源多人同时挂号时仅一人成功，不会出现超卖。
                </div>
                <ul style="margin:0;padding-left:18px;color:#4a4a45;line-height:2.1;font-size:13px">
                    <li>挂号完成后请核对凭条上的科室、医生与就诊时段</li>
                    <li>退号后号源自动释放，并按原路生成退费流水</li>
                    <li>已叫号或已接诊的挂号单不能退号，请先联系接诊医生</li>
                    <li>医生按候诊顺序叫号，接诊时登记病种与诊断</li>
                </ul>
            </div>
        </div>
    </div>
</div>
<%@ include file="/WEB-INF/jspf/footer.jspf" %>
</body>
</html>
