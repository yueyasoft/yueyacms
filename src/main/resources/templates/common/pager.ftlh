<#-- 通用翻页条，前台后台共用。page 是一页数据（PageResult），url 是列表页的地址（不带页码）；
     query 是翻页时要一起带上的别的参数（比如搜索条件），写成 a=1&b=2 的样子，没有就不用写 -->
<#macro bar page url query="">
<#-- 前台的页面是生成好的静态文件（页面里带着 staticPages），翻页的网址是在 url 后面接 index_页码.html，第 1 页就是 url 本身；
     后台的列表是在 url 后面接 ?page=页码 -->
<#if staticPages!false>
<#local previousUrl = urls.paged(url, page.page - 1)>
<#local nextUrl = urls.paged(url, page.page + 1)>
<#else>
<#local start = url + "?" + query?has_content?then(query + "&", "")>
<#local previousUrl = start + "page=" + (page.page - 1)>
<#local nextUrl = start + "page=" + (page.page + 1)>
</#if>
<div class="pager">
    <span>共 ${page.total} 条</span>
    <#if page.hasPrevious>
    <a href="${previousUrl}">上一页</a>
    </#if>
    <span class="current">第 ${page.page} / ${page.totalPages} 页</span>
    <#if page.hasNext>
    <a href="${nextUrl}">下一页</a>
    </#if>
</div>
</#macro>
