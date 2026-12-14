<#-- 后台列表的翻页条，带页码（照 Layui 翻页条 laypage 的样子）：共几条、上一页、页码、下一页。
     page 是一页数据（PageResult），url 是列表的地址（不带页码），query 是翻页时要一起带上的别的参数（a=1&b=2 的样子）。
     页码最多列 5 个，当前页尽量在中间 -->
<#macro bar page url query="">
<#local start = url + "?" + query?has_content?then(query + "&", "")>
<#local last = [page.page + 2, 5]?max>
<#local last = [last, page.totalPages]?min>
<#local first = [last - 4, 1]?max>
<div class="pager">
    <span class="pager-total">共 ${page.total?c} 条</span>
    <#if page.hasPrevious>
    <a href="${start}page=${(page.page - 1)?c}">上一页</a>
    <#else>
    <span class="disabled">上一页</span>
    </#if>
    <#list first..last as number>
    <#if number == page.page>
    <span class="current">${number?c}</span>
    <#else>
    <a href="${start}page=${number?c}">${number?c}</a>
    </#if>
    </#list>
    <#if page.hasNext>
    <a href="${start}page=${(page.page + 1)?c}">下一页</a>
    <#else>
    <span class="disabled">下一页</span>
    </#if>
</div>
</#macro>
