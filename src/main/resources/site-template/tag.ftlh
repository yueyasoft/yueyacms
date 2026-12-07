<#-- 标签页模板。tag 是当前标签，page 是打了这个标签的已发布内容的一页（各栏目的都有，新发布的在前） -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title="标签：" + tag.name>
<div class="breadcrumb">
    <a href="${rc.contextPath}${urls.home()}">首页</a>
    <span class="breadcrumb-separator">/</span>
    <span>标签：${tag.name}</span>
</div>
<h1 class="section-title">标签：${tag.name}</h1>
<#if page.items?size == 0>
<div class="empty">这个标签下还没有发布的内容</div>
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
<@pager.bar page=page url=rc.contextPath + urls.tag(tag) />
</#if>
</@layout.page>
