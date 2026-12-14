<#-- 新闻资讯（文章栏目）的列表模板：category 是当前栏目，page 是已发布文章的一页。
     卡片和底部的"最新文章"是同一种（在公共外框 layout.ftlh 里），这一页自己就是文章列表，所以不再显示"最新文章" -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id latest=false>
<section class="page-hero">
    <div class="container">
        <h1>${category.name}</h1>
    </div>
</section>

<div class="container plain-page">
    <#if page.items?size == 0>
    <div class="empty">这个栏目还没有发布内容</div>
    <#else>
    <div class="post-grid">
        <#list page.items as item>
        <@layout.postCard item=item />
        </#list>
    </div>
    </#if>
    <#if page.totalPages gt 1>
    <@pager.bar page=page url=rc.contextPath + urls.category(category.code) />
    </#if>
</div>
</@layout.page>
