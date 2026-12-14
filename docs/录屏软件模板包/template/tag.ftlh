<#-- 标签页模板。tag 是当前标签，page 是打了这个标签的已发布内容的一页。
     这个站没有发内容的栏目时，这一页平时不会出现 -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title="标签：" + tag.name>
<section class="page-hero">
    <div class="container">
        <h1>标签：${tag.name}</h1>
    </div>
</section>
<div class="container plain-page">
    <#if page.items?size == 0>
    <div class="empty">这个标签下还没有发布的内容</div>
    <#else>
    <ul class="page-list">
        <#list page.items as item>
        <li>
            <h2><a href="${rc.contextPath}${urls.content(item)}">${item.title}</a></h2>
            <#if item.description??>
            <p>${item.description}</p>
            </#if>
        </li>
        </#list>
    </ul>
    </#if>
    <#if page.totalPages gt 1>
    <@pager.bar page=page url=rc.contextPath + urls.tag(tag) />
    </#if>
</div>
</@layout.page>
