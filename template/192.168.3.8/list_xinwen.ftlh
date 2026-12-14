<#-- 这个栏目的列表模板。category 是当前栏目，page 是这个栏目里已发布内容的一页 -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=(category.parent.id)!category.id>
<@layout.breadcrumb category=category />
<h1 class="section-title">${category.name}</h1>
<#-- 大栏目的栏目页：列出设成导航显示的下级栏目，内容列表里连全部下级栏目的内容一起列 -->
<#assign subNav = category.children?filter(child -> child.visible)>
<#if subNav?has_content>
<div class="sub-nav">
    <#list subNav as child>
    <a href="${rc.contextPath}${urls.category(child)}">${child.name}</a>
    </#list>
</div>
</#if>
<#if page.items?size == 0>
<div class="empty">这个栏目还没有发布的内容</div>
<#else>
<ul class="article-list">
    <#list page.items as item>
    <#assign link = rc.contextPath + urls.content(item)>
    <li class="article-item">
        <#if item.cover??>
        <a class="article-item-cover" href="${link}"><img src="${rc.contextPath}${item.cover}" alt=""></a>
        </#if>
        <div class="article-item-text">
            <h2 class="article-item-title">
                <#if item.top><span class="tag-top">置顶</span></#if>
                <a href="${link}">${item.title}</a>
            </h2>
            <#if item.description??>
            <p class="article-item-summary">${item.description}</p>
            </#if>
            <div class="article-item-meta">
                <span>${item.publishAtText}</span>
            </div>
        </div>
    </li>
    </#list>
</ul>
</#if>
<#if page.totalPages gt 1>
<@pager.bar page=page url=rc.contextPath + urls.category(category) />
</#if>
</@layout.page>
