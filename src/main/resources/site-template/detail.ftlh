<#-- 这个栏目的内容模板：先显示标题、时间、作者、来源、缩略图，再把栏目的填写项目按排序一个一个列出来，没填的不显示。
     category 是所属栏目，content 是这条内容，fieldViews 是逐项显示用的，tags 是这条内容的标签，previous、next 是上一篇、下一篇（没有时没有）。
     想要自己排版，可以直接用 content.fields.模板里用的名字 取某一项的值 -->
<#import "layout.ftlh" as layout>
<#import "/common/content-extra.ftlh" as extra>
<@layout.page title=content.title keywords=content.keywords!"" description=content.description!"" activeId=(category.parent.id)!category.id>
<@layout.breadcrumb category=category linkCategory=true />
<article class="article">
    <h1 class="article-title">${content.title}</h1>
    <div class="article-meta">
        <span>发布时间：${content.publishAtText}</span>
        <span>浏览：<@extra.views content=content /></span>
        <#if content.author??>
        <span>作者：${content.author}</span>
        </#if>
        <#if content.source??>
        <span>来源：<#if content.sourceUrl??><a href="${content.sourceUrl}" target="_blank" rel="nofollow noopener">${content.source}</a><#else>${content.source}</#if></span>
        </#if>
    </div>
    <#if content.cover??>
    <img class="detail-cover" src="${rc.contextPath}${content.cover}" alt="">
    </#if>
    <@extra.fields views=fieldViews />
    <@extra.tags tags=tags />
    <@extra.neighbors />
</article>
<@extra.related tags=tags />
</@layout.page>
