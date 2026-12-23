<#-- 专题栏目的内容模板：一个专题一页。先显示标题、副标题、大图（缩略图）、正文，
     再列出调用栏目里标签或关键词和这个专题的关键词相同的内容，最新发布的在前，最多 10 条。
     category 是专题栏目，content 是这个专题，fieldViews 是逐项显示用的。
     category="source" 是专题栏目设的调用栏目（大栏目连它的下级栏目），sameKeywords=true 是按这个专题的关键词找。
     取到的每一条带着它所在栏目自己的全部项目，用 item.fields.项目代号 取 -->
<#import "layout.ftlh" as layout>
<#import "/common/content-extra.ftlh" as extra>
<@layout.page title=content.title keywords=content.keywords!"" description=content.description!"" activeId=category.id>
<@layout.breadcrumb category=category linkCategory=true />
<article class="article">
    <h1 class="article-title">${content.title}</h1>
    <#if content.subtitle??>
    <div class="article-meta">
        <span>${content.subtitle}</span>
    </div>
    </#if>
    <#if content.cover??>
    <img class="detail-cover" src="${rc.contextPath}${content.cover}" alt="">
    </#if>
    <@extra.fields views=fieldViews />
</article>
<div class="related-boxes">
    <@contentList category="source" sameKeywords=true order="latest" count=10 ; items>
    <@extra.links title="相关内容" items=items />
    </@contentList>
</div>
</@layout.page>
