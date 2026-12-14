<#-- 软件下载（软件下载栏目）的列表模板，照华军软件园、腾讯软件中心排：一行一个软件。
     左边是图标（缩略图），中间是名称、版本号、大小语言授权几个小标签和简介，右边是更新时间、下载次数和"下载"按钮。
     category 是当前栏目，page 是已发布软件的一页。样式在 theme/software.css -->
<#import "layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<@layout.page title=category.title!"" keywords=category.keywords!"" description=category.description!"" activeId=category.id css="software.css">
<section class="page-hero">
    <div class="container">
        <p class="eyebrow">DOWNLOADS</p>
        <h1>${category.name}<span class="hero-tag">演示模板</span></h1>
        <#if category.description??>
        <p>${category.description}</p>
        </#if>
    </div>
</section>

<div class="container sw-page">
    <#if page.items?size == 0>
    <div class="empty">这个栏目还没有发布内容</div>
    <#else>
    <ul class="sw-list">
        <#list page.items as item>
        <#assign link = rc.contextPath + urls.content(item)>
        <li class="sw-item">
            <a class="sw-icon" href="${link}">
                <#if item.cover??>
                <img src="${rc.contextPath}${item.cover}" alt="${item.title}" loading="lazy">
                </#if>
            </a>
            <div class="sw-item-main">
                <h2 class="sw-item-title">
                    <a href="${link}">${item.title}</a>
                    <#if item.fields.version?has_content>
                    <span class="sw-version">${item.fields.version}</span>
                    </#if>
                </h2>
                <div class="sw-chips">
                    <#list ["file_size", "language", "license", "platform"] as code>
                    <#if item.fields[code]?has_content>
                    <span>${item.fields[code]}</span>
                    </#if>
                    </#list>
                </div>
                <#if item.description??>
                <p class="sw-item-desc">${item.description}</p>
                </#if>
            </div>
            <div class="sw-item-side">
                <span class="sw-item-date">${item.publishAtText}</span>
                <#if item.fields.downloads?has_content>
                <span class="sw-item-count">${item.fields.downloads} 次下载</span>
                </#if>
                <a class="btn btn-solid sw-item-btn" href="${link}">下载</a>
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
