<#import "/admin/layout.ftlh" as layout>
<#-- 统计概况：今天、昨天的几个数，最近 30 天浏览量和访客数的走势图，走势图下面是同样数字的表 -->
<#-- 一份统计里某一项的合计次数（蜘蛛分了好几家，加起来） -->
<#function sumPv rows>
<#local sum = 0>
<#list rows as row><#local sum = sum + row.pv></#list>
<#return sum>
</#function>
<#-- 一排数字：左边是名字（今天、昨天），右边六个数用 Layui 栅格排，窄屏一行三个 -->
<#macro tiles name report>
<div class="stat-tiles">
    <div class="stat-tiles-name">${name}</div>
    <div class="layui-row layui-col-space10 stat-tiles-row">
        <div class="layui-col-xs4 layui-col-md2"><div class="stat-tile"><span class="stat-tile-value">${report.total[0].pv}</span><span class="stat-tile-label">浏览量</span></div></div>
        <div class="layui-col-xs4 layui-col-md2"><div class="stat-tile"><span class="stat-tile-value">${report.total[0].uv}</span><span class="stat-tile-label">访客数</span></div></div>
        <div class="layui-col-xs4 layui-col-md2"><div class="stat-tile"><span class="stat-tile-value">${report.total[0].ip}</span><span class="stat-tile-label">IP 数</span></div></div>
        <div class="layui-col-xs4 layui-col-md2"><div class="stat-tile"><span class="stat-tile-value">${report["new"][0].uv}</span><span class="stat-tile-label">新访客</span></div></div>
        <div class="layui-col-xs4 layui-col-md2"><div class="stat-tile"><span class="stat-tile-value">${sumPv(report.spider)}</span><span class="stat-tile-label">蜘蛛来访</span></div></div>
        <div class="layui-col-xs4 layui-col-md2"><div class="stat-tile"><span class="stat-tile-value">${report.suspect[0].pv + report.bot[0].pv}</span><span class="stat-tile-label">爬虫来访</span></div></div>
    </div>
</div>
</#macro>
<@layout.page title="统计概况" active="stat" stylesheet="stat.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "统计", "url": "/admin/stat"}, {"name": "概况", "url": ""}]>
<div class="layui-card">
    <div class="layui-card-body">
        <@tiles name="今天" report=today />
        <@tiles name="昨天" report=yesterday />
    </div>
</div>
<div class="layui-card">
    <div class="layui-card-header">最近 30 天</div>
    <div class="layui-card-body">
    <#-- 走势图由 stat-chart.js 照 data-points 画出来；画不出来时下面的表照样能看 -->
    <div class="stat-chart" data-points='[<#list trend as p>{"d":"${p.label}","pv":${p.pv?c},"uv":${p.uv?c}}<#sep>,</#list>]'
        data-series='[{"key":"pv","name":"浏览量"},{"key":"uv","name":"访客数"}]'></div>
    <div class="layui-collapse stat-days">
    <div class="layui-colla-item">
    <div class="layui-colla-title">看每天的数字</div>
    <div class="layui-colla-content">
        <table lay-even class="layui-table stat-table">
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
    </div>
    </div>
    </div>
    </div>
</div>
<script src="${rc.contextPath}/assets/admin/stat-chart.js"></script>
</@layout.page>
