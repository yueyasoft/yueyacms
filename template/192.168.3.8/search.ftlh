<#-- 搜索结果页模板。访客搜索时由程序当场拼出来，不生成成文件，改了马上生效。
     keyword 是搜索词（没填时是空的），page 是标题里含有这个词的已发布内容的一页（本站各栏目的都有，新发布的在前），
     query 是翻页时要带上的参数，原样交给翻页条就行。
     搜索框可以放在任何模板里：<form action="${rc.contextPath}${urls.search()}"><input name="q"></form>；
     只想搜一个栏目，就在表单里再加 <input type="hidden" name="category" value="栏目英文代号"> -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=keyword?has_content?then("搜索：" + keyword, "搜索")>
<div class="breadcrumb">
    <a href="${rc.contextPath}${urls.home()}">首页</a>
    <span class="breadcrumb-separator">/</span>
    <span>搜索</span>
</div>
<form class="search-form" action="${rc.contextPath}${urls.search()}" method="get">
    <input type="text" name="q" value="${keyword}" maxlength="50" placeholder="输入标题里的字">
    <button type="submit">搜索</button>
</form>
<#if keyword?has_content>
<h1 class="section-title">标题里含有「${keyword}」的内容，共 ${page.total} 条</h1>
<#if page.items?size == 0>
<div class="empty">没有找到，换个词试试</div>
<#else>
<ul class="article-list">
    <#list page.items as item>
    <#assign link = rc.contextPath + urls.content(item)>
    <li class="article-item">
        <#if item.cover??>
        <a class="article-item-cover" href="${link}"><img src="${rc.contextPath}${item.cover}" alt=""></a>
        </#if>
        <div class="article-item-text">
            <h2 class="article-item-title"><a href="${link}">${item.title}</a></h2>
            <#if item.description??>
            <p class="article-item-summary">${item.description}</p>
            </#if>
            <div class="article-item-meta">
                <a href="${rc.contextPath}${urls.category(item.categoryPath)}">${item.categoryName}</a>
                <span>${item.publishAtText}</span>
            </div>
        </div>
    </li>
    </#list>
</ul>
</#if>
<#if page.totalPages gt 1>
<@pager.bar page=page url=rc.contextPath + urls.search() query=query />
</#if>
</#if>
</@layout.page>
