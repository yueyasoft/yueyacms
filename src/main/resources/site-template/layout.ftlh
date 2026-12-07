<#-- 公共外框，这个站点的首页、栏目页、内容页都用它。
     这个站点的模板都在同一个文件夹里（模板文件夹/域名/），别的模板开头写 <#import "layout.ftlh" as layout> 就能用。
     页头导航（header.ftlh）+ 内容区 + 底部（footer.ftlh）。各页面用 <@layout.page> 包住自己的内容。
     页头导航和底部各是一个单独的公用模板，在这里引入；要改它们去改那两个文件。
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
<#-- styleUrl 是这个站点样式文件的网址 -->
<link rel="stylesheet" href="${rc.contextPath}${styleUrl}">
</head>
<body>
<#include "header.ftlh">
<main class="container site-main">
    <#nested>
</main>
<#include "footer.ftlh">
</body>
</html>
</#macro>

<#-- 面包屑：首页 / 大栏目 / 下级栏目。linkCategory 表示当前栏目名要不要带链接（内容页带，栏目页自己不带） -->
<#macro breadcrumb category linkCategory=false>
<div class="breadcrumb">
    <a href="${rc.contextPath}${urls.home()}">首页</a>
    <span class="breadcrumb-separator">/</span>
    <#if category.parent??>
    <a href="${rc.contextPath}${urls.category(category.parent)}">${category.parent.name}</a>
    <span class="breadcrumb-separator">/</span>
    </#if>
    <#if linkCategory>
    <a href="${rc.contextPath}${urls.category(category)}">${category.name}</a>
    <#else>
    <span>${category.name}</span>
    </#if>
</div>
</#macro>
