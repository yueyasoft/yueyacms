<#import "/admin/layout.ftlh" as layout>
<#-- 爬虫：上面选日子和刷新；一种爬虫一张卡片（名字和这一天的抓取次数），点哪张下面就看哪种；
     下面是选中那一种的走势图和这一天的日志。页面上的数都是 stat-crawler.js 向 data-url 要来的 -->
<@layout.page title="爬虫" active="stat-spider" stylesheet="stat.css"
    crumbs=[{"name": "后台首页", "url": "/admin"}, {"name": "统计", "url": "/admin/stat"}, {"name": "爬虫", "url": ""}]>
<div id="statCrawler" data-url="${rc.contextPath}/admin/stat/spider/data" data-today="${today}"
    data-earliest="${earliest}" data-crawler="${firstCrawler}">
    <div class="stat-toolbar">
        <div class="layui-input-wrap stat-date">
            <div class="layui-input-prefix"><i class="layui-icon layui-icon-date"></i></div>
            <input type="text" class="layui-input" id="crawlerDate" value="${today}" readonly>
        </div>
        <button type="button" class="layui-btn layui-btn-primary" data-role="refresh"><i class="layui-icon layui-icon-refresh"></i> 刷新</button>
    </div>
    <div class="crawler-cards" data-role="cards"></div>
    <div class="layui-card">
        <div class="stat-card-head">
            <span class="stat-card-title"><span data-role="name"></span> 走势</span>
            <div class="layui-btn-group stat-switch" data-role="days">
                <#list trendDays as value, name>
                <button type="button" class="layui-btn layui-btn-sm<#if value != "30"> layui-btn-primary</#if>" data-value="${value}">${name}</button>
                </#list>
            </div>
        </div>
        <div class="layui-card-body">
            <div class="stat-chart" data-role="chart"></div>
        </div>
    </div>
    <div class="layui-card">
        <div class="stat-card-head">
            <span class="stat-card-title"><span data-role="name"></span> 日志</span>
        </div>
        <div class="layui-card-body">
            <table lay-even class="layui-table stat-table">
                <thead>
                    <tr>
                        <th>时间</th>
                        <th>IP</th>
                        <th>地区</th>
                        <th>网址</th>
                        <th>状态</th>
                        <th>UA</th>
                        <th>来路</th>
                    </tr>
                </thead>
                <tbody data-role="log"></tbody>
            </table>
            <div class="pager" data-role="pager"></div>
        </div>
    </div>
</div>
<script src="${rc.contextPath}/assets/echarts/echarts.min.js"></script>
<script src="${rc.contextPath}/assets/admin/stat-common.js"></script>
<script src="${rc.contextPath}/assets/admin/stat-crawler.js"></script>
</@layout.page>
