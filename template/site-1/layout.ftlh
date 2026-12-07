<#-- 页面的通用外框：页头（站点名称 + 栏目导航）+ 内容区 + 页脚。各页面用 <@layout.page> 包住自己的内容。
     title 是页面自己的标题，后面统一接上站点名称；没有标题就只显示站点名称；
     keywords、description 是给搜索引擎看的关键词和简介，不传就用站点设置里的；
     activeId 是导航里要高亮的栏目编号，0 表示高亮"首页" -->
<#macro page title="" keywords="" description="" activeId=0>
<#local pageKeywords = keywords?has_content?then(keywords, site.keywords!"")>
<#local pageDescription = description?has_content?then(description, site.description!"")>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<title><#if title?has_content>${title} - </#if>${site.name}</title>
<#if pageKeywords?has_content>
<meta name="keywords" content="${pageKeywords}">
</#if>
<#if pageDescription?has_content>
<meta name="description" content="${pageDescription}">
</#if>
<#-- theme 是这个站点 static 文件夹的网址，样式、脚本、图片都放在那里 -->
<link rel="stylesheet" href="${rc.contextPath}${theme}/front.css">
</head>
<body>
<header class="site-header">
    <div class="container site-header-inner">
        <a class="site-name" href="${rc.contextPath}${urls.home()}">${site.name}</a>
        <nav class="site-nav">
            <a<#if activeId == 0> class="active"</#if> href="${rc.contextPath}${urls.home()}">首页</a>
            <#list nav as item>
            <a<#if item.id == activeId> class="active"</#if> href="${rc.contextPath}${urls.category(item.code)}">${item.name}</a>
            </#list>
        </nav>
    </div>
</header>
<main class="container site-main">
    <#nested>
</main>
<footer class="site-footer">
    <div class="container">&copy; ${site.name}</div>
</footer>
</body>
</html>
</#macro>

<#-- 面包屑：首页 / 栏目。linkCategory 表示栏目名要不要带链接（内容页带，栏目页自己不带） -->
<#macro breadcrumb category linkCategory=false>
<div class="breadcrumb">
    <a href="${rc.contextPath}${urls.home()}">首页</a>
    <span class="breadcrumb-separator">/</span>
    <#if linkCategory>
    <a href="${rc.contextPath}${urls.category(category.code)}">${category.name}</a>
    <#else>
    <span>${category.name}</span>
    </#if>
</div>
</#macro>
