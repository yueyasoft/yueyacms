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
<form class="toolbar-search stat-filter layui-form" method="get" action="${baseUrl}">
    <input type="hidden" name="range" value="${range}">
    <select class="layui-select" name="kind">
        <#list kinds as code, name>
        <option value="${code}"<#if code == kind> selected</#if>>${name}</option>
        </#list>
    </select>
    <div class="layui-input-wrap">
        <div class="layui-input-prefix"><i class="layui-icon layui-icon-location"></i></div>
        <input class="layui-input" type="text" name="ip" value="${ip}" maxlength="45" placeholder="IP">
    </div>
    <div class="layui-input-wrap">
        <div class="layui-input-prefix"><i class="layui-icon layui-icon-link"></i></div>
        <input class="layui-input" type="text" name="url" value="${url}" maxlength="100" placeholder="网址里含有的字">
    </div>
    <button type="submit" class="layui-btn layui-btn-primary"><i class="layui-icon layui-icon-search"></i> 筛选</button>
</form>
<table lay-even class="layui-table stat-table stat-log">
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
            <td><a href="${baseUrl}?range=${range}&ip=${row.ip?url}" data-tips="只看这个 IP">${row.ip}</a></td>
            <td>${row.region!""}<#if row.isp?has_content><br><span class="stat-sub">${row.isp}</span></#if></td>
            <td class="stat-url" data-tips="${row.url}">${row.method} ${row.url}</td>
            <td><span class="<#if row.status gte 400>layui-badge layui-bg-orange<#else>layui-badge-rim</#if>">${row.status}</span></td>
            <td data-tips="${row.userAgent!""}"><#if row.kind == "spider">蜘蛛：${row.spider!""}<#elseif row.kind == "bot">自称程序的爬虫<#elseif row.visitor><span class="layui-badge layui-bg-green">真实访客</span><#else>疑似爬虫</#if></td>
            <td class="stat-url" data-tips="${row.referer!""}">${row.referer!""}</td>
        </tr>
        <#else>
        <tr><td class="table-empty" colspan="7">没有符合条件的访问</td></tr>
        </#list>
    </tbody>
</table>
<@pager.bar page=page url=baseUrl query=("range=" + range + "&" + keep) />
</@layout.page>
