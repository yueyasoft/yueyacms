<#import "/admin/layout.ftlh" as layout>
<#-- 统计概况：今天、昨天的几个数，最近 30 天浏览量和访客数的走势图，走势图下面是同样数字的表 -->
<#-- 一份统计里某一项的合计次数（蜘蛛分了好几家，加起来） -->
<#function sumPv rows>
<#local sum = 0>
<#list rows as row><#local sum = sum + row.pv></#list>
<#return sum>
</#function>
<#macro tiles name report>
<div class="stat-tiles">
    <div class="stat-tiles-name">${name}</div>
    <div class="stat-tile"><span class="stat-tile-value">${report.total[0].pv}</span><span class="stat-tile-label">浏览量</span></div>
    <div class="stat-tile"><span class="stat-tile-value">${report.total[0].uv}</span><span class="stat-tile-label">访客数</span></div>
    <div class="stat-tile"><span class="stat-tile-value">${report.total[0].ip}</span><span class="stat-tile-label">IP 数</span></div>
    <div class="stat-tile"><span class="stat-tile-value">${report["new"][0].uv}</span><span class="stat-tile-label">新访客</span></div>
    <div class="stat-tile"><span class="stat-tile-value">${sumPv(report.spider)}</span><span class="stat-tile-label">蜘蛛来访</span></div>
    <div class="stat-tile"><span class="stat-tile-value">${report.suspect[0].pv + report.bot[0].pv}</span><span class="stat-tile-label">爬虫来访</span></div>
</div>
</#macro>
<@layout.page title="统计概况" active="stat" stylesheet="stat.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "统计", "url": "/admin/stat"}, {"name": "概况", "url": ""}]>
<div class="panel">
    <@tiles name="今天" report=today />
    <@tiles name="昨天" report=yesterday />
</div>
<div class="panel panel-gap">
    <h2 class="stat-block-title">最近 30 天</h2>
    <#-- 走势图由 stat-chart.js 照 data-points 画出来；画不出来时下面的表照样能看 -->
    <div class="stat-chart" data-points='[<#list trend as p>{"d":"${p.label}","pv":${p.pv?c},"uv":${p.uv?c}}<#sep>,</#list>]'
        data-series='[{"key":"pv","name":"浏览量"},{"key":"uv","name":"访客数"}]'></div>
    <details class="stat-table-toggle">
        <summary>看每天的数字</summary>
        <table class="table stat-table">
            <thead>
                <tr>
                    <th>日期</th>
                    <th class="stat-num">浏览量</th>
                    <th class="stat-num">访客数</th>
                    <th class="stat-num">IP 数</th>
                    <th class="stat-num">蜘蛛来访</th>
                    <th class="stat-num">疑似爬虫</th>
                </tr>
            </thead>
            <tbody>
                <#list trend?reverse as p>
                <tr>
                    <td>${p.day}</td>
                    <td class="stat-num">${p.pv}</td>
                    <td class="stat-num">${p.uv}</td>
                    <td class="stat-num">${p.ip}</td>
                    <td class="stat-num">${p.spider}</td>
                    <td class="stat-num">${p.suspect}</td>
                </tr>
                </#list>
            </tbody>
        </table>
    </details>
</div>
<script src="${rc.contextPath}/assets/admin/stat-chart.js"></script>
</@layout.page>
