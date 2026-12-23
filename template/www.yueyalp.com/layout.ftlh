<#-- 公共外框：首页、五个单页都用它。页头、页脚各是一个单独的公用模板，在这里引入。
     样式在站点的 theme 文件夹：front.css 是全站基础样式（就是后台「站点样式」里那一份），
     icons.css 是图标，layout.css 是页头页脚，components.css 是卡片截图框这些，页面自己的样式由 page 的 css 参数带进来。

     ====== 下面几行是全站共用的内容，以后只改这里 ======
     githubUrl   源码地址，页头、页脚、首页、开源声明、更新记录、使用教程里的 GitHub 链接都用它
     downloadUrl 安装包的下载地址，下载页的"下载安装包"按钮用它。本站的文件写 /upload/年月/文件名，别的网站的写完整网址
     email       联系邮箱，页脚和使用教程里显示
     icpNo       备案号，页脚最下面显示，点了打开工信部备案查询网站
     version、releaseDate、fileSize、system 是下载页上的版本信息 -->
<#assign githubUrl = "https://github.com/yueyasoft/yueyalp">
<#assign downloadUrl = "/upload/202612/6fb68da7043342599e63e351a2d0d5b1.exe">
<#assign email = "1614774270@qq.com">
<#assign icpNo = "粤ICP备2025361091号">
<#assign version = "1.0.0">
<#assign releaseDate = "2026-12-10">
<#assign fileSize = "约 115 MB">
<#assign system = "Windows 10 / 11（64 位）">

<#-- 把带排版的正文变成一段纯文字，取前 100 个字。文章、专题没填描述时，网页描述用它 -->
<#function plainText html>
    <#local text = html?replace("<[^>]*>", "", "r")?replace("&nbsp;", " ")?replace("&lt;", "<")?replace("&gt;", ">")
            ?replace("&quot;", "\"")?replace("&#39;", "'")?replace("&amp;", "&")?replace("\\s+", " ", "r")?trim>
    <#return text[0..*100]>
</#function>

<#-- title 是页面自己的标题，后面用短下划线接站点名称；keywords、description 不传就不输出；
     activeId 是导航里要高亮的栏目编号，0 表示高亮"首页"；
     css、js 是这一页另外要用的样式、脚本文件名（放在 theme 文件夹里）；
     latest 是要不要在页面靠后、底部上面显示"最新文章"，新闻列表页自己就是文章列表，传 false 关掉；
     friendLinks 是要不要在"最新文章"下面显示友情链接（links.ftlh），只有首页传 true -->
<#macro page title="" keywords="" description="" activeId=0 css="" js="" latest=true friendLinks=false>
<!DOCTYPE html>
<html lang="zh-CN">
<head>
<meta charset="utf-8">
<meta name="viewport" content="width=device-width, initial-scale=1">
<meta name="renderer" content="webkit">
<title><#if title?has_content>${title}_</#if>${site.name}</title>
<#if keywords?has_content>
<meta name="keywords" content="${keywords}">
</#if>
<#if description?has_content>
<meta name="description" content="${description}">
</#if>
<link rel="icon" href="${rc.contextPath}/theme/favicon.ico">
<link rel="stylesheet" href="${rc.contextPath}${styleUrl}">
<link rel="stylesheet" href="${rc.contextPath}/theme/icons.css">
<link rel="stylesheet" href="${rc.contextPath}/theme/layout.css">
<link rel="stylesheet" href="${rc.contextPath}/theme/components.css">
<#if css?has_content>
<link rel="stylesheet" href="${rc.contextPath}/theme/${css}">
</#if>
<script src="${rc.contextPath}/theme/nav.js" defer></script>
</head>
<body>
<#include "header.ftlh">
<main>
<#nested>
<#if latest>
<@latestPosts />
</#if>
<#if friendLinks>
<#include "links.ftlh">
</#if>
</main>
<#include "footer.ftlh">
<#if js?has_content>
<script src="${rc.contextPath}/theme/${js}" defer></script>
</#if>
</body>
</html>
</#macro>

<#-- GitHub 按钮 -->
<#macro github style="">
<a class="btn ${style}" href="${githubUrl}" target="_blank" rel="noopener"><i class="icon icon-github"></i>GitHub 源码</a>
</#macro>

<#-- 一张文章卡片：上面缩略图，下面标题（最多两行，多出来的用省略号）。没传缩略图的显示一块浅色底。
     最新文章和新闻列表页共用 -->
<#macro postCard item>
<a class="post-card" href="${rc.contextPath}${urls.content(item)}">
    <span class="post-card-img">
        <#if item.cover??>
        <img src="${rc.contextPath}${item.cover}" alt="" loading="lazy">
        </#if>
    </span>
    <span class="post-card-title">${item.title}</span>
</a>
</#macro>

<#-- 最新文章：新闻资讯栏目（代号 xinwen）里最新的 4 篇带缩略图的，一篇都没有时这一块不显示。
     在文章页上，正在看的这一篇不算在里面 -->
<#macro latestPosts>
<@contentList category="xinwen" order="latest" count=4 coverOnly=true ; items>
<#if items?has_content>
<section class="section latest-posts">
    <div class="container">
        <div class="latest-posts-head">
            <h2>最新文章</h2>
            <a class="link-arrow" href="${rc.contextPath}${urls.category("xinwen")}">查看全部<i class="icon icon-arrow-right"></i></a>
        </div>
        <div class="post-grid">
            <#list items as item>
            <@postCard item=item />
            </#list>
        </div>
    </div>
</section>
</#if>
</@contentList>
</#macro>
