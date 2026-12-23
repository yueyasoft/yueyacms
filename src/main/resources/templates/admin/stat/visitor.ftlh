<#import "/admin/layout.ftlh" as layout>
<#-- 真实访客。左边一列：时段分布（选一天，每个钟点的 IP、UV、PV）、今昨对比（今天和昨天每个钟点的 IP、UV）、
     明细（来源、受访页面、地区、设备）；右边一列：趋势图（最近多少天每天的数）、访问日志（带翻页）。
     页面上的数都是 stat-visitor.js 向 data-url 下面的几个地址要来的，切换、查询、翻页、点刷新都只是再要一次 -->
<#-- 一排切换按钮：options 是 代号 → 名字，current 是一开始选中的代号 -->
<#macro choices role options current>
<div class="layui-btn-group stat-switch" data-role="${role}">
    <#list options as code, name>
    <button type="button" class="layui-btn layui-btn-sm<#if code != current> layui-btn-primary</#if>" data-value="${code}">${name}</button>
    </#list>
</div>
</#macro>
<@layout.page title="真实访客" active="stat" stylesheet="stat.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "统计", "url": "/admin/stat"}, {"name": "真实访客", "url": ""}]>
<div id="statVisitor" data-url="${rc.contextPath}/admin/stat/visitor" data-today="${today}" data-earliest="${earliest}">
    <div class="stat-toolbar">
        <button type="button" class="layui-btn layui-btn-primary" data-role="refresh"><i class="layui-icon layui-icon-refresh"></i> 刷新</button>
    </div>
    <div class="layui-row layui-col-space12">
        <div class="layui-col-xs12 layui-col-md6">
            <div class="layui-card">
                <div class="stat-card-head stat-card-head-left">
                    <span class="stat-card-title">时段分布</span>
                    <div class="layui-input-wrap stat-date">
                        <div class="layui-input-prefix"><i class="layui-icon layui-icon-date"></i></div>
                        <input type="text" class="layui-input" id="visitorDate" value="${today}" readonly>
                    </div>
                    <button type="button" class="layui-btn layui-btn-sm" data-role="query">查询</button>
                </div>
                <div class="layui-card-body">
                    <div class="stat-chart" data-role="hours"></div>
                </div>
            </div>
            <div class="layui-card">
                <div class="stat-card-head">
                    <span class="stat-card-title">今昨对比</span>
                </div>
                <div class="layui-card-body">
                    <div class="stat-chart" data-role="compare"></div>
                </div>
            </div>
            <div class="layui-card">
                <div class="stat-card-head">
                    <@choices role="tab" options=tabs current="source" />
                    <@choices role="range" options=ranges current="today" />
                </div>
                <div class="layui-card-body" data-role="detail"></div>
            </div>
        </div>
        <div class="layui-col-xs12 layui-col-md6">
            <div class="layui-card">
                <div class="stat-card-head stat-card-head-left">
                    <span class="stat-card-title">趋势图</span>
                    <@choices role="days" options=trendDays current="60" />
                </div>
                <div class="layui-card-body">
                    <div class="stat-chart" data-role="trend"></div>
                </div>
            </div>
            <div class="layui-card">
                <div class="stat-card-head">
                    <span class="stat-card-title">访问日志</span>
                </div>
                <div class="layui-card-body">
                    <table lay-even class="layui-table stat-table stat-log">
                        <thead>
                            <tr>
                                <th class="stat-log-time">时间</th>
                                <th class="stat-log-region">地区</th>
                                <th class="stat-log-source">来源</th>
                                <th>页面</th>
                                <th class="stat-log-device">设备</th>
                                <th class="stat-log-ip">IP</th>
                            </tr>
                        </thead>
                        <tbody data-role="log"></tbody>
                    </table>
                    <div class="pager" data-role="pager"></div>
                </div>
            </div>
        </div>
    </div>
</div>
<script src="${rc.contextPath}/assets/echarts/echarts.min.js"></script>
<script src="${rc.contextPath}/assets/admin/stat-common.js"></script>
<script src="${rc.contextPath}/assets/admin/stat-visitor.js"></script>
</@layout.page>
