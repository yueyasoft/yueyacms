<#-- 内容模板（文章用）：标题、时间、作者，下面直接是正文。要求栏目里有一个英文代号叫 body 的"带排版的正文"字段 -->
<#import "layout.ftlh" as layout>
<@layout.page title=content.title description=content.summary!"" activeId=category.id>
<@layout.breadcrumb category=category linkCategory=true />
<article class="article">
    <h1 class="article-title">${content.title}</h1>
    <div class="article-meta">
        <span>发布时间：${content.publishAtText}</span>
        <#if content.author??>
        <span>作者：${content.author}</span>
        </#if>
    </div>
    <#-- 正文是带排版的内容，保存和显示前都过滤过危险代码，所以这里原样输出 -->
    <div class="article-body">${(content.fields.body!"")?no_esc}</div>
</article>
</@layout.page>
