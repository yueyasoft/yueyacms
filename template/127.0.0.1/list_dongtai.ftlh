<#-- 更新动态（文章栏目）的列表模板：category 是当前栏目，page 是已发布文章的一页 -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=(category.title!category.name) keywords=category.keywords!"" description=category.description!"" activeId=category.id>
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">CHANGELOG</p>
        <h1>${category.name}</h1>
        <p>版本更新记录、公告和使用技巧。</p>
    </div>
</section>

<div class="container news-page">
    <#if page.items?size == 0>
    <div class="empty">这个栏目还没有发布内容</div>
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
    <@pager.bar page=page url=rc.contextPath + urls.category(category.code) />
    </#if>
</div>
</@layout.page>
