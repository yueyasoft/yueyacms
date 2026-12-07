<#-- 公共外框：首页、各单页、新闻页都用它。
     页头导航、底部各是一个单独的公用模板（header.ftlh、footer.ftlh），在这里引入。
     title 是页面自己的标题，后面接站点名称；keywords、description 不传就用站点设置里的；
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
<link rel="stylesheet" href="${rc.contextPath}${styleUrl}">
</head>
<body>
<#include "header.ftlh">
<main>
<#nested>
</main>
<#include "footer.ftlh">
</body>
</html>
</#macro>

<#-- 面包屑：首页 / 栏目。linkCategory 表示栏目名要不要带链接（内容页带，栏目页自己不带） -->
<#macro breadcrumb category linkCategory=false>
<div class="container crumb">
    <a href="${rc.contextPath}${urls.home()}">首页</a>
    <span>/</span>
    <#if linkCategory>
    <a href="${rc.contextPath}${urls.category(category.code)}">${category.name}</a>
    <#else>
    <span class="crumb-now">${category.name}</span>
    </#if>
</div>
</#macro>
