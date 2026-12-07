<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>登录 - 网站管理后台</title>
<link rel="stylesheet" href="${rc.contextPath}/assets/admin/admin.css">
</head>
<body class="login-body">
<div class="login-box">
    <h1 class="login-title">网站管理后台</h1>
    <#if error??>
    <div class="alert alert-error">${error}</div>
    </#if>
    <form class="form" method="post" action="${rc.contextPath}/admin/login">
        <div class="form-row">
            <label class="form-label" for="username">账号</label>
            <input class="form-input" id="username" name="username" type="text" value="${username!}" autocomplete="username" required autofocus>
        </div>
        <div class="form-row">
            <label class="form-label" for="password">密码</label>
            <input class="form-input" id="password" name="password" type="password" autocomplete="current-password" required>
        </div>
        <#if captcha>
        <div class="form-row">
            <label class="form-label" for="captcha">验证码</label>
            <div class="login-captcha">
                <input class="form-input" id="captcha" name="captcha" type="text" maxlength="4" autocomplete="off" required>
                <img src="${rc.contextPath}/admin/login/captcha" width="120" height="40" alt="验证码" title="看不清，点一下换一张"
                     onclick="this.src='${rc.contextPath}/admin/login/captcha?t=' + Date.now()">
            </div>
        </div>
        </#if>
        <div class="form-actions">
            <button type="submit" class="btn btn-primary btn-block">登录</button>
        </div>
    </form>
</div>
<#-- 左侧菜单展开、收起的记录（见 sidebar.js，名字都以 cms.menu. 开头）在这里清掉：每次登录进来菜单全部收着 -->
<script>
Object.keys(localStorage).forEach(function (key) {
    if (key.indexOf('cms.menu.') === 0) {
        localStorage.removeItem(key);
    }
});
</script>
</body>
</html>
