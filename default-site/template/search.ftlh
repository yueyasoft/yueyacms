<#-- 搜索结果页模板。访客搜索时由程序当场拼出来，不生成成文件，改了马上生效。
     keyword 是搜索词（没填时是空的），page 是标题里含有这个词的已发布内容的一页（新发布的在前），
     query 是翻页时要带上的参数，原样交给翻页条就行。
     搜索框可以放在任何模板里：<form action="${rc.contextPath}${urls.search()}"><input name="q"></form> -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=keyword?has_content?then("搜索：" + keyword, "搜索")>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">SEARCH</p>
        <h1>搜索</h1>
        <form class="search-form" action="${rc.contextPath}${urls.search()}" method="get">
            <input type="text" name="q" value="${keyword}" maxlength="50" placeholder="输入标题里的字" autocomplete="off">
            <button type="submit" class="btn btn-solid">搜索</button>
        </form>
    </div>
</section>

<div class="container news-page">
    <#if keyword?has_content>
    <p class="search-summary">标题里含有「${keyword}」的内容，共 ${page.total} 条</p>
    <#if page.items?size == 0>
    <div class="empty">没有找到，换个词试试</div>
    <#else>
    <ul class="article-list">
        <#list page.items as item>
        <li class="article-item">
            <span class="article-date">${item.publishAtText}</span>
            <div>
                <h2><a href="${rc.contextPath}${urls.content(item)}">${item.title}</a></h2>
                <#if item.description??>
                <p>${item.description}</p>
                </#if>
            </div>
        </li>
        </#list>
    </ul>
    </#if>
    <#if page.totalPages gt 1>
    <@pager.bar page=page url=rc.contextPath + urls.search() query=query />
    </#if>
    <#else>
    <div class="empty">在上面输入要找的词，按标题搜索</div>
    </#if>
</div>
</@layout.page>
