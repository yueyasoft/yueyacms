<#-- 通用出错页：网址不存在、请求不对、程序出错时，前台后台都显示这一页 -->
<#assign notFound = (status!0) == 404>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title>${notFound?then("页面不存在", "出错了")}</title>
<#-- 出错页不属于哪个站点，样式直接写在这里，不依赖任何站点的模板文件夹 -->
<style>
body {
    margin: 0;
    font-family: "Microsoft YaHei", "PingFang SC", "Helvetica Neue", Arial, sans-serif;
    font-size: 15px;
    line-height: 1.7;
    color: #1f2937;
    background: #f5f6f8;
}

.error-page {
    padding: 120px 20px;
    text-align: center;
}

.error-code {
    font-size: 72px;
    font-weight: bold;
    line-height: 1.2;
    color: #d1d5db;
}

.error-page a {
    color: #2563eb;
}
</style>
</head>
<body>
<div class="error-page">
    <div class="error-code">${status!}</div>
    <p>${notFound?then("您访问的页面不存在，可能已被删除，或者网址写错了。", "页面暂时无法显示，请稍后再试。")}</p>
    <a href="${(rc.contextPath)!}/">返回首页</a>
</div>
</body>
</html>
