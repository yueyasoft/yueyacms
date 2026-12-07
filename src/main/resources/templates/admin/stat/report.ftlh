<#import "/admin/layout.ftlh" as layout>
<#import "/admin/stat/range.ftlh" as stat>
<#-- 来源、受访页面、地区设备、蜘蛛爬虫这几页都用这一页：上面选时间范围，下面是一块一块的统计表（sections）。
     每块一张表：名字、次数、访客数（真实访客的才有）、IP 数、占比 -->
<@layout.page title=title active=active stylesheet="stat.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "统计", "url": "/admin/stat"}, {"name": title, "url": ""}]>
<div class="stat-head">
    <@stat.tabs url=pageUrl />
    <span class="stat-summary">这段时间：浏览量 <b>${total.pv}</b>，访客 <b>${total.uv}</b>，IP <b>${total.ip}</b></span>
</div>
<#list sections as section>
<div class="layui-card stat-block">
    <div class="layui-card-header">${section.title}</div>
    <div class="layui-card-body">
    <table lay-even class="layui-table stat-table">
        <thead>
            <tr>
                <th>${section.nameTitle}</th>
                <th class="stat-num">${section.visits?then("浏览量", "次数")}</th>
                <#if section.visits><th class="stat-num">访客数</th></#if>
                <th class="stat-num">IP 数</th>
                <#if section.base gt 0><th class="stat-share">占比</th></#if>
            </tr>
        </thead>
        <tbody>
            <#list section.rows as row>
            <tr>
                <td class="stat-name"><#if row.label?has_content><span title="${row.name}">${row.label}</span><br><span class="stat-sub">${row.name}</span><#else>${row.name}</#if></td>
                <td class="stat-num">${row.pv}</td>
                <#if section.visits><td class="stat-num">${row.uv}</td></#if>
                <td class="stat-num">${row.ip}</td>
                <#if section.base gt 0>
                <#assign share = (row.pv * 100.0 / section.base)>
                <td class="stat-share"><div class="layui-progress stat-bar"><div class="layui-progress-bar" style="width: ${share?string("0.#")}%"></div></div>${share?string("0.0")}%</td>
                </#if>
            </tr>
            <#else>
            <tr><td class="table-empty" colspan="5">暂无数据</td></tr>
            </#list>
        </tbody>
    </table>
    </div>
</div>
</#list>
</@layout.page>
