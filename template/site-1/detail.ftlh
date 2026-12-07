<#-- 内容模板（默认，通用）：先显示标题、时间、作者、缩略图，再把栏目的字段按排序一个一个列出来，没填的不显示。
     category 是所属栏目，content 是这条内容，fieldViews 是逐个字段显示用的。
     想要自己排版，可以新建一个模板，直接用 content.fields.字段英文代号 取某个字段的值 -->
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
    <#if content.cover??>
    <img class="detail-cover" src="${rc.contextPath}${content.cover}" alt="">
    </#if>
    <#list fieldViews as view>
    <#if view.filled>
    <#assign type = view.field.fieldType.name()>
    <#if type == "RICHTEXT">
    <h2 class="detail-field-title">${view.field.name}</h2>
    <#-- 带排版的内容，保存和显示前都过滤过危险代码，所以这里原样输出 -->
    <div class="article-body">${view.text?no_esc}</div>
    <#elseif type == "TEXTAREA">
    <h2 class="detail-field-title">${view.field.name}</h2>
    <div class="detail-field-text">${view.text}</div>
    <#elseif type == "IMAGE" || type == "IMAGES">
    <h2 class="detail-field-title">${view.field.name}</h2>
    <div class="detail-images">
        <#list view.images as image>
        <img src="${rc.contextPath}${image}" alt="">
        </#list>
    </div>
    <#else>
    <div class="detail-field-line">
        <span class="detail-field-name">${view.field.name}：</span>${view.text}
    </div>
    </#if>
    </#if>
    </#list>
</article>
</@layout.page>
