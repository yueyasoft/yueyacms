<#-- 统计页上面那一排选时间范围的按钮：今天、昨天、最近 7 天、最近 30 天。
     url 是这一页的地址，keep 是换范围时要一起带上的别的条件（拼在网址问号后面的写法，可以没有） -->
<#macro tabs url keep="">
<div class="stat-ranges">
    <#list ranges as code, name>
    <a class="stat-range<#if code == range> active</#if>" href="${rc.contextPath}${url}?range=${code}<#if keep?has_content>&${keep}</#if>">${name}</a>
    </#list>
</div>
</#macro>
