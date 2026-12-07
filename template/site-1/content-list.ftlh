<#-- 内容列表，首页和栏目页共用。contents 是要显示的内容，emptyText 是一条都没有时显示的话 -->
<#macro list contents emptyText>
<#if contents?size == 0>
<div class="empty">${emptyText}</div>
<#else>
<ul class="article-list">
    <#list contents as item>
    <#local link = rc.contextPath + urls.content(item)>
    <li class="article-item">
        <#if item.cover??>
        <a class="article-item-cover" href="${link}"><img src="${rc.contextPath}${item.cover}" alt=""></a>
        </#if>
        <div class="article-item-text">
            <h2 class="article-item-title">
                <#if item.top><span class="tag-top">置顶</span></#if>
                <a href="${link}">${item.title}</a>
            </h2>
            <#if item.summary??>
            <p class="article-item-summary">${item.summary}</p>
            </#if>
            <div class="article-item-meta">
                <a href="${rc.contextPath}${urls.category(item.categoryCode)}">${item.categoryName}</a>
                <span>${item.publishAtText}</span>
            </div>
        </div>
    </li>
    </#list>
</ul>
</#if>
</#macro>
