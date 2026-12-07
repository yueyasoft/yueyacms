<#-- 统计页上面那一排选时间范围的选项卡（Layui 选项卡的简洁风格）：今天、昨天、最近 7 天、最近 30 天，每一项是一个链接。
     url 是这一页的地址，keep 是换范围时要一起带上的别的条件（拼在网址问号后面的写法，可以没有） -->
<#macro tabs url keep="">
<div class="layui-tab layui-tab-brief stat-ranges">
    <ul class="layui-tab-title">
        <#list ranges as code, name>
        <li<#if code == range> class="layui-this"</#if>><a href="${rc.contextPath}${url}?range=${code}<#if keep?has_content>&${keep}</#if>">${name}</a></li>
        </#list>
    </ul>
</div>
</#macro>
