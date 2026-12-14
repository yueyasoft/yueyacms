<#-- 产品中心（产品栏目）的列表模板：category 是当前栏目，page 是已发布产品的一页。
     一行四张卡片：缩略图、名称、型号、价格，点卡片进详情。样式在 theme/product.css -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="product.css">
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">PRODUCTS</p>
        <h1>${category.name}<span class="hero-tag">演示模板</span></h1>
        <#if category.description??>
        <p>${category.description}</p>
        </#if>
    </div>
</section>

<div class="container pd-page">
    <#if page.items?size == 0>
    <div class="empty">这个栏目还没有发布内容</div>
    <#else>
    <ul class="pd-grid">
        <#list page.items as item>
        <#assign link = rc.contextPath + urls.content(item)>
        <li class="pd-card">
            <a class="pd-card-img" href="${link}">
                <#if item.cover??>
                <img src="${rc.contextPath}${item.cover}" alt="${item.title}" loading="lazy">
                </#if>
            </a>
            <div class="pd-card-body">
                <h2 class="pd-card-title"><a href="${link}">${item.title}</a></h2>
                <#if item.fields.model?has_content>
                <p class="pd-card-model">${item.fields.model}</p>
                </#if>
                <#if item.fields.price?has_content>
                <p class="pd-card-price"><small>¥</small>${item.fields.price?string("0.00")}<#if item.fields.unit?has_content><span> / ${item.fields.unit}</span></#if></p>
                </#if>
            </div>
        </li>
        </#list>
    </ul>
    </#if>
    <#if page.totalPages gt 1>
    <@pager.bar page=page url=rc.contextPath + urls.category(category.path) />
    </#if>
</div>
</@layout.page>
