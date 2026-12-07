<#-- 公共外框：首页、各单页、更新动态都用它。
     页头导航、底部各是一个单独的公用模板（header.ftlh、footer.ftlh），在这里引入。

     ====== 下面三行是全站共用的地址，以后只改这里，改完到「生成静态」把首页、栏目、内容、标签、404页面各生成一次 ======
     githubUrl   GitHub 上的项目地址。现在是空的，页面上显示"GitHub 即将开放"；填上地址以后变成能点的链接
     downloadUrl 安装包的下载地址。现在是空的，下载页显示"即将发布"；填上地址以后变成下载按钮
     version     最新版本号，例如 1.0.0。空着就不显示 -->
<#assign githubUrl = "">
<#assign downloadUrl = "">
<#assign version = "">

<#-- title 是页面自己的标题，后面接站点名称；keywords、description 不传就用站点设置里的；
     activeId 是导航里要高亮的栏目编号，0 表示高亮"首页"；
     css、js 是这一页另外要用的样式、脚本文件名（放在样式文件夹 theme 里），例如标签调用页的 docs.css、docs.js -->
<#macro page title="" keywords="" description="" activeId=0 css="" js="">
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
<#if css?has_content>
<link rel="stylesheet" href="${rc.contextPath}/theme/${css}">
</#if>
</head>
<body>
<#include "header.ftlh">
<main>
<#nested>
</main>
<#include "footer.ftlh">
<#if js?has_content>
<script src="${rc.contextPath}/theme/${js}" defer></script>
</#if>
</body>
</html>
</#macro>

<#-- GitHub 按钮：填了地址是链接，没填显示"即将开放"。style 是按钮的样子（btn-solid、btn-ghost、btn-light、btn-line） -->
<#macro github style="btn-ghost">
<#if githubUrl?has_content>
<a class="btn ${style}" href="${githubUrl}" target="_blank" rel="noopener">GitHub</a>
<#else>
<span class="btn ${style} btn-off">GitHub 即将开放</span>
</#if>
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

<#-- 页面最下面的黑色宣传条。title 是大字，text 是小字，下面两个按钮固定是"下载"和 GitHub -->
<#macro cta title text>
<section class="cta">
    <div class="container cta-inner">
        <div>
            <h2>${title}</h2>
            <p>${text}</p>
        </div>
        <div class="cta-actions">
            <a class="btn btn-gold" href="${rc.contextPath}${urls.category("xiazai")}">免费下载</a>
            <@github style="btn-line" />
        </div>
    </div>
</section>
</#macro>
