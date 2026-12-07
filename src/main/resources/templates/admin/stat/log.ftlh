<#import "/admin/layout.ftlh" as layout>
<#import "/common/pager.ftlh" as pager>
<#import "/admin/stat/range.ftlh" as stat>
<#assign baseUrl = rc.contextPath + "/admin/stat/log">
<#-- 换时间范围、翻页时，别的筛选条件一起带上 -->
<#assign keep = "kind=" + kind?url + "&ip=" + ip?url + "&url=" + url?url>
<@layout.page title="访问日志" active="stat-log" stylesheet="stat.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "统计", "url": "/admin/stat"}, {"name": "访问日志", "url": ""}]>
<div class="stat-head">
    <@stat.tabs url="/admin/stat/log" keep=keep />
</div>
<form class="toolbar-search stat-filter" method="get" action="${baseUrl}">
    <input type="hidden" name="range" value="${range}">
    <select class="form-select" name="kind">
        <#list kinds as code, name>
        <option value="${code}"<#if code == kind> selected</#if>>${name}</option>
        </#list>
    </select>
    <input class="form-input" type="text" name="ip" value="${ip}" maxlength="45" placeholder="IP">
    <input class="form-input" type="text" name="url" value="${url}" maxlength="100" placeholder="网址里含有的字">
    <button type="submit" class="btn">筛选</button>
</form>
<table class="table stat-table stat-log">
    <thead>
        <tr>
            <th>时间</th>
            <th>IP</th>
            <th>地区</th>
            <th>网址</th>
            <th>状态</th>
            <th>来访者</th>
            <th>来路</th>
        </tr>
    </thead>
    <tbody>
        <#list page.items as row>
        <tr>
            <td class="stat-nowrap">${row.time}</td>
            <td><a href="${baseUrl}?range=${range}&ip=${row.ip?url}" title="只看这个 IP">${row.ip}</a></td>
            <td>${row.region!""}<#if row.isp?has_content><br><span class="stat-sub">${row.isp}</span></#if></td>
            <td class="stat-url" title="${row.url}">${row.method} ${row.url}</td>
            <td><span class="tag<#if row.status gte 400> tag-warning</#if>">${row.status}</span></td>
            <td title="${row.userAgent!""}"><#if row.kind == "spider">蜘蛛：${row.spider!""}<#elseif row.kind == "bot">自称程序的爬虫<#elseif row.visitor><span class="tag tag-success">真实访客</span><#else>疑似爬虫</#if></td>
            <td class="stat-url" title="${row.referer!""}">${row.referer!""}</td>
        </tr>
        <#else>
        <tr><td class="table-empty" colspan="7">没有符合条件的访问</td></tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl query=("range=" + range + "&" + keep) />
</@layout.page>
