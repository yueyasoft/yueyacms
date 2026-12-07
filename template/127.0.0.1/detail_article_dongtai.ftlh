<#-- 更新动态（文章栏目）的内容模板：category 是当前栏目，content 是这条文章 -->
<#import "layout.ftlh" as layout>
<#import "/common/content-extra.ftlh" as extra>
<@layout.page title=content.title keywords=content.keywords!"" description=content.description!"" activeId=category.id>
<@layout.breadcrumb category=category linkCategory=true />
<article class="container article-page">
    <header class="article-head">
        <h1>${content.title}</h1>
        <div class="article-meta">
            <span>${content.publishAtText}</span>
            <span>${category.name}</span>
            <#if content.author??><span>${content.author}</span></#if>
            <span>浏览 <@extra.views content=content /></span>
        </div>
    </header>
    <div class="article-body">
        <#if content.cover??>
        <img src="${rc.contextPath}${content.cover}" alt="">
        </#if>
        <#if content.subtitle??>
        <p class="article-lead">${content.subtitle}</p>
        </#if>
        <#-- 正文是带排版的填写项目，保存和显示前都过滤过危险代码，这里原样输出 -->
        <#if content.fields.body??>${content.fields.body?no_esc}</#if>
        <#if content.fields.gallery??>
        <div class="detail-images">
            <#list content.fields.gallery as image>
            <img src="${rc.contextPath}${image}" alt="">
            </#list>
        </div>
        </#if>
        <#if content.fields.attachment??>
        <p><a class="detail-link" href="${rc.contextPath}${content.fields.attachment}" download>下载附件</a></p>
        </#if>
    </div>
    <@extra.tags tags=tags />
    <@extra.neighbors />
    <@extra.related tags=tags />
    <p class="article-back"><a href="${rc.contextPath}${urls.category(category.code)}">&#8592; 返回${category.name}</a></p>
</article>
</@layout.page>
