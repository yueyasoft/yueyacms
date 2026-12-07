<#-- 首页模板。contents 是全站各栏目里最新发布的内容。
     最后一行引入友情链接模板（links.ftlh），友情链接就显示在首页内容的下面、底部的上面 -->
<#import "layout.ftlh" as layout>
<@layout.page title=site.title!"">
<h1 class="section-title">最新内容</h1>
<#if contents?size == 0>
<div class="empty">还没有发布的内容</div>
<#else>
<ul class="article-list">
    <#list contents as item>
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
<#include "links.ftlh">
</@layout.page>
