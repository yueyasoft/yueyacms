<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>登录 - 网站管理后台</title>
<link rel="stylesheet" href="${rc.contextPath}/assets/layui/css/layui.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/admin.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/shell.css">
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/layui-theme.css">
</head>
<body class="login-body">
<#-- Layui 登录框的样子：一张卡片，输入框前面带图标，名称写在输入框里的灰字上 -->
<div class="layui-card login-box">
    <div class="layui-card-body">
    <h1 class="login-title">网站管理后台</h1>
    <#if error??>
    <div class="alert alert-error">${error}</div>
    </#if>
    <form class="form" method="post" action="${rc.contextPath}/admin/login">
        <div class="form-row layui-input-wrap">
            <div class="layui-input-prefix"><i class="layui-icon layui-icon-username"></i></div>
            <input class="layui-input" id="username" name="username" type="text" value="${username!}" placeholder="账号" aria-label="账号" autocomplete="username" required autofocus>
        </div>
        <div class="form-row layui-input-wrap">
            <div class="layui-input-prefix"><i class="layui-icon layui-icon-password"></i></div>
            <input class="layui-input" id="password" name="password" type="password" placeholder="密码" aria-label="密码" autocomplete="current-password" required>
        </div>
        <#if captcha>
        <div class="form-row login-captcha">
            <div class="layui-input-wrap">
                <div class="layui-input-prefix"><i class="layui-icon layui-icon-vercode"></i></div>
                <input class="layui-input" id="captcha" name="captcha" type="text" maxlength="4" placeholder="验证码" aria-label="验证码" autocomplete="off" required>
            </div>
            <img src="${rc.contextPath}/admin/login/captcha" width="120" height="38" alt="验证码" title="看不清，点一下换一张"
                 onclick="this.src='${rc.contextPath}/admin/login/captcha?t=' + Date.now()">
        </div>
        </#if>
        <div class="form-actions">
            <button type="submit" class="layui-btn layui-btn-fluid">登录</button>
        </div>
    </form>
    </div>
</div>
<#-- 左侧菜单哪个展开着的记录（见 sidebar.js，名字都以 cms.menu. 开头）在这里清掉：每次登录进来菜单全部收着 -->
<script>
Object.keys(localStorage).forEach(function (key) {
    if (key.indexOf('cms.menu.') === 0) {
        localStorage.removeItem(key);
    }
});
</script>
</body>
</html>
