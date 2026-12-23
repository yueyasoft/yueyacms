<#-- 专题栏目的内容模板：一个专题一页。上面是标题、副标题、大图、正文，下面是相关文章卡片（缩略图 + 标题，标题最多两行）。
     相关文章是调用栏目里标签或关键词和这个专题的关键词相同的，最新发布的在前，最多 10 篇；一篇都没有时卡片这一块不显示。
     这一页不显示公共外框里的"最新文章" -->
<#import "layout.ftlh" as layout>
<#-- 描述没填就取正文前 100 个字 -->
<#assign pageDescription = content.description?has_content?then(content.description, layout.plainText(content.fields.body!""))>
<@layout.page title=content.title keywords=content.keywords!"" description=pageDescription activeId=category.id latest=false>
<div class="container post-layout">
<article class="post-page">
    <header class="post-head">
        <h1>${content.title}</h1>
    </header>
    <div class="post-body">
        <#if content.subtitle??>
        <p class="post-lead">${content.subtitle}</p>
        </#if>
        <#if content.cover??>
        <img src="${rc.contextPath}${content.cover}" alt="">
        </#if>
        <#-- 正文是带排版的填写项目，保存和显示前都过滤过危险代码，这里原样输出 -->
        <#if content.fields.body??>${content.fields.body?no_esc}</#if>
    </div>
    <@contentList category="source" sameKeywords=true order="latest" count=10 ; items>
    <#if items?has_content>
    <div class="post-grid special-posts">
        <#list items as item>
        <@layout.postCard item=item />
        </#list>
    </div>
    </#if>
    </@contentList>
</article>
</div>
</@layout.page>
