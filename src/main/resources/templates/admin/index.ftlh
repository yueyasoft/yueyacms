<#import "/admin/layout.ftlh" as layout>
<#-- 后台首页：欢迎语、站点概览、今日统计、待审核提醒（能审核的人才有 pendingCount）、系统信息。每一块是一张 Layui 卡片 -->
<@layout.page title="首页">
<div class="dashboard">
    <div class="layui-card">
        <div class="layui-card-body dashboard-welcome">${loginUser.nickname}，欢迎使用。</div>
    </div>

    <#-- 站点概览和今日统计并排（大屏 2:1），窄屏上下排 -->
    <div class="layui-row layui-col-space15 dashboard-row">
        <div class="layui-col-md8">
            <div class="layui-card">
                <div class="layui-card-header">站点概览</div>
                <div class="layui-card-body">
                    <div class="layui-row layui-col-space10">
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.categoryCount}</div>
                            <div class="dashboard-stat-label">栏目数</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.totalContent}</div>
                            <div class="dashboard-stat-label">内容总数</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.publishedCount}</div>
                            <div class="dashboard-stat-label">已发布</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.draftCount}</div>
                            <div class="dashboard-stat-label">草稿</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.pendingCount}</div>
                            <div class="dashboard-stat-label">待审核</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.offlineCount}</div>
                            <div class="dashboard-stat-label">已下线</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.tagCount}</div>
                            <div class="dashboard-stat-label">标签数</div>
                        </div></div>
                        <div class="layui-col-xs6 layui-col-sm3"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${siteOverview.fileCount}</div>
                            <div class="dashboard-stat-label">附件数</div>
                        </div></div>
                    </div>
                </div>
            </div>
        </div>
        <div class="layui-col-md4">
            <div class="layui-card">
                <div class="layui-card-header">今日统计</div>
                <div class="layui-card-body">
                    <div class="layui-row layui-col-space10">
                        <div class="layui-col-xs6"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${todayStats.pv}</div>
                            <div class="dashboard-stat-label">浏览量</div>
                        </div></div>
                        <div class="layui-col-xs6"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${todayStats.uv}</div>
                            <div class="dashboard-stat-label">访客数</div>
                        </div></div>
                        <div class="layui-col-xs6"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${todayStats.ip}</div>
                            <div class="dashboard-stat-label">IP 数</div>
                        </div></div>
                        <div class="layui-col-xs6"><div class="dashboard-stat">
                            <div class="dashboard-stat-value">${todayStats.todayContent}</div>
                            <div class="dashboard-stat-label">新增内容</div>
                        </div></div>
                    </div>
                </div>
            </div>
        </div>
    </div>

    <#if pendingCount??>
    <div class="layui-card dashboard-card-warning">
        <div class="layui-card-header">待审核提醒</div>
        <div class="layui-card-body">
            <p class="dashboard-pending">有 <strong>${pendingCount}</strong> 条内容等待审核</p>
        </div>
    </div>
    </#if>

    <div class="layui-card">
        <div class="layui-card-header">系统信息</div>
        <div class="layui-card-body">
            <table class="dashboard-info-table">
                <tr>
                    <th>Java 版本</th>
                    <td>${systemInfo.javaVersion}</td>
                </tr>
                <tr>
                    <th>数据库</th>
                    <td>${systemInfo.databaseVersion}</td>
                </tr>
                <tr>
                    <th>静态文件夹大小</th>
                    <td>${systemInfo.staticSizeText}</td>
                </tr>
                <tr>
                    <th>磁盘使用</th>
                    <td>
                        <div class="layui-progress dashboard-disk">
                            <div class="layui-progress-bar" style="width: ${systemInfo.diskUsedPercent}%"></div>
                        </div>
                        ${systemInfo.diskUsedPercent}% （${systemInfo.diskFreeText} 可用 / ${systemInfo.diskTotalText} 总计）
                    </td>
                </tr>
            </table>
        </div>
    </div>
</div>
</@layout.page>
