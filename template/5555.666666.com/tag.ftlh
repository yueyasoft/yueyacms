<#-- 标签页模板。tag 是当前标签，page 是打了这个标签的已发布内容的一页 -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title="标签：" + tag.name>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">TAG</p>
        <h1>标签：${tag.name}</h1>
    </div>
</section>
<div class="container news-page">
    <#if page.items?size == 0>
    <div class="empty">这个标签下还没有发布的内容</div>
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
    <@pager.bar page=page url=rc.contextPath + urls.tag(tag) />
    </#if>
</div>
</@layout.page>
