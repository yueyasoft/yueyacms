<#-- 后台内容列表最上面那一行，栏目内容列表和全站内容页都用。
     照 WordPress 的文章列表排：左边是状态页签，右边是搜索框（后面还能再放别的，比如"新增内容"按钮） -->

<#-- tabs 是一排 ContentStatusTab，url 是列表的地址，filter 是现在的条件。
     搜索框提交到「全站内容」页（ContentSearchController），只按标题、副标题搜，搜全站。
     这个标签里面包着的东西放在搜索框后面 -->
<#macro head tabs url filter>
<div class="list-head">
    <div class="layui-tab layui-tab-brief list-tabs">
        <ul class="layui-tab-title">
            <#list tabs as tab>
            <#local parts = []>
            <#if filter.queryWithoutStatus?has_content><#local parts = parts + [filter.queryWithoutStatus]></#if>
            <#if tab.status()??><#local parts = parts + ["status=" + tab.status()?c]></#if>
            <li<#if tab.active()> class="layui-this"</#if>><a href="${url}<#if parts?has_content>?${parts?join("&")}</#if>">${tab.label()}<span class="list-tab-count">${tab.count()?c}</span></a></li>
            </#list>
        </ul>
    </div>
    <div class="list-head-right">
        <form class="list-search" method="get" action="${rc.contextPath}/admin/content/search">
            <div class="layui-input-wrap">
                <input class="layui-input" name="keyword" type="text" value="${filter.keyword!}" maxlength="50" placeholder="搜索标题" aria-label="搜索标题">
                <button type="submit" class="layui-input-suffix list-search-button" aria-label="搜索"><i class="layui-icon layui-icon-search"></i></button>
            </div>
        </form>
        <#nested>
    </div>
</div>
</#macro>

<#-- 标题后面的记号：置顶、头条、推荐 -->
<#macro flags item>
<#if item.top><span class="layui-badge-rim title-flag">置顶</span></#if><#if item.headline><span class="layui-badge-rim title-flag">头条</span></#if><#if item.recommend><span class="layui-badge-rim title-flag">推荐</span></#if>
</#macro>
