<#import "/admin/layout.ftlh" as layout>
<@layout.page title="首页">
<div class="dashboard">
    <div class="dashboard-welcome">
        <p>${loginUser.nickname}，欢迎使用。</p>
    </div>

    <div class="dashboard-row">
        <div class="dashboard-card">
            <h2 class="dashboard-card-title">站点概览</h2>
            <div class="dashboard-stats">
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.categoryCount}</div>
                    <div class="dashboard-stat-label">栏目数</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.totalContent}</div>
                    <div class="dashboard-stat-label">内容总数</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.publishedCount}</div>
                    <div class="dashboard-stat-label">已发布</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.draftCount}</div>
                    <div class="dashboard-stat-label">草稿</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.pendingCount}</div>
                    <div class="dashboard-stat-label">待审核</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.offlineCount}</div>
                    <div class="dashboard-stat-label">已下线</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.tagCount}</div>
                    <div class="dashboard-stat-label">标签数</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${siteOverview.fileCount}</div>
                    <div class="dashboard-stat-label">附件数</div>
                </div>
            </div>
        </div>

        <div class="dashboard-card">
            <h2 class="dashboard-card-title">今日统计</h2>
            <div class="dashboard-stats">
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${todayStats.pv}</div>
                    <div class="dashboard-stat-label">浏览量</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${todayStats.uv}</div>
                    <div class="dashboard-stat-label">访客数</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${todayStats.ip}</div>
                    <div class="dashboard-stat-label">IP 数</div>
                </div>
                <div class="dashboard-stat">
                    <div class="dashboard-stat-value">${todayStats.todayContent}</div>
                    <div class="dashboard-stat-label">新增内容</div>
                </div>
            </div>
        </div>
    </div>

    <#if pendingCount??>
    <div class="dashboard-row">
        <div class="dashboard-card dashboard-card-warning">
            <h2 class="dashboard-card-title">待审核提醒</h2>
            <p class="dashboard-pending">有 <strong>${pendingCount}</strong> 条内容等待审核</p>
        </div>
    </div>
    </#if>

    <div class="dashboard-row">
        <div class="dashboard-card">
            <h2 class="dashboard-card-title">系统信息</h2>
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
                    <td>${systemInfo.diskUsedPercent}% （${systemInfo.diskFreeText} 可用 / ${systemInfo.diskTotalText} 总计）</td>
                </tr>
            </table>
        </div>
    </div>
</div>
</@layout.page>
